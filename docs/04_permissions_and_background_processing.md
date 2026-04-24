# 04 Permissions and Background Processing

## 1. Required Permissions Breakdown

### SMS Permissions
- `<uses-permission android:name="android.permission.RECEIVE_SMS" />`
  - **Purpose**: Required to trigger the `BroadcastReceiver` when a new SMS arrives.
  - **Note**: This is a restricted permission on Google Play. Since this is an open-source/personal app, this restriction does not apply. The user will be prompted to grant this permission at runtime.
- `<uses-permission android:name="android.permission.READ_SMS" />`
  - **Purpose**: Required to scan the device's SMS inbox for historical transaction data during the onboarding flow.
  - **Note**: This permission is requested alongside `RECEIVE_SMS` during the onboarding Permissions screen.

### Runtime Permission Handling
All dangerous permissions are requested during the app's onboarding flow using the **Accompanist Permissions** library. The flow is:
1. **Welcome Screen** -> introduces the app.
2. **Permissions Screen** -> explains why each permission is needed and requests them via a single multi-permission dialog.
3. If the user **skips** permissions, they can proceed to the Dashboard, but a persistent warning banner is shown indicating that SMS tracking is disabled.
4. The app checks for `RECEIVE_SMS` permission on every launch in `MainActivity`. If missing, the user is redirected to the onboarding flow.

### Location Permissions
- `<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />`
- `<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />`
- `<uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />` (Android 10+)
  - **Purpose**: To attach geolocation to the transaction at the exact moment the SMS is received.
  - **Note on Android 11+**: The background location permission cannot be requested simultaneously with foreground location. The user must first grant "While using the app" (Foreground), and then be directed to the Settings menu to manually select "Allow all the time" (Background). 

### Notification Permissions
- `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />` (Android 13+)
  - **Purpose**: To display a notification alerting the user that a transaction has been parsed.

## 2. Background Processing Strategy (Compromise for Low Battery Usage)

Android restricts what an app can do in the background to preserve battery life. Fetching a highly accurate GPS location immediately upon receiving an SMS in the background is generally blocked or severely delayed unless the app is running a Foreground Service (which is highly intrusive and drains battery).

### The Proposed Workflow
1. **SMS Arrival**: The `SmsReceiver` (a `BroadcastReceiver`) is triggered. 
2. **Regex Parsing**: The receiver quickly runs Regex matching to check if the SMS is a bank transaction. This takes milliseconds.
3. **Background Location Attempt**: 
   - Instead of spinning up the GPS sensor (which takes time and battery), the app will use `FusedLocationProviderClient.lastKnownLocation`.
   - This provides the last location the device calculated. While it might be slightly outdated if the user is moving very fast, it is incredibly fast to retrieve and requires almost zero additional battery.
4. **Database Write**: The parsed SMS and the `lastKnownLocation` (if available) are written to the Room Database.
5. **Notification**: A notification is fired immediately. The entire process takes less than a second, well within the 10-second limit of a `BroadcastReceiver`.

### Fallback to Foreground Location
If the background location fails (e.g., location was off, or Android OS restricted access), the location field in the database will be null.
When the user taps the notification to add notes:
1. The app enters the Foreground.
2. The app checks if the transaction lacks a location.
3. Because the app is now in the Foreground, it can instantly and reliably request a fresh, highly accurate location using `ACCESS_FINE_LOCATION` and update the database.

## 3. Battery Optimization
This approach ensures the app remains extremely lightweight:
- No continuous background services running.
- No heavy GPS polling in the background.
- Processing only occurs exactly when an SMS arrives, and uses minimal CPU for Regex matching and a quick DB insert.
