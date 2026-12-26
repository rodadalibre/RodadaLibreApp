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
    // Only that card's buttons wait
    data class Sending(val requestId: Int) : ReviewState()
    // approved: false when it was rejected
    data class Finished(val result: ReviewResult, val approved: Boolean) : ReviewState()
}

@HiltViewModel
class ModerationViewModel @Inject constructor(
    private val getModerationRequestsUseCase: GetModerationRequestsUseCase,
    private val reviewRequestUseCase: ReviewRequestUseCase
) : ViewModel() {

    private val _pending = MutableStateFlow<ModerationState>(ModerationState.Loading)
    val pending: StateFlow<ModerationState> = _pending.asStateFlow()

    private val _reviewed = MutableStateFlow<ModerationState>(ModerationState.Loading)
    val reviewed: StateFlow<ModerationState> = _reviewed.asStateFlow()

    private val _reviewState = MutableStateFlow<ReviewState>(ReviewState.Idle)
    val reviewState: StateFlow<ReviewState> = _reviewState.asStateFlow()

    init {
        loadPending()
    }

    fun loadPending() = load(_pending, reviewed = false)

    fun loadReviewed() = load(_reviewed, reviewed = true)

    private fun load(target: MutableStateFlow<ModerationState>, reviewed: Boolean) {
        target.value = ModerationState.Loading
        viewModelScope.launch {
            target.value = getModerationRequestsUseCase(reviewed)?.let { ModerationState.Loaded(it) } ?: ModerationState.Error
        }
    }

    fun review(id: Int, approve: Boolean, comment: String? = null) {
        // One at a time, and a double tap must not send it twice
        if (_reviewState.value is ReviewState.Sending) return
        _reviewState.value = ReviewState.Sending(id)
        viewModelScope.launch {
            val result = reviewRequestUseCase(id, approve, comment)
            _reviewState.value = ReviewState.Finished(result, approve)
            // Done or taken by someone else: either way it moves to the reviewed ones
            if (result != ReviewResult.ERROR) {
                loadPending()
                loadReviewed()
            }
        }
    }

    fun clearReview() {
        _reviewState.value = ReviewState.Idle
    }
}
