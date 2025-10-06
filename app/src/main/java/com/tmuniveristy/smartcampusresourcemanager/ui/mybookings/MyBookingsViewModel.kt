// File: ui/mybookings/MyBookingsViewModel.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.mybookings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MyBookingsViewModel : ViewModel() {
    private val db = Firebase.firestore
    private val auth = Firebase.auth

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings = _bookings.asStateFlow()

    init {
        fetchUserBookings()
    }

    private fun fetchUserBookings() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("bookings")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "active") // Only show active bookings
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("MyBookingsViewModel", "Listen failed.", e)
                    return@addSnapshotListener
                }
                _bookings.value = snapshots?.toObjects(Booking::class.java) ?: emptyList()
            }
    }

    fun cancelBooking(booking: Booking, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                // Use a batch write to perform both operations atomically (all or nothing)
                db.runBatch { batch ->
                    // 1. Mark the booking as "cancelled" instead of deleting it
                    val bookingRef = db.collection("bookings").document(booking.id)
                    batch.update(bookingRef, "status", "cancelled")

                    // 2. Make the corresponding resource available again
                    val resourceRef = db.collection("resources").document(booking.resourceId)
                    batch.update(resourceRef, "isAvailable", true)
                }.await()

                Log.d("MyBookingsViewModel", "Booking ${booking.id} cancelled successfully.")
                onComplete(true)
            } catch (e: Exception) {
                Log.e("MyBookingsViewModel", "Error cancelling booking", e)
                onComplete(false)
            }
        }
    }
}