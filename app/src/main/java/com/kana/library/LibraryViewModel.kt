package com.kana.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val repository: MediaStoreRepository
) : ViewModel() {

    val songs: StateFlow<List<Song>> = repository.songs
    val albums: StateFlow<List<Album>> = repository.albums
    val isLoading: StateFlow<Boolean> = repository.isLoading

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    fun onPermissionGranted() {
        _hasPermission.value = true
        loadLibrary()
    }

    fun onPermissionDenied() {
        _hasPermission.value = false
    }

    fun loadLibrary() {
        viewModelScope.launch {
            repository.loadLibrary()
        }
    }
}
