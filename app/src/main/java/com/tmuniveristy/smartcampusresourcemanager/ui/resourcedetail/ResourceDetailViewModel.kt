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
import com.tmuniveristy.smartcampusresourcemanager.data.Resource
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class BookingResult { SUCCESS, FAILURE_LIMIT_REACHED, FAILURE_UNKNOWN }
enum class UserState { CAN_BOOK, IS_BOOKED, ON_WAITLIST, CAN_JOIN_WAITLIST }

class ResourceDetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val resourceId: String = savedStateHandle.get<String>("resourceId")!!

    private val _resource = MutableStateFlow<Resource?>(null)
    val resource: StateFlow<Resource?> = _resource.asStateFlow()

    // NEW: State to track if the current user is an admin
    private val _isUserAdmin = MutableStateFlow(false)
    val isUserAdmin = _isUserAdmin.asStateFlow()

    val userState: StateFlow<UserState> = _resource.map { resource ->
        val userId = auth.currentUser?.uid
        if (resource == null) {
            UserState.IS_BOOKED
        } else {
            when {
                resource.isAvailable -> UserState.CAN_BOOK
                resource.waitlist.contains(userId) -> UserState.ON_WAITLIST
                else -> UserState.CAN_JOIN_WAITLIST
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, UserState.IS_BOOKED)

    private val MAX_ACTIVE_BOOKINGS = 2

    init {
        fetchResourceDetails()
        checkAdminStatus() // Check admin status when the screen is opened
    }

    private fun fetchResourceDetails() {
        db.collection("resources").document(resourceId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("DetailViewModel", "Listen failed.", e)
                    _resource.value = null
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    _resource.value = snapshot.toObject(Resource::class.java)
                } else {
                    _resource.value = null
                }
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

    // NEW: Function for admins to block or unblock a resource
    fun setResourceAvailability(isAvailable: Boolean, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                db.collection("resources").document(resourceId)
                    .update("isAvailable", isAvailable)
                    .await()
                Log.d("DetailViewModel", "Admin set availability for $resourceId to $isAvailable")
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
                val activeBookings = db.collection("bookings")
                    .whereEqualTo("userId", userId)
                    .whereEqualTo("status", "active")
                    .get().await()
                if (activeBookings.size() >= MAX_ACTIVE_BOOKINGS) {
                    onComplete(BookingResult.FAILURE_LIMIT_REACHED)
                    return@launch
                }
                val bookingData = hashMapOf(
                    "userId" to userId, "resourceId" to resourceId,
                    "resourceName" to (_resource.value?.name ?: "Unknown"),
                    "bookingTime" to FieldValue.serverTimestamp(), "status" to "active"
                )
                db.collection("bookings").add(bookingData).await()
                db.collection("resources").document(resourceId).update("isAvailable", false).await()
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
}