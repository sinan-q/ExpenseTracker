# 03 Data Models and Database

## 1. Local Database Strategy
The app will use **Room**, the Jetpack recommended SQLite object mapping library. It provides compile-time verification of SQL queries and returning RxJava, Flow, and LiveData observables.

## 2. Entities (Tables)

### 2.0 `RegexTemplateEntity`
Stores the regex patterns used to parse incoming SMS messages. Default templates are pre-populated on the first launch.

```kotlin
@Entity(tableName = "regex_templates")
data class RegexTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankName: String, // e.g., "HDFC", "Google Pay"
    val regexPattern: String,
    val isActive: Boolean = true
)
```

### 2.1 `TransactionEntity`
This is the core table that stores the expense details captured from the SMS and any subsequent user edits.

```kotlin
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    
    // Extracted from SMS
    val amount: Double,
    val merchantName: String,
    val accountNumber: String? = null,
    val regexTemplateId: Long? = null, // References the matched RegexTemplateEntity; account name is resolved from the template
    val timestamp: Long, // Epoch millis
    val rawSmsBody: String, // Kept for debugging/re-parsing later if needed
    
    // Enriched by user or background services
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAddress: String? = null, // Geocoded address if available
    
    // Internal state
    val isReviewed: Boolean = false // True once user taps notification and views it
)
```

### 2.2 `TransactionImageEntity`
Since a transaction can have multiple photos (e.g., a long receipt), images will be stored in a separate table with a foreign key back to the transaction. 

*Alternatively, if we only allow one image per transaction, we could just add an `imageUri: String?` column to `TransactionEntity`.* For scalability, a separate table or a simple list is better. Let's use a separate table to demonstrate a relational structure.

```kotlin
@Entity(
    tableName = "transaction_images",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE // If transaction is deleted, delete image refs
        )
    ],
    indices = [Index("transactionId")]
)
data class TransactionImageEntity(
    @PrimaryKey(autoGenerate = true) val imageId: Long = 0,
    val transactionId: Long,
    val imagePath: String, // Path to internal storage file
    val addedTimestamp: Long
)
```

## 3. Data Access Objects (DAOs)

### `RegexTemplateDao`
- `insertTemplate(template: RegexTemplateEntity)`
- `insertAll(templates: List<RegexTemplateEntity>)` // For pre-populating defaults
- `updateTemplate(template: RegexTemplateEntity)`
- `deleteTemplate(template: RegexTemplateEntity)`
- `getActiveTemplates(): Flow<List<RegexTemplateEntity>>`

### `TransactionDao`
Provides methods to interact with the database.

- `insertTransaction(transaction: TransactionEntity): Long`
- `insertTransactionImage(image: TransactionImageEntity)`
- `updateTransaction(transaction: TransactionEntity)`
- `deleteTransaction(transaction: TransactionEntity)`
- `getTransactionById(id: Long): Flow<TransactionWithImages>`
- `getAllTransactions(): Flow<List<TransactionEntity>>`
- `getTransactionsByDateRange(start: Long, end: Long): Flow<List<TransactionEntity>>`
- `getTransactionsForTemplate(templateId: Long): List<TransactionEntity>` // Used when deleting an account/template and optionally removing its matched transactions.

### `TransactionWithImages` (Relation)
A data class to fetch a transaction and its associated images in a single query.

```kotlin
data class TransactionWithImages(
    @Embedded val transaction: TransactionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "transactionId"
    )
    val images: List<TransactionImageEntity>
)
```

## 4. Internal Storage Strategy for Images
When the user captures or selects an image:
1. The app will generate a unique filename (e.g., `IMG_txn_123_456789.jpg`).
2. The image will be copied to `context.getDir("receipts", Context.MODE_PRIVATE)`.
3. The absolute path (or relative path to `filesDir`) will be saved in `TransactionImageEntity.imagePath`.
4. When deleting a transaction, the Room `@Delete` will cascade to `TransactionImageEntity`, but we must also physically delete the file from storage. A Repository method should handle both the DB deletion and the file `File.delete()` operation.
5. When deleting a regex template with its related transactions, transactions should be deleted through the transaction repository so receipt image files are removed from internal storage before the database rows are deleted.
6. Camera capture uses a temporary cache file exposed through `FileProvider`; after a successful capture, that temporary image is copied into receipt storage and removed.
