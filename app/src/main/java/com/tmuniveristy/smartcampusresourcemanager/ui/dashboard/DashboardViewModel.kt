// File: ui/dashboard/DashboardViewModel.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.dashboard

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.firestore.snapshots
import com.google.firebase.ktx.Firebase
import com.tmuniveristy.smartcampusresourcemanager.data.Booking
import com.tmuniveristy.smartcampusresourcemanager.data.Resource
import com.tmuniveristy.smartcampusresourcemanager.data.ResourceWithOccupancy
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.*

enum class SortOption { AVAILABILITY, CAPACITY, NAME }

class DashboardViewModel : ViewModel() {

    private val db = Firebase.firestore
    private val auth = Firebase.auth

    // --- NEW: State to track if the current user is an admin ---
    private val _isUserAdmin = MutableStateFlow(false)
    val isUserAdmin = _isUserAdmin.asStateFlow()

    // (All other state flows remain the same)
    private val allResourcesFlow: Flow<List<Resource>> = db.collection("resources").snapshots().map { it.toObjects(Resource::class.java) }
    private val activeBookingsFlow: Flow<List<Booking>> = db.collection("bookings").whereEqualTo("status", "active").snapshots().map { it.toObjects(Booking::class.java) }
    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex = _selectedTabIndex.asStateFlow()
    private val _isFilterSheetVisible = MutableStateFlow(false)
    val isFilterSheetVisible = _isFilterSheetVisible.asStateFlow()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()
    private val _selectedResourceTypes = MutableStateFlow<Set<String>>(emptySet())
    val selectedResourceTypes = _selectedResourceTypes.asStateFlow()
    private val _sortOption = MutableStateFlow(SortOption.AVAILABILITY)
    val sortOption = _sortOption.asStateFlow()

    private val resourcesWithOccupancyFlow: Flow<List<ResourceWithOccupancy>> = combine(allResourcesFlow, activeBookingsFlow) { resources, bookings ->
        val bookingsByResourceId = bookings.groupBy { it.resourceId }
        resources.map { resource -> ResourceWithOccupancy(resource = resource, currentBookingCount = bookingsByResourceId[resource.id]?.size ?: 0) }
    }

    val visibleResources: StateFlow<List<ResourceWithOccupancy>> = combine(resourcesWithOccupancyFlow, _selectedTabIndex, _searchQuery, _selectedResourceTypes, _sortOption) { resources, tabIndex, query, types, sort ->
        val filteredByTab = when (tabIndex) {
            0 -> resources.filter { it.hasAvailability }
            1 -> resources.filter { !it.hasAvailability }
            else -> emptyList()
        }
        val filteredBySearchAndType = filteredByTab.filter { rwo ->
            val matchesSearch = query.isBlank() || rwo.resource.name.contains(query, ignoreCase = true)
            val matchesType = types.isEmpty() || types.contains(rwo.resource.type)
            matchesSearch && matchesType
        }
        when (sort) {
            SortOption.AVAILABILITY -> filteredBySearchAndType.sortedByDescending { it.spotsLeft }
            SortOption.CAPACITY -> filteredBySearchAndType.sortedByDescending { it.resource.capacity }
            SortOption.NAME -> filteredBySearchAndType.sortedBy { it.resource.name }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val availableResourceTypes = allResourcesFlow.map { it.map { res -> res.type }.distinct().sorted() }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val nextBooking: StateFlow<Booking?> = activeBookingsFlow.map { it.filter { b -> b.userId == auth.currentUser?.uid }.minByOrNull { b -> b.bookingTime ?: Date() } }.stateIn(viewModelScope, SharingStarted.Lazily, null)
    val popularResources: StateFlow<List<ResourceWithOccupancy>> = resourcesWithOccupancyFlow.map { it.sortedByDescending { rwo -> rwo.resource.waitlist.size }.take(5) }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        checkAdminStatus() // Check admin status when ViewModel is created
    }

    // --- NEW: Function to check admin status ---
    private fun checkAdminStatus() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            _isUserAdmin.value = false
            return
        }

        db.collection("config").document("user_roles").get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val admins = document.get("admins") as? List<String>
                    _isUserAdmin.value = admins?.contains(userId) == true
                    Log.d("DashboardViewModel", "Admin check complete. Is admin: ${_isUserAdmin.value}")
                } else {
                    _isUserAdmin.value = false
                }
            }
            .addOnFailureListener {
                _isUserAdmin.value = false
                Log.e("DashboardViewModel", "Failed to fetch admin roles", it)
            }
    }

    // All other functions remain the same
    fun selectTab(index: Int) { _selectedTabIndex.value = index }
    fun showFilterSheet() { _isFilterSheetVisible.value = true }
    fun hideFilterSheet() { _isFilterSheetVisible.value = false }
    fun onSearchQueryChange(query: String) { _searchQuery.value = query }
    fun onResourceTypeSelectionChange(type: String, isSelected: Boolean) {
        val currentSelection = _selectedResourceTypes.value.toMutableSet()
        if (isSelected) currentSelection.add(type) else currentSelection.remove(type)
        _selectedResourceTypes.value = currentSelection
    }
    fun onSortOptionChange(sortOption: SortOption) { _sortOption.value = sortOption }
}