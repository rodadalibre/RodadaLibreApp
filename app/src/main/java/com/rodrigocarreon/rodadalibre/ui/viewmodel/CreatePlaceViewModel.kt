package com.rodrigocarreon.rodadalibre.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigocarreon.rodadalibre.core.CameraPhotos
import com.rodrigocarreon.rodadalibre.core.LocationProvider
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceResult
import com.rodrigocarreon.rodadalibre.domain.CreatePlaceUseCase
import com.rodrigocarreon.rodadalibre.domain.GetPlaceUseCase
import com.rodrigocarreon.rodadalibre.domain.model.PlaceForm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class CreatePlaceState {
    object Idle : CreatePlaceState()
    object Sending : CreatePlaceState()
    data class Finished(val result: CreatePlaceResult) : CreatePlaceState()
}

sealed class LoadPlaceState {
    object Loading : LoadPlaceState()
    data class Loaded(val form: PlaceForm) : LoadPlaceState()
    object Error : LoadPlaceState()
}

sealed class CurrentLocationState {
    object Idle : CurrentLocationState()
    object Locating : CurrentLocationState()
    data class Found(val latitude: Double, val longitude: Double) : CurrentLocationState()
    object NoPermission : CurrentLocationState()
    object NotFound : CurrentLocationState()
}

@HiltViewModel
class CreatePlaceViewModel @Inject constructor(
    private val createPlaceUseCase: CreatePlaceUseCase,
    private val getPlaceUseCase: GetPlaceUseCase,
    private val locationProvider: LocationProvider,
    private val cameraPhotos: CameraPhotos
) : ViewModel() {

    private val _state = MutableStateFlow<CreatePlaceState>(CreatePlaceState.Idle)
    val state: StateFlow<CreatePlaceState> = _state.asStateFlow()

    private val _locationState = MutableStateFlow<CurrentLocationState>(CurrentLocationState.Idle)
    val locationState: StateFlow<CurrentLocationState> = _locationState.asStateFlow()
    private var locationJob: Job? = null

    private val uploadedPhotoIds = mutableMapOf<String, Int>()

    private val _loadState = MutableStateFlow<LoadPlaceState>(LoadPlaceState.Loading)
    val loadState: StateFlow<LoadPlaceState> = _loadState.asStateFlow()

    /** Loads the place to edit, to fill the form. */
    fun loadPlace(id: Int) {
        _loadState.value = LoadPlaceState.Loading
        viewModelScope.launch {
            _loadState.value = getPlaceUseCase(id)?.let { LoadPlaceState.Loaded(PlaceForm.from(it)) } ?: LoadPlaceState.Error
        }
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasPermission()

    /** Call it after asking for the permission: without it, the state says so. */
    fun findCurrentLocation() {
        locationJob?.cancel()
        if (!locationProvider.hasPermission()) {
            _locationState.value = CurrentLocationState.NoPermission
            return
        }
        _locationState.value = CurrentLocationState.Locating
        locationJob = viewModelScope.launch {
            _locationState.value = locationProvider.getExactLocation()
                ?.let { (lat, lng) -> CurrentLocationState.Found(lat, lng) }
                ?: CurrentLocationState.NotFound
        }
    }

    /** Also stops a search in progress, so a late result can't move a point chosen by hand. */
    fun clearLocationState() {
        locationJob?.cancel()
        _locationState.value = CurrentLocationState.Idle
    }

    fun newPhotoUri(): Uri = cameraPhotos.newPhotoUri()

    // Runs when the user leaves the screen, not when the system kills the app while the camera is open
    override fun onCleared() {
        cameraPhotos.deleteAll()
    }

    /** Sends a new place, or the changes to [placeId]. */
    fun submit(form: PlaceForm, placeId: Int? = null) {
        val request = form.toRequest() ?: return
        // A double tap must not send the place twice
        if (_state.value is CreatePlaceState.Sending) return
        _state.value = CreatePlaceState.Sending

        viewModelScope.launch {
            _state.value = CreatePlaceState.Finished(createPlaceUseCase(request, form.newPhotos, uploadedPhotoIds, placeId))
        }
    }
}
