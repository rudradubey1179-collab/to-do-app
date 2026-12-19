# AURA: EXECUTIVE PRODUCTIVITY ECOSYSTEM & ACADEMIC MASTERY ENGINE
## Complete System Architecture, Design System, Technical Specification & Feature Manual

---

## 1. Executive Summary & Vision

**Aura** is a native, high-performance Android execution environment and syllabus telemetry engine engineered in Kotlin and Jetpack Compose. Built around a custom **Watermorphic Glassmorphism** interface and a horology-inspired titanium palette, Aura unifies an OS-level daily executive focus suite with a rigorous cognitive mastery engine for competitive examinations (specifically the joint engineering entrance syllabus: JEE Main & Advanced, covering 66+ chapters across Physics, Chemistry, and Mathematics).

Aura solves the four critical vulnerabilities in intensive exam preparation:
1. **Memory Decay & Atrophy**: Preventing the false security of marking chapters "complete" through an active spaced-retention decay algorithm.
2. **Problem Quality vs. Quantity Telemetry**: Distinguishing between foundational practice problems and complex multi-concept challenger problems using weighted yield metrics.
3. **Audit of Test Traps**: Logging error typology (conceptual gaps, calculation slips, formula slips, question misreads) within each chapter's notes vault.
4. **Tactile Hardware Immersion & Flow**: Providing low-latency haptic feedback, fluid spring physics, and persistent background timer services with live status-bar integration.

---

## 2. Visual Philosophy & Design System

Aura completely rejects generic flat design and neon distractions in favor of an aerospace-grade, horology-inspired **Obsidian Glass & Watermorphic** design language.

### A. Atmospheric Canvas (`AtmosphericBackground`)
The background is an active multi-layered gradient canvas that simulates light passing through deep ocean water and polished mineral glass:
- **Obsidian Dark Mode**: Deep ocean bioluminescent slate (`#090E17`) accented with diffused radial light spheres in deep indigo (`#4F46E5`), azure ocean (`#0284C7`), and oceanic teal (`#0D9488`).
- **Luminous Light Mode**: Crisp crystalline azure pools (`#7DD3FC`), soft lilac violet (`#C7D2FE`), and luminous aquatic cyan (`#A5F3FC`).

### B. Watermorphic Glass Container (`WaterBox`)
A reusable glassmorphic primitive providing specular meniscus refraction:
- **Surface Layer**: Translucent container fill (`Color.White.copy(alpha = 0.04f)` in dark mode; `Color.White.copy(alpha = 0.70f)` in light mode).
- **Hairline Specular Border**: 1.dp vertical gradient border simulating top-down light refraction (top bright white 20% alpha fading to 4% alpha at the base).
- **Subtle Elevation Glow**: Soft drop shadows and backdrop diffusion creating tactile physical separation between layers.

### C. Horological Monochrome & Titanium Palette
Stripped of loud primary colors, Aura utilizes a calibrated metallic titanium spectrum:
- **Titanium Platinum (`#F8FAFC`)**: Primary text and high-contrast indicators in dark mode.
- **Silver Slate (`#CBD5E1`)**: Secondary labels, physics highlights, and major bezel graduation marks.
- **Cool Titanium (`#94A3B8`)**: Chemistry milestones, tertiary details, and medium bezel ticks.
- **Mineral Graphite (`#64748B`)**: Mathematics milestones, disabled states, and fine bezel graduations.
- **Deep Obsidian (`#0F172A`)**: High-contrast text in light mode and container backdrops.

| Token Identifier | Hex Code | Dark Mode Usage | Light Mode Usage |
| :--- | :--- | :--- | :--- |
| **Titanium Platinum** | `#F8FAFC` | Primary Headings, Focus Timer | Screen Background Highlights |
| **Silver Slate** | `#CBD5E1` | Physics Accent, Card Borders | Secondary Text, Active Pills |
| **Cool Titanium** | `#94A3B8` | Chemistry Accent, Bezel Ticks | Border Hairlines, Sub-headers |
| **Mineral Graphite** | `#64748B` | Mathematics Accent, Track Bg | Tertiary Captions, Muted Icons |
| **Obsidian Slate** | `#090E17` | Root Scaffold Background | N/A |
| **Frost Crystal** | `#E2E8F0` | Ticker Value Counters | Primary Text |

---

## 3. Core Modules & User-Facing Features

```
┌────────────────────────────────────────────────────────────────────────┐
│                        AURA APPLICATION SHELL                          │
│                                                                        │
│  [Live Status Bar Timer Pill]          (Persistent OS-Level Countdown) │
│                                                                        │
│  ┌───────────────┬───────────────┬────────────────────┬─────────────┐  │
│  │  01. TODAY    │  02. FUTURE   │  03. JEE TRACKER   │ 04. HISTORY │  │
│  │ Daily Agenda  │ Workload &    │ 66+ Chapters, Halo │ Monthly     │  │
│  │ & Focus Engine│ Decay Radar   │ & Retention Engine │ Telemetry   │  │
│  └───────────────┴───────────────┴────────────────────┴─────────────┘  │
│                                                                        │
│  [Floating Specular Glass Dock + Quick-Action Trigger]                 │
└────────────────────────────────────────────────────────────────────────┘
```

### Module 1: Daily Execution Dashboard (`TodayScreen`)
The high-velocity cockpit for executing the current day's objectives:
- **Performance Telemetry Ring**: Animated completion ring rendering daily yield rate, completed vs. total task ratio, and remaining time-to-completion.
- **Celebration Confetti Engine (`ConfettiAnimationOverlay`)**: Triggers a physics-based particle burst (radial velocity, gravity decay, dynamic rotation) when 100% daily task clearance is achieved.
- **Executive Task Cards**:
  - Domain Badges: `Study`, `Problem Solving`, `Revision`, `Mock Test`, `General`.
  - Priority Stratification: `Low`, `Medium`, `High`, `Critical` with subtle titanium glow indicators.
  - Subtask Micro-Progress: Interactive checklists with fractional progress counters (e.g., `3/5 done`).
  - Star Pinning: Immediate priority elevation to the top of the morning agenda.
- **Daily Reflection Scratchpad**: Integrated quick-save memo card linked to `DailyNoteDao` for recording mood, daily breakthroughs, or syllabus blockers.
- **Executive Overdue Attention Banner (`OverdueAlertBanner`)**: Appears when unresolved tasks exist from past dates. Features a 1-tap **"Move All to Today"** batch reconciliation action.

### Module 2: Future Agenda & Workload Horizon (`FutureScreen`)
Strategic planning dashboard for upcoming weeks:
- **Horizontal Date Carousel**: Snapping date picker displaying day-of-week, day number, and task load indicators for the next 30 days.
- **Workload Density Heatmap**: Visual density dots indicating high-friction days with heavy task commitments.
- **Unified Future Task Ledger**: Scheduled agendas grouped by morning, afternoon, and evening blocks.
- **1-Tap Quick Rescheduling**: Swipe gestures and bottom sheet controls to redistribute overloaded days across the calendar.

### Module 3: JEE Cognitive Mastery Engine (`JeeTrackerScreen`)
Full-syllabus telemetry across 66+ Physics, Chemistry, and Mathematics chapters (Class 11 & Class 12 NCERT/NTA curricula):
- **Interactive Minimalist Circular Halo Arc (`InteractiveHaloYieldMeter`)**:
  - **48-Tick Calibrated Bezel**: Precision horology bezel with major (12h/quarter), semi-major, and minor graduation ticks rendered mathematically via trigonometry.
  - **Swept Gradient Track**: High-resolution swept arc displaying overall syllabus completion percentage.
  - **Pulsing Glowing Beacon**: Bioluminescent bead at the tip of the progress arc with infinite sinusoidal breath animations.
  - **Interactive Touch-Drag Physics**: Allows the user to rotate the bezel via radial touch tracking (`atan2(y, x)`), springing back to 12 o'clock with realistic damped physics (`Spring.DampingRatioMediumBouncy`) upon release.
  - **Frosted Center Hub**: Displays the animated yield percentage, total mastered chapters counter, and current preparation tier.
- **4-Stage Chapter Checkpoints**:
  1. *Theory & Lectures* (Concept comprehension)
  2. *Class Notes & Formula Sheet* (Active synthesis)
  3. *Daily Practice Problems - DPP* (Foundational problem solving)
  4. *Archive & Advanced PYQs* (Past 5 years of JEE Main & JEE Advanced questions)
- **Preparation Tiers**: Automatic classification into **Beginner (<25%)**, **Foundation (25-50%)**, **Advanced (50-80%)**, and **Master (>80%)** with custom titanium progress visualizers.
- **Subject Distribution Bar**: Multi-segment proportional bar indicating the balance between Physics, Chemistry, and Mathematics questions solved.
- **Chapter Deep-Dive Sheet (`JeeChapterDetailSheet`)**:
  - Questions Solved Logger (steppers for `+5`, `+10`, `+25`, `+50`).
  - Theory revision counter.
  - Markdown-capable chapter formula & trap notepad.
  - 1-tap status toggling (`Not Started` -> `In Progress` -> `Mastered`).

### Module 4: Autonomous Study Telemetry (`TaskStudyExtractor`)
A zero-friction NLP pattern-recognition engine that bridges daily task management with long-term JEE syllabus telemetry:
- Scans completed task titles and descriptions using regex heuristics:
  - *Regex pattern 1*: Problem counts: `(?:solve|solved|practiced|do|done|finished)\s+(\d+)\s*(?:questions|problems|q|qs|pyqs|mcqs)?`
  - *Regex pattern 2*: Chapter matching: Automatically associates keywords like `Rotational Motion`, `Electrostatics`, `Thermodynamics`, `Definite Integration`, or `Coordination Compounds` with the database entity.
- Passively updates chapter problem tallies and revision timestamps without requiring manual entry in two separate screens.

### Module 5: Spaced Retention & Decay Engine (`RetentionDecayEngine`)
Counters syllabus memory atrophy:
- Every chapter records `lastPracticedTimestamp`.
- Status indicators reflect active memory state:
  - **Active (0 - 21 days)**: Retained and fresh.
  - **Cooling (22 - 45 days)**: Silver Frost indicator, recommending light review.
  - **Retention Risk (>45 days)**: Muted Amber warning badge, surfacing an immediate 1-tap "Schedule 30m Revision Sprint" into the Today view.

### Module 6: Problem Weighting & Chapter Error Vault
- **Weighted Yield Metric**: Differentiates between Standard/Mains (1.0x weight) and Advanced/Challenger (2.0x weight) problems to reflect actual intellectual investment.
- **Mistake Typology Tracker**: Chapter error audit system categorizing mistakes into four specific tags:
  1. *Conceptual Gap* (Misunderstood physical principle or theorem)
  2. *Formula Slip* (Incorrect sign, misplaced constant, or misremembered identity)
  3. *Calculation Error* (Arithmetic slip or unit conversion mistake)
  4. *Question Misread* (Missed "incorrect statements", wrong boundary condition)

### Module 7: Historical Telemetry & Calendar Heatmap (`HistoryScreen`)
- **Monthly Matrix Heatmap**: Day-by-day cell grid displaying focus density and completion performance.
- **Productivity Telemetry**:
  - Total Focus Minutes logged via Foreground Service.
  - Cumulative tasks completed and daily average yield.
  - Current & Best execution streaks (consecutive days with completed tasks).
- **Daily Reflection Archive**: Expandable accordion review of historical notes and retrospective thoughts.

### Module 8: Persistent Focus Mode (`FocusTimerService`)
- **Android Foreground Service (`FocusTimerService`)**: Decoupled from the UI layer to prevent process death when the user leaves the app.
- **Ongoing System Notification**: Live ticking countdown with inline notification actions (**Pause**, **Resume**, **Cancel**, **Add 5m**).
- **Live Status Bar Timer Pill (`StatusBarTimerPill`)**: Floating obsidian capsule placed right below the system status bar, showing remaining minutes/seconds and glowing pulse animation; tapping opens the full-screen timer sheet.
- **Focus Session Sheet (`FocusSessionSheet`)**: Full-screen ambient timer with selectable presets (25m Pomodoro, 50m Deep Block, 90m Marathon) and audio/haptic completion signals.

### Module 9: Aura AI Intelligent Study Planner (`GeminiTaskPlannerService`)
- Server-side Gemini integration leveraging Google AI Studio Build capabilities (`MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`).
- **9-Tier Automated Model Failover Hierarchy**:
  1. `gemini-2.5-flash` (Primary ultra-fast engine)
  2. `gemini-2.5-pro` (High-reasoning failover)
  3. `gemini-2.0-flash`
  4. `gemini-2.0-flash-lite`
  5. `gemini-1.5-flash`
  6. `gemini-1.5-pro`
  7. `gemini-2.0-pro-exp-02-05`
  8. `gemini-2.5-flash-lite`
  9. `gemini-flash`
- **Output Capabilities**: Parses unstructured student goals (e.g., *"Cover Optics PYQs and Modern Physics revision this weekend"*) into structured daily schedules with exact time blocks, priority tiers, and domain tags.

---

## 4. Technical Architecture & Technology Stack

```
┌────────────────────────────────────────────────────────────────────────┐
│                        AURA TECHNOLOGY STACK                           │
├────────────────────────────────────────────────────────────────────────┤
│ Language & Tooling    : Kotlin 2.0.21, Kotlin Coroutines & Flow        │
│ UI Framework          : Jetpack Compose with Material 3 (M3)           │
│ Target Platform       : Android 14 / 15 / 16 (compileSdk 36, minSdk 26)│
│ State Architecture    : MVVM with StateFlow & collectAsState           │
│ Local Database        : Room SQLite (Room 2.6.1 + KSP)                 │
│ Asynchronous I/O      : Kotlin Coroutines Dispatchers.IO               │
│ Background Processing : Android Foreground Service with WakeLocks      │
│ AI Intelligence       : Server-Side Gemini Generative API Gateway      │
│ Testing Architecture  : Robolectric 4.14+ (Local JVM CUJ Verification) │
└────────────────────────────────────────────────────────────────────────┘
```

### File Hierarchy & Modular Architecture
```
app/src/main/java/com/example/
├── data/
│   ├── ai/
│   │   └── GeminiTaskPlannerService.kt   # Server-side Gemini AI with 9-tier failover
│   ├── dao/
│   │   ├── DailyNoteDao.kt              # Room DAO for reflection notes & mood logs
│   │   ├── JeeChapterDao.kt             # Room DAO for 66+ chapters, milestones & stats
│   │   └── TaskDao.kt                   # Room DAO for tasks, subtasks, priorities & dates
│   ├── database/
│   │   ├── AppDatabase.kt               # Room Database class with migration strategies
│   │   └── JeeSyllabusDefaults.kt       # Built-in NCERT/NTA Physics, Chem, Math syllabus
│   ├── model/
│   │   ├── DailyNote.kt                 # Entity for daily journal, mood, reflection
│   │   ├── DailyRecord.kt               # Aggregate DTO for heatmap rendering
│   │   ├── JeeChapter.kt                # Entity for syllabus chapter telemetry
│   │   ├── JeePreparationTier.kt        # Domain enum & calculation functions
│   │   └── Task.kt                      # Entity for tasks, subtasks & scheduling
│   └── repository/
│       ├── JeeChapterRepository.kt      # Repository wrapping syllabus database operations
│       └── TaskRepository.kt            # Repository managing tasks, notes, and stats
├── service/
│   ├── FocusTimerService.kt             # Foreground Service for persistent study countdown
│   └── TaskNotificationHelper.kt        # Notification channels, builders, and pending intents
├── ui/
│   ├── components/
│   │   ├── ConfettiAnimationOverlay.kt  # Physics-based celebratory particle burst
│   │   ├── GlassComponents.kt           # Specular WaterBox & atmospheric gradients
│   │   ├── JeePreparationTierProgressBar.kt # Monochrome multi-tier progress gauge
│   │   ├── OverdueAlertBanner.kt        # Batch overdue reconciliation banner
│   │   └── StatusBarTimerPill.kt        # Persistent top pill for active timer
│   ├── dialogs/
│   │   ├── AddEditTaskSheet.kt          # Bottom sheet for creating & editing tasks
│   │   ├── AuraAiPlannerSheet.kt        # AI prompt generator for study agendas
│   │   ├── FocusSessionSheet.kt         # Full-screen focus session interface
│   │   └── TaskDetailSheet.kt           # Comprehensive task inspector & subtask editor
│   ├── screens/
│   │   ├── FutureScreen.kt              # Upcoming agenda carousel & workload planner
│   │   ├── HistoryScreen.kt             # Heatmap, telemetry stats, and note archive
│   │   ├── JeeTrackerScreen.kt          # Full JEE syllabus, Halo meter, chapter cards
│   │   └── TodayScreen.kt               # Daily execution dashboard & quick actions
│   ├── theme/
│   │   ├── Color.kt                     # Atmospheric & horological monochrome tokens
│   │   ├── Theme.kt                     # Material 3 dynamic & obsidian theme setup
│   │   └── Type.kt                      # Typography scale with premium font weighting
│   └── viewmodel/
│       ├── JeeTrackerViewModel.kt       # ViewModel for chapter syllabus telemetry
│       └── TaskViewModel.kt             # ViewModel for task lifecycle, timer & notes
├── util/
│   └── TaskStudyExtractor.kt            # NLP regex parser connecting tasks to chapters
└── MainActivity.kt                      # Edge-to-edge root host, navigation & dock
```

---

## 5. Database Schema & Zero-Data-Loss Migration Architecture

Aura uses **Room 2.6.1** over SQLite (`aura_tasks_db`). The storage architecture guarantees **absolute data safety across USB debugging deployments (`adb install -r`)**:

### A. Entity Schemas

#### 1. `Task` Entity (`tasks` table)
| Column Name | SQLite Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PRIMARY KEY AUTOINCREMENT | Unique task identifier |
| `title` | `TEXT` | NOT NULL | Title of the objective |
| `description` | `TEXT` | NOT NULL, DEFAULT '' | Detailed task notes/criteria |
| `scheduledDate` | `TEXT` | NOT NULL | ISO-8601 date (`YYYY-MM-DD`) |
| `isCompleted` | `INTEGER` | NOT NULL, DEFAULT 0 | 0 = Pending, 1 = Completed |
| `priority` | `TEXT` | NOT NULL, DEFAULT 'MEDIUM' | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL` |
| `domain` | `TEXT` | NOT NULL, DEFAULT 'GENERAL'| `STUDY`, `PROBLEM_SOLVING`, `REVISION`, `MOCK_TEST`, `GENERAL` |
| `subtasksJson` | `TEXT` | NOT NULL, DEFAULT '[]' | JSON list of subtask items |
| `estimatedMinutes`| `INTEGER` | NOT NULL, DEFAULT 30 | Planned session length |
| `isStarred` | `INTEGER` | NOT NULL, DEFAULT 0 | Priority pinning toggle |
| `completedTimestamp`| `INTEGER` | NULL | Epoch milliseconds at completion |
| `createdAt` | `INTEGER` | NOT NULL | Epoch milliseconds at creation |

#### 2. `JeeChapter` Entity (`jee_chapters` table)
| Column Name | SQLite Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PRIMARY KEY AUTOINCREMENT | Unique chapter ID |
| `name` | `TEXT` | NOT NULL | Chapter Title (e.g. "Rotational Motion") |
| `subject` | `TEXT` | NOT NULL | `PHYSICS`, `CHEMISTRY`, `MATHEMATICS` |
| `classLevel` | `INTEGER` | NOT NULL | 11 or 12 |
| `weightage` | `REAL` | NOT NULL, DEFAULT 1.0 | Exam weight multiplier |
| `theoryDone` | `INTEGER` | NOT NULL, DEFAULT 0 | Theory milestone checkbox |
| `notesDone` | `INTEGER` | NOT NULL, DEFAULT 0 | Formula notes milestone |
| `dppDone` | `INTEGER` | NOT NULL, DEFAULT 0 | Daily practice milestone |
| `pyqDone` | `INTEGER` | NOT NULL, DEFAULT 0 | Archive/PYQ milestone |
| `questionsSolved` | `INTEGER` | NOT NULL, DEFAULT 0 | Cumulative question count |
| `notes` | `TEXT` | NOT NULL, DEFAULT '' | Markdown formula notepad |
| `isMastered` | `INTEGER` | NOT NULL, DEFAULT 0 | Mastered badge status |
| `lastRevised` | `INTEGER` | NOT NULL, DEFAULT 0 | Timestamp of last revision session |

#### 3. `DailyNote` Entity (`daily_notes` table)
| Column Name | SQLite Type | Constraints | Description |
| :--- | :--- | :--- | :--- |
| `date` | `TEXT` | PRIMARY KEY | Unique date string (`YYYY-MM-DD`) |
| `content` | `TEXT` | NOT NULL | Reflection / scratchpad memo |
| `mood` | `TEXT` | NOT NULL, DEFAULT 'NEUTRAL'| `PRODUCTIVE`, `FOCUSED`, `TIRED`, etc. |
| `updatedAt` | `INTEGER` | NOT NULL | Epoch milliseconds of update |

### B. Non-Destructive USB Debugging Guarantee
During development and USB debugging, Android executes `adb install -r`, preserving `/data/data/com.example/databases/aura_tasks_db`. 
- **Automated Default Seed Strategy**: Syllabus chapters are pre-populated only if the table is completely empty (`if (dao.getChapterCount() == 0)`), ensuring user progress, question counts, and custom formulas are **never overwritten** upon app redeployment.
- **Explicit Schema Versioning**: Migrations are strictly explicit. Destructive fallback (`fallbackToDestructiveMigration()`) is deliberately avoided to protect student exam records across version updates.

---

## 6. Mathematical Formulas & Telemetry Algorithms

### A. Touch Drag Calculation (`atan2` Bezel Rotation)
In `InteractiveHaloYieldMeter`, the angle of the user's touch offset relative to the center of the bezel is computed continuously:
$$\theta = \text{atan2}(y_{\text{touch}} - y_{\text{center}},\, x_{\text{touch}} - x_{\text{center}}) \times \frac{180}{\pi}$$
The angular drag delta is accumulated into `rotationAngle`:
$$\Delta\theta = \theta_{\text{current}} - \theta_{\text{start}}$$
Upon release, a damped spring simulation returns the bezel to equilibrium ($0^\circ$):
$$F_{\text{spring}} = -k \cdot x - c \cdot v$$
configured with `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessLow`.

### B. Chapter Mastery Metric
A chapter's readiness yield $Y_c$ is determined by its 4 milestone checkpoints plus question solving density:
$$Y_c = 0.25(M_{\text{theory}} + M_{\text{notes}} + M_{\text{dpp}} + M_{\text{pyq}}) \times \min\left(1.0, \frac{Q_{\text{solved}}}{100}\right)$$
The overall syllabus yield $Y_{\text{total}}$ is the weighted average across all 66+ chapters:
$$Y_{\text{total}} = \frac{\sum_{i=1}^{N} W_i \cdot Y_{c, i}}{\sum_{i=1}^{N} W_i}$$
where $W_i$ represents the official chapter weightage in JEE Main/Advanced.

### C. Spaced Memory Decay Factor
For any chapter $c$, the memory retention state $R(t)$ decays as a function of days elapsed $\Delta t$ since `lastPracticedTimestamp`:
$$R(\Delta t) = \exp\left(-\frac{\Delta t}{S}\right)$$
where $S$ is the chapter's stability factor based on total revisions completed:
- If $\Delta t \le 21\text{ days}$: **Active Retention** (Stable)
- If $21 < \Delta t \le 45\text{ days}$: **Cooling Zone** (Review Recommended)
- If $\Delta t > 45\text{ days}$: **Retention Risk** (High Probability of Recall Failure)

---

## 7. Operational Workflow & User Journeys

```
┌────────────────────────────────────────────────────────────────────────┐
│                        DAILY STUDENT WORKFLOW                          │
├────────────────────────────────────────────────────────────────────────┤
│ 1. MORNING BRIEFING & PLANNING                                         │
│    • Open Aura -> Review Daily Yield & Overdue Alerts                  │
│    • Tap Aura AI Planner -> Prompt: "Need 4h focus block on Optics"    │
│    • AI generates prioritized task blocks -> Added to Today            │
├────────────────────────────────────────────────────────────────────────┤
│ 2. DEEP WORK EXECUTION                                                 │
│    • Tap Live Status Bar Timer Pill -> Start 50m Focus Session         │
│    • FocusTimerService starts foreground notification                  │
│    • Complete tasks -> Autonomous NLP extracts "Solved 30 PYQs"        │
│    • Relevant JEE Chapter question tally automatically increments      │
├────────────────────────────────────────────────────────────────────────┤
│ 3. SYLLABUS AUDIT & RETENTION CHECK                                    │
│    • Switch to JEE Tracker -> Rotate Halo Bezel for tactile yield      │
│    • Check Subject Distribution Bar for Physics/Chem/Math parity       │
│    • Open Chapter Detail -> Log error tags in Mistake Typology Vault   │
├────────────────────────────────────────────────────────────────────────┤
│ 4. EVENING RETROSPECTIVE                                               │
│    • Hit 100% completion -> Confetti celebration animation fires       │
│    • Fill Daily Reflection Scratchpad with insights and challenges     │
│    • Review Monthly Heatmap in History tab to maintain streak          │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 8. Summary of Engineering Highlights

1. **Pure Kotlin & Jetpack Compose**: 100% declarative UI with zero legacy XML views or layout files.
2. **Glassmorphic Meniscus Shaders**: Handcrafted Compose Canvas drawing routines for edge refraction, radial caustics, and horological bezel graduations.
3. **Decoupled Foreground Architecture**: Zero timer drift or background task termination during prolonged study sessions.
4. **Natural Language Telemetry**: Passively converts ordinary todo titles into rigorous academic telemetry without administrative overhead.
5. **Zero-Data-Loss Persistence**: Safe, non-destructive Room database architecture specifically engineered for USB debugging and version upgrades.
6. **Apple Design & Fluid Motion Physics**: Direct manipulation with 1:1 gesture tracking, zero-latency pointer-down spring compression (`Modifier.tactilePress`), and synchronized tactile haptic micro-feedback.

---

## 9. Apple Design & Fluid Motion Architecture

### A. Multi-Layer Liquid Glass Tabs & Fluid Springs (`FloatingWaterNavBar`, `WaterSegmentedFilter`)
- **4-Layer Physical Strata**:
  1. Ambient & spot caustic shadow cushion (16dp elevation with theme-adaptive tint bleed).
  2. Frosted translucent substrate (68% white in light mode, 65% slate in dark mode) allowing underlying tasks and charts to refract through.
  3. Active morphing liquid lens with dual-axis volume conservation (`liquidStretchX` up to 1.25x along movement vector, `liquidCompressY` down to 0.88x perpendicular, and angular shear).
  4. Razor top specular meniscus border (0.9dp vertical gradient from pure white to cyan/sky blue).
- **Apple Fluid Momentum Spring**: Calibrated `spring(dampingRatio = 0.78f, stiffness = 380f)` ensuring sub-220ms transitions with organic physical momentum overshoot.
- **Layered Tactile Haptics**: Frame-0 pointer-down tactile tap (`HapticFeedbackType.TextHandleMove`) followed by a delayed settlement confirmation tick once the liquid lens snaps into place.

### B. Direct Manipulation & Tactile Spring Feedback (`Modifier.tactilePress`)
- **Zero-Latency Press Response**: All interactive cards (Task Cards, Chapter Cards, Subject Cards, Action Buttons, Category & Date Horizon Chips) respond on **pointer-down** with instant `scale(0.97f)` compression and spring recovery using `spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)`.
- **Interruptible Direct Manipulation**: Touch and content move 1:1 without sudden jumps. Drag gestures on the 48-tick Chronograph Halo bezel track continuous rotational offset with damped spring-back physics (`Spring.DampingRatioMediumBouncy`).

### C. Multimodal Sensory Harmony (Motion + Haptics)
- Haptic feedback fires on the **exact frame** of the causal event:
  - Button/Card pointer-down: Micro-click (`TextHandleMove`).
  - Tab transition: Pointer-down contact tap + destination settlement confirmation pulse.
  - Bezel rotation: Chronograph graduation tick micro-vibration every 7.5° as the finger crosses each of the 48 perimeter marks.
  - Milestone completion: Instant confirmation click.

### D. Apple-Grade Optical Typography Scale
- Calibrated letter-spacing and leading in `Type.kt`:
  - `displayLarge` (34sp): Negative tracking (`-0.6.sp`) and tight proportional leading (`40.sp`).
  - `headlineLarge` (28sp): Negative tracking (`-0.4.sp`) and leading (`34.sp`).
  - `bodyLarge` (15sp): Neutral tracking (`0.sp`) for maximum reading comfort.
  - `labelSmall` (11sp): Positive tracking (`+0.4.sp`) for crisp micro-copy on chips and domain tags.

### E. Fluid Sheets, Rotary Watch Crown & Checkmark Spring Pops
- **Interactive Rotary Timer (`FocusSessionSheet`)**: Draggable rotary glass dial triggering physical haptic tick on every 1-minute increment.
- **Task Completion Bouncy Spring Pop**: Checkmark icon pops with calibrated overshoot (`Spring.DampingRatioMediumBouncy`) upon completion.
- **Tactile Sheets & Filters**: Translucent bottom sheets (`AddEditTaskSheet`, `TaskDetailSheet`, `AuraAiPlannerSheet`) and liquid segmented filter tabs (`WaterSegmentedFilter`) equipped with `Modifier.tactilePress`.

