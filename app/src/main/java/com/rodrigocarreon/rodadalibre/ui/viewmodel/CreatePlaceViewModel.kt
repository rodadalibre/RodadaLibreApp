package com.rodrigocarreon.rodadalibre.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigocarreon.rodadalibre.data.model.CreatePlaceResult
import com.rodrigocarreon.rodadalibre.domain.CreatePlaceUseCase
import com.rodrigocarreon.rodadalibre.domain.model.PlaceForm
import dagger.hilt.android.lifecycle.HiltViewModel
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

@HiltViewModel
class CreatePlaceViewModel @Inject constructor(
    private val createPlaceUseCase: CreatePlaceUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<CreatePlaceState>(CreatePlaceState.Idle)
    val state: StateFlow<CreatePlaceState> = _state.asStateFlow()

    private val uploadedPhotoIds = mutableMapOf<String, Int>()

    fun submit(form: PlaceForm) {
        val request = form.toRequest() ?: return
        // A double tap must not send the place twice
        if (_state.value is CreatePlaceState.Sending) return
        _state.value = CreatePlaceState.Sending

        viewModelScope.launch {
            _state.value = CreatePlaceState.Finished(createPlaceUseCase(request, form.photos, uploadedPhotoIds))
        }
    }
}
