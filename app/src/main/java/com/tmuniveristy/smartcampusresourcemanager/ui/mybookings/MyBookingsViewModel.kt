// File: ui/mybookings/MyBookingsViewModel.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.mybookings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.FieldValue
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import com.tmuniveristy.smartcampusresourcemanager.data.Resource
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// NEW: A data class to combine booking and some resource details for the UI
data class MyBooking(
    val booking: Booking,
    val imageUrl: String,
    val resourceType: String
)

class MyBookingsViewModel : ViewModel() {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    val userId = auth.currentUser?.uid

    private val _myBookings = MutableStateFlow<List<MyBooking>>(emptyList())
    val myBookings = _myBookings.asStateFlow()

    // NEW: A state flow to hold the resources the user is on the waitlist for
    private val _waitlistedResources = MutableStateFlow<List<Resource>>(emptyList())
    val waitlistedResources = _waitlistedResources.asStateFlow()

    init {
        if (userId != null) {
            fetchUserBookings(userId)
            fetchWaitlistedResources(userId)
        }
    }

    private fun fetchUserBookings(userId: String) {
        viewModelScope.launch {
            try {
                // Get all resource details first to avoid querying inside the loop
                val resourcesSnapshot = db.collection("resources").get().await()
                val resourcesMap = resourcesSnapshot.toObjects(Resource::class.java).associateBy { it.id }

                // Listen for changes to the user's active bookings
                db.collection("bookings")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("status", "active")
                    .addSnapshotListener { snapshots, e ->
                        if (e != null) {
                            Log.w("MyBookingsViewModel", "Listen failed.", e)
                            return@addSnapshotListener
                        }
                        val bookings = snapshots?.toObjects(Booking::class.java) ?: emptyList()
                        // Combine booking with resource details
                        _myBookings.value = bookings.mapNotNull { booking ->
                            resourcesMap[booking.resourceId]?.let { resource ->
                                MyBooking(
                                    booking = booking,
                                    imageUrl = resource.imageUrl,
                                    resourceType = resource.type
                                )
                            }
                        }
                    }
            } catch (e: Exception) {
                Log.e("MyBookingsViewModel", "Error fetching user bookings", e)
            }
        }
    }

    private fun fetchWaitlistedResources(userId: String) {
        db.collection("resources")
            .whereArrayContains("waitlist", userId)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("MyBookingsViewModel", "Listen for waitlist failed.", e)
                    return@addSnapshotListener
                }
                _waitlistedResources.value = snapshots?.toObjects(Resource::class.java) ?: emptyList()
            }
    }

    fun cancelBooking(bookingId: String, resourceId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                db.runTransaction { transaction ->
                    val resourceRef = db.collection("resources").document(resourceId)
                    val resource = transaction.get(resourceRef).toObject(Resource::class.java)
                        ?: throw IllegalStateException("Resource not found")

                    // Mark the booking as "cancelled"
                    val bookingRef = db.collection("bookings").document(bookingId)
                    transaction.update(bookingRef, "status", "cancelled")

                    // If waitlist is empty, make resource available. Otherwise, notify the next user.
                    if (resource.waitlist.isEmpty()) {
                        transaction.update(resourceRef, "isAvailable", true)
                    } else {
                        val nextUserId = resource.waitlist.first()
                        val newWaitlist = resource.waitlist.drop(1)

                        // TODO: Implement a proper notification system (e.g., Cloud Functions, Push Notifications)
                        // For now, we'll just log it.
                        Log.d("MyBookingsViewModel", "Notifying user $nextUserId that resource $resourceId is available.")

                        // Create a new booking for the next user in the waitlist
                        val newBookingRef = db.collection("bookings").document()
                        val newBooking = Booking(
                            bookingDocumentId = newBookingRef.id,
                            userId = nextUserId,
                            resourceId = resourceId,
                            resourceName = resource.name,
                            status = "active" // This booking is now active
                        )
                        transaction.set(newBookingRef, newBooking)

                        // Update the resource's availability and waitlist
                        transaction.update(resourceRef, "isAvailable", false) // It's immediately booked by the next user
                        transaction.update(resourceRef, "waitlist", newWaitlist)
                    }
                    null // Return null from the transaction
                }.await()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("MyBookingsViewModel", "Error cancelling booking", e)
                onComplete(false)
            }
        }
    }

    fun leaveWaitlist(resourceId: String, onComplete: (Boolean) -> Unit) {
        val userId = auth.currentUser?.uid ?: return onComplete(false)
        viewModelScope.launch {
            try {
                val resourceRef = db.collection("resources").document(resourceId)
                resourceRef.update("waitlist", FieldValue.arrayRemove(userId)).await()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("MyBookingsViewModel", "Error leaving waitlist", e)
                onComplete(false)
            }
        }
    }
}