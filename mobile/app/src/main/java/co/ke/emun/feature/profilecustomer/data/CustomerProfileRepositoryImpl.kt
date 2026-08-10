package co.ke.emun.feature.profilecustomer.data

import co.ke.emun.feature.profilecustomer.domain.model.CustomerProfile
import co.ke.emun.feature.profilecustomer.domain.repository.CustomerProfileRepository
import io.github.jan_tennert.supabase.SupabaseClient
import io.github.jan_tennert.supabase.auth.auth
import io.github.jan_tennert.supabase.postgrest.postgrest
import io.github.jan_tennert.supabase.postgrest.query.Columns
import javax.inject.Inject
import javax.inject.Singleton

// See feature/auth/data/AuthRepositoryImpl.kt's header note: verify this
// Postgrest query-builder syntax against the supabase-kt version actually
// resolved by gradle/libs.versions.toml.
@Singleton
class CustomerProfileRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : CustomerProfileRepository {

    override suspend fun getOwnProfile(): Result<CustomerProfile> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")

        val dto = supabase.postgrest.from("users")
            .select(
                columns = Columns.raw(
                    "id, full_name, avatar_url, phone_number, customer_profiles(default_address_text, default_lat, default_lng)",
                ),
            ) {
                filter { eq("id", userId) }
            }
            .decodeSingle<UserWithCustomerProfileDto>()

        CustomerProfile(
            userId = dto.id,
            fullName = dto.fullName,
            avatarUrl = dto.avatarUrl,
            phoneNumber = dto.phoneNumber,
            defaultAddressText = dto.customerProfile?.defaultAddressText,
            defaultLat = dto.customerProfile?.defaultLat,
            defaultLng = dto.customerProfile?.defaultLng,
        )
    }

    override suspend fun updateDefaultAddress(addressText: String, lat: Double?, lng: Double?): Result<Unit> =
        runCatching {
            val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
            supabase.postgrest.from("customer_profiles").upsert(
                UpsertCustomerProfileDto(
                    userId = userId,
                    defaultAddressText = addressText,
                    defaultLat = lat,
                    defaultLng = lng,
                ),
            )
        }
}
