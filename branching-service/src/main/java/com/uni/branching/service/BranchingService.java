package com.uni.branching.service;

import com.uni.branching.aop.Audited;
import com.uni.branching.aop.LogExecutionTime;
import com.uni.branching.client.CourseClient;
import com.uni.branching.client.UserClient;
import com.uni.branching.common.ApiException;
import com.uni.branching.dto.Dtos.*;
import com.uni.branching.model.*;
import com.uni.branching.repository.*;
import feign.FeignException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.support.TransactionTemplate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BranchingService {
    private final TransactionTemplate transactions;
    private final JdbcTemplate jdbc;
    private final RoundRepository rounds;
    private final PreferenceRepository prefs;
    private final AllocationRepository allocations;
    private final UserClient users;
    private final CourseClient courses;

    public BranchingService(RoundRepository rounds, PreferenceRepository prefs, AllocationRepository allocations,
                            UserClient users, CourseClient courses, TransactionTemplate transactions, JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.rounds = rounds;
        this.prefs = prefs;
        this.allocations = allocations;
        this.users = users;
        this.courses = courses;
    }

    @Audited("create-round")
    @Transactional
    public RoundResponse createRound(RoundRequest r) {
        jdbc.update("insert into round_creation_lock (id) values (1) on conflict do nothing");
        jdbc.queryForObject("select id from round_creation_lock where id = 1 for update", Integer.class);
        if (rounds.findFirstByStatus(RoundStatus.OPEN).isPresent()) throw ApiException.conflict("Another round is still open; close it first");
        Round round = new Round();
        round.setName(r.name());
        Set<Long> seen = new HashSet<>();
        for (RoundMajorRequest m : r.majors()) {
            if (!seen.add(m.majorId())) throw ApiException.badRequest("Major " + m.majorId() + " is listed twice");
            CourseClient.MajorView mv;
            try {
                mv = courses.major(m.majorId());
            } catch (FeignException.NotFound e) {
                throw ApiException.badRequest("Major " + m.majorId() + " does not exist");
            }
            if (!mv.active()) throw ApiException.badRequest("Major " + m.majorId() + " is deactivated");
            RoundMajor rm = new RoundMajor();
            rm.setMajorId(m.majorId());
            rm.setMajorName(mv.name());
            rm.setMinGpa(m.minGpa());
            rm.setCapacity(m.capacity());
            round.getMajors().add(rm);
        }
        return toDto(rounds.save(round));
    }

    public List<RoundResponse> listRounds() { return rounds.findAll().stream().map(this::toDto).toList(); }

    public RoundResponse getRound(Long id) { return toDto(find(id)); }

    public RoundResponse openRound() {
        return toDto(rounds.findFirstByStatus(RoundStatus.OPEN).orElseThrow(() -> ApiException.notFound("No open round")));
    }

    @Audited("submit-preferences")
    @LogExecutionTime
    @Transactional
    public PreferenceResponse submit(Long roundId, Long studentId, List<Long> majorIds) {
        Round round = lockRound(roundId);
        if (round.getStatus() != RoundStatus.OPEN) throw ApiException.conflict("This round is not open");
        UserClient.AcademicInfo me = users.academicInfo(studentId);
        if (!"MAINSTREAM".equals(me.studySystem())) throw ApiException.forbidden("Only MAINSTREAM students choose a major in a round");
        int specLevel = courses.systems().stream().filter(s -> s.code().equals("MAINSTREAM")).findFirst()
                .map(CourseClient.StudySystemView::specializationLevel).orElse(3);
        if (me.level() < specLevel) throw ApiException.forbidden("Major selection opens at level " + specLevel + " (you are level " + me.level() + ")");
        if (me.majorId() != null) throw ApiException.conflict("You already have a major");
        if (new HashSet<>(majorIds).size() != majorIds.size()) throw ApiException.badRequest("A major appears twice in your list");
        Map<Long, RoundMajor> offered = round.getMajors().stream().collect(Collectors.toMap(RoundMajor::getMajorId, m -> m));
        for (Long id : majorIds) {
            RoundMajor rm = offered.get(id);
            if (rm == null) throw ApiException.badRequest("Major " + id + " is not offered in this round");
            if (me.gpa() < rm.getMinGpa()) {
                throw ApiException.conflict("Your GPA " + me.gpa() + " is below the minimum " + rm.getMinGpa() + " for " + rm.getMajorName());
            }
        }
        Preference p = prefs.findByRoundIdAndStudentId(roundId, studentId).orElseGet(() -> {
            Preference n = new Preference();
            n.setRoundId(roundId);
            n.setStudentId(studentId);
            return n;
        });
        p.setStudentName(me.name());
        p.setGpa(me.gpa());
        p.setEarnedHours(me.earnedHours());
        p.setSubmittedAt(java.time.LocalDateTime.now());
        p.getRankedMajorIds().clear();
        p.getRankedMajorIds().addAll(majorIds);
        return toDto(prefs.save(p));
    }

    public PreferenceResponse myPreference(Long roundId, Long studentId) {
        find(roundId);
        return toDto(prefs.findByRoundIdAndStudentId(roundId, studentId).orElseThrow(() -> ApiException.notFound("No preferences submitted")));
    }

    @Audited("close-round")
    @Transactional
    public RoundResponse close(Long roundId) {
        Round r = lockRound(roundId);
        if (r.getStatus() != RoundStatus.OPEN) throw ApiException.conflict("Round is not open");
        r.setStatus(RoundStatus.CLOSED);
        return toDto(rounds.save(r));
    }

    @LogExecutionTime
    public PreviewResponse preview(Long roundId) {
        Round round = find(roundId);
        if (round.getStatus() == RoundStatus.OPEN) throw ApiException.conflict("Close the round before previewing the allocation");
        return new PreviewResponse(roundId, round.getStatus(), compute(round), 0).withUnassigned();
    }

    private List<AllocationRow> compute(Round round) {
        Map<Long, RoundMajor> offered = round.getMajors().stream().collect(Collectors.toMap(RoundMajor::getMajorId, m -> m));
        Map<Long, Integer> used = new HashMap<>();
        Map<Long, Allocation> manual = allocations.findByRoundId(round.getId()).stream()
                .collect(Collectors.toMap(Allocation::getStudentId, a -> a, (a, b) -> b));
        manual.values().forEach(a -> used.merge(a.getMajorId(), 1, Integer::sum));
        List<Preference> sorted = prefs.findByRoundId(round.getId()).stream()
                .sorted(Comparator.comparingDouble(Preference::getGpa).reversed()
                        .thenComparing(Comparator.comparingInt(Preference::getEarnedHours).reversed())
                        .thenComparing(Preference::getSubmittedAt)).toList();
        List<AllocationRow> rows = new ArrayList<>();
        for (Preference p : sorted) {
            Allocation m = manual.get(p.getStudentId());
            if (m != null) {
                rows.add(new AllocationRow(p.getStudentId(), p.getStudentName(), p.getGpa(), p.getEarnedHours(), m.getMajorId(), "ALLOCATED", m.isManual()));
                continue;
            }
            Long chosen = null;
            for (Long majorId : p.getRankedMajorIds()) {
                RoundMajor rm = offered.get(majorId);
                if (rm == null || p.getGpa() < rm.getMinGpa()) continue;
                if (rm.getCapacity() == null || used.getOrDefault(majorId, 0) < rm.getCapacity()) {
                    chosen = majorId;
                    used.merge(majorId, 1, Integer::sum);
                    break;
                }
            }
            rows.add(new AllocationRow(p.getStudentId(), p.getStudentName(), p.getGpa(), p.getEarnedHours(), chosen,
                    chosen == null ? "UNASSIGNED" : "ALLOCATED", false));
        }
        return rows;
    }

    @Audited("resolve-unassigned")
    @Transactional
    public PreviewResponse resolve(Long roundId, Long studentId, Long majorId) {
        Round round = lockRound(roundId);
        if (round.getStatus() != RoundStatus.CLOSED || round.isPublishing()) {
            throw ApiException.conflict("Only a closed round awaiting publication can be resolved");
        }
        RoundMajor rm = round.getMajors().stream().filter(m -> m.getMajorId().equals(majorId)).findFirst()
                .orElseThrow(() -> ApiException.badRequest("Major is not offered in this round"));
        Preference preference = prefs.findByRoundIdAndStudentId(roundId, studentId)
                .orElseThrow(() -> ApiException.notFound("Student has no preferences in this round"));
        if (preference.getGpa() < rm.getMinGpa()) throw ApiException.conflict("Student GPA is below the major cutoff");
        long taken = compute(round).stream().filter(r -> majorId.equals(r.majorId()) && !r.studentId().equals(studentId)).count();
        if (rm.getCapacity() != null && taken >= rm.getCapacity()) throw ApiException.conflict("Major " + rm.getMajorName() + " is full");
        Allocation a = allocations.findByRoundIdAndStudentId(roundId, studentId).orElseGet(() -> {
            Allocation n = new Allocation();
            n.setRoundId(roundId);
            n.setStudentId(studentId);
            return n;
        });
        a.setMajorId(majorId);
        a.setManual(true);
        allocations.save(a);
        List<AllocationRow> rows = compute(round);
        return new PreviewResponse(roundId, round.getStatus(), rows, 0).withUnassigned();
    }

    @Audited("publish-round")
    @LogExecutionTime
    public PublishResponse publish(Long roundId) {
        List<UserClient.Assignment> batch = transactions.execute(tx -> preparePublication(roundId));
        users.publish(roundId, batch);
        transactions.executeWithoutResult(tx -> {
            Round round = lockRound(roundId);
            round.setStatus(RoundStatus.PUBLISHED);
            round.setPublishing(false);
        });
        return new PublishResponse(roundId, batch.size());
    }

    private List<UserClient.Assignment> preparePublication(Long roundId) {
        Round round = lockRound(roundId);
        if (round.getStatus() != RoundStatus.CLOSED) throw ApiException.conflict("Only a CLOSED round can be published");
        if (!round.isPublishing()) {
            List<AllocationRow> rows = compute(round);
            long unassigned = rows.stream().filter(r -> r.majorId() == null).count();
            if (unassigned > 0) throw ApiException.conflict(unassigned + " students are UNASSIGNED; resolve them before publishing");
            Map<Long, Double> cutoffs = round.getMajors().stream()
                    .collect(Collectors.toMap(RoundMajor::getMajorId, RoundMajor::getMinGpa));
            for (AllocationRow row : rows) {
                if (row.gpa() < cutoffs.get(row.majorId())) throw ApiException.conflict("Student GPA is below the major cutoff");
                if (row.manual()) continue;
                Allocation allocation = new Allocation();
                allocation.setRoundId(roundId);
                allocation.setStudentId(row.studentId());
                allocation.setMajorId(row.majorId());
                allocations.save(allocation);
            }
            round.setPublishing(true);
        }
        return allocations.findByRoundId(roundId).stream()
                .map(a -> new UserClient.Assignment(a.getStudentId(), a.getMajorId())).toList();
    }

    private Round lockRound(Long id) {
        return rounds.findLockedById(id).orElseThrow(() -> ApiException.notFound("Round " + id + " not found"));
    }

    public MyResult myResult(Long roundId, Long studentId) {
        Round round = find(roundId);
        if (round.getStatus() != RoundStatus.PUBLISHED) throw ApiException.conflict("Results are not published yet");
        Allocation a = allocations.findByRoundIdAndStudentId(roundId, studentId)
                .orElseThrow(() -> ApiException.notFound("You did not take part in this round"));
        String name = round.getMajors().stream().filter(m -> m.getMajorId().equals(a.getMajorId())).map(RoundMajor::getMajorName).findFirst().orElse("");
        return new MyResult(roundId, a.getMajorId(), name, "ALLOCATED");
    }

    private Round find(Long id) { return rounds.findById(id).orElseThrow(() -> ApiException.notFound("Round " + id + " not found")); }

    private RoundResponse toDto(Round r) {
        return new RoundResponse(r.getId(), r.getName(), r.getStatus(), r.getCreatedAt(),
                r.getMajors().stream().map(m -> new RoundMajorResponse(m.getMajorId(), m.getMajorName(), m.getMinGpa(), m.getCapacity())).toList());
    }

    private PreferenceResponse toDto(Preference p) {
        return new PreferenceResponse(p.getRoundId(), p.getStudentId(), p.getGpa(), p.getEarnedHours(),
                new ArrayList<>(p.getRankedMajorIds()), p.getSubmittedAt());
    }
}
