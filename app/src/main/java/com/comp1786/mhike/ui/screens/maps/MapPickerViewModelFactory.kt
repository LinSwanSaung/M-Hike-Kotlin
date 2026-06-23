package com.comp1786.mhike.ui.screens.maps

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.comp1786.mhike.data.repository.SpotRepository

class MapPickerViewModelFactory(
    private val spotRepository: SpotRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MapPickerViewModel::class.java)) {
            return MapPickerViewModel(spotRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

