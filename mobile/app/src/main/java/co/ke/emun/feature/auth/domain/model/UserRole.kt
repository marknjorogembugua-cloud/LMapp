package co.ke.emun.feature.auth.domain.model

/** Mirrors the Firestore `users.role` field values (customer/worker/admin). */
enum class UserRole {
    CUSTOMER,
    WORKER,
    ADMIN;

    /** Value stored in the Firestore `users/{uid}.role` field. */
    val wireValue: String get() = name.lowercase()

    companion object {
        fun fromWireValue(value: String): UserRole =
            entries.firstOrNull { it.wireValue == value } ?: CUSTOMER
    }
}
