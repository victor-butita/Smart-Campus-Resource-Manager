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
import java.util.*

// UPDATED: Added more sorting options
enum class SortOption {
    AVAILABILITY,
    CAPACITY,
    NAME_ASC,
    NAME_DESC
}

class DashboardViewModel : ViewModel() {

    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val userId = auth.currentUser?.uid

    // --- State to track if the current user is an admin ---
    private val _isUserAdmin = MutableStateFlow(false)
    val isUserAdmin = _isUserAdmin.asStateFlow()

    // --- State for the UI ---
    private val _allResources = MutableStateFlow<List<Resource>>(emptyList())
    private val _allBookings = MutableStateFlow<List<Booking>>(emptyList()) // Renamed from _activeBookings to fetch all statuses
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

    // NEW: Count of pending/unapproved bookings for the current user
    private val _userPendingApprovalBookingsCount = MutableStateFlow(0)
    val userPendingApprovalBookingsCount = _userPendingApprovalBookingsCount.asStateFlow()

    // --- Combined and Processed State for the UI ---

    // --- Combined and Processed State for the UI ---

    // Combines resources and bookings to calculate real-time occupancy
    private val resourcesWithOccupancy: Flow<List<ResourceWithOccupancy>> =
        combine(_allResources, _allBookings) { resources, bookings ->
            // Only consider approved/active bookings for occupancy calculation
            val bookingsByResourceId = bookings.filter { it.status == "active" && it.approvalStatus == "approved" }
                .groupBy { it.resourceId }
            resources.map { resource ->
                ResourceWithOccupancy(
                    resource = resource,
                    currentBookingCount = bookingsByResourceId[resource.id]?.size ?: 0
                )
            }
        }

    // The final list of resources to be displayed, after filtering and sorting
    val visibleResources: StateFlow<List<ResourceWithOccupancy>> = combine(
        resourcesWithOccupancy,
        _selectedTabIndex,
        _searchQuery,
        _selectedResourceTypes,
        _sortOption
    ) { resources, tabIndex, query, types, sort ->
        // 1. Filter by tab (Available/Booked)
        val filteredByTab = when (tabIndex) {
            0 -> resources.filter { it.hasAvailability }
            1 -> resources.filter { !it.hasAvailability }
            else -> emptyList()
        }
        // 2. Filter by search query and selected resource types
        val filteredBySearchAndType = filteredByTab.filter { rwo ->
            val matchesSearch = query.isBlank() ||
                    rwo.resource.name.contains(query, ignoreCase = true) ||
                    rwo.resource.tags.any { it.contains(query, ignoreCase = true) }
            val matchesType = types.isEmpty() || types.contains(rwo.resource.type)
            matchesSearch && matchesType
        }
        // 3. Apply sorting
        when (sort) {
            SortOption.AVAILABILITY -> filteredBySearchAndType.sortedByDescending { it.spotsLeft }
            SortOption.CAPACITY -> filteredBySearchAndType.sortedByDescending { it.resource.capacity }
            SortOption.NAME_ASC -> filteredBySearchAndType.sortedBy { it.resource.name }
            SortOption.NAME_DESC -> filteredBySearchAndType.sortedByDescending { it.resource.name }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Extracts unique resource types for the filter panel
    val availableResourceTypes = _allResources.map {
        it.map { res -> res.type }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Finds the user's next upcoming booking
    val nextBooking: StateFlow<Booking?> = _allBookings.map { bookings ->
        bookings.filter {
            it.userId == userId &&
            it.status == "active" &&
            it.approvalStatus == "approved" &&
            (it.requestedStartTime ?: Date(Long.MAX_VALUE)).after(Date()) // Only future bookings
        }
            .minByOrNull { it.requestedStartTime ?: Date(Long.MAX_VALUE) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    // Determines the most popular resources based on waitlist size
    val popularResources: StateFlow<List<ResourceWithOccupancy>> = resourcesWithOccupancy.map {
        it.filter { rwo -> rwo.resource.waitlist.isNotEmpty() }
            .sortedByDescending { rwo -> rwo.resource.waitlist.size }
            .take(5)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        checkAdminStatus()
        fetchAllResources()
        fetchAllBookings() // Call the renamed function
    }

    private fun fetchAllResources() {
        db.collection("resources").orderBy("name")
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("DashboardViewModel", "Listen for resources failed.", e)
                    return@addSnapshotListener
                }
                _allResources.value = snapshots?.toObjects(Resource::class.java) ?: emptyList()
            }
    }

    // Renamed and modified to fetch all bookings regardless of 'status' field,
    // and then process for _allBookings and _userPendingApprovalBookingsCount
    private fun fetchAllBookings() {
        db.collection("bookings")
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("DashboardViewModel", "Listen for bookings failed.", e)
                    return@addSnapshotListener
                }
                val allBookings = snapshots?.toObjects(Booking::class.java) ?: emptyList()
                _allBookings.value = allBookings

                // Calculate pending/unapproved count for the current user
                if (userId != null) {
                    _userPendingApprovalBookingsCount.value = allBookings.count {
                        it.userId == userId && (it.status == "pending" || it.approvalStatus == "pending" || it.approvalStatus == "rejected")
                    }
                }
            }
    }

    private fun checkAdminStatus() {
        if (userId == null) {
            _isUserAdmin.value = false
            return
        }
        db.collection("config").document("user_roles").get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val admins = document.get("admins") as? List<String>
                    _isUserAdmin.value = admins?.contains(userId) == true
                }
            }
            .addOnFailureListener { _isUserAdmin.value = false }
    }

    // Add these methods to your DashboardViewModel class:

    // Method to change the selected tab
    fun selectTab(index: Int) {
        _selectedTabIndex.value = index
    }

    // Method to show the filter bottom sheet
    fun showFilterSheet() {
        _isFilterSheetVisible.value = true
    }

    // Method to hide the filter bottom sheet
    fun hideFilterSheet() {
        _isFilterSheetVisible.value = false
    }

    // Method to update the search query
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    // Method to handle resource type selection changes
    fun onResourceTypeSelectionChange(type: String, isSelected: Boolean) {
        _selectedResourceTypes.value = if (isSelected) {
            _selectedResourceTypes.value + type
        } else {
            _selectedResourceTypes.value - type
        }
    }

    // Method to change the sort option
    fun onSortOptionChange(option: SortOption) {
        _sortOption.value = option
    }
}