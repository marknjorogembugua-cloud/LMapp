package co.ke.emun.app.navigation

/** Routes inside the post-auth bottom-nav graph. Bottom-tab roots first,
 * then deep-link/detail routes pushed on top of whichever tab triggered
 * them (all live in one NavHost — see MainScaffold.kt). */
object MainDestinations {
    const val HOME = "home"
    const val SEARCH = "search"
    const val BOOKINGS = "bookings"
    const val CHAT_LIST = "chat_list"
    const val PROFILE = "profile"

    const val WORKER_DETAIL = "worker_detail/{workerId}"
    const val BOOKING_CREATE = "booking_create/{workerId}"
    const val BOOKING_DETAIL = "booking_detail/{bookingId}"
    const val CHAT_THREAD = "chat_thread/{conversationId}"
    const val MAP = "map"
    const val FAVORITES = "favorites"
    const val WORKER_ONBOARDING = "worker_onboarding"
    const val EDIT_WORKER_PROFILE = "edit_worker_profile"
    const val EDIT_CUSTOMER_PROFILE = "edit_customer_profile"
    const val NOTIFICATIONS = "notifications"
    const val SUBMIT_REVIEW = "submit_review/{bookingId}"
    const val PAYMENT = "payment/{bookingId}"

    fun workerDetail(workerId: String) = "worker_detail/$workerId"
    fun bookingCreate(workerId: String) = "booking_create/$workerId"
    fun bookingDetail(bookingId: String) = "booking_detail/$bookingId"
    fun chatThread(conversationId: String) = "chat_thread/$conversationId"
    fun submitReview(bookingId: String) = "submit_review/$bookingId"
    fun payment(bookingId: String) = "payment/$bookingId"
}
