package co.ke.emun.feature.auth.domain.model

/** Mirrors the Postgres `user_role` enum — see backend/supabase/migrations/0001_extensions_and_enums.sql. */
enum class UserRole {
    CUSTOMER,
    WORKER,
    ADMIN;

    /** Value stored in `public.users.role` / passed as signup metadata. */
    val wireValue: String get() = name.lowercase()

    companion object {
        fun fromWireValue(value: String): UserRole =
            entries.firstOrNull { it.wireValue == value } ?: CUSTOMER
    }
}
