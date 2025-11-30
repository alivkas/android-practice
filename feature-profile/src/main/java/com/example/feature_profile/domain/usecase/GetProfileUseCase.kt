package com.example.feature_profile.domain.usecase

import com.example.feature_profile.domain.model.Profile
import com.example.feature_profile.domain.repository.ProfileRepository


class GetProfileUseCase(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(): Profile = repository.getProfile()
}