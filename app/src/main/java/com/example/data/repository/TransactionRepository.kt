package com.example.data.repository

import com.example.data.local.AccountDao
import com.example.data.local.AccountEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow

class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao
) {
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val allAccounts: Flow<List<AccountEntity>> = accountDao.getAllAccounts()

    suspend fun getById(id: Long): TransactionEntity? = transactionDao.getTransactionById(id)

    suspend fun insert(transaction: TransactionEntity): Long = transactionDao.insert(transaction)

    suspend fun update(transaction: TransactionEntity) = transactionDao.update(transaction)

    suspend fun delete(transaction: TransactionEntity) = transactionDao.delete(transaction)

    suspend fun deleteById(id: Long) = transactionDao.deleteById(id)

    suspend fun insertAccount(account: AccountEntity): Long = accountDao.insert(account)

    suspend fun updateAccountAndSync(account: AccountEntity) =
        accountDao.updateAccountAndSyncTransactions(account)

    suspend fun deleteAccount(account: AccountEntity, deleteLinkedTransactions: Boolean) =
        accountDao.deleteAccountWithOption(account, deleteLinkedTransactions)
}
