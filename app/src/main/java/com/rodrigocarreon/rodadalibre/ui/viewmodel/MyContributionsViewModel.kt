package com.rodrigocarreon.rodadalibre.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigocarreon.rodadalibre.data.model.Contribution
import com.rodrigocarreon.rodadalibre.domain.GetContributionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ContributionsState {
    object Loading : ContributionsState()
    data class Loaded(val contributions: List<Contribution>) : ContributionsState()
    object Error : ContributionsState()
}

@HiltViewModel
class MyContributionsViewModel @Inject constructor(
    private val getContributionsUseCase: GetContributionsUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<ContributionsState>(ContributionsState.Loading)
    val state: StateFlow<ContributionsState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = ContributionsState.Loading
        viewModelScope.launch {
            _state.value = getContributionsUseCase()?.let { ContributionsState.Loaded(it) } ?: ContributionsState.Error
        }
    }
}
