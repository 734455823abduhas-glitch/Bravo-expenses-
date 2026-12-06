package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY name COLLATE NOCASE ASC, id DESC")
    fun getAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("UPDATE transactions SET partyName = :newName WHERE accountId = :accountId")
    suspend fun updateLinkedTransactionsPartyName(accountId: Long, newName: String)

    @Query("DELETE FROM transactions WHERE accountId = :accountId")
    suspend fun deleteLinkedTransactions(accountId: Long)

    @Transaction
    suspend fun updateAccountAndSyncTransactions(account: AccountEntity) {
        update(account)
        updateLinkedTransactionsPartyName(account.id, account.name)
    }

    @Transaction
    suspend fun deleteAccountWithOption(account: AccountEntity, deleteLinked: Boolean) {
        if (deleteLinked) {
            deleteLinkedTransactions(account.id)
        }
        delete(account)
    }
}
