# Regex Creation Guide for Expense Tracker

This document provides a step-by-step guide on how to create Regular Expressions (Regex) to accurately extract transaction data from bank and payment SMS messages in the Expense Tracker app.

## 1. Core Concept: Named Capture Groups

The app relies on **Named Capture Groups** to identify which part of the matched text corresponds to which transaction field. When writing a regex, you enclose the pattern you want to extract within `(?<group_name>pattern)`.

The standard group names supported by the app are:
*   `(?<amount>...)` : **(Required)** Extracts the transaction amount.
*   `(?<merchant>...)` : **(Optional)** Extracts the name of the entity being paid.
*   `(?<account>...)` : **(Optional)** Extracts the account identifier (e.g., the last 4 digits of a card or account).

## 2. Walkthrough Example

Let's use the following real-world SMS as an example:

```text
Spent INR 199
Axis Bank Card no. XX5309
09-10-25 15:46:24 IST
GOOGLE INDI
Avl Limit: INR 109476.85
Not you? SMS BLOCK 5309 to 919951860002
```

**Our Goal:**
1.  Extract **`199`** as the `amount`.
2.  Extract **`5309`** as the `account`.
3.  Extract **`GOOGLE INDI`** as the `merchant`.

### Step 1: Extracting the Amount
First, we look for the indicator that money was spent. In this case, it's `Spent INR`.
*   Pattern to match the prefix: `Spent INR\s+`
*   Pattern to capture the amount (handling possible decimals): `(?<amount>\d+(?:\.\d{1,2})?)`
*   **Combined:** `Spent INR\s+(?<amount>\d+(?:\.\d{1,2})?)`

### Step 2: Bridging to the Account Info
Bank messages often contain newlines or variable spacing. We use `[\s\S]*?` to lazily skip over any characters (including newlines) until we find the account identifier.
*   Pattern to skip to the card info: `[\s\S]*?Card no\.\s+[xX]+`
*   Pattern to capture the account digits: `(?<account>\d+)`
*   **Combined:** `[\s\S]*?Card no\.\s+[xX]+(?<account>\d+)`

### Step 3: Bridging to the Merchant
Next, we need to skip the date and time line to reach the merchant name.
*   Pattern to skip the date/time line: `[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+`
*   Pattern to capture the merchant name: `(?<merchant>.*?)`
*   Pattern to stop capturing (the suffix): `\s+Avl Limit` (This ensures we don't capture the rest of the message).
*   **Combined:** `[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+(?<merchant>.*?)\s+Avl Limit`

### Step 4: The Final Complete Regex
Putting it all together, our complete regex template looks like this:

```regex
Spent INR\s+(?<amount>\d+(?:\.\d{1,2})?)[\s\S]*?Card no\.\s+[xX]+(?<account>\d+)[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+(?<merchant>.*?)\s+Avl Limit
```

## 3. Best Practices & Tips

### 1. Make it robust with amounts
Financial amounts often have commas for thousands (e.g., `1,999.00`). A safer amount capture group is:
```regex
(?<amount>[\d,]+(?:\.\d{1,2})?)
```

### 2. Handle Multiline Messages Safely
The `.` character normally does *not* match newline characters (`\n`). Since SMS messages frequently span multiple lines:
*   Use `[\s\S]*?` to safely skip chunks of multi-line text between the data you want.
*   Alternatively, you can apply the `(?s)` flag at the very beginning of your regex, which makes the `.` character match newlines as well.

### 3. Use Case-Insensitivity
Bank SMS formats can change slightly (e.g., `inr` instead of `INR`, `spent` instead of `Spent`). Add `(?i)` at the very beginning of your pattern to make the entire evaluation case-insensitive.
Example: `(?i)spent inr\s+(?<amount>...)`

### 4. Non-Capturing Groups
When grouping conditions that you don't need to save, use `(?:...)` instead of `(...)`.
For example, to match either "Rs." or "INR" without saving it as a capture group: `(?:Rs\.|INR)\s*(?<amount>[\d,]+)`

## 4. Testing Your Regex
Before adding a regex template to the app, it is highly recommended to test it using an online tool like **[Regex101](https://regex101.com/)**.
1.  Paste your sample SMS into the "Test String" box.
2.  Paste your Regex into the "Regular Expression" box.
3.  Ensure the "Flavor" is set to **PCRE** or **Java 8**.
4.  Check the "Match Information" panel on the right to verify that your named groups (`amount`, `merchant`, `account`) are capturing exactly the correct text without any leading or trailing spaces.
