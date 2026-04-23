# 05 UI and Navigation

## 1. Navigation Graph
The app will use Jetpack Compose Navigation with a single-activity architecture (`MainActivity`).

```text
NavHost
├── DashboardScreen (Start Destination)
├── TransactionDetailScreen (Destination: "transaction/{id}")
└── SettingsScreen (Regex Templates Management)
```

## 2. Screens Breakdown

### 2.1 Dashboard Screen
**Purpose**: The main hub of the application where users can see an overview of their spending and a history of all tracked transactions.

**UI Components**:
- **Top App Bar**: Title "Expense Tracker", settings icon.
- **Summary Card**: Shows total expenses for the current month.
- **Transaction List**: A lazy column (RecyclerView equivalent) displaying transaction items.
  - **List Item**: 
    - Icon (Bank or Shop)
    - Merchant Name
    - Date and Time
    - Amount (e.g., "-₹1,200")
    - A small indicator if the transaction has unread/unedited status, or if it has attached photos/notes.
- **Floating Action Button (FAB)**: Allows manual entry of a transaction (optional feature for later).

### 2.2 Transaction Detail / Edit Screen
**Purpose**: To view the full details of a parsed transaction, add splitting notes, and attach receipt photos.

**Entry Points**:
1. Tapping a transaction in the Dashboard list.
2. Tapping the "New Expense" system notification.

**UI Components**:
- **Top App Bar**: Back button, Title "Transaction Details", Delete Icon.
- **Core Info Section** (Read-Only or Editable):
  - Amount (Large Text)
  - Merchant Name
  - Account Number (if available)
  - Date and Time
- **Location Section**:
  - A simple text view showing the address or coordinates.
  - (Optional) A mini map view or an icon that opens Google Maps.
- **Enrichment Section**:
  - **Notes Text Field**: A multi-line text field for adding details like "Dinner with Alex and Sam, split 3 ways".
  - **Photo Gallery**: A horizontal scrolling row of thumbnail images showing attached receipts.
  - **Add Photo Button**: Opens a bottom sheet or directly launches the Camera/Gallery intent.
- **Save Button**: Commits the notes and photo attachments to the database.

### 2.3 Settings / Regex Management Screen
**Purpose**: To allow users to view default SMS parsing rules, add new ones, and test them.

**UI Components**:
- **Top App Bar**: Back button, Title "Settings".
- **Template List**: A list of currently saved Regex templates with a toggle (Active/Inactive).
- **Add/Edit Template Dialog or Screen**:
  - Text field for Bank/Service Name.
  - Text field for Regex Pattern.
  - Text field for testing (paste an SMS here, and the UI highlights if the pattern successfully extracts the amount, merchant, and account).
- **Restore Defaults Button**: Restores the pre-packaged regex patterns if the user breaks them.

## 3. Notification Interaction

When the `SmsReceiver` successfully parses an SMS, it fires a Notification:
- **Title**: "New Expense Recorded"
- **Body**: "₹1,200 paid to Starbucks"
- **Action / Intent**: A `PendingIntent` attached to the notification. When tapped, it launches `MainActivity` and passes deep link arguments or Intent extras (e.g., `transactionId`).
- `MainActivity` intercepts this intent inside `onCreate` or `onNewIntent`, reads the ID, and immediately navigates the `NavHost` to the `TransactionDetailScreen` for that specific ID.
