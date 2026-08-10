package co.ke.emun.core.storage.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Local cache mirror of `public.categories` — see docs/DATABASE_SCHEMA.md. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val iconUrl: String?,
    val sortOrder: Int,
)
