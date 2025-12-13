// File: ui/resourcedetail/ResourceDetailViewModel.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.resourcedetail

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.firestore.ktx.snapshots
import com.tmuniveristy.smartcampusresourcemanager.data.Resource
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class BookingResult { SUCCESS, FAILURE_LIMIT_REACHED, FAILURE_ALREADY_BOOKED, FAILURE_UNKNOWN }
enum class UserState { CAN_BOOK, IS_BOOKED, ON_WAITLIST, CAN_JOIN_WAITLIST, NOT_AVAILABLE }

class ResourceDetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val resourceId: String = savedStateHandle.get<String>("resourceId")!!

    private val _resource = MutableStateFlow<Resource?>(null)
    val resource: StateFlow<Resource?> = _resource.asStateFlow()

    private val _isUserAdmin = MutableStateFlow(false)
    val isUserAdmin = _isUserAdmin.asStateFlow()

    // This flow checks for any active bookings this user has for THIS specific resource
    private val hasActiveBookingForThisResource: Flow<Boolean> = flow {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            emit(false)
            return@flow
        }
        // Query bookings for this user and this resource
        db.collection("bookings")
            .whereEqualTo("userId", userId)
            .whereEqualTo("resourceId", resourceId)
            .whereEqualTo("status", "active")
            .snapshots()
            .map { it.size() > 0 }
            .collect { emit(it) }
    }

    val userState: StateFlow<UserState> = combine(
        _resource,
        hasActiveBookingForThisResource
    ) { resource, hasBooking ->
        val userId = auth.currentUser?.uid
        if (resource == null) {
            UserState.NOT_AVAILABLE
        } else if (hasBooking) {
            UserState.IS_BOOKED
        } else {
            when {
                resource.isAvailable -> UserState.CAN_BOOK
                resource.waitlist.contains(userId) -> UserState.ON_WAITLIST
                else -> UserState.CAN_JOIN_WAITLIST
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, UserState.NOT_AVAILABLE)


    private val MAX_ACTIVE_BOOKINGS = 2 // Users can have 2 bookings total

    init {
        fetchResourceDetails()
        checkAdminStatus()
    }

    private fun fetchResourceDetails() {
        db.collection("resources").document(resourceId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("DetailViewModel", "Listen failed.", e)
                    _resource.value = null
                    return@addSnapshotListener
                }
                _resource.value = snapshot?.toObject(Resource::class.java)
            }
    }

    private fun checkAdminStatus() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("config").document("user_roles").get()
            .addOnSuccessListener { document ->
                val admins = document.get("admins") as? List<String>
                _isUserAdmin.value = admins?.contains(userId) == true
            }
    }

    fun setResourceAvailability(isAvailable: Boolean, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                db.collection("resources").document(resourceId)
                    .update("isAvailable", isAvailable).await()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Error setting availability", e)
                onComplete(false)
            }
        }
    }

    fun checkRulesAndBookResource(onComplete: (BookingResult) -> Unit) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            onComplete(BookingResult.FAILURE_UNKNOWN)
            return
        }

        viewModelScope.launch {
            try {
                // Run checks in parallel for efficiency
                val activeBookingsTask = db.collection("bookings")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("status", "active")
                    .get()

                val thisResourceBookingTask = db.collection("bookings")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("resourceId", resourceId)
                    .whereEqualTo("status", "active")
                    .limit(1)
                    .get()

                val activeBookings = activeBookingsTask.await()
                val thisResourceBooking = thisResourceBookingTask.await()

                if (activeBookings.size() >= MAX_ACTIVE_BOOKINGS) {
                    onComplete(BookingResult.FAILURE_LIMIT_REACHED)
                    return@launch
                }
                if (!thisResourceBooking.isEmpty) {
                    onComplete(BookingResult.FAILURE_ALREADY_BOOKED)
                    return@launch
                }

                // Proceed with booking
                val newBookingRef = db.collection("bookings").document()
                val bookingData = hashMapOf(
                    "id" to newBookingRef.id,
                    "userId" to userId,
                    "resourceId" to resourceId,
                    "resourceName" to (_resource.value?.name ?: "Unknown"),
                    "bookingTime" to FieldValue.serverTimestamp(),
                    "status" to "active"
                )

                db.runBatch { batch ->
                    batch.set(newBookingRef, bookingData)
                    batch.update(db.collection("resources").document(resourceId), "isAvailable", false)
                }.await()

                onComplete(BookingResult.SUCCESS)

            } catch (e: Exception) {
                Log.e("DetailViewModel", "Error booking resource", e)
                onComplete(BookingResult.FAILURE_UNKNOWN)
            }
        }
    }

    fun joinWaitlist(onComplete: (Boolean) -> Unit) {
        val userId = auth.currentUser?.uid ?: return onComplete(false)
        viewModelScope.launch {
            try {
                db.collection("resources").document(resourceId)
                    .update("waitlist", FieldValue.arrayUnion(userId)).await()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Error joining waitlist", e)
                onComplete(false)
            }
        }
    }

    fun leaveWaitlist(onComplete: (Boolean) -> Unit) {
        val userId = auth.currentUser?.uid ?: return onComplete(false)
        viewModelScope.launch {
            try {
                db.collection("resources").document(resourceId)
                    .update("waitlist", FieldValue.arrayRemove(userId)).await()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("DetailViewModel", "Error leaving waitlist", e)
                onComplete(false)
            }
        }
    }
}