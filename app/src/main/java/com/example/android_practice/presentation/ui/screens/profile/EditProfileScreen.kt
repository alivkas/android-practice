package com.example.android_practice.presentation.ui.screens.profile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.android_practice.data.manager.ImageManager
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    viewModel: EditProfileViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val showImagePickerDialog by viewModel.showImagePickerDialog.collectAsState()
    val showTimePickerDialog by viewModel.showTimePickerDialog.collectAsState()
    val context = LocalContext.current

    var requestGalleryPermission by remember { mutableStateOf(false) }
    var requestCameraPermission by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                viewModel.onImageSelected(uri)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK || result.data != null) {
            viewModel.cameraImageUri?.let { uri ->
                viewModel.onImageSelected(uri)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                cameraLauncher.launch(viewModel.getCameraIntent())
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка запуска камеры", Toast.LENGTH_SHORT).show()
                viewModel.hideImagePickerDialog()
            }
        } else {
            Toast.makeText(context, "Разрешение на камеру необходимо", Toast.LENGTH_LONG).show()
            viewModel.hideImagePickerDialog()
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            galleryLauncher.launch(viewModel.getGalleryIntent())
        } else {
            Toast.makeText(context, "Разрешение на доступ к галерее необходимо", Toast.LENGTH_LONG).show()
            viewModel.hideImagePickerDialog()
        }
    }

    if (requestGalleryPermission) {
        LaunchedEffect(Unit) {
            val storagePermission = getStoragePermission()
            if (hasPermission(context, storagePermission)) {
                galleryLauncher.launch(viewModel.getGalleryIntent())
            } else {
                galleryPermissionLauncher.launch(storagePermission)
            }
            requestGalleryPermission = false
        }
    }

    if (requestCameraPermission) {
        LaunchedEffect(Unit) {
            if (hasPermission(context, Manifest.permission.CAMERA)) {
                try {
                    cameraLauncher.launch(viewModel.getCameraIntent())
                } catch (e: Exception) {
                    Toast.makeText(context, "Ошибка запуска камеры: ${e.message}", Toast.LENGTH_SHORT).show()
                    viewModel.hideImagePickerDialog()
                }
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
            requestCameraPermission = false
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadProfile()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование профиля") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.isFormValid) {
                FloatingActionButton(
                    onClick = {
                        viewModel.saveProfile()
                        onSaveClick()
                    },
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Сохранить")
                }
            } else {
                FloatingActionButton(
                    onClick = {
                        Toast.makeText(context, "Заполните обязательные поля", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    contentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Сохранить (недоступно)")
                }
            }
        }
    ) { paddingValues ->
        EditProfileContent(
            uiState = uiState,
            onAvatarClick = viewModel::selectAvatar,
            onFullNameChange = viewModel::updateFullName,
            onPositionChange = viewModel::updatePosition,
            onEmailChange = viewModel::updateEmail,
            onResumeUrlChange = viewModel::updateResumeUrl,
            onFavoriteClassTimeChange = viewModel::updateFavoriteClassTime,
            onTimePickerClick = viewModel::showTimePicker,
            modifier = Modifier.padding(paddingValues)
        )

        if (showImagePickerDialog) {
            ImagePickerDialog(
                onDismiss = viewModel::hideImagePickerDialog,
                onGallerySelected = {
                    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_IMAGES
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                        galleryLauncher.launch(viewModel.getGalleryIntent())
                    } else {
                        galleryPermissionLauncher.launch(permission)
                    }
                },
                onCameraSelected = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        try {
                            cameraLauncher.launch(viewModel.getCameraIntent())
                        } catch (e: Exception) {
                            Toast.makeText(context, "Ошибка запуска камеры", Toast.LENGTH_SHORT).show()
                            viewModel.hideImagePickerDialog()
                        }
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                context = context
            )
        }

        if (showTimePickerDialog) {
            TimePickerDialog(
                onDismiss = viewModel::hideTimePicker,
                onTimeSelected = { hour, minute ->
                    val timeString = String.format("%02d:%02d", hour, minute)
                    viewModel.updateFavoriteClassTime(timeString)
                }
            )
        }
    }
}

@Composable
fun EditProfileContent(
    uiState: EditProfileUiState,
    onAvatarClick: () -> Unit,
    onFullNameChange: (String) -> Unit,
    onPositionChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onResumeUrlChange: (String) -> Unit,
    onFavoriteClassTimeChange: (String) -> Unit,
    onTimePickerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Основная информация",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Box(
            modifier = Modifier
                .size(100.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            if (uiState.profile.avatarUri.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(
                        ImageRequest.Builder(LocalContext.current)
                            .data(uiState.profile.avatarUri)
                            .build()
                    ),
                    contentDescription = "Аватар",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .clickable { onAvatarClick() },
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Аватар",
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onAvatarClick() },
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            text = "Нажмите на аватар для изменения",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        OutlinedTextField(
            value = uiState.profile.fullName,
            onValueChange = onFullNameChange,
            label = { Text("ФИО") },
            placeholder = { Text("Введите ваше полное имя") },
            modifier = Modifier.fillMaxWidth(),
            isError = uiState.profile.fullName.isEmpty(),
            supportingText = {
                if (uiState.profile.fullName.isEmpty()) {
                    Text("Обязательное поле")
                }
            },
            singleLine = true
        )

        OutlinedTextField(
            value = uiState.profile.position,
            onValueChange = onPositionChange,
            label = { Text("Должность") },
            placeholder = { Text("Введите вашу должность") },
            modifier = Modifier.fillMaxWidth(),
            isError = uiState.profile.position.isEmpty(),
            supportingText = {
                if (uiState.profile.position.isEmpty()) {
                    Text("Обязательное поле")
                }
            },
            singleLine = true
        )

        OutlinedTextField(
            value = uiState.profile.email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            placeholder = { Text("example@mail.com") },
            modifier = Modifier.fillMaxWidth(),
            isError = uiState.profile.email.isEmpty(),
            supportingText = {
                if (uiState.profile.email.isEmpty()) {
                    Text("Обязательное поле")
                }
            },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))
        Divider()
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Дополнительная информация",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        OutlinedTextField(
            value = uiState.profile.resumeUrl,
            onValueChange = onResumeUrlChange,
            label = { Text("Ссылка на резюме") },
            placeholder = { Text("https://example.com/resume.pdf") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Column {
            Text(
                text = "Уведомление о паре",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "Установите время, чтобы получать уведомления о начале пары",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = uiState.profile.favoriteClassTime,
                onValueChange = onFavoriteClassTimeChange,
                label = { Text("Время пары") },
                placeholder = { Text("14:30") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = onTimePickerClick) {
                        Icon(Icons.Default.Notifications, contentDescription = "Выбрать время")
                    }
                },
                isError = uiState.timeError != null,
                supportingText = {
                    if (uiState.timeError != null) {
                        Text(uiState.timeError, color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("Формат: ЧЧ:MM")
                    }
                },
                singleLine = true
            )
        }

        if (!uiState.isFormValid) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(
                    text = "Заполните все обязательные поля для сохранения",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
fun TimePickerDialog(
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit
) {
    var selectedHour by remember { mutableStateOf(9) } // По умолчанию 9:00
    var selectedMinute by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выберите время пары") },
        text = {
            Column {
                Text("Часы: $selectedHour", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = selectedHour.toFloat(),
                    onValueChange = { selectedHour = it.toInt() },
                    valueRange = 8f..20f, // Обычное время пар с 8 до 20
                    steps = 11
                )

                Text("Минуты: $selectedMinute", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = selectedMinute.toFloat(),
                    onValueChange = { selectedMinute = it.toInt() },
                    valueRange = 0f..59f,
                    steps = 58
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(
                        text = "Выбрано: ${String.format("%02d:%02d", selectedHour, selectedMinute)}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(16.dp).align(Alignment.CenterHorizontally)
                    )
                }

                Text(
                    text = "Вы будете получать уведомление в это время",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onTimeSelected(selectedHour, selectedMinute)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Установить время")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Отмена")
            }
        }
    )
}

private fun getStoragePermission(): String {
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
}

private fun hasPermission(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun ImagePickerDialog(
    onDismiss: () -> Unit,
    onGallerySelected: () -> Unit,
    onCameraSelected: () -> Unit,
    context: Context = LocalContext.current
) {
    val imageManager = remember { ImageManager(context) }
    val isCameraAvailable = remember { imageManager.isCameraAvailable() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выберите источник") },
        text = {
            Column {
                Text("Откуда хотите выбрать фото?")
                if (!isCameraAvailable) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Камера недоступна на этом устройстве",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = onGallerySelected,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Галерея")
                }

                if (isCameraAvailable) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(
                        onClick = onCameraSelected,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Камера")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}