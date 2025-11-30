package com.example.feature_profile.di

import com.example.feature_profile.data.repository.impl.ProfileRepositoryImpl
import com.example.feature_profile.domain.repository.ProfileRepository
import com.example.feature_profile.domain.usecase.GetProfileUseCase
import com.example.feature_profile.domain.usecase.SaveProfileUseCase
import com.example.feature_profile.manager.DownloadManager
import com.example.feature_profile.manager.ImageManager
import com.example.feature_profile.presentation.ui.screens.profile.EditProfileViewModel
import com.example.feature_profile.presentation.ui.screens.profile.ProfileViewModel
import com.example.feature_profile.receiver.ReminderReceiver
import com.example.feature_profile.service.NotificationService
import org.koin.android.ext.koin.androidApplication
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val profileModule = module {
    factory { ImageManager(androidApplication()) }

    single<ProfileRepository> { ProfileRepositoryImpl(get()) }

    factory { GetProfileUseCase(get()) }
    factory { SaveProfileUseCase(get()) }
    factory { DownloadManager(get()) }
    factory { ImageManager(get()) }
    factory { ReminderReceiver() }
    factory { NotificationService(get()) }

    viewModel { ProfileViewModel(get(), get()) }
    viewModel { EditProfileViewModel(androidApplication(), get(), get(), get()) }
}