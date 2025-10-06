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

    init {
        fetchAllResources()
        fetchAllUsers()
        fetchAllActiveBookings()
    }

    // NEW: Function to fetch a single resource by its ID
    fun getResourceById(resourceId: String) {
        if (resourceId == "new") {
            _selectedResource.value = Resource() // Start with a blank resource for adding
            return
        }
        viewModelScope.launch {
            try {
                val document = db.collection("resources").document(resourceId).get().await()
                _selectedResource.value = document.toObject(Resource::class.java)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error fetching resource by ID", e)
            }
        }
    }

    // NEW: Function to clear the selection when the user leaves the screen
    fun clearSelectedResource() {
        _selectedResource.value = null
    }

    fun addOrUpdateResource(resource: Resource, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                // If the ID is "new" or empty, create a new document reference
                val docRef = if (resource.id.isNotEmpty() && resource.id != "new") {
                    db.collection("resources").document(resource.id)
                } else {
                    db.collection("resources").document()
                }
                // Use the docRef's ID to ensure consistency before setting
                docRef.set(resource.copy(id = docRef.id)).await()
                Log.d("AdminViewModel", "Resource ${docRef.id} saved.")
                onComplete(true)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error saving resource", e)
                onComplete(false)
            }
        }
    }

    fun deleteResource(resourceId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                db.collection("resources").document(resourceId).delete().await()
                onComplete(true)
            } catch (e: Exception) {
                Log.e("AdminViewModel", "Error deleting resource", e)
                onComplete(false)
            }
        }
    }

    private fun fetchAllActiveBookings() {
        db.collection("bookings").whereEqualTo("status", "active").addSnapshotListener { snapshots, e ->
            if (e != null) { Log.w("AdminViewModel", "Listen for all bookings failed.", e); return@addSnapshotListener }
            _allActiveBookings.value = snapshots?.toObjects(Booking::class.java) ?: emptyList()
        }
    }

    private fun fetchAllResources() {
        db.collection("resources").addSnapshotListener { snapshots, e ->
            if (e != null) { Log.w("AdminViewModel", "Listen for all resources failed.", e); return@addSnapshotListener }
            _allResources.value = snapshots?.toObjects(Resource::class.java) ?: emptyList()
        }
    }

    private fun fetchAllUsers() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            _allUsers.value = listOf(AppUser(uid = currentUser.uid, email = currentUser.email))
        }
    }
}