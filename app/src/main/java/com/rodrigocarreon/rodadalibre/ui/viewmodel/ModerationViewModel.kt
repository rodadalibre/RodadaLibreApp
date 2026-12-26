package com.rodrigocarreon.rodadalibre.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigocarreon.rodadalibre.data.model.ModerationRequest
import com.rodrigocarreon.rodadalibre.data.model.ReviewResult
import com.rodrigocarreon.rodadalibre.domain.GetModerationRequestsUseCase
import com.rodrigocarreon.rodadalibre.domain.ReviewRequestUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ModerationState {
    object Loading : ModerationState()
    data class Loaded(val requests: List<ModerationRequest>) : ModerationState()
    object Error : ModerationState()
}

sealed class ReviewState {
    object Idle : ReviewState()
    object Sending : ReviewState()
    // approved: false when it was rejected
    data class Finished(val result: ReviewResult, val approved: Boolean) : ReviewState()
}

/** Shared by the list and the detail of a request. */
@HiltViewModel
class ModerationViewModel @Inject constructor(
    private val getModerationRequestsUseCase: GetModerationRequestsUseCase,
    private val reviewRequestUseCase: ReviewRequestUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<ModerationState>(ModerationState.Loading)
    val state: StateFlow<ModerationState> = _state.asStateFlow()

    private val _reviewState = MutableStateFlow<ReviewState>(ReviewState.Idle)
    val reviewState: StateFlow<ReviewState> = _reviewState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = ModerationState.Loading
        viewModelScope.launch {
            _state.value = getModerationRequestsUseCase()?.let { ModerationState.Loaded(it) } ?: ModerationState.Error
        }
    }

    fun review(id: Int, approve: Boolean, comment: String? = null) {
        // A double tap must not send it twice
        if (_reviewState.value is ReviewState.Sending) return
        _reviewState.value = ReviewState.Sending
        viewModelScope.launch {
            val result = reviewRequestUseCase(id, approve, comment)
            _reviewState.value = ReviewState.Finished(result, approve)
            // Done or taken by someone else: either way it leaves the list
            if (result != ReviewResult.ERROR) load()
        }
    }

    fun clearReview() {
        _reviewState.value = ReviewState.Idle
    }
}
