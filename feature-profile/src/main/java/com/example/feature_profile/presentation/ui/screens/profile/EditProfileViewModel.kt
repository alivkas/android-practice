package com.example.feature_profile.presentation.ui.screens.profile

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature_profile.domain.model.Profile
import com.example.feature_profile.domain.usecase.GetProfileUseCase
import com.example.feature_profile.domain.usecase.SaveProfileUseCase
import com.example.feature_profile.manager.ImageManager
import com.example.feature_profile.service.NotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import java.io.FileOutputStream
import java.util.regex.Pattern

class EditProfileViewModel(
    application: Application,
    private val getProfileUseCase: GetProfileUseCase,
    private val saveProfileUseCase: SaveProfileUseCase,
    private val imageManager: ImageManager
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private val _showImagePickerDialog = MutableStateFlow(false)
    val showImagePickerDialog: StateFlow<Boolean> = _showImagePickerDialog.asStateFlow()

    private val _showTimePickerDialog = MutableStateFlow(false)
    val showTimePickerDialog: StateFlow<Boolean> = _showTimePickerDialog.asStateFlow()

    private var _cameraImageUri: Uri? = null
    val cameraImageUri: Uri? get() = _cameraImageUri

    private val notificationService = NotificationService(application.applicationContext)

    private val timePattern: Pattern = Pattern.compile("^([0-1]?[0-9]|2[0-3]):[0-5][0-9]\$")

    fun loadProfile() {
        viewModelScope.launch {
            val profile = getProfileUseCase()
            _uiState.value = EditProfileUiState(profile = profile)
        }
    }

    fun updateFullName(fullName: String) {
        _uiState.value = _uiState.value.copy(profile = _uiState.value.profile.copy(fullName = fullName))
        validateForm()
    }

    fun updatePosition(position: String) {
        _uiState.value = _uiState.value.copy(profile = _uiState.value.profile.copy(position = position))
        validateForm()
    }

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(profile = _uiState.value.profile.copy(email = email))
        validateForm()
    }

    fun updateResumeUrl(resumeUrl: String) {
        _uiState.value = _uiState.value.copy(profile = _uiState.value.profile.copy(resumeUrl = resumeUrl))
        validateForm()
    }

    fun updateFavoriteClassTime(time: String) {
        _uiState.value = _uiState.value.copy(profile = _uiState.value.profile.copy(favoriteClassTime = time))
        validateForm()
    }

    fun selectAvatar() {
        _showImagePickerDialog.value = true
    }

    fun showTimePicker() {
        _showTimePickerDialog.value = true
    }

    fun hideTimePicker() {
        _showTimePickerDialog.value = false
    }

    fun hideImagePickerDialog() {
        _showImagePickerDialog.value = false
    }

    fun prepareCameraImage(): Uri {
        val file = imageManager.createImageFile()
        return imageManager.getUriForFile(file).also { _cameraImageUri = it }
    }

    fun getGalleryIntent(): Intent {
        return imageManager.getGalleryIntent()
    }

    fun getCameraIntent(): Intent {
        val uri = prepareCameraImage()
        return imageManager.getCameraIntent(uri)
    }

    fun onImageSelected(imageUri: Uri) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val savedFile = copyUriToInternalFile(context, imageUri)
                _uiState.value = _uiState.value.copy(
                    profile = _uiState.value.profile.copy(avatarUri = savedFile.toUri().toString())
                )
            } catch (e: Exception) {
            }
            _showImagePickerDialog.value = false
        }
    }

    private fun copyUriToInternalFile(context: Context, uri: Uri): File {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        val file = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { outputStream ->
            inputStream?.copyTo(outputStream)
        }
        inputStream?.close()
        return file
    }

    fun saveProfile() {
        viewModelScope.launch {
            saveProfileUseCase(_uiState.value.profile)

            if (_uiState.value.profile.favoriteClassTime.isNotEmpty() &&
                _uiState.value.profile.fullName.isNotEmpty()) {
                notificationService.scheduleClassReminder(
                    _uiState.value.profile.fullName,
                    _uiState.value.profile.favoriteClassTime
                )
            }
        }
    }

    private fun validateForm() {
        val profile = _uiState.value.profile
        val timeError = if (profile.favoriteClassTime.isNotEmpty() && !isValidTime(profile.favoriteClassTime)) {
            "Введите время в формате HH:mm"
        } else {
            null
        }

        val isFormValid = profile.fullName.isNotEmpty() &&
                profile.position.isNotEmpty() &&
                profile.email.isNotEmpty() &&
                (profile.favoriteClassTime.isEmpty() || isValidTime(profile.favoriteClassTime))

        _uiState.value = _uiState.value.copy(
            timeError = timeError,
            isFormValid = isFormValid
        )
    }

    private fun isValidTime(time: String): Boolean {
        return timePattern.matcher(time).matches()
    }
}

data class EditProfileUiState(
    val profile: Profile = Profile(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val timeError: String? = null,
    val isFormValid: Boolean = false
)