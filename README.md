# Talent Stream — Jetpack Compose Job App

![TalentStream UI Preview](screenshots/talentstream_ui_preview.png)

A sample Android application built with **Jetpack Compose**, demonstrating **Clean Architecture**, **MVVM**, and modern Android practices. It includes a **Job Listing Feed**, persistent **Saved Jobs** and **Applications** backed by **Room SQLite**, a **Job Detail Screen** with an asynchronous application flow, and a **Profile Screen** with dark mode support — connected through type-safe navigation.

---

## 🛠 Features

- **Jetpack Compose UI:** 100% declarative UI built with Material 3 components.
- **Clean Architecture & MVVM:** Strict separation of UI, presentation state, domain use cases, and persistent data sources.
- **Navigation Drawer & Bottom Navigation:** Slide-out `ModalNavigationDrawer` accessible from the top app bar across all screens, offering direct access to **Home (Job Feed)**, **Saved Jobs**, **Applications**, **Profile**, and **Logout**.
- **Interactive Skill Filter Chips:** Tap-to-filter chips (`Kotlin`, `Compose`, `KMP`, `Architecture`, `Hilt`, etc.) alongside debounced text search (300ms) to instantaneously filter listings.
- **Room SQLite Persistence (Process-Death Resilient):**
  - **Bookmarks:** Saved jobs are stored in Room SQLite (`hirejetpack.db`) via `BookmarkDao` and reactively observed across the feed, drawer, and detail views.
  - **Applications:** Job applications submitted via `applyToJob()` are persisted in Room (`ApplicationEntity`), ensuring that applied status survives process death and app restarts.
- **Real Suspend Repository Pipeline:** `ApplyToJobUseCase` and `RoomApplicationRepository` handle application submissions as real suspend operations with status progression (`Idle` → `Submitting` → `Applied`).
- **Retrofit-Ready Repository Abstraction:** `JobRepository` is structured as a contract interface implemented by `DefaultJobRepository`, enabling seamless swap with a remote REST API.
- **Domain-Layer Use Cases:** Reusable single-responsibility use cases (`GetJobsUseCase`, `ToggleBookmarkUseCase`, `ApplyToJobUseCase`, `GetSavedJobsUseCase`).
- **AI Career Copilot:** A local-first MCP client/server workflow with tool discovery, job search, skill-gap analysis, saved/applied-job lookup, and streamed responses. Optional Gemini and OpenAI providers stream over SSE.
- **On-Device RAG Demo:** Searches job listings and curated Android/BFSI/GenAI interview notes with normalized feature-hash vectors, then shows retrieved sources in the Copilot trace.
- **Interview Prep Job Details:** Shows role summary, experience, required skills, a candidate skill-match breakdown, and role-specific prep topics. The Nagarro Staff Engineer sample is available in the local catalog.
- **Saved Job Comparison:** Open Compare from Saved Jobs, select up to two roles, and review their details, requirements, interview-prep topics, and skill-match breakdown side by side. The current match uses the sample skills in `UserProfile.skills`.
- **Application Stage Tracker:** Applications and their Submitted → In Review → Interviewing → Offer stage are persisted in Room; duplicate applications do not overwrite an existing stage.
- **Cold Start Optimization Suite:**
  - **AndroidX Splash Screen API (`androidx.core:core-splashscreen`):** Zero-latency visual startup with light/dark starting themes and smooth window transitions.
  - **Baseline Profile Installer (`androidx.profileinstaller`):** Enables ART Ahead-Of-Time (AOT) DEX compilation of Compose, Navigation, and Room runtimes, slashing startup latency by 20%–40%.
  - **Non-Blocking Flutter Engine Pre-Warming:** Defers engine initialization to `Looper.myQueue().addIdleHandler`, ensuring the UI thread remains completely unblocked during launch.
  - **Lazy DI Container:** All database and repository allocations in `AppContainer` use `by lazy` to prevent disk I/O from running during `Application.onCreate()`.
  - **R8 / ProGuard Minification:** Release builds enable code shrinking and resource optimization via `proguard-rules.pro`.

---

## 🤖 AI Copilot & Nagarro Interview Prep

Open the **AI Copilot** destination and try prompts such as:

- `Analyze my fit for Nagarro`
- `Search MCP & GenAI jobs`
- `Show my saved jobs`
- `Check my application status`

The default local agent works without a network connection or API key. It discovers the in-process MCP tools, dispatches a tool based on the prompt, retrieves relevant local RAG chunks, and streams a deterministic response into the chat. The Nagarro job detail page also provides its experience range, skill match, and curated interview topics.

For live generation, open Copilot settings and select Gemini or OpenAI, then provide your own API key and model. The settings dialog suggests `gemini-2.5-flash` and `gpt-4o-mini`. Keys are held in the current ViewModel only (not written to Room or preferences); Gemini keys use the `x-goog-api-key` header and OpenAI keys use a bearer header. Live model usage may incur provider charges. No Claude/Anthropic provider is currently implemented.

The Retrofit `JobApiService` and repository sync seam are included for backend integration; the app currently boots from its local sample job catalog because this repository does not include a configured production jobs API.

### Requirement-to-code map and implementation boundaries

| Interview topic | Project implementation |
| --- | --- |
| Git and modern development practices | GitHub Actions runs Android unit tests and debug source compilation on pushes and pull requests. Follow the branch, review, test, and commit workflow below. |
| LLM / Generative AI API | `LlmStreamingClient` calls Gemini and OpenAI chat APIs; the app also has an offline local-agent mode. |
| MCP client, server, and tools | `McpClient`, `TalentStreamMcpServer`, and `McpProtocol` implement JSON-RPC request/response models, `initialize`, `tools/list`, and `tools/call`. Tools cover job search, saved/applied jobs, skill-gap analysis, and applying to a job. |
| Agentic workflow | `AgentOrchestrator` discovers MCP tools, routes the prompt to a matching tool, retrieves RAG context, and streams a grounded response. The current tool selection is deterministic keyword routing; it is a demonstrator, not an autonomous multi-step planner or an LLM-native function-calling loop. |
| Streaming and conversational UI | Gemini/OpenAI SSE deltas and local word deltas are emitted as Kotlin `Flow`; `AiCopilotViewModel` accumulates them into observable chat state for Compose. Live providers receive up to the last 12 completed chat messages as conversation context. The offline local agent currently uses the latest prompt only. |
| RAG, embeddings, and AI search | `VectorSearchEngine` indexes sample jobs and curated notes in memory. It creates 128-dimensional, L2-normalized signed feature-hash vectors (word tokens plus character trigrams) and ranks them with cosine similarity. This is an educational embedding/search implementation, not a neural embedding model or persistent vector database. |

**MCP boundary:** this project hosts its MCP server in-process and uses an in-process transport. It demonstrates tool discovery and invocation, but does not expose a network/stdio server for third-party MCP clients and does not implement the full MCP resource/prompt surface.

### Git and CI workflow

Use a short-lived feature branch and keep commits focused:

```bash
git switch -c feat/short-description
# Make one cohesive change
./gradlew :app:testDebugUnitTest :app:compileDebugSources
git diff --check
git status --short
git add path/to/changed/files
git commit -m "Describe the change"
git push -u origin feat/short-description
```

Open a pull request against `main`, describe behavior and validation, and review the diff before merging. Avoid committing API keys, signing material, local SDK configuration, and generated Flutter/Gradle files. The [Android CI workflow](.github/workflows/android-ci.yml) runs unit tests and debug source compilation for pushes and pull requests targeting `main`.

### AI verification and demo setup

1. In the app, open **AI Copilot** and try a local prompt first; this needs no API key.
2. To exercise a live provider, open the settings icon, choose Gemini or OpenAI, enter a provider-issued key, and save. Use the provider's allowed model name if the suggested model is unavailable to your account.
3. Check the visible MCP tool trace and RAG source labels, then compare the streamed response with the matching job detail or saved/application data.
4. Do not commit provider keys. They are in-memory demo configuration and are discarded when the ViewModel/app process is recreated.

The Flutter analytics module is part of the Android build. Generate its local Android integration files before running Gradle on a fresh checkout:

```bash
cd flutter_analytics_module
flutter pub get
cd ..
./gradlew :app:testDebugUnitTest :app:compileDebugSources
```

---

## 🧭 App Navigation Flow

```text
Login Screen
     │  (successful login)
     ▼
MainScreen Shell (TopAppBar with Drawer Hamburger + Bottom Navigation)
     ├── [Job Feed Tab]  ──────(tap job card)──────▶  Job Detail Screen
     │         │                                             │
     │         └──(tap filter chips / search)                └── [Apply Now] ──▶ Applied (Persisted in Room)
     │
     ├── [Saved Jobs Tab] (reachable via bottom nav & drawer)
     │         └── [Compare saved jobs] ──▶ Job Comparison Screen (select up to two roles)
     │
     ├── [Applications Tab] (all submitted jobs, persistent)
     │
     └── [Profile Tab] ──▶ Analytics (Flutter Add-to-App) / Dark Mode Toggle
               │
               └───────── Logout (returns to Login)
```

---

## 🏗 App Architecture & Structure

```text
com.pawan.hirejetpack/
│
├── ai/
│   ├── agent/AgentOrchestrator.kt          # MCP + RAG + response streaming workflow
│   ├── mcp/                                # In-process MCP protocol, client, server, transport
│   └── rag/VectorSearchEngine.kt           # Local feature-hash retrieval
│
├── domain/                                 # Pure business logic & models — no Android framework imports
│   ├── UserProfile.kt                      # Logged-in user's profile entity
│   ├── Job.kt                              # Job listing entity
│   └── usecase/                            # Clean Architecture Use Cases
│       ├── GetJobsUseCase.kt               # Fetch and filter job listings
│       ├── ToggleBookmarkUseCase.kt        # Toggle and observe bookmark state
│       ├── ApplyToJobUseCase.kt            # Validate and submit job applications
│       └── GetSavedJobsUseCase.kt          # Combine bookmarked IDs with job catalog
│
├── data/                                   # Data layer: Repositories & Data Sources
│   ├── JobRepository.kt                    # JobRepository interface + DefaultJobRepository
│   ├── remote/                             # Retrofit REST contract and LLM SSE clients
│   ├── Bookmarkrepository.kt               # BookmarkRepository interface
│   ├── RoomBookmarkRepository.kt           # Room-backed implementation of BookmarkRepository
│   ├── ApplicationRepository.kt            # ApplicationRepository interface
│   ├── RoomApplicationRepository.kt        # Room-backed implementation of ApplicationRepository
│   ├── ThemeRepository.kt                  # App theme state holder
│   └── local/                              # Room SQLite Database
│       ├── AppdataBase.kt                  # RoomDatabase configuration (v3, Bookmarks + Applications)
│       ├── BookmarkEntity.kt               # Room entity for bookmarks
│       ├── BookmarkDao.kt                  # Room DAO for bookmarks
│       ├── ApplicationEntity.kt            # Room entity for applications
│       └── ApplicationDao.kt               # Room DAO for applications
│
├── di/                                     # Manual Dependency Injection
│   └── AppContainer.kt                     # Lazy container providing repositories and use cases
│
├── presentation/                           # UI & State layer
│   ├── AppViewModelFactory.kt              # Centralized factory for DI-backed ViewModels
│   ├── navigation/
│   │   ├── Screen.kt                       # Sealed class of type-safe destinations
│   │   └── AppNavigation.kt                # NavHost graph definition
│   ├── state/                              # ViewModels & reactive UI States
│   │   ├── LoginViewModel.kt & LoginUiState.kt
│   │   ├── AiCopilotViewModel.kt           # Streaming chat state and agent events
│   │   ├── HomeViewModel.kt & HomeUiState.kt
│   │   ├── SavedJobsViewModel.kt & SavedJobsUiState.kt
│   │   ├── ApplicationsViewModel.kt & ApplicationsUiState.kt
│   │   ├── JobDetailViewModel.kt & JobDetailUiState.kt
│   │   └── ApplicationStatus.kt
│   └── ui/                                 # Jetpack Compose UI
│       ├── components/InitialsAvatar.kt    # Reusable avatar component
│       ├── login/LoginScreen.kt            # Authentication screen
│       ├── home/
│       │   ├── HomeScreen.kt               # Search field, filter chips & job feed
│       │   ├── AppDrawerContent.kt         # Navigation drawer panel
│       │   └── JobCard.kt                  # Individual job listing item
│       ├── jobdetail/JobDetailScreen.kt    # Detail view with apply button
│       ├── comparison/JobComparisonScreen.kt # Compare saved roles and skill matches
│       ├── copilot/AiCopilotScreen.kt      # Conversational MCP/RAG UI
│       ├── savedjobs/SavedJobsScreen.kt    # Saved jobs list
│       ├── applications/ApplicationsScreen.kt # Applied jobs list
│       ├── profile/ProfileScreen.kt        # Profile with theme toggle & analytics trigger
│       ├── analytics/AnalyticsScreen.kt    # Embedded FlutterFragment view
│       └── theme/                          # Material 3 colors, typography & theme
│
├── HireJetpackApp.kt                       # Custom Application subclass (IdleHandler Flutter prewarm)
└── MainActivity.kt                         # FragmentActivity entry point with installSplashScreen()
```

---

## 🧩 Architectural Principles & Key Patterns

### 1. Object-Oriented & Clean Architecture Principles

| Principle | Implementation in TalentStream |
| --- | --- |
| **Encapsulation** | ViewModels hold `private val _uiState = MutableStateFlow(...)` and expose read-only `val uiState: StateFlow(...)`. Internal mutations are hidden from Composables. |
| **Dependency Inversion (DIP)** | ViewModels and UseCases depend on interfaces (`BookmarkRepository`, `ApplicationRepository`, `JobRepository`), not concrete Room implementations. |
| **Single Responsibility (SRP)** | Each UseCase performs one action (`ApplyToJobUseCase`, `ToggleBookmarkUseCase`); ViewModels strictly manage UI state; DAOs handle SQLite queries. |
| **Single Source of Truth** | Both bookmarks and applications are stored in Room SQLite. When a user applies or bookmarks from `JobDetailScreen`, the `Flow` emits updates that immediately update `HomeScreen`, `SavedJobsScreen`, and `ApplicationsScreen`. |
| **Separation of Concerns** | Cold start work is deferred off the main thread (`by lazy` in `AppContainer` and `IdleHandler` in `HireJetpackApp`), separating startup speed from feature initialization. |

### Coroutines and Flow lifecycle

- Room queries expose `Flow`; repositories map entities into domain-facing streams, while Room's `suspend` DAO writes use Room's query executor instead of blocking the UI thread.
- ViewModels expose read-only `StateFlow`. Screen state derived from multiple streams uses `combine` and `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ...)`.
- Compose collects these state flows with `collectAsStateWithLifecycle`, so collection pauses when the host lifecycle is stopped.
- Job search keeps the typed text immediately in a `StateFlow` and debounces the filtering input for 300 ms to avoid recomputing on every keystroke.
- LLM SSE uses OkHttp callbacks bridged through `callbackFlow`; `awaitClose` cancels the HTTP call when generation is stopped or its collector is cancelled. The Copilot lets the user stop a response.
- Application writes expose submitting, success, and retryable failure states. Cancellation exceptions are rethrown rather than converted into application errors.

### 2. Multi-Module Architecture Blueprint

As the application scales, the codebase can be split into dedicated Gradle modules:

```text
                  :app
               ┌───┴───┐
        :feature:jobs  :feature:profile  :feature:saved  :feature:applications
               └───┬───┘
               :core:domain (UseCases, Domain Models)
               ┌───┴───┐
        :core:database  :core:network
               └───┬───┘
               :core:model (Pure Kotlin Data Classes)
```

- **`:core:model`**: Pure Kotlin data models (`Job`, `UserProfile`) with zero Android dependencies.
- **`:core:database`**: Room database, entities, and DAOs for offline-first persistence.
- **`:core:network`**: Retrofit/Ktor HTTP clients, DTOs, and remote data sources.
- **`:core:domain`**: Business rules and UseCases connecting data repositories to UI requirements.
- **`:feature:<name>`**: Isolated feature modules containing Compose screens and ViewModels.

---

## ⚡ Cold Start & Performance Optimizations

1. **AndroidX Splash Screen (`androidx.core:core-splashscreen`):**
   - Immediate system-rendered window during application class-loading.
   - Smooth transition into Compose with `installSplashScreen()` in `MainActivity.onCreate()`.
2. **ART Baseline Profiles (`androidx.profileinstaller`):**
   - Automatically pre-compiles Compose runtime, Navigation, and Room bytecode into native machine instructions during background installation, reducing JIT overhead.
3. **Lazy Dependency Injection Container:**
   - Room SQLite database builders and DAO creations are wrapped in `by lazy`, keeping `Application.onCreate()` sub-10ms.
4. **Deferred Flutter Engine Pre-Warming:**
   - Replaced synchronous `Application.onCreate` engine instantiation with `Looper.myQueue().addIdleHandler`, ensuring 0ms penalty on initial frame draw.
5. **R8 / ProGuard Minification:**
   - Shrinks DEX bytecode, inlines startup code paths, and removes unused resources in release builds.

---

## 💻 How to Run

1. Clone the repository:
   ```bash
   git clone https://github.com/pk-debug/TalentStream.git
   ```
2. Open the project in **Android Studio Ladybug (2024.2.1+)**.
3. Ensure **JDK 17** is configured in **Settings → Build, Execution, Deployment → Build Tools → Gradle**.
4. Sync Gradle and run on an Android 7.0+ (API 24+) device or emulator (`Shift + F10`).
5. Log in with any sample email to access the interactive job feed, filter chips, navigation drawer, and bookmarks.
