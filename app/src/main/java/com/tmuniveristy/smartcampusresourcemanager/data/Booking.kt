// File: data/Booking.kt
package com.tmuniveristy.smartcampusresourcemanager.data

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Booking(
    @DocumentId val bookingDocumentId: String = "",
    val userId: String = "",
    val resourceId: String = "",
    val resourceName: String = "",
    val status: String = "pending", // e.g., "pending", "approved", "rejected", "cancelled", "completed"
    @ServerTimestamp val bookingTime: Date? = null,

    // NEW: Fields to support booking requests and admin actions
    val requestedStartTime: Date? = null,
    val requestedEndTime: Date? = null,
    val approvalStatus: String = "pending", // e.g., "pending", "approved", "rejected"
    val adminNotes: String = "",

    // NEW: For easier display in admin panel without extra lookups
    val userEmail: String = ""
)