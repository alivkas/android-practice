package com.example.feature_profile.domain.usecase

import com.example.feature_profile.domain.model.Profile
import com.example.feature_profile.domain.repository.ProfileRepository

class SaveProfileUseCase(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(profile: Profile) = repository.saveProfile(profile)
}