// File: ui/admin/AdminViewModel.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import com.tmuniveristy.smartcampusresourcemanager.data.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Date

data class AppUser(val uid: String, val email: String?)

class AdminViewModel : ViewModel() {
    private val db = Firebase.firestore
    private val auth = Firebase.auth

    private val _allResources = MutableStateFlow<List<Resource>>(emptyList())
    val allResources = _allResources.asStateFlow()

    private val _allUsers = MutableStateFlow<List<AppUser>>(emptyList())
    val allUsers = _allUsers.asStateFlow()

    private val _allActiveBookings = MutableStateFlow<List<Booking>>(emptyList())
    val allActiveBookings = _allActiveBookings.asStateFlow()

    // NEW: State to hold the specific resource being edited
    private val _selectedResource = MutableStateFlow<Resource?>(null)
    val selectedResource = _selectedResource.asStateFlow()

    // NEW: State for selected booking in AdminBookingDetailScreen
    private val _selectedBooking = MutableStateFlow<Booking?>(null)
    val selectedBooking = _selectedBooking.asStateFlow()

    // NEW: Loading state for async operations
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    // NEW: State for admin notifications/counts
    private val _pendingBookingsCount = MutableStateFlow(0)
    val pendingBookingsCount = _pendingBookingsCount.asStateFlow()

    private val _newUsersCount = MutableStateFlow(0)
    val newUsersCount = _newUsersCount.asStateFlow()

    init {
        fetchAllResources()
        fetchAllUsers()
        fetchAllActiveBookings()
    }

    // --- Resource Management Functions ---

    // NEW: Function to fetch a single resource by its ID
    fun getResourceById(resourceId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val document = db.collection("resources").document(resourceId).get().await()
                _selectedResource.value = document.toObject(Resource::class.java)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error fetching resource by ID", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // NEW: Function to clear the selection when the user leaves the screen or adds a new item
    fun clearSelectedResource() {
        _selectedResource.value = null
    }

    fun addOrUpdateResource(resource: Resource, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val docRef = if (resource.id.isEmpty()) {
                    db.collection("resources").document()
                } else {
                    db.collection("resources").document(resource.id)
                }
                docRef.set(resource.copy(id = docRef.id)).await()
                Log.d("AdminViewModel", "Resource ${docRef.id} saved.")
                onComplete(true)
                fetchAllResources()
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error saving resource", e)
                onComplete(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteResource(resourceId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val bookingsToDelete = db.collection("bookings").whereEqualTo("resourceId", resourceId).get().await()
                db.runBatch { batch ->
                    bookingsToDelete.documents.forEach { batch.delete(it.reference) }
                    batch.delete(db.collection("resources").document(resourceId))
                }.await()

                Log.d("AdminViewModel", "Resource $resourceId and its bookings deleted.")
                onComplete(true)
                fetchAllResources()
                fetchAllActiveBookings() // Refresh bookings as well
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error deleting resource", e)
                onComplete(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- Booking Management Functions ---

    fun fetchBookingById(bookingId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val document = db.collection("bookings").document(bookingId).get().await()
                _selectedBooking.value = document.toObject(Booking::class.java)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error fetching booking by ID", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateBookingApprovalStatus(bookingId: String, newStatus: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("bookings").document(bookingId)
                    .update("approvalStatus", newStatus).await()
                // Refresh the booking details to reflect the change
                fetchBookingById(bookingId)
                fetchAllActiveBookings()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error updating approval status", e)
                onComplete(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun rescheduleBooking(bookingId: String, newStartTime: Date, newEndTime: Date, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("bookings").document(bookingId)
                    .update(
                        mapOf(
                            "requestedStartTime" to newStartTime,
                            "requestedEndTime" to newEndTime,
                            "approvalStatus" to "pending" // Rescheduling typically requires re-approval
                        )
                    ).await()
                fetchBookingById(bookingId)
                fetchAllActiveBookings()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error rescheduling booking", e)
                onComplete(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteBooking(bookingId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("bookings").document(bookingId).delete().await()
                Log.d("AdminViewModel", "Booking $bookingId deleted.")
                onComplete(true)
                _selectedBooking.value = null // Clear selected booking after deletion
                fetchAllActiveBookings()
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error deleting booking", e)
                onComplete(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- Fetch All Data Listeners ---

        private fun fetchAllActiveBookings() {

            db.collection("bookings")

                .addSnapshotListener { snapshots, e ->

                    if (e != null) {

                        Log.w("AdminViewModel", "Listen for all bookings failed.", e)

                        return@addSnapshotListener

                    }

                    val allBookings = snapshots?.toObjects(Booking::class.java) ?: emptyList()

                    _allActiveBookings.value = allBookings

                    _pendingBookingsCount.value = allBookings.count { it.approvalStatus == "pending" }

                }

        }

    

        private fun fetchAllResources() {

            db.collection("resources")

                .orderBy("name") // Keep the list sorted alphabetically

                .addSnapshotListener { snapshots, e ->

                    if (e != null) {

                        Log.e("AdminViewModel", "Listen for all resources failed.", e)

                        return@addSnapshotListener

                    }

                    if (snapshots != null) {

                        val resources = snapshots.toObjects(Resource::class.java)

                        _allResources.value = resources

                        Log.d("AdminViewModel", "Fetched ${resources.size} resources.")

                        if (resources.isEmpty()) {

                            Log.d("AdminViewModel", "No resources found in Firestore.")

                        } else {

                            resources.forEach { Log.d("AdminViewModel", "Resource: ${it.name}") }

                        }

                    } else {

                        Log.d("AdminViewModel", "Snapshots is null, no resources found.")

                    }

                }

        }

    

            private fun fetchAllUsers() {

    

                viewModelScope.launch {

    

                    try {

    

                        // Fetch users from Firebase Authentication

    

                        // NOTE: Firebase Auth Admin SDK (server-side) is required to list all users.

    

                        // The client-side SDK only gives access to the current user.

    

                        // This client-side fetch is a placeholder.

    

                        val currentUser = auth.currentUser

    

                        if (currentUser != null) {

    

                            val userList = mutableListOf<AppUser>()

    

                            // Add current user as a sample. In a real app, you'd fetch all users from a backend service.

    

                            userList.add(AppUser(uid = currentUser.uid, email = currentUser.email))

    

                            _allUsers.value = userList

    

                        }

    

        

    

                        // TODO: Implement actual new user count logic. This typically requires:

    

                        // 1. Storing user creation timestamps in a Firestore 'users' collection (e.g., via Cloud Function on user creation).

    

                        // 2. Querying that 'users' collection for users created within a specific timeframe (e.g., last 24 hours).

    

                        _newUsersCount.value = 0 // Placeholder value for now.

    

                    } catch (e: Exception) {

    

                        Log.e("AdminViewModel", "Error fetching users", e)

    

                    }

    

                }

    

            }
}