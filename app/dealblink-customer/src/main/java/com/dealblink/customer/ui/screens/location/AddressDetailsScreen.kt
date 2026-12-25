package com.dealblink.customer.ui.screens.location

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealblink.customer.data.CustomerPreferences
import com.dealblink.customer.ui.components.CustomerErrorCard
import com.dealblink.customer.ui.components.customerTextFieldColors
import com.dealblink.shared.ui.components.AppButtonProgressIndicator
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.AddressType
import com.dealblink.shared.core.data.model.SavedAddress
import com.dealblink.shared.core.data.model.displayName
import com.dealblink.shared.core.error.UserFacingError
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.location.GeocodingService
import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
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
fun AddressDetailsScreen(
    formattedAddress: String,
    latitude: Double,
    longitude: Double,
    onNavigateBack: () -> Unit,
    onAddressSaved: () -> Unit,
    viewModel: AddressDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(formattedAddress, latitude, longitude) {
        viewModel.setLocationData(formattedAddress, latitude, longitude)
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onAddressSaved()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Area Details",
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                if (formattedAddress.isNotBlank() && GeoUtils.isValidCoordinate(latitude, longitude)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = uiState.formattedAddress,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = uiState.formattedAddress,
                        onValueChange = viewModel::updateFormattedAddress,
                        label = { Text("Area or locality", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("e.g., Indiranagar, Bengaluru", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = customerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )
                }

                OutlinedTextField(
                    value = uiState.landmark,
                    onValueChange = viewModel::updateLandmark,
                    label = { Text("Landmark (Optional)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("e.g., Near City Mall", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customerTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                OutlinedTextField(
                    value = uiState.buildingName,
                    onValueChange = viewModel::updateBuildingName,
                    label = { Text("Building (Optional)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("e.g., Sunrise Apartments", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customerTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    )
                )

                OutlinedTextField(
                    value = uiState.flatNumber,
                    onValueChange = viewModel::updateFlatNumber,
                    label = { Text("House / Flat (Optional)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("e.g., 101", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = customerTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    )
                )

                Text(
                    text = "Label this location",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AddressTypeChip(
                        type = AddressType.HOME,
                        isSelected = uiState.addressType == AddressType.HOME,
                        onClick = { viewModel.updateAddressType(AddressType.HOME) },
                        modifier = Modifier.weight(1f)
                    )
                    AddressTypeChip(
                        type = AddressType.WORK,
                        isSelected = uiState.addressType == AddressType.WORK,
                        onClick = { viewModel.updateAddressType(AddressType.WORK) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AddressTypeChip(
                        type = AddressType.FRIENDS_FAMILY,
                        isSelected = uiState.addressType == AddressType.FRIENDS_FAMILY,
                        onClick = { viewModel.updateAddressType(AddressType.FRIENDS_FAMILY) },
                        modifier = Modifier.weight(1f)
                    )
                    AddressTypeChip(
                        type = AddressType.OTHER,
                        isSelected = uiState.addressType == AddressType.OTHER,
                        onClick = { viewModel.updateAddressType(AddressType.OTHER) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (uiState.addressType == AddressType.OTHER) {
                    OutlinedTextField(
                        value = uiState.customLabel,
                        onValueChange = viewModel::updateCustomLabel,
                        label = { Text("Custom label", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        placeholder = { Text("e.g., College, Gym", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = customerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        )
                    )
                }

                if (uiState.error != null) {
                    CustomerErrorCard(
                        message = uiState.error,
                        title = "Location could not be saved",
                        fallbackMessage = "We couldn't save this location. Please try again."
                    )
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.saveAddress()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoading && uiState.formattedAddress.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    if (uiState.isLoading) {
                        AppButtonProgressIndicator(size = 20.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving...", maxLines = 1, softWrap = false)
                    } else {
                        Text(
                            text = "Save & Use Location",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
        }
    }
}

@Composable
private fun AddressTypeChip(
    type: AddressType,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (type) {
        AddressType.HOME -> Icons.Default.Home
        AddressType.WORK -> Icons.Default.Work
        AddressType.FRIENDS_FAMILY -> Icons.Default.People
        AddressType.OTHER -> Icons.Default.LocationOn
    }

    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(type.displayName(), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        },
        modifier = modifier,
        shape = RoundedCornerShape(10.dp)
    )
}

@HiltViewModel
class AddressDetailsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val addressRepository: AddressRepository,
    private val geocodingService: GeocodingService,
    private val customerPreferences: CustomerPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddressDetailsUiState())
    val uiState: StateFlow<AddressDetailsUiState> = _uiState.asStateFlow()

    fun setLocationData(address: String, latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                formattedAddress = address,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun updateFormattedAddress(value: String) {
        _uiState.update { it.copy(formattedAddress = value, error = null) }
    }

    fun updateFlatNumber(value: String) {
        _uiState.update { it.copy(flatNumber = value) }
    }

    fun updateBuildingName(value: String) {
        _uiState.update { it.copy(buildingName = value) }
    }

    fun updateLandmark(value: String) {
        _uiState.update { it.copy(landmark = value) }
    }

    fun updateAddressType(type: AddressType) {
        _uiState.update { it.copy(addressType = type) }
    }

    fun updateCustomLabel(value: String) {
        _uiState.update { it.copy(customLabel = value) }
    }

    fun saveAddress() {
        viewModelScope.launch {
            val state = _uiState.value
            val queryAddress = state.formattedAddress.trim()
            if (queryAddress.isBlank()) {
                _uiState.update { it.copy(error = "Please enter an area or neighborhood.") }
                return@launch
            }

            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                var lat = state.latitude
                var lng = state.longitude
                if (!GeoUtils.isValidCoordinate(lat, lng)) {
                    val geocoded = runCatching { geocodingService.getLocationFromAddress(queryAddress) }.getOrNull()
                    if (geocoded != null && GeoUtils.isValidCoordinate(geocoded.first, geocoded.second)) {
                        lat = geocoded.first
                        lng = geocoded.second
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Could not locate \"$queryAddress\". Try picking it on the map."
                            )
                        }
                        return@launch
                    }
                }

                val addressParts = queryAddress.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val street = addressParts.firstOrNull().orEmpty()
                val city = if (addressParts.size >= 2) addressParts[addressParts.size - 2] else street
                val statePart = if (addressParts.size >= 3) addressParts.last() else ""

                // Always persist locally so both guests and signed-in users immediately browse this area!
                customerPreferences.saveSelectedLocation(
                    Address(
                        street = street,
                        city = city,
                        state = statePart,
                        formattedAddress = queryAddress,
                        latitude = lat,
                        longitude = lng
                    )
                )

                val user = authRepository.currentUser.first()
                if (user != null) {
                    val savedAddress = SavedAddress(
                        userId = user.id,
                        addressType = state.addressType,
                        customLabel = state.customLabel.trim(),
                        flatNumber = state.flatNumber.trim(),
                        buildingName = state.buildingName.trim(),
                        landmark = state.landmark.trim(),
                        street = street,
                        city = city,
                        state = statePart,
                        formattedAddress = queryAddress,
                        latitude = lat,
                        longitude = lng,
                        isDefaultAddress = true
                    )
                    addressRepository.saveAddress(savedAddress)
                        .onSuccess { created ->
                            addressRepository.setDefaultAddress(user.id, created.id)
                            _uiState.update { it.copy(isLoading = false, isSaved = true) }
                        }
                        .onFailure { e ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = UserFacingError.from(e, "We couldn't save this location right now. Please try again.")
                                )
                            }
                        }
                } else {
                    // Guest user: local location is saved — complete smoothly!
                    _uiState.update { it.copy(isLoading = false, isSaved = true) }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = UserFacingError.from(e, "We couldn't save this location right now. Please try again.")
                    )
                }
            }
        }
    }
}

data class AddressDetailsUiState(
    val flatNumber: String = "",
    val buildingName: String = "",
    val landmark: String = "",
    val addressType: AddressType = AddressType.HOME,
    val customLabel: String = "",
    val formattedAddress: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null
)
