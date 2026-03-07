# Drupal Toolkit Plugin - Implementation Plan

## Project Overview

**Plugin Name:** Drupal Toolkit
**Package:** `com.github.drupaltools.drupaltoolkit`
**Platform:** IntelliJ IDEA / PHPStorm / WebStorm
**Language:** Kotlin (JVM 21)
**Build System:** Gradle 9.3.1 with Kotlin DSL

## Current State

- [x] Plugin template from JetBrains/intellij-platform-plugin-template
- [x] Basic tool window implementation (MyToolWindowFactory)
- [x] Basic project service (MyProjectService)
- [x] Build configuration (Gradle + IntelliJ Platform 2025.2.5)
- [x] CI/CD (GitHub Actions)

---

## Implementation Phases

### Phase 1: Foundation (Weeks 1-2)

**Goal:** Establish core infrastructure - settings system, project detection, and main UI shell.

#### 1.1 Settings System with JSON Export

- [ ] Create `SettingsService` for plugin configuration persistence
- [ ] Implement `DrupalToolkitSettings` state class with:
  - `enabledFeatures: Map<String, Boolean>` - toggle per feature
  - `drupalOrgApiKey: String?` - for D.O. API access
  - `gitlabToken: String?` - for git.drupalcode.org API
  - `ddevEnabled: Boolean` - toggle ddev integration
  - `defaultDrupalVersion: String` - default core version
- [ ] Add Settings UI panel (Swing form or declarative UI)
- [ ] Implement JSON export/import functionality
- [ ] Store settings in `%APPDATA%/JetBrains/<IDE>/options/drupal-toolkit.xml`

#### 1.2 Project Detection Service

- [ ] Create `DrupalProjectDetector` service
- [ ] Detect project from current file/folder:
  - Read `composer.json` to extract:
    - `name` → machine name
    - `version` (if present)
  - Read `*.info.yml` or `*.info.yml` for module metadata
  - Identify if project is:
    - Custom module/theme (in `modules/custom` or `themes/custom`)
    - Contributed project (matches D.O. pattern)
    - Drupal core
- [ ] Cache detection result per project
- [ ] Add context menu: "Identify as Drupal Project"

#### 1.3 Main Tool Window UI Shell

- [ ] Refactor `MyToolWindowFactory` → `DrupalToolkitToolWindowFactory`
- [ ] Create main UI with:
  - Tabbed interface (JTabbedPane) for feature groups
  - Sidebar with project selector
  - Feature toggle panel (mirrors settings)
  - Status bar at bottom
- [ ] Implement navigation between feature panels

#### 1.4 API Client Infrastructure

- [ ] Create `DrupalOrgApiClient` service
  - Base URL: `https://www.drupal.org/api-drupal.org`
  - Rate limiting handling
  - Response caching (in-memory + disk)
- [ ] Create `GitLabApiClient` service
  - Base URL: `https://git.drupalcode.org/api/v4`
  - Token-based authentication
- [ ] Add HTTP client dependency (Ktor client or OkHttp)

**Deliverables:**

- Settings UI with JSON export working
- Project detection for composer.json based projects
- Main tool window with tabs rendered
- API clients ready for Phase 2

---

### Phase 2: Project Information (Weeks 3-4)

**Goal:** Display Drupal.org project information in sidebar/tool window.

#### 2.1 Project Info Display

- [ ] Query D.O. REST API for project data:
  - Endpoint: `/node/{nid}` - get project node
  - Endpoint: `/project_module/{project_name}` - get project details
- [ ] Display in tool window:
  - Machine name
  - Version (current + recommended)
  - Link to git.drupalcode.org
  - Project type (module/theme/distribution)
- [ ] Create `ProjectInfoPanel` component

#### 2.2 Project Statistics

- [ ] Fetch and display:
  - Usage statistics (install count)
  - Development branch
  - Maintenance status
  - Core compatibility
- [ ] Create `ProjectStatsPanel` component

#### 2.3 Maintainers List

- [ ] Query maintainer data from D.O.
- [ ] Display maintainer avatars + names + roles
- [ ] Link to maintainer D.O. profiles
- [ ] Create `MaintainersPanel` component

**Deliverables:**

- Project info displayed when Drupal project opened
- Statistics panel with real D.O. data
- Maintainers list rendered

---

### Phase 3: Issues Integration (Weeks 5-6)

**Goal:** D.O. issues management from within IDE.

#### 3.1 Issues Browser

- [ ] Query D.O. issues API:
  - Endpoint: `/project/{project_name}/issues`
  - Support filters: status, priority, component, issue type
- [ ] Create Issues browser UI:
  - Table view (issue ID, title, status, priority, last updated)
  - Filter bar
  - Pagination
- [ ] Click to open issue in browser (external link)

#### 3.2 Patch Management

- [ ] Parse issue comments for patch attachments
- [ ] Create "Apply Patch" action:
  - Download patch file to project
  - Apply via `git apply` or manual apply
  - Track applied patches
- [ ] Add "Create Issue" action (open D.O. issue page)

#### 3.3 Local Testing with ddev

- [ ] Detect ddev configuration in project
- [ ] Create "Spin up Issue Environment" action:
  - Clone project to new ddev instance
  - Apply specific patches
  - Start services
- [ ] Add ddev commands panel

**Deliverables:**

- Issues list with filtering
- Patch download + apply functionality
- ddev integration for issue testing

---

### Phase 4: GitLab/Git Integration (Weeks 7-8)

**Goal:** Git workflow integration with git.drupalcode.org.

#### 4.1 GitLab API Integration

- [ ] Implement repository operations:
  - List branches
  - List commits
  - View merge requests
  - View CI pipeline status
- [ ] Create Git panel in tool window:
  - Current branch indicator
  - Recent commits list
  - Open MRs count

#### 4.2 Local Git Operations

- [ ] Implement via JGit or native git CLI:
  - Fetch from remote
  - Create branch
  - Commit with conventional commits validation
  - Push
- [ ] Add toolbar actions in Git panel

#### 4.3 CI Local Execution

- [ ] Parse `.gitlab-ci.yml`
- [ ] Implement "Run CI locally" using:
  - GitLab CI local executor or
  - Custom script execution
- [ ] Display CI results in tool window

**Deliverables:**

- GitLab API connected
- Basic git operations working
- CI pipeline execution locally

---

### Phase 5: Code Quality & Validation (Weeks 9-10)

**Goal:** Validate Drupal project structure and code quality.

#### 5.1 Project Structure Validation

- [ ] Create `DrupalProjectValidator` service
- [ ] Check required files:
  - `composer.json` (valid JSON, required fields)
  - `*.info.yml` (valid YAML, required keys)
  - `README.md` (exists, minimum length)
  - `.gitlab-ci.yml` (valid YAML)
- [ ] Display validation results:
  - Pass/Fail indicators
  - Fix suggestions

#### 5.2 Code Quality Tools Integration

- [ ] Detect installed tools from `composer.json`:
  - phpstan
  - phpcs / phpcbf
  - phpunit
  - rector
- [ ] Create "Run" actions for each tool:
  - Execute via Terminal or ProcessHandler
  - Capture output
  - Display in output console
- [ ] Add "Install Missing Tools" quick fix

#### 5.3 Git Commit Validation

- [ ] Implement conventional commits validation:
  - Check commit message format: `type(scope): description`
  - Valid types: feat, fix, docs, style, refactor, test, chore
  - Warn on breaking changes
- [ ] Add commit hook suggestion

**Deliverables:**

- Project validation running
- Code quality tools executable from UI
- Commit message validation

---

### Phase 6: Testing Infrastructure (Weeks 11-12)

**Goal:** Generate and manage test configurations.

#### 6.1 PHPUnit Configuration

- [ ] Detect/create `phpunit.xml` or `phpunit.xml.dist`
- [ ] Add Drupal-specific bootstrapping
- [ ] Create "Run Tests" action:
  - Execute phpunit
  - Parse results
  - Display in test console

#### 6.2 Behat/Cypress Setup

- [ ] Detect Behat configuration (`behat.yml`)
- [ ] Create "Run Behat" action
- [ ] Add Cypress/Nightwatch for JS testing (optional)

#### 6.3 Multi-Version Testing

- [ ] Support testing against multiple PHP versions
- [ ] Support testing against multiple Drupal core versions
- [ ] Create matrix execution option

**Deliverables:**

- PHPUnit execution from IDE
- Behat integration
- Multi-version test support

---

### Phase 7: Security Features (Weeks 13-14)

**Goal:** Security audit and recommendations.

#### 7.1 Composer Audit

- [ ] Run `composer audit` via CLI
- [ ] Parse and display security advisories
- [ ] Create vulnerability panel

#### 7.2 Security Recommendations

- [ ] Check for common security issues:
  - DEBUG mode enabled
  - Weak random generation
  - SQL injection risks (basic static analysis)
  - XSS risks
- [ ] Display recommendations with severity

#### 7.3 Dependency Scanning

- [ ] Use `roave/security-advisories`
- [ ] Generate security report
- [ ] Add "Check for Updates" that considers security

**Deliverables:**

- Composer audit integration
- Security panel with vulnerabilities
- Recommendations engine

---

### Phase 8: AI Assistant Integration (Weeks 15-16)

**Goal:** AI-powered features (requires JetBrains AI Assistant plugin).

#### 8.1 AI Chat Integration

- [ ] Integrate with JetBrains AI Assistant
- [ ] Create "Chat with Project" action:
  - Index project files for AI context
  - Ask questions about codebase
- [ ] Implement "Explain This Project" action

#### 8.2 VCS AI Operations

- [ ] AI-powered commit message generation
- [ ] AI-generated release notes from git logs
- [ ] AI-suggested version names

#### 8.3 Documentation Generation

- [ ] Generate README templates
- [ ] Generate issue templates
- [ ] Generate AGENTS.md / CLAUDE.md
- [ ] Generate .gitlab-ci.yml templates

**Deliverables:**

- AI chat with project context
- AI-generated commit messages
- Auto-generated documentation

---

### Phase 9: Help & Onboarding (Weeks 17-18)

**Goal:** Help new maintainers get started.

#### 9.1 Onboarding Wizard

- [ ] First-run wizard:
  - Detect existing tools (git, composer, php, ddev)
  - Suggest installations
  - Configure API tokens
- [ ] Create "Setup IDE" action:
  - Configure PHP interpreter
  - Enable Drupal plugin
  - Setup code formatters

#### 9.2 Help Content

- [ ] Create help panel with:
  - Drupal terminology explained
  - Links to D.O. documentation
  - Plugin usage guides
- [ ] Add context-sensitive help (F1)

#### 9.3 Plugin Recommendations

- [ ] Suggest related plugins:
  - Drupal plugin (JetBrains)
  - PHP tools
  - Composer support
  - Git tools
- [ ] Link to install from JetBrains Marketplace

**Deliverables:**

- Onboarding wizard working
- Help documentation integrated
- Plugin recommendations

---

### Phase 10: Polish & Release (Weeks 19-20)

**Goal:** Final polish and prepare for publishing.

#### 10.1 UI Polish

- [ ] Consistent styling across panels
- [ ] Icons for all actions
- [ ] Keyboard shortcuts
- [ ] Loading states and progress indicators
- [ ] Error handling with user-friendly messages

#### 10.2 Performance

- [ ] Lazy loading for heavy operations
- [ ] Caching strategies
- [ ] Background processing

#### 10.3 Documentation

- [ ] Complete README.md
- [ ] CHANGELOG.md updates
- [ ] Plugin marketplace listing content

#### 10.4 Release

- [ ] Version bump (1.0.0)
- [ ] Publish to JetBrains Marketplace
- [ ] GitHub release

---

## Technical Architecture

### Package Structure

```
src/main/kotlin/com/github/drupaltools/drupaltoolkit/
├── DrupalToolkitBundle.kt           # i18n strings
├── PluginConfiguration.kt          # Plugin startup config
├── settings/
│   ├── DrupalToolkitSettings.kt    # Settings state
│   └── SettingsForm.kt             # Settings UI
├── services/
│   ├── DrupalProjectService.kt     # Project detection
│   ├── DrupalOrgApiClient.kt       # D.O. API client
│   ├── GitLabApiClient.kt         # GitLab API client
│   └── SettingsService.kt         # Settings management
├── toolWindow/
│   ├── DrupalToolkitToolWindow.kt  # Main tool window
│   ├── ProjectInfoPanel.kt        # Project info tab
│   ├── IssuesPanel.kt             # Issues tab
│   ├── GitPanel.kt                # Git tab
│   ├── ValidationPanel.kt         # Validation tab
│   ├── TestingPanel.kt            # Testing tab
│   ├── SecurityPanel.kt           # Security tab
│   └── HelpPanel.kt               # Help tab
├── actions/
│   ├── ApplyPatchAction.kt        # Apply patch action
│   ├── RunPhpunitAction.kt        # Run phpunit
│   └── ...                        # Other actions
├── validation/
│   ├── ProjectValidator.kt        # Project structure validation
│   ├── CommitValidator.kt         # Commit message validation
│   └── ...                        # Other validators
└── utils/
    ├── GitUtils.kt                # Git operations
    ├── DdevUtils.kt               # ddev operations
    └── ...                        # Other utilities
```

### Dependencies to Add

```kotlin
// build.gradle.kts - add these
dependencies {
    // HTTP Client
    implementation("io.ktor:ktor-client-core:2.3.x")
    implementation("io.ktor:ktor-client-okhttp:2.3.x")

    // JSON parsing
    implementation("com.google.code.gson:gson:2.10.x")

    // YAML parsing
    implementation("org.yaml:snakeyaml:2.2.x")

    // JGit for Git operations (optional - could use CLI)
    // implementation("org.eclipse.jgit:org.eclipse.jgit:6.x")
}
```

### Testing Strategy

- Unit tests for services (mock API responses)
- UI tests for tool window interactions
- Integration tests with real D.O. API (rate-limited)
- Use `BasePlatformTestCase` for all tests
- Test data in `src/test/testData/`

---

## Feature Toggle Map

| Feature                | Default | Phase |
| ---------------------- | ------- | ----- |
| Project Detection      | ON      | 1     |
| Settings + JSON Export | ON      | 1     |
| Project Info Display   | ON      | 2     |
| Maintainers List       | ON      | 2     |
| Issues Browser         | OFF     | 3     |
| Patch Management       | OFF     | 3     |
| ddev Integration       | OFF     | 3     |
| GitLab Integration     | OFF     | 4     |
| CI Local Run           | OFF     | 4     |
| Validation Tools       | OFF     | 5     |
| Code Quality Tools     | OFF     | 5     |
| PHPUnit/Behat          | OFF     | 6     |
| Security Audit         | OFF     | 7     |
| AI Assistant           | OFF     | 8     |
| Help/Onboarding        | ON      | 9     |

---

## Risks & Mitigations

| Risk                            | Impact | Mitigation                                |
| ------------------------------- | ------ | ----------------------------------------- |
| D.O. API rate limits            | Medium | Aggressive caching, user-provided API key |
| ddev not installed              | Low    | Detect and show setup instructions        |
| GitLab token not configured     | Low    | Graceful degradation, local-only mode     |
| Plugin compatibility            | High   | Test on multiple IDE versions             |
| Performance with large projects | Medium | Lazy loading, background processing       |

---

## Success Criteria

1. **Phase 1:** User can open a Drupal project and see it identified
2. **Phase 2:** Project info from D.O. displays correctly
3. **Phase 3:** User can browse issues and apply patches
4. **Phase 5:** Validation runs without errors on transparse project
5. **Phase 8:** AI features work with JetBrains AI Assistant
6. **Phase 10:** Plugin publishes to Marketplace and installs correctly

---

## Next Steps

**Immediate Action (Week 1):**

1. ⭐ Create settings system with JSON export
2. ⭐ Implement Drupal project detection from composer.json
3. ⭐ Refactor tool window to tabbed interface

**Recommended First Batch:**

- Phase 1 (Foundation) - Core infrastructure
- Phase 2 (Project Info) - Visible value quickly

**Testing Project:** https://www.drupal.org/project/transparse
