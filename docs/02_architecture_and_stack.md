# 02 Architecture and Stack

## 1. Technology Stack
The application will utilize modern Android development practices, ensuring long-term maintainability, testability, and responsiveness.

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Declarative UI)
- **Architecture Pattern**: MVVM (Model-View-ViewModel) + Clean Architecture concepts (modularization by feature).
- **Dependency Injection**: Hilt (Dagger)
- **Local Database**: Room
- **Asynchronous Programming**: Kotlin Coroutines and Flow
- **Navigation**: Jetpack Compose Navigation
- **Permissions UI**: Accompanist Permissions
- **Maps**: OpenStreetMap (osmdroid)

## 2. Project Structure
To keep the codebase scalable and maintainable, the project will follow a feature-based structure similar to the established `MyMoney` app template.

### Module: `app`
```text
com.example.expensetracker
│
├── core/                  # Core application components, networking (if any), utilities.
│   ├── database/          # Room database instances, DAOs.
│   ├── di/                # Hilt modules for injecting generic dependencies.
│   ├── model/             # Global domain models (Transaction, Location).
│   └── util/              # Helper functions (Regex parsing, Date formatting).
│
├── feature/               # Self-contained feature modules.
│   ├── sms/               # SMS Receiver, Regex matching logic, SmsImporter.
│   ├── onboarding/        # Welcome, Permissions, and Historical Import screens.
│   ├── dashboard/         # Home screen, transaction history list.
│   ├── transactiondetail/ # Transaction detail/edit screen.
│   ├── settings/          # Regex template management.
│   └── location/          # Location tracking services.
│
└── ui/                    # Shared UI components and design system.
    ├── navigation/        # Screen routes and NavHost.
    ├── theme/             # Colors, Typography, Shapes.
    └── components/        # Reusable Compose components (Buttons, Cards).
```

## 3. Key Components Breakdown

### 3.1 `SmsReceiver` (BroadcastReceiver)
- Listens to incoming SMS (`android.provider.Telephony.SMS_RECEIVED`).
- Executes quickly. Uses `goAsync()` if it needs slightly more time to hand off work to Coroutines, or delegates immediately to a background worker to avoid ANRs.
- Hands the parsed data over to the `TransactionRepository`.

### 3.2 `LocationTracker`
- Interacts with `FusedLocationProviderClient`.
- Injects a singleton instance across the app to fetch `lastKnownLocation` quickly when an SMS is received, or requests a fresh location if the app is in the foreground (e.g., when tapping a notification).

### 3.3 `TransactionRepository`
- The single source of truth for transactions.
- Handles saving new transactions from the SMS receiver.
- Provides a `Flow<List<Transaction>>` to the UI for real-time updates when a new SMS is processed.

### 3.4 `SmsImporter`
- Scans the device's SMS inbox using `ContentResolver` against active Regex templates.
- Batch-inserts matched transactions into the Room database.
- Reports progress via a callback for UI updates.
- Available during onboarding and from the Settings screen.

### 3.5 ViewModels
- `DashboardViewModel`: Observes the `Flow` of transactions, calculates totals, and exposes UI state to the Dashboard screen.
- `TransactionDetailViewModel`: Manages the state of the "Add Notes/Photos" screen.
- `TemplateSetupViewModel`: Manages regex template listing, toggling, and adding during onboarding.
- `SettingsViewModel`: Manages the list of Regex templates with toggle, add, and delete capabilities.
- `SyncViewModel`: Manages the historical SMS import process and progress state.

## 4. UI State Management
The UI will reactively observe data changes using Kotlin `StateFlow`.
- **State**: Each screen has a dedicated UI state data class (e.g., `DashboardUiState`).
- **Events**: User actions (e.g., clicking a transaction, saving a note) are passed to the ViewModel as explicit events.
- **Side Effects**: One-off actions (like showing a Toast or navigating) are handled via shared flows or Compose side-effect APIs.
