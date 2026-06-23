package com.comp1786.mhike.ui.screens.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.comp1786.mhike.data.repository.HikeRepository
import com.comp1786.mhike.data.repository.SpotRepository

class AddEditHikeViewModelFactory(
    private val hikeRepository: HikeRepository,
    private val spotRepository: SpotRepository,
    private val hikeId: String? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AddEditHikeViewModel::class.java)) {
            return AddEditHikeViewModel(hikeRepository, spotRepository, hikeId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
