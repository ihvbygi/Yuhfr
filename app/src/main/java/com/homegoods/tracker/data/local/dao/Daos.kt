package com.homegoods.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.homegoods.tracker.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}

@Dao
interface WorkerDao {
    @Query("SELECT * FROM workers WHERE isDeleted = 0 ORDER BY id ASC")
    fun observeAll(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE isDeleted = 0 AND isActive = 1 ORDER BY id ASC")
    suspend fun getActive(): List<WorkerEntity>

    @Query("SELECT * FROM workers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WorkerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(worker: WorkerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(workers: List<WorkerEntity>)

    @Update
    suspend fun update(worker: WorkerEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY id ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY id ASC")
    suspend fun getAll(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)
}

@Dao
interface PartyDao {
    @Query("SELECT * FROM parties WHERE isDeleted = 0 ORDER BY name ASC")
    fun observeAll(): Flow<List<PartyEntity>>

    @Query("SELECT * FROM parties WHERE isDeleted = 0 ORDER BY name ASC")
    suspend fun getAll(): List<PartyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(party: PartyEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(parties: List<PartyEntity>)

    @Update
    suspend fun update(party: PartyEntity)
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sales WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<SaleEntity>>

    @Query("SELECT COUNT(*) FROM sales")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sale: SaleEntity): Long

    @Update
    suspend fun update(sale: SaleEntity)

    @Query("UPDATE sales SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface MaterialDao {
    @Query("SELECT * FROM materials WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<MaterialPurchaseEntity>>

    @Query("SELECT * FROM materials WHERE isDeleted = 0 ORDER BY dateEpochMillis ASC, id ASC")
    suspend fun getAll(): List<MaterialPurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(material: MaterialPurchaseEntity): Long

    @Update
    suspend fun update(material: MaterialPurchaseEntity)

    @Query("UPDATE materials SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchases WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<ProductPurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE isDeleted = 0 ORDER BY dateEpochMillis ASC, id ASC")
    suspend fun getAll(): List<ProductPurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(purchase: ProductPurchaseEntity): Long

    @Update
    suspend fun update(purchase: ProductPurchaseEntity)

    @Query("UPDATE purchases SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface SewingDao {
    @Query("SELECT * FROM sewing WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<SewingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sewing: SewingEntity): Long

    @Update
    suspend fun update(sewing: SewingEntity)

    @Query("UPDATE sewing SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface ProductionDao {
    @Query("SELECT * FROM production WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<ProductionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(production: ProductionEntity): Long

    @Update
    suspend fun update(production: ProductionEntity)

    @Query("UPDATE production SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface TransferDao {
    @androidx.room.Update
    suspend fun update(item: TransferEntity)

    @Query("SELECT * FROM transfers WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<TransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transfer: TransferEntity): Long

    @Query("UPDATE transfers SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface AdjustmentDao {
    @Query("SELECT * FROM adjustments WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<AdjustmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(adjustment: AdjustmentEntity): Long

    @Query("UPDATE adjustments SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface DebtPaymentDao {
    @androidx.room.Update
    suspend fun update(item: DebtPaymentEntity)

    @Query("SELECT * FROM debt_payments WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<DebtPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: DebtPaymentEntity): Long

    @Query("UPDATE debt_payments SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface ExpenseDao {
    @androidx.room.Update
    suspend fun update(item: ExpenseEntity)

    @Query("SELECT * FROM expenses WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Query("UPDATE expenses SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface WorkerPayDao {
    @androidx.room.Update
    suspend fun update(item: WorkerPayEntity)

    @Query("SELECT * FROM worker_pay WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<WorkerPayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pay: WorkerPayEntity): Long

    @Query("UPDATE worker_pay SET isDeleted = 1, updatedAt = :now, isSynced = 0 WHERE id = :id")
    suspend fun softDelete(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface DailyCashClosingDao {
    @Query("SELECT * FROM daily_cash_closings WHERE isDeleted = 0 ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAll(): Flow<List<DailyCashClosingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(closing: DailyCashClosingEntity): Long

    @Update
    suspend fun update(closing: DailyCashClosingEntity)

    @Query("UPDATE daily_cash_closings SET handedOverToOwner = :handedOver, updatedAt = :now WHERE id = :id")
    suspend fun setHandedOver(id: Long, handedOver: Boolean, now: Long = System.currentTimeMillis())
}
