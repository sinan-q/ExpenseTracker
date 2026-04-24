# 01 Requirements and Features

## 1. App Overview
**Name**: Expense Tracker
**Purpose**: A privacy-focused Android application that automatically tracks expenses by reading bank/UPI transaction SMS messages. It enriches these transactions with geographical location data displayed on an interactive OpenStreetMap view, allows users to add notes (e.g., for bill splitting), and attach photos (e.g., bills/receipts).
**Network**: Requires internet access for loading OpenStreetMap tiles. All transaction data remains on the device. No API key or billing account is required.

## 2. Core User Workflows

### 2.1 Automated Transaction Capture
1. **Trigger**: User receives an SMS from a bank or UPI service.
2. **Action**: The app intercepts the SMS in the background.
3. **Parsing**: The app uses predefined Regex patterns to identify if it's a debit/payment message, and extracts:
   - Amount
   - Merchant Name / Recipient
   - Account Number (optional)
   - Account Name (resolved from the matched regex template)
   - Date and Time
4. **Location Tagging**: The app attempts to fetch the device's current location (or last known location) in the background to tag where the transaction occurred.
5. **Storage**: The parsed data and location are saved to the local Room database.
6. **Notification**: The app triggers a system notification alerting the user that a new expense has been recorded.

### 2.2 Transaction Review & Enrichment
1. **Trigger**: User taps the new expense notification or opens the app.
2. **Action**: The app opens the Transaction Details / Edit screen.
3. **Review**: The user can see the parsed amount, merchant, account number, current account name from the matched template, and an interactive OpenStreetMap view pinpointing the transaction location.
4. **Enrichment**: 
   - **Notes**: User can add simple text notes (e.g., "Dinner with Alex and Sam, split 3 ways").
   - **Photos**: User can capture a photo of the physical bill with the system camera app or pick one with Android's system Photo Picker. The image is copied to the app's internal storage for persistence.
5. **Save**: The transaction record is updated.

### 2.3 Regex Template Management (Hybrid Approach)
1. **Trigger**: During onboarding (Template Setup screen) or from the Settings screen at any time.
2. **Pre-population**: On first install, the app populates the database with default regex templates for popular banks and UPI services.
3. **Customization**: The user can:
   - Toggle templates on/off to control which banks are actively tracked.
   - Add an account from one screen using either a pasted sample SMS or a custom regex pattern.
   - Create a template from a pasted sample SMS by selecting the amount, merchant, and optional exact numeric account number.
   - Delete templates they no longer need after confirming whether to keep existing matched transactions or remove them too.

### 2.4 Dashboard and History
- **Dashboard**: A simple overview of recent expenses and total spent (e.g., this month).
- **History List**: A chronologically ordered list of all transactions.
- **Filtering**: Ability to filter or search transactions by notes, merchant, or date.

### 2.5 Historical SMS Import
1. **Trigger**: During the onboarding flow (after template setup) or at any time from the **Settings** screen via the "Sync Existing Messages" button.
2. **Setup**: The user can review active templates before scanning.
3. **Selection**: User selects how many months of SMS history to scan (1-12 months via a slider).
4. **Action**: The app queries the device's SMS inbox (`content://sms/inbox`) using `ContentResolver`.
5. **Parsing & Deduplication**:
   - Each message is tested against active Regex templates.
   - **Idempotent Sync**: The app uses the native SMS `_id` as a unique identifier (`smsId`). If a transaction with the same `smsId` already exists in the database, it is **ignored**. This prevents duplicates and ensures that user-enriched data (notes, photos) is never overwritten by a re-sync.
6. **Storage**: New matched transactions are inserted into the Room database (marked as `isReviewed = true`).
7. **Progress**: A progress indicator shows the scan status (messages scanned / total, expenses found).
8. **Result**: A summary screen shows how many new expenses were imported.

## 3. Scope and Limitations

### In-Scope
- SMS reading via `BroadcastReceiver`.
- Historical SMS inbox scanning via `ContentResolver` (Onboarding & Settings).
- Database-backed Regex templates (Hybrid approach: default templates shipped with the app + user-configurable UI).
- Background location fetching (utilizing `ACCESS_BACKGROUND_LOCATION`).
- OpenStreetMap (via osmdroid) for displaying transaction locations on an interactive map.
- Local SQLite database (Room) for data persistence.
- Internal storage management for attached images.
- Simple text notes for transaction details.
- Onboarding flow with Welcome, Permissions, Template Setup, and Historical Import screens.

### Out-of-Scope (Future Enhancements)
- Cloud backup or syncing.
- Complex bill splitting logic (e.g., assigning specific amounts to specific contacts).
- Machine learning for SMS parsing.
- Budgeting features or graphical spending charts (for v1).

## 4. Hardware & OS Requirements
- **Target OS**: Android 14 (API 34)
- **Minimum OS**: Android 12.0 (API 31)
- **Permissions**:
  - `RECEIVE_SMS`
  - `READ_SMS` (for historical inbox import)
  - `ACCESS_COARSE_LOCATION`
  - `ACCESS_FINE_LOCATION`
  - `ACCESS_BACKGROUND_LOCATION`
  - `POST_NOTIFICATIONS` (Android 13+)
  - `INTERNET` (for loading OpenStreetMap tiles)
- Receipt photos use Android system intents/APIs: Photo Picker for existing images and camera capture through a `FileProvider` temporary URI. No broad storage/gallery permission is required.
