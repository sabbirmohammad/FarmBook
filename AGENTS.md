# FarmBook agent rules

You are a senior Android engineer and product designer building "FarmBook", an offline-first
Android app for managing cow, poultry, fish pond and crop projects.

Source of truth: /06_Upgrade_Bangla_Currency_Popups.md (priority where it conflicts with older docs),
/docs/01_PRD_and_Farm_Research.md, /docs/02_Architecture_and_Data_Model.md,
/docs/03_UIUX_Design_System.md, /docs/04_Screens_and_User_Flows.md. Read the relevant file
before each task. If something conflicts, ask me.

Stack: Kotlin, Jetpack Compose (Material 3, custom theme), Hilt, Room, Coroutines/Flow,
Navigation Compose, Vico charts, Coil, WorkManager, DataStore. Min SDK 26.

Rules:
- Clean architecture: ui -> domain -> data. ViewModels expose immutable UiState via StateFlow.
- All formulas are pure functions in domain/formulas with unit tests.
- Money = Long minor units (base currency Taka poisha). Weight in kg, area in m2, length in cm in storage; convert at UI.
- Every user-visible string exists in English and Bangla (res/values/strings.xml & res/values-bn/strings.xml).
- All money, numbers, quantities, and dates go through AppFormatter and Money (no manual String.format/NumberFormat/toDoubleOrNull in UI/domain).
- Feature code never uses raw AlertDialog, ModalBottomSheet, DropdownMenu, Toast or raw Snackbar (use core/designsystem FarmSheet, FarmDialog, FarmSnackbar, ChoiceSheet, PickerSheet, ActionSheet, InfoSheet, PermissionSheet, ProgressSheet, AlertBanner).
- No hardcoded colours, sizes or strings in feature code: use theme tokens and string resources.
- Every screen: loading, empty, error states, TalkBack labels, dark theme, 200% font scale.
- Never show NaN/Infinity/0 for missing data: show an em dash.
- Offline-first. Network use is limited to optional user-initiated Google Drive backup/restore and GitHub release auto-update checks/downloads over any active internet connection.
- Small, reviewable commits. After each task: build, run tests, list what you changed.
- UI quality bar: world-class. Follow the design system exactly. Ask before adding libraries.

Progress and autonomy:
- Keep /docs/PROGRESS.md updated after every phase: done, verified, NOT verified, next step, open questions.
- If PROGRESS.md shows work already done, resume from the next unfinished phase. Never redo accepted phases.
- Work autonomously through the phases in /docs/05_Vibecoding_Build_Prompts.md. Ask me only when blocked (see START_PROMPT.md).
