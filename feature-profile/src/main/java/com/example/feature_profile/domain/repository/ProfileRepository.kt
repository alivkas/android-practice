package com.example.feature_profile.domain.repository

import com.example.feature_profile.domain.model.Profile

interface ProfileRepository {
    suspend fun saveProfile(profile: Profile)
    suspend fun getProfile(): Profile
}