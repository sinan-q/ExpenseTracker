# Regex Creation Guide for Expense Tracker

This document provides a step-by-step guide on how to create Regular Expressions (Regex) to accurately extract transaction data from bank and payment SMS messages in the Expense Tracker app.

## 1. Core Concept: Named Capture Groups

The app relies on **Named Capture Groups** to identify which part of the matched text corresponds to which transaction field. When writing a regex, you enclose the pattern you want to extract within `(?<group_name>pattern)`.

The standard group names supported by the app are:
*   `(?<amount>...)` : **(Required)** Extracts the transaction amount.
*   `(?<merchant>...)` : **(Optional)** Extracts the name of the entity being paid.
*   `(?<account>...)` : **(Optional)** Extracts the account identifier (e.g., the last 4 digits of a card or account).

## 2. Template Builder From Sample SMS

Users can create a regex template without manually writing regex:
1. Open **Add Account**.
2. Enter the account name.
3. Use the **From sample** tab.
4. Paste a real sample SMS.
5. Select the amount text and tap **Amount**.
6. Select the merchant text and tap **Merchant**.
7. Optionally select the exact numeric account/card identifier and tap **Account number exact**.
8. Review the generated regex and parsed preview.
9. Save the template.

Users who already know the pattern can use the **Custom regex** tab on the same screen and enter the regex directly.

The builder is deterministic and offline. It does not use AI or ML. It uses the text before and after each selected field as anchors, then inserts the named capture groups required by the parser.

### Builder Rules and Edge Cases

#### Amounts below and above 1000
If the user selects `999`, later SMS messages may contain `1000`, `1,000`, `1000.50`, or `1,000.50`. The builder therefore uses:

```regex
(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)
```

This supports plain amounts, Western comma grouping, Indian comma grouping, and optional paise/decimal values. The parser removes commas before converting the amount to a number.

When selecting the amount in the builder UI, the selection must contain only numbers, commas, and dots. Invalid selections are rejected before the regex is generated.

#### Exact account matching
The account selection is intentionally exact. If the user selects `5309`, the generated regex contains:

```regex
(?<account>5309)
```

This prevents a template built for one account/card from matching another account/card. If the SMS contains masked text such as `XX5309`, select the numeric part, `5309`.

#### Merchant names and spacing
Merchant names can vary in length and may contain spaces in later messages even if the sample did not. The builder captures merchant text lazily between the surrounding anchors:

```regex
(?<merchant>.*?)
```

For example, a sample merchant `GOOGLEINDI` can still match `GOOGLE INDI` if the text before and after the merchant stays stable. The preview should always be checked before saving.

#### Surrounding text
The builder escapes fixed surrounding text, turns whitespace into `\s+`, and generalizes digit runs outside selected fields into `\d+`. This helps with dates, times, reference numbers, and line breaks that change from SMS to SMS.

The generated regex may still need manual editing when the bank changes sentence order, uses different labels for the same field, or moves the merchant/amount into a different part of the message.

## 3. Walkthrough Example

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
*   Pattern to capture the amount (handling commas and possible decimals): `(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)`
*   **Combined:** `Spent INR\s+(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)`

### Step 2: Bridging to the Account Info
Bank messages often contain newlines or variable spacing. We use `[\s\S]*?` to lazily skip over any characters (including newlines) until we find the account identifier.
*   Pattern to skip to the card info: `[\s\S]*?Card no\.\s+[xX]+`
*   Pattern to capture the exact selected account digits: `(?<account>5309)`
*   **Combined:** `[\s\S]*?Card no\.\s+[xX]+(?<account>5309)`

### Step 3: Bridging to the Merchant
Next, we need to skip the date and time line to reach the merchant name.
*   Pattern to skip the date/time line: `[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+`
*   Pattern to capture the merchant name: `(?<merchant>.*?)`
*   Pattern to stop capturing (the suffix): `\s+Avl Limit` (This ensures we don't capture the rest of the message).
*   **Combined:** `[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+(?<merchant>.*?)\s+Avl Limit`

### Step 4: The Final Complete Regex
Putting it all together, our complete regex template looks like this:

```regex
Spent INR\s+(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)[\s\S]*?Card no\.\s+[xX]+(?<account>5309)[\s\S]*?\d{2}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\s+[A-Z]+\s+(?<merchant>.*?)\s+Avl Limit
```

## 4. Best Practices & Tips

### 1. Make it robust with amounts
Financial amounts often have commas for thousands (e.g., `1,999.00`). A safer amount capture group is:
```regex
(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)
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
For example, to match either "Rs." or "INR" without saving it as a capture group: `(?:Rs\.|INR)\s*(?<amount>(?:\d{1,3}(?:,\d{2,3})+|\d+)(?:\.\d{1,2})?)`

## 5. Testing Your Regex
Before adding a regex template to the app, it is highly recommended to test it using an online tool like **[Regex101](https://regex101.com/)**.
1.  Paste your sample SMS into the "Test String" box.
2.  Paste your Regex into the "Regular Expression" box.
3.  Ensure the "Flavor" is set to **PCRE** or **Java 8**.
4.  Check the "Match Information" panel on the right to verify that your named groups (`amount`, `merchant`, `account`) are capturing exactly the correct text without any leading or trailing spaces.
