# 01 Requirements and Features

## 1. App Overview
**Name**: Expense Tracker
**Purpose**: An offline-first, private Android application that automatically tracks expenses by reading bank/UPI transaction SMS messages. It enriches these transactions with geographical location data, allows users to add notes (e.g., for bill splitting), and attach photos (e.g., bills/receipts).
**Network**: Completely offline. No internet permission required. All data remains on the device.

## 2. Core User Workflows

### 2.1 Automated Transaction Capture
1. **Trigger**: User receives an SMS from a bank or UPI service.
2. **Action**: The app intercepts the SMS in the background.
3. **Parsing**: The app uses predefined Regex patterns to identify if it's a debit/payment message, and extracts:
   - Amount
   - Merchant Name / Recipient
   - Account Number (optional)
   - Date and Time
4. **Location Tagging**: The app attempts to fetch the device's current location (or last known location) in the background to tag where the transaction occurred.
5. **Storage**: The parsed data and location are saved to the local Room database.
6. **Notification**: The app triggers a system notification alerting the user that a new expense has been recorded.

### 2.2 Transaction Review & Enrichment
1. **Trigger**: User taps the new expense notification or opens the app.
2. **Action**: The app opens the Transaction Details / Edit screen.
3. **Review**: The user can see the parsed amount, merchant, account number, and location map/address.
4. **Enrichment**: 
   - **Notes**: User can add simple text notes (e.g., "Dinner with Alex and Sam, split 3 ways").
   - **Photos**: User can capture a photo of the physical bill or pick from the gallery. The image is saved to the app's internal storage for persistency.
5. **Save**: The transaction record is updated.

### 2.3 Regex Template Management (Hybrid Approach)
1. **Trigger**: User opens settings or app is launched for the first time.
2. **Pre-population**: On first install, the app populates the database with default regex templates for popular banks and UPI services.
3. **Customization**: The user can view active templates, add new ones for unsupported banks, or test regex strings against SMS messages directly within the app.

### 2.4 Dashboard and History
- **Dashboard**: A simple overview of recent expenses and total spent (e.g., this month).
- **History List**: A chronologically ordered list of all transactions.
- **Filtering**: Ability to filter or search transactions by notes, merchant, or date.

## 3. Scope and Limitations

### In-Scope
- SMS reading via `BroadcastReceiver`.
- Database-backed Regex templates (Hybrid approach: default templates shipped with the app + user-configurable UI).
- Background location fetching (utilizing `ACCESS_BACKGROUND_LOCATION`).
- Local SQLite database (Room) for data persistence.
- Internal storage management for attached images.
- Simple text notes for transaction details.

### Out-of-Scope (Future Enhancements)
- Cloud backup or syncing.
- Complex bill splitting logic (e.g., assigning specific amounts to specific contacts).
- Machine learning for SMS parsing.
- Budgeting features or graphical spending charts (for v1).

## 4. Hardware & OS Requirements
- **Target OS**: Android 14 (API 34)
- **Minimum OS**: Android 8.0 (API 26) - *Subject to change based on dependency requirements.*
- **Permissions**:
  - `RECEIVE_SMS`
  - `ACCESS_COARSE_LOCATION`
  - `ACCESS_FINE_LOCATION`
  - `ACCESS_BACKGROUND_LOCATION`
  - `POST_NOTIFICATIONS` (Android 13+)
  - Camera/Storage access (depending on photo attachment implementation).
