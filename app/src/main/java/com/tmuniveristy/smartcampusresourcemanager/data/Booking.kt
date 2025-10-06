// File: data/Booking.kt
package com.tmuniveristy.smartcampusresourcemanager.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val resourceId: String = "",
    val resourceName: String = "",
    val status: String = "", // e.g., "active", "cancelled", "completed"
    @ServerTimestamp val bookingTime: Date? = null
)