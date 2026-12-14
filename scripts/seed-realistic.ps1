<#
  Seeds a realistic university dataset through the API gateway (PowerShell, nothing to install).
  Every number a page shows (GPA, hours, level, invoices, transcript) comes from REAL records:
  students register, get graded, terms are published, fees are paid, exactly as in the real flow.

  Run it AFTER a clean start (docker compose down -v ; docker compose up -d --build) once everything is healthy:
      powershell -ExecutionPolicy Bypass -File seed-realistic.ps1
      powershell -ExecutionPolicy Bypass -File seed-realistic.ps1 -Base http://localhost:8090

  History it creates
    Fall 2024, Spring 2025, Fall 2025, Spring 2026 : batch 2024 (and batch 2025 in the last two) study and are graded
    Fall 2026                                       : batch 2026 studies and is graded
    Spring 2027 (open)                              : the built-in demo term, students register for next courses
  After it: batch 2024 Mainstream students are level 3 (60 earned hours) with transcripts of 4 terms,
  ready for major selection; batch 2025 students are level 2; batch 2026 students are level 1.
  Takes a few minutes. Run it once on an empty database.
#>
param([string]$Base = "http://localhost:8090")

$ErrorActionPreference = "Stop"
[Threading.Thread]::CurrentThread.CurrentCulture = [Globalization.CultureInfo]::InvariantCulture
$script:Fails = 0
$script:Oks = 0
$fmt = "yyyy-MM-ddTHH:mm:ss"
$inv = [Globalization.CultureInfo]::InvariantCulture
$rng = New-Object System.Random 2027

function Api {
  param([string]$Method, [string]$Path, $Body = $null, [string]$Token = "")
  $headers = @{}
  if ($Token) { $headers["Authorization"] = "Bearer $Token" }
  $req = @{ Uri = "$Base$Path"; Method = $Method; Headers = $headers; UseBasicParsing = $true }
  if ($null -ne $Body) {
    $json = ConvertTo-Json -InputObject $Body -Depth 8 -Compress
    $req["Body"] = [System.Text.Encoding]::UTF8.GetBytes($json)
    $req["ContentType"] = "application/json; charset=utf-8"
  }
  $code = 0; $text = ""
  try {
    $r = Invoke-WebRequest @req
    $code = [int]$r.StatusCode
    $text = [string]$r.Content
  } catch {
    $resp = $_.Exception.Response
    if ($null -eq $resp) { throw }
    $code = [int]$resp.StatusCode
    if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $text = $_.ErrorDetails.Message }
    else { try { $text = (New-Object IO.StreamReader($resp.GetResponseStream())).ReadToEnd() } catch { $text = "" } }
  }
  $data = $null
  if ($text) { try { $data = $text | ConvertFrom-Json } catch { $data = $text } }
  return [pscustomobject]@{ Code = $code; Data = $data; Text = $text }
}

function Check($r, [string]$what, $want = @(200, 201), [switch]$Quiet) {
  if ($want -contains $r.Code) {
    $script:Oks++
    if (-not $Quiet) { Write-Host ("  ok   [{0}] {1}" -f $r.Code, $what) }
  } else { Write-Host ("  FAIL [{0}] {1} -> {2}" -f $r.Code, $what, $r.Text) -ForegroundColor Red; $script:Fails++ }
}

# one slot (day + start) per course in a term, so nobody ever has a time clash; same start times as the built-in sections
$days = @("SATURDAY", "SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY")
$starts = @("09:00:00", "11:00:00", "13:00:00", "15:00:00", "17:00:00", "19:00:00")
$halls = @("Hall A", "Hall B", "Hall C", "Hall D", "Lab 1", "Lab 2")
$teachers = @("Dr. Hana Youssef", "Dr. Omar Nabil", "Dr. Sara Mansour", "Dr. Kareem Adel", "Dr. Lina Fouad", "Dr. Tamer Saad", "Dr. Dina Hosny")
function Add-Section($termId, $courseId, $courseCode, $usedSlots, [int]$n, $token) {
  foreach ($d in $days) { foreach ($s in $starts) {
    $key = "$d|" + $s.Substring(0, 5)
    if ($usedSlots.ContainsKey($key)) { continue }
    $usedSlots[$key] = $true
    $end = ([TimeSpan]::Parse($s)).Add([TimeSpan]::FromMinutes(90)).ToString()
    $body = @{ termId = $termId; courseId = $courseId; groupNumber = 1; dayOfWeek = $d; startTime = $s; endTime = $end;
               hall = $halls[$n % $halls.Count]; instructor = $teachers[$n % $teachers.Count]; capacity = 40 }
    Check (Api POST "/api/sections" $body $token) "section $courseCode ($d $s)" @(201, 409) -Quiet
    return
  } }
  Write-Host "  FAIL no free slot for $courseCode" -ForegroundColor Red; $script:Fails++
}

# ---------------------------------------------------------------- 0. wait for the stack
Write-Host "== waiting for the gateway and user-service"
$admin = $null
for ($i = 0; $i -lt 60 -and -not $admin; $i++) {
  try {
    $r = Api POST "/api/auth/login" @{ email = "admin@uni.edu"; password = "Admin@123" }
    if ($r.Code -eq 200) { $admin = $r.Data.token }
  } catch { }
  if (-not $admin) { Start-Sleep -Seconds 5 }
}
if (-not $admin) { Write-Host "Admin login failed. Start the stack first (docker compose up -d) and wait until it is healthy." -ForegroundColor Red; exit 1 }
Write-Host "  ok   admin logged in"

Write-Host "== waiting for the built-in demo term Spring 2027 and its sections"
$spring = $null
for ($i = 0; $i -lt 60; $i++) {
  $terms = @((Api GET "/api/terms" $null $admin).Data)
  $spring = $terms | Where-Object { $_.name -eq "Spring 2027" } | Select-Object -First 1
  if ($spring) {
    $secs = @((Api GET "/api/sections?termId=$($spring.id)" $null $admin).Data)
    if ($secs.Count -ge 7) { break }
  }
  Start-Sleep -Seconds 5
}
if (-not $spring) { Write-Host "Term Spring 2027 not found. Is DEMO_SEED disabled?" -ForegroundColor Red; exit 1 }

# ---------------------------------------------------------------- 1. catalog
Write-Host "== catalog"
$ids = @{}
foreach ($c in @((Api GET "/api/courses?onlyActive=false" $null $admin).Data)) { $ids[$c.code] = $c.id }
$majors = @{}
foreach ($m in @((Api GET "/api/majors?onlyActive=false" $null $admin).Data)) { $majors[$m.code] = $m.id }

# code, name, credits, prerequisites, level, category, major code (or $null), compulsory
$courses = @(
  @("PH101",  "Physics I",                        3, @(),                   1, "FACULTY",    $null, $true),
  @("ENG101", "English I",                        2, @(),                   1, "UNIVERSITY", $null, $true),
  @("PH102",  "Physics II",                       3, @("PH101"),            1, "FACULTY",    $null, $true),
  @("MA102",  "Calculus II",                      3, @("MA101"),            1, "FACULTY",    $null, $true),
  @("ENG102", "English II",                       2, @("ENG101"),           1, "UNIVERSITY", $null, $true),
  @("STAT201","Probability and Statistics",       3, @("MA101"),            1, "FACULTY",    $null, $true),
  @("MA201",  "Linear Algebra",                   3, @("MA102"),            2, "FACULTY",    $null, $true),
  @("CS210",  "Discrete Mathematics",             3, @("MA101"),            2, "FACULTY",    $null, $true),
  @("CS220",  "Object-Oriented Programming",      3, @("CS102"),            2, "FACULTY",    $null, $true),
  @("ENG201", "Technical Writing",                2, @("ENG102"),           2, "UNIVERSITY", $null, $true),
  @("UNI200", "Professional Ethics",              2, @(),                   2, "UNIVERSITY", $null, $true),
  @("ART101", "Art Appreciation",                 2, @(),                   2, "ELECTIVE",   $null, $false),
  @("ENT101", "Entrepreneurship",                 2, @(),                   2, "ELECTIVE",   $null, $false),
  @("MA202",  "Differential Equations",           3, @("MA201"),            2, "FACULTY",    $null, $true),
  @("CS230",  "Digital Logic Design",             3, @("CS210"),            2, "FACULTY",    $null, $true),
  @("CS250",  "Introduction to Networks",         3, @("CS102"),            2, "FACULTY",    $null, $true),
  @("STAT202","Applied Statistics",               3, @("STAT201"),          2, "FACULTY",    $null, $true),
  @("ECON101","Principles of Economics",          3, @(),                   2, "FACULTY",    $null, $true),
  @("BUS101", "Business Communication",           3, @(),                   2, "UNIVERSITY", $null, $true),
  @("UNI300", "Research Methods",                 2, @("ENG201"),           3, "UNIVERSITY", $null, $true),
  @("STAT301","Data Analysis",                    3, @("STAT202"),          3, "FACULTY",    $null, $true),
  @("ECON201","Managerial Economics",             3, @("ECON101"),          3, "FACULTY",    $null, $true),
  @("CS320",  "Operating Systems",                3, @("CS220"),            3, "FACULTY",    $null, $true),
  @("ENG301", "Presentation Skills",              2, @("ENG201"),           3, "ELECTIVE",   $null, $false),
  @("SWE101", "Introduction to Software Engineering", 3, @(),               1, "MAJOR",      "SWE", $true),
  @("SWE201", "Software Requirements",            3, @("SWE101"),           2, "MAJOR",      "SWE", $true),
  @("SWE301", "Software Architecture",            3, @("SWE201"),           3, "MAJOR",      "SWE", $true),
  @("ME101",  "Introduction to Biomedical Engineering", 3, @(),             1, "MAJOR",      "ME",  $true),
  @("ME201",  "Human Anatomy for Engineers",      3, @("ME101"),            2, "MAJOR",      "ME",  $true),
  @("ME301",  "Medical Imaging",                  3, @("ME201"),            3, "MAJOR",      "ME",  $true),
  @("CS301",  "Algorithms",                       3, @("CS102", "MA102"),   3, "MAJOR",      "CS",  $true),
  @("IS301",  "Data Warehousing",                 3, @("IS201"),            3, "MAJOR",      "IS",  $true),
  @("IT301",  "Computer Networks",                3, @("CS102"),            3, "MAJOR",      "IT",  $true)
)
foreach ($c in $courses) {
  if (-not $ids.ContainsKey($c[0])) {
    $r = Api POST "/api/courses" @{ code = $c[0]; name = $c[1]; credits = $c[2] } $admin
    Check $r "course $($c[0])" @(201, 409) -Quiet
    if ($r.Code -eq 201) { $ids[$c[0]] = $r.Data.id }
  }
}
foreach ($c in $courses) {
  if ($c[3].Count -gt 0) {
    $pre = @($c[3] | ForEach-Object { $ids[$_] })
    Check (Api PUT "/api/courses/$($ids[$c[0]])/prerequisites" @{ prerequisiteIds = $pre } $admin) "prerequisites of $($c[0])" @(200) -Quiet
  }
  $item = @{ courseId = $ids[$c[0]]; level = $c[4]; category = $c[5]; compulsory = $c[7] }
  if ($c[6]) { $item["majorId"] = $majors[$c[6]] }
  Check (Api POST "/api/curriculum-items" $item $admin) "curriculum $($c[0])" @(201, 409) -Quiet
}
Write-Host "  ok   $($courses.Count) courses with prerequisites and curriculum"

# ---------------------------------------------------------------- 2. students
Write-Host "== students (password for all: Student@123)"
# year = admission year, base = typical score (older batches), scores = fixed Fall 2026 scores (batch 2026)
$students = @(
  @{ n = "Ahmed Hassan";   e = "ahmed.hassan";   year = 2026; sys = "MAINSTREAM"; major = $null; scores = @(96, 94, 97, 91, 93);     spring = @("CS102", "MA102", "ENG102", "STAT201", "UNI200", "ART101"); pay = "full" },
  @{ n = "Sara Mahmoud";   e = "sara.mahmoud";   year = 2026; sys = "MAINSTREAM"; major = $null; scores = @(92, 88, 95, 90, 89);     spring = @("CS102", "MA102", "ENG102", "STAT201", "UNI200"); pay = "full" },
  @{ n = "Omar Khaled";    e = "omar.khaled";    year = 2026; sys = "MAINSTREAM"; major = $null; scores = @(80, 74, 78, 72, 85);     spring = @("CS102", "MA102", "ENG102", "STAT201", "UNI200"); pay = "full" },
  @{ n = "Mariam Adel";    e = "mariam.adel";    year = 2026; sys = "MAINSTREAM"; major = $null; scores = @(85, 79, 70, 81, 76);     spring = @("CS102", "MA102", "ENG102", "STAT201", "ENT101"); pay = "full" },
  @{ n = "Youssef Tarek";  e = "youssef.tarek";  year = 2026; sys = "MAINSTREAM"; major = $null; scores = @(62, 48, 66, 45, 64);     spring = @("MA101", "PH101", "ENG102", "UNI200", "CS102"); pay = "full" },
  @{ n = "Nour Ibrahim";   e = "nour.ibrahim";   year = 2026; sys = "MAINSTREAM"; major = $null; scores = @(75, 82, 52, 77, 80);     spring = @("CS101", "MA102", "ENG102", "STAT201", "UNI200"); pay = "full" },
  @{ n = "Karim Mostafa";  e = "karim.mostafa";  year = 2026; sys = "CREDIT";     major = "SWE"; scores = @(91, 89, 93, 87, 90, 95); spring = @("SWE201", "CS102", "MA102", "ENG102", "STAT201"); pay = "full" },
  @{ n = "Laila Samir";    e = "laila.samir";    year = 2026; sys = "CREDIT";     major = "SWE"; scores = @(78, 81, 84, 76, 79, 80); spring = @("SWE201", "CS102", "MA102", "ENG102", "UNI200"); pay = "full" },
  @{ n = "Hana Fathy";     e = "hana.fathy";     year = 2026; sys = "CREDIT";     major = "ME";  scores = @(94, 90, 92, 88, 91, 93); spring = @("ME201", "CS102", "MA102", "ENG102", "STAT201", "UNI200"); pay = "full" },
  @{ n = "Mahmoud Ali";    e = "mahmoud.ali";    year = 2026; sys = "CREDIT";     major = "ME";  scores = @(70, 68, 72, 65, 71, 66); spring = @("ME201", "MA102"); pay = "half" },
  # batch 2024: four finished terms, 60+ earned hours, level 3 (Mainstream: no major yet)
  @{ n = "Mostafa Gamal";  e = "mostafa.gamal";  year = 2024; sys = "MAINSTREAM"; major = $null; base = 94; spring = @(); pay = "full" },
  @{ n = "Salma Reda";     e = "salma.reda";     year = 2024; sys = "MAINSTREAM"; major = $null; base = 88; spring = @(); pay = "full" },
  @{ n = "Ali Emad";       e = "ali.emad";       year = 2024; sys = "MAINSTREAM"; major = $null; base = 81; fail = @{ "Fall 2025" = @("ENG201") }; extra = @{ "Fall 2025" = @("ENT101") }; spring = @(); pay = "full" },
  @{ n = "Dalia Wael";     e = "dalia.wael";     year = 2024; sys = "MAINSTREAM"; major = $null; base = 80; fail = @{ "Fall 2025" = @("ENG201") }; extra = @{ "Fall 2025" = @("ENT101") }; spring = @(); pay = "full" },
  @{ n = "Ziad Hatem";     e = "ziad.hatem";     year = 2024; sys = "MAINSTREAM"; major = $null; base = 78; last = 69; spring = @(); pay = "full" },
  @{ n = "Farah Sherif";   e = "farah.sherif";   year = 2024; sys = "MAINSTREAM"; major = $null; base = 77; last = 61; fixed = $true; spring = @(); pay = "full" },
  @{ n = "Bassem Wagdy";   e = "bassem.wagdy";   year = 2024; sys = "CREDIT";     major = "SWE"; base = 78; fail = @{ "Fall 2025" = @("ENG201") }; extra = @{ "Fall 2025" = @("ENT101") }; spring = @("SWE301"); pay = "full" },
  @{ n = "Rana Essam";     e = "rana.essam";     year = 2024; sys = "CREDIT";     major = "ME";  base = 90; spring = @("ME301"); pay = "full" },
  # batch 2025: two finished terms, 31 earned hours, level 2
  @{ n = "Tarek Nabil";    e = "tarek.nabil";    year = 2025; sys = "MAINSTREAM"; major = $null; base = 86; spring = @("MA201", "CS210", "CS220", "ENG201", "UNI200"); pay = "full" },
  @{ n = "Menna Ashraf";   e = "menna.ashraf";   year = 2025; sys = "MAINSTREAM"; major = $null; base = 78; spring = @("MA201", "CS210", "CS220", "ENG201", "UNI200"); pay = "full" }
)
$counters = @{}
foreach ($s in $students) {
  $counters[$s.year] = 1 + [int]$counters[$s.year]
  $number = $counters[$s.year]
  if ($s.year -ne 2026) { $number += 100 }            # 2024101.., 2025101..: never clashes with the built-in demo student 2025001
  $s["email"] = $s.e + "@uni.edu"
  $body = @{ studentCode = ("{0}{1:000}" -f $s.year, $number); name = $s.n; email = $s.email; password = "Student@123"; studySystem = $s.sys; admissionYear = $s.year }
  if ($s.major) { $body["majorId"] = $majors[$s.major] }
  Check (Api POST "/api/auth/register" $body) "register $($s.n) (batch $($s.year), $($s.sys)$(if ($s.major) { ', ' + $s.major }))" @(201, 409) -Quiet
  $login = Api POST "/api/auth/login" @{ email = $s.email; password = "Student@123" }
  Check $login "login $($s.n)" @(200) -Quiet
  $s["token"] = $login.Data.token
  $s["id"] = $login.Data.userId
}
Write-Host "  ok   $($students.Count) students"

# ---------------------------------------------------------------- 3. the finished terms
$plan = @{
  T1 = @("UNI100", "MA101", "CS101", "PH101", "ENG101")
  T2 = @("CS102", "MA102", "ENG102", "PH102", "STAT201")
  T3 = @("MA201", "CS210", "CS220", "ENG201", "UNI200", "ART101")
  T4 = @("MA202", "CS230", "CS250", "STAT202", "ECON101", "BUS101")
}
function Courses-Of($s, [string]$term) {
  $c = @()
  switch ($term) {
    "Fall 2024"   { if ($s.year -eq 2024) { $c = @($plan.T1); if ($s.major) { $c += ($s.major + "101") } } }
    "Spring 2025" { if ($s.year -eq 2024) { $c = @($plan.T2); if ($s.major) { $c += ($s.major + "201") } } }
    "Fall 2025"   { if ($s.year -eq 2024) { $c = @($plan.T3) } elseif ($s.year -eq 2025) { $c = @($plan.T1) } }
    "Spring 2026" { if ($s.year -eq 2024) { $c = @($plan.T4) } elseif ($s.year -eq 2025) { $c = @($plan.T2) + @("ART101", "ENT101") } }
    "Fall 2026"   { if ($s.year -eq 2026) { $c = @($plan.T1); if ($s.major) { $c += ($s.major + "101") } } }
  }
  if ($s.extra -and $s.extra[$term]) { $c += @($s.extra[$term]) }     # extra elective that makes up for a failed course
  return $c
}

function Run-Term([string]$name, [string]$start, [string]$end, [switch]$StopAtExams) {
  Write-Host "== $name"
  $now = Get-Date
  $deadline = $now.AddDays(30).ToString($fmt, $inv)
  $opens = $now.AddDays(-1).ToString($fmt, $inv)
  $t = Api POST "/api/terms" @{ name = $name; startDate = $start; endDate = $end;
        registrationDeadline = $deadline; dropDeadline = $deadline; groupChangeDeadline = $deadline } $admin
  Check $t "term $name" @(201, 409) -Quiet
  if ($t.Code -ne 201) { Write-Host "  $name already exists: skipped"; return }
  $termId = $t.Data.id
  Check (Api PATCH "/api/terms/$termId/status" @{ status = "REGISTRATION" } $admin) "$name -> REGISTRATION" @(200) -Quiet
  foreach ($level in 1..4) {
    Check (Api POST "/api/registration-windows" @{ termId = $termId; level = $level; opensAt = $opens; closesAt = $deadline } $admin) "window level $level" @(201, 409) -Quiet
  }
  $members = @($students | Where-Object { (Courses-Of $_ $name).Count -gt 0 })
  $needed = @{}
  foreach ($s in $members) { foreach ($code in (Courses-Of $s $name)) { $needed[$code] = $true } }
  $used = @{}; $n = 0
  foreach ($code in ($needed.Keys | Sort-Object)) { Add-Section $termId $ids[$code] $code $used $n $admin; $n++ }
  $sections = @{}
  foreach ($sec in @((Api GET "/api/sections?termId=$termId" $null $admin).Data)) { $sections[$sec.courseCode] = $sec.id }

  foreach ($s in $members) {
    foreach ($code in (Courses-Of $s $name)) {
      Check (Api POST "/api/registrations" @{ sectionId = $sections[$code] } $s.token) "$($s.n) registers $code in $name" @(201) -Quiet
    }
  }
  Check (Api PATCH "/api/terms/$termId/status" @{ status = "RUNNING" } $admin) "$name -> RUNNING" @(200) -Quiet

  $entries = @()
  foreach ($s in $members) {
    $codes = @(Courses-Of $s $name)
    for ($k = 0; $k -lt $codes.Count; $k++) {
      if ($s.scores) { $score = $s.scores[$k] }
      elseif ($s.fail -and $s.fail[$name] -and ($s.fail[$name] -contains $codes[$k])) { $score = 48 }   # fails this course
      else {
        $b = $s.base
        if ($s.last -and $name -eq "Spring 2026" -and $s.year -eq 2024) { $b = $s.last }   # weaker final term
        if ($s.fixed) { $score = [int]$b }                                                    # no randomness: keeps GPA exactly as planned
        else { $score = [int][math]::Max(61, [math]::Min(100, $b + $rng.Next(-4, 5))) }
      }
      $entries += @{ studentId = $s.id; courseId = $ids[$codes[$k]]; score = $score }
    }
  }
  Check (Api POST "/api/grades/bulk" @{ termId = $termId; entries = $entries } $admin) "$name grades entered ($($entries.Count) scores)" @(201)
  Check (Api POST "/api/grade-publications/$termId" $null $admin) "$name grades published (GPA, hours and level calculated)" @(200)
  Check (Api PATCH "/api/terms/$termId/status" @{ status = "EXAMS" } $admin) "$name -> EXAMS" @(200) -Quiet
  if (-not $StopAtExams) { Check (Api PATCH "/api/terms/$termId/status" @{ status = "CLOSED" } $admin) "$name -> CLOSED" @(200) -Quiet }

  foreach ($s in $members) {
    $invoice = @((Api GET "/api/fees/students/$($s.id)/invoices" $null $s.token).Data) | Where-Object { $_.termId -eq $termId } | Select-Object -First 1
    if (-not $invoice) { Write-Host "  FAIL no $name invoice for $($s.n)" -ForegroundColor Red; $script:Fails++; continue }
    $amount = [decimal]$invoice.total
    if ($s.pay -eq "half" -and $name -eq "Fall 2026") { $amount = [math]::Round($amount / 2, 2) }
    Check (Api POST "/api/fees/payments" @{ amount = $amount } $s.token) "$($s.n) pays $amount of $($invoice.total)" @(201) -Quiet
  }
  Write-Host "  ok   $($members.Count) students graded, published and paid"

  if ($StopAtExams) {
    # the term stays in EXAMS: exam halls, one exam per course, seats (only students who paid get a seat)
    foreach ($h in @(@("Exam Hall 1", 30), @("Exam Hall 2", 30), @("Exam Hall 3", 25), @("Exam Hall 4", 25))) {
      Check (Api POST "/api/exam-halls" @{ name = $h[0]; capacity = $h[1] } $admin) "hall $($h[0])" @(201, 409) -Quiet
    }
    $k = 0
    foreach ($code in ($needed.Keys | Sort-Object)) {
      $date = ([datetime]"2027-01-03").AddDays([math]::Floor($k / 2)).ToString("yyyy-MM-dd")
      if ($k % 2 -eq 0) { $from = "09:00:00"; $to = "11:00:00" } else { $from = "13:00:00"; $to = "15:00:00" }
      $e = Api POST "/api/exams" @{ termId = $termId; courseId = $ids[$code]; examDate = $date; startTime = $from; endTime = $to } $admin
      Check $e "exam $code on $date $from" @(201, 409) -Quiet
      if ($e.Code -eq 201) { Check (Api POST "/api/exams/$($e.Data.id)/allocate-seats" $null $admin) "seats for $code" @(200, 201) -Quiet }
      $k++
    }
    Write-Host "  ok   $k exams with seats ($name stays in EXAMS; unpaid students are BLOCKED_UNPAID)"
  }
}

Run-Term "Fall 2024"   "2024-09-21" "2025-01-12"
Run-Term "Spring 2025" "2025-02-15" "2025-06-15"
Run-Term "Fall 2025"   "2025-09-20" "2026-01-11"
Run-Term "Spring 2026" "2026-02-14" "2026-06-14"
Run-Term "Fall 2026"   "2026-09-20" "2027-01-10" -StopAtExams

# ---------------------------------------------------------------- 4. Spring 2027 (open registration)
Write-Host "== Spring 2027: sections for the new courses, then registration"
$used = @{}
$sprSections = @{}
foreach ($sec in @((Api GET "/api/sections?termId=$($spring.id)" $null $admin).Data)) {
  $used[("{0}|{1}" -f $sec.dayOfWeek, ([string]$sec.startTime).Substring(0, 5))] = $true
  $sprSections[$sec.courseCode] = $sec.id
}
$n = 7
foreach ($c in @((Api GET "/api/courses" $null $admin).Data)) {
  if (-not $sprSections.ContainsKey($c.code)) { Add-Section $spring.id $c.id $c.code $used $n $admin; $n++ }
}
$sprSections = @{}
foreach ($sec in @((Api GET "/api/sections?termId=$($spring.id)" $null $admin).Data)) { $sprSections[$sec.courseCode] = $sec.id }

foreach ($s in $students) {
  if ($s.spring.Count -eq 0) { continue }
  if ($s.pay -eq "half") {
    # this student still owes part of Fall 2026, so the system must refuse the registration
    Check (Api POST "/api/registrations" @{ sectionId = $sprSections[$s.spring[0]] } $s.token) "$($s.n) blocked by unpaid Fall 2026 balance (expected 409)" @(409)
    continue
  }
  foreach ($code in $s.spring) {
    Check (Api POST "/api/registrations" @{ sectionId = $sprSections[$code] } $s.token) "$($s.n) registers $code" @(201, 409) -Quiet
  }
}
Write-Host "  ok   Spring 2027 registrations done"

# ---------------------------------------------------------------- 5. summary
Write-Host ""
Write-Host "== result (read from the system, not typed in)"
foreach ($s in ($students | Sort-Object { $_.year })) {
  $info = (Api GET "/api/users/$($s.id)/academic-info" $null $admin).Data
  Write-Host ("  batch {0} {1,-15} {2,-10} level {3}  GPA {4,-5} hours {5,-3} warning {6}" -f $s.year, $s.n, $s.sys, $info.level, $info.gpa, $info.earnedHours, $info.academicWarning)
}
Write-Host ""
Write-Host "Major selection: log in as admin, Branching, create a round for CS, IS, IT, AI; the six batch-2024 Mainstream students are level 3."
Write-Host "Logins:  admin@uni.edu / Admin@123      <name>@uni.edu / Student@123  (e.g. farah.sherif@uni.edu)"
Write-Host "Checks passed: $script:Oks     Failures: $script:Fails"
if ($script:Fails -gt 0) { exit 1 }
