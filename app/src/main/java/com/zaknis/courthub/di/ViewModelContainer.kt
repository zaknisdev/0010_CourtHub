package com.zaknis.courthub.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.zaknis.courthub.CourtHubApp

/** Mengambil [AppContainer] di dalam `viewModelFactory { initializer { ... } }`. */
val CreationExtras.appContainer: AppContainer
    get() = (this[APPLICATION_KEY] as CourtHubApp).container
