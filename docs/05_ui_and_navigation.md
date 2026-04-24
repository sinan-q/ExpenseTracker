# 05 UI and Navigation

## 1. Navigation Graph
The app will use Jetpack Compose Navigation with a single-activity architecture (`MainActivity`).

```text
NavHost
├── Onboarding Flow (shown on first launch / missing permissions)
│   ├── WelcomeScreen
│   ├── PermissionsScreen
│   ├── TemplateSetupScreen (Select banks to track, add custom)
│   └── SyncScreen (Historical SMS Import)
├── DashboardScreen (Start Destination after onboarding)
├── TransactionDetailScreen (Destination: "transaction_detail/{transactionId}")
└── SettingsScreen (Regex Templates Management)
```

**Start Destination Logic** (in `MainActivity`):
- If `RECEIVE_SMS` permission is **not** granted → `WelcomeScreen`
- If an intent contains a `transactionId` extra → `TransactionDetailScreen` (deep link from notification)
- Otherwise → `DashboardScreen`

## 2. Screens Breakdown

### 2.1 Welcome Screen (Onboarding)
**Purpose**: Introduce the app's core value proposition on first launch.

**UI Components**:
- App title and tagline ("Your private, offline-first expense manager").
- "Get Started" button → navigates to `PermissionsScreen`.

### 2.2 Permissions Screen (Onboarding)
**Purpose**: Explain and request all required runtime permissions.

**Permissions Requested**:
- `RECEIVE_SMS`, `READ_SMS`, `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, `POST_NOTIFICATIONS` (Android 13+).

**UI Components**:
- Explanation cards for each permission category (SMS, Location, Notifications).
- "Grant Permissions" button → launches the system permission dialog.
- "Skip for now" text button → proceeds to `TemplateSetupScreen` without permissions.

### 2.3 Template Setup Screen (Onboarding)
**Purpose**: Let the user review, toggle, and customize which bank/service regex templates are active before scanning their inbox.

**UI Components**:
- **Top App Bar**: Title "Select Banks".
- **Template List**: A `LazyColumn` of all pre-populated templates. Each item shows the bank name with a `Switch` toggle.
- **Add Template FAB**: An `ExtendedFloatingActionButton` that opens an `AddTemplateDialog` where the user can enter a custom bank name and regex pattern.
- **Create from Sample SMS Button**: Opens `TemplateBuilderScreen`, where the user pastes one SMS and selects amount, merchant, and optional exact account number.
- **Continue Button**: Pinned at the bottom, navigates to the `SyncScreen`.

### 2.3.1 Template Builder Screen
**Purpose**: Help users create regex templates without writing regex manually.

**UI Components**:
- **Account / Template Name Field**: The display name saved on the regex template.
- **Sample SMS Field**: A multi-line text field where the user pastes one bank or UPI SMS.
- **Field Assignment Buttons**: The user selects text in the SMS and assigns it to Amount, Merchant, or Account Number Exact.
- **Preview Card**: Shows the generated regex and the parsed amount, merchant, and account from the sample SMS.
- **Save Template Button**: Saves the generated regex as an active template once preview parsing succeeds.

**Generation Rules**:
- Amount uses a flexible numeric capture that matches values with or without grouping commas.
- Merchant is captured between the surrounding text before and after the selected merchant, allowing spaces and text length to vary.
- Account number is captured as the exact selected text, so the template only matches messages for that account/card identifier.

### 2.4 Sync Screen (Onboarding — Historical Import)
**Purpose**: Allow the user to import past expenses from their SMS inbox during the onboarding flow.

**UI Components**:
- **Selection State**:
  - Title: "Import History".
  - Month slider (1–12 months) to choose how far back to scan.
  - "Scan Inbox" button → starts the import.
  - "Skip" text button → proceeds directly to Dashboard.
- **Scanning State**:
  - `LinearProgressIndicator` showing progress (messages scanned / total).
  - Live count of matched expenses.
- **Complete State**:
  - Summary showing the number of expenses imported and messages scanned.
  - "Continue to Dashboard" button.

### 2.5 Dashboard Screen
**Purpose**: The main hub of the application where users can see an overview of their spending and a history of all tracked transactions.

**UI Components**:
- **Permission Warning Banner**: If `RECEIVE_SMS` is not granted, a persistent `errorContainer` card is shown at the top with a "Grant" button.
- **Top App Bar**: Title "Expense Tracker", settings icon.
- **Summary Card**: Shows total expenses for the current month.
- **Transaction List**: A lazy column displaying transaction items.
  - **List Item**: 
    - Merchant Name
    - Account Name from matched template (if available)
    - Date and Time
    - Amount (e.g., "-₹1,200")

### 2.6 Transaction Detail / Edit Screen
**Purpose**: To view the full details of a parsed transaction, add splitting notes, and attach receipt photos.

**Entry Points**:
1. Tapping a transaction in the Dashboard list.
2. Tapping the "New Expense" system notification.

**UI Components**:
- **Top App Bar**: Back button, Title "Transaction Details", Delete Icon.
- **Core Info Section**:
  - Amount (Large Text, primary color)
  - Merchant Name
  - Account Number (if available)
  - Account Name from matched template (if available)
  - Date and Time
- **Notes Section**:
  - **Notes Text Field**: A multi-line `OutlinedTextField` for adding details.
  - **Save Notes Button**: Commits the notes to the database.
- **Receipts Section** (Placeholder):
  - A horizontal `LazyRow` of image placeholders.
  - **Add Photo Button**: Placeholder for future Camera/Gallery integration.

### 2.7 Settings / Regex Management Screen
**Purpose**: To allow users to manage SMS parsing rules at any time — toggle, add new, or delete templates.

**UI Components**:
- **Top App Bar**: Back button, Title "Settings".
- **Template List**: A list of all saved Regex templates (active and inactive) displayed as `Card` items.
  - Each card shows the bank name, a toggle switch (Active/Inactive), and the regex pattern in a monospace font.
  - Each card has a "Delete" button to remove the template.
- **Add Template FAB**: An `ExtendedFloatingActionButton` that opens a reusable `AddTemplateDialog` (same component used in onboarding).
- **Create Template From Sample SMS Button**: Opens `TemplateBuilderScreen`.

## 3. Notification Interaction

When the `SmsReceiver` successfully parses an SMS, it fires a Notification:
- **Title**: "New Expense Recorded"
- **Body**: "₹1,200 paid to Starbucks"
- **Action / Intent**: A `PendingIntent` attached to the notification. When tapped, it launches `MainActivity` and passes `transactionId` as an Intent extra.
- `MainActivity` intercepts this intent inside `onCreate`, reads the ID, and sets the `startDestination` to `TransactionDetailScreen` for that specific ID.
