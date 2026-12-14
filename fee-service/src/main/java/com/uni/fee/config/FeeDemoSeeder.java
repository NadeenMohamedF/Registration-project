package com.uni.fee.config;

import com.uni.fee.model.FeePolicy;
import com.uni.fee.repository.FeePolicyRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
@ConditionalOnProperty(name = "demo.seed", havingValue = "true", matchIfMissing = true)
public class FeeDemoSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(FeeDemoSeeder.class);

    private final FeePolicyRepository policies;

    public FeeDemoSeeder(FeePolicyRepository policies) { this.policies = policies; }

    @Override
    @Transactional
    public void run(String... args) {
        seed("MAINSTREAM", 150);
        seed("CREDIT", 180);
        log.info("Demo fee policies ready: {}", policies.count());
    }

    private void seed(String system, int baseRate) {
        List<FeePolicy> existing = policies.findByStudySystem(system);
        // Upgrade only the complete, unmodified three-year demo set. Leave custom policies alone.
        boolean legacy = existing.size() == 3 && existing.stream().allMatch(p ->
                p.getAdmissionYear() >= 2024 && p.getAdmissionYear() <= 2026
                && p.getUnitRate().compareTo(BigDecimal.valueOf(baseRate)) == 0
                && p.getStudyExpenses().compareTo(BigDecimal.valueOf(500)) == 0
                && p.getBookFee().compareTo(BigDecimal.valueOf(100)) == 0);
        for (int year = 2024; year <= 2026; year++) {
            var found = policies.findByStudySystemAndAdmissionYear(system, year);
            if (found.isPresent() && !legacy) continue;
            FeePolicy policy = found.orElseGet(FeePolicy::new);
            policy.setStudySystem(system);
            policy.setAdmissionYear(year);
            policy.setUnitRate(BigDecimal.valueOf(baseRate + 10L * (year - 2025)));
            policy.setStudyExpenses(BigDecimal.valueOf(500));
            policy.setBookFee(BigDecimal.valueOf(100));
            policies.save(policy);
        }
    }
}
