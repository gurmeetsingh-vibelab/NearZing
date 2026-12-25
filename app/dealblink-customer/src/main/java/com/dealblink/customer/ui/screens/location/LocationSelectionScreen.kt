package com.dealblink.customer.ui.screens.location

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.CustomerErrorCard
import com.dealblink.customer.ui.components.DiscoverySearchButton
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.AddressType
import com.dealblink.shared.core.data.model.SavedAddress
import com.dealblink.shared.core.data.model.displayName
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.ui.components.AppLoadingIndicator
import com.dealblink.shared.ui.components.ConfirmDestructiveDialog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSelectionScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCurrentLocation: () -> Unit,
    onNavigateToMapSelection: () -> Unit,
    onNavigateToAddAddress: () -> Unit,
    onAddressSelected: () -> Unit = {},
    viewModel: LocationSelectionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadSavedAddresses()
    }

    LaunchedEffect(uiState.selectionApplied) {
        if (uiState.selectionApplied) {
            viewModel.consumeSelectionApplied()
            onAddressSelected()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            TopAppBar(
                title = {
                    Text(
                        text = "Your Browsing Area",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                uiState.error?.let { error ->
                    item {
                        CustomerErrorCard(
                            message = error,
                            title = "Saved locations unavailable",
                            fallbackMessage = "We couldn't load your saved locations.",
                            onRetry = viewModel::loadSavedAddresses
                        )
                    }
                }

                // Active browsing location summary
                uiState.activeLocation?.let { active ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Active browsing area",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = active.formattedAddress.ifBlank { active.city.ifBlank { "Selected area" } },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    DiscoverySearchButton(
                        onClick = onNavigateToMapSelection,
                        placeholder = "Search area, neighborhood or landmark"
                    )
                }

                item {
                    Text(
                        text = "Choose how to set your area",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                item {
                    LocationOptionCard(
                        icon = Icons.Default.MyLocation,
                        title = "Use current GPS location",
                        subtitle = "Automatically detect your nearby neighborhood",
                        onClick = onNavigateToCurrentLocation
                    )
                }

                item {
                    LocationOptionCard(
                        icon = Icons.Default.Map,
                        title = "Pick area on map",
                        subtitle = "Search or drop a pin anywhere you want to shop",
                        onClick = onNavigateToMapSelection
                    )
                }

                item {
                    LocationOptionCard(
                        icon = Icons.Default.Edit,
                        title = "Enter area manually",
                        subtitle = "Type your neighborhood or locality",
                        onClick = onNavigateToAddAddress
                    )
                }

                // Saved addresses section (for signed-in users)
                item {
                    Column {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Saved locations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (uiState.isLoading) {
                                AppLoadingIndicator(size = 18.dp, strokeWidth = 2.dp)
                            } else if (uiState.isSignedIn) {
                                Text(
                                    text = "${uiState.savedAddresses.size} saved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (!uiState.isSignedIn && !uiState.isLoading) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = "Browsing as a guest — you can still use GPS or pick any area on the map above. Sign in anytime to save multiple Home or Work locations.",
                                modifier = Modifier.padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (uiState.savedAddresses.isNotEmpty()) {
                    items(uiState.savedAddresses, key = { it.id }) { address ->
                        SavedAddressCard(
                            address = address,
                            enabled = !uiState.isApplyingSelection,
                            onClick = { viewModel.selectSavedAddress(address) },
                            onDelete = { viewModel.deleteAddress(address.id) }
                        )
                    }
                } else if (!uiState.isLoading) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(30.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "No saved locations yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pick an area above to start saving your favorite spots.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SavedAddressCard(
    address: SavedAddress,
    enabled: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    val icon = when (address.addressType) {
        AddressType.HOME -> Icons.Default.Home
        AddressType.WORK -> Icons.Default.Work
        AddressType.FRIENDS_FAMILY -> Icons.Default.People
        AddressType.OTHER -> Icons.Default.LocationOn
    }

    val label = if (address.addressType == AddressType.OTHER && address.customLabel.isNotBlank()) {
        address.customLabel
    } else {
        address.addressType.displayName()
    }

    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (address.isDefaultAddress) 1.5.dp else 1.dp,
            color = if (address.isDefaultAddress) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (address.isDefaultAddress) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Default",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                val line1 = listOf(address.flatNumber, address.buildingName)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                if (line1.isNotBlank()) {
                    Text(
                        text = line1,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = address.formattedAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete saved location",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDestructiveDialog(
            title = "Delete saved location?",
            message = "Are you sure you want to remove this saved location?",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@HiltViewModel
class LocationSelectionViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LocationSelectionUiState(activeLocation = customerPreferences.selectedLocation.value)
    )
    val uiState: StateFlow<LocationSelectionUiState> = _uiState.asStateFlow()

    fun loadSavedAddresses() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    activeLocation = customerPreferences.selectedLocation.value
                )
            }
            try {
                val user = authRepository.currentUser.first()
                if (user != null) {
                    addressRepository.getUserAddresses(user.id)
                        .onSuccess { addresses ->
                            _uiState.update {
                                it.copy(
                                    isSignedIn = true,
                                    savedAddresses = addresses,
                                    isLoading = false,
                                    error = null
                                )
                            }
                        }
                        .onFailure { e ->
                            _uiState.update {
                                it.copy(
                                    isSignedIn = true,
                                    isLoading = false,
                                    error = UserFacingError.from(e, "We couldn't load your saved locations right now. Please try again.")
                                )
                            }
                        }
                } else {
                    _uiState.update {
                        it.copy(
                            isSignedIn = false,
                            isLoading = false,
                            savedAddresses = emptyList(),
                            error = null
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = UserFacingError.from(e, "We couldn't load your saved locations right now. Please try again.")
                    )
                }
            }
        }
    }

    /** Awaits Firestore default update AND updates local CustomerPreferences BEFORE signaling navigation back. */
    fun selectSavedAddress(address: SavedAddress) {
        viewModelScope.launch {
            _uiState.update { it.copy(isApplyingSelection = true) }
            val user = authRepository.currentUser.first()
            if (user != null) {
                addressRepository.setDefaultAddress(user.id, address.id)
            }
            customerPreferences.saveSelectedLocation(
                Address(
                    street = address.street,
                    city = address.city,
                    state = address.state,
                    zipCode = address.zipCode,
                    country = address.country,
                    latitude = address.latitude,
                    longitude = address.longitude,
                    formattedAddress = address.formattedAddress
                )
            )
            _uiState.update {
                it.copy(
                    isApplyingSelection = false,
                    selectionApplied = true
                )
            }
        }
    }

    fun consumeSelectionApplied() {
        _uiState.update { it.copy(selectionApplied = false) }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            addressRepository.deleteAddress(addressId)
                .onSuccess { loadSavedAddresses() }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(error = UserFacingError.from(e, "We couldn't delete this location right now. Please try again."))
                    }
                }
        }
    }
}

data class LocationSelectionUiState(
    val isSignedIn: Boolean = false,
    val activeLocation: Address? = null,
    val savedAddresses: List<SavedAddress> = emptyList(),
    val isLoading: Boolean = true,
    val isApplyingSelection: Boolean = false,
    val selectionApplied: Boolean = false,
    val error: String? = null
)
