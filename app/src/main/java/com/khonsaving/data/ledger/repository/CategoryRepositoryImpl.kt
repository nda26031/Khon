package com.khonsaving.data.ledger.repository

import androidx.room.withTransaction
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.asResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.categoryNameKey
import com.khonsaving.data.ledger.datasource.local.newCategory
import com.khonsaving.data.ledger.datasource.local.seedDefaultCategories
import com.khonsaving.data.ledger.datasource.local.validCategoryName
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.CategoryRepository
import com.khonsaving.domain.ledger.repository.CategoryResult
import com.khonsaving.domain.ledger.repository.ManagedCategory
import com.khonsaving.domain.ledger.repository.fallbackCategoryId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class CategoryRepositoryImpl(
    private val database: LedgerDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : CategoryRepository {
    private val dao = database.ledgerDao()

    // Tạo danh mục mặc định trước khi đọc, để máy chưa từng mở màn Ghi khoản vẫn có đủ danh sách.
    override val categories: Flow<AppResult<List<ManagedCategory>>> = flow {
        database.seedDefaultCategories(clock())
        emitAll(dao.managedCategories())
    }.map { rows ->
        rows.map { row ->
            val category = row.category
            ManagedCategory(
                category.id, EntryKind.valueOf(category.kind), category.name, category.iconKey, category.colorKey,
                hidden = category.hiddenAt != null, transactionCount = row.transactionCount, used = row.used,
            )
        }
    }.asResult()

    override suspend fun add(kind: EntryKind, name: String): AppResult<CategoryResult> = safeCall {
        database.withTransaction {
            database.seedDefaultCategories(clock())
            val valid = validCategoryName(name) ?: return@withTransaction CategoryResult.InvalidName
            // Tên trùng tính cả danh mục đang ẩn, vì chỉ mục duy nhất theo (loại, tên) vẫn áp dụng.
            if (dao.categoryByName(kind.name, categoryNameKey(valid)) != null) return@withTransaction CategoryResult.Duplicate
            dao.insertCategory(newCategory(kind, valid, clock()))
            CategoryResult.Done
        }
    }

    override suspend fun rename(id: String, name: String): AppResult<CategoryResult> = safeCall {
        database.withTransaction {
            val category = dao.category(id) ?: return@withTransaction CategoryResult.NotFound
            val valid = validCategoryName(name) ?: return@withTransaction CategoryResult.InvalidName
            val key = categoryNameKey(valid)
            val sameName = dao.categoryByName(category.kind, key)
            if (sameName != null && sameName.id != id) return@withTransaction CategoryResult.Duplicate
            // Chỉ đổi tên và khoá tên; id không đổi nên các khoản đã ghi vẫn giữ nguyên liên kết.
            dao.renameCategory(id, valid, key, clock())
            CategoryResult.Done
        }
    }

    override suspend fun setHidden(id: String, hidden: Boolean): AppResult<CategoryResult> = safeCall {
        database.withTransaction {
            val category = dao.category(id) ?: return@withTransaction CategoryResult.NotFound
            if (hidden && id == EntryKind.valueOf(category.kind).fallbackCategoryId()) {
                return@withTransaction CategoryResult.Protected
            }
            val now = clock()
            dao.setCategoryHidden(id, if (hidden) now else null, now)
            CategoryResult.Done
        }
    }

    override suspend fun delete(id: String): AppResult<CategoryResult> = safeCall {
        database.withTransaction {
            val category = dao.category(id) ?: return@withTransaction CategoryResult.NotFound
            if (id == EntryKind.valueOf(category.kind).fallbackCategoryId()) return@withTransaction CategoryResult.Protected
            if (dao.deleteUnusedCategory(id) == 0) CategoryResult.InUse else CategoryResult.Done
        }
    }
}
