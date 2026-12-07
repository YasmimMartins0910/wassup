
package com.example.wassup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.IOException
import java.util.UUID
import retrofit2.HttpException

data class FriendEntry(
    val email: String,
    val name: String
)

private fun saveTemporaryProfilePhoto(
    context: Context,
    bitmap: Bitmap
): String? {
    val fileName = "profile_draft_${UUID.randomUUID()}.jpg"
    val file = File(context.cacheDir, fileName)

    return try {
        val saved = file.outputStream().use { output ->
            bitmap.compress(
                Bitmap.CompressFormat.JPEG,
                85,
                output
            )
        }

        if (saved) {
            fileName
        } else {
            file.delete()
            null
        }
    } catch (_: Exception) {
        file.delete()
        null
    }
}

@Composable
fun ProfileScreen(
    userName: String,
    isOwnProfile: Boolean,
    joinedCommunities: List<String>,
    modifier: Modifier = Modifier,
    pendingRequests: List<FriendEntry> = emptyList(),
    friends: List<FriendEntry> = emptyList(),
    acceptedNotifications: List<FriendEntry> = emptyList(),
    hasSentRequest: Boolean = false,
    hasReceivedRequest: Boolean = false,
    isAlreadyFriends: Boolean = false,
    onSendFriendRequest: () -> Unit = {},
    onAcceptRequest: (String) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onCommunityClick: (String) -> Unit,
    onGoToCommunitiesClick: () -> Unit,
    onFriendClick: (String) -> Unit = {},
    profilePhoto: Bitmap? = null,
    profileBio: String = "",
    profileLocation: String = "",
    onSaveProfile: (String, String) -> Unit = { _, _ -> },
    onProfilePhotoSelected: (Bitmap) -> Unit = {},
    onSaveLocation: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current

    var showEditDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var showImageSourceDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var editedName by rememberSaveable {
        mutableStateOf(userName)
    }

    var editedBio by rememberSaveable {
        mutableStateOf(profileBio)
    }

    var editedCep by rememberSaveable {
        mutableStateOf("")
    }

    var requestedCep by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var cepSearchAttempt by rememberSaveable {
        mutableIntStateOf(0)
    }

    var isCepLoading by rememberSaveable {
        mutableStateOf(false)
    }

    var cepCity by rememberSaveable {
        mutableStateOf("")
    }

    var cepUf by rememberSaveable {
        mutableStateOf("")
    }

    var cepError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(showEditDialog, requestedCep, cepSearchAttempt) {
        val cep = requestedCep ?: return@LaunchedEffect

        if (!showEditDialog) return@LaunchedEffect

        isCepLoading = true
        cepError = null
        cepCity = ""
        cepUf = ""

        try {
            val response = ViaCepApi.buscar(cep)

            if (
                response.erro == true ||
                response.localidade.isNullOrBlank() ||
                response.uf.isNullOrBlank()
            ) {
                cepError = "CEP não encontrado."
            } else {
                cepCity = response.localidade.orEmpty()
                cepUf = response.uf.orEmpty()
            }
        } catch (_: IOException) {
            cepError = "Sem conexão com a internet."
        } catch (e: HttpException) {
            cepError = "O servidor respondeu com erro ${e.code()}."
        } finally {
            isCepLoading = false
        }
    }

    var draftPhotoFileName by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    fun clearDraftPhoto() {
        draftPhotoFileName?.let { fileName ->
            File(context.cacheDir, fileName).delete()
        }

        draftPhotoFileName = null
    }

    fun selectDraftPhoto(bitmap: Bitmap) {
        val newFileName = saveTemporaryProfilePhoto(
            context,
            bitmap
        )

        if (newFileName != null) {
            clearDraftPhoto()
            draftPhotoFileName = newFileName
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            selectDraftPhoto(bitmap)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bitmap = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }

            if (bitmap != null) {
                selectDraftPhoto(bitmap)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            if (profilePhoto != null) {
                Image(
                    bitmap = profilePhoto.asImageBitmap(),
                    contentDescription = "Foto de perfil",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = userName.take(1).uppercase(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = userName,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        if (profileBio.isNotBlank()) {
            Text(
                text = profileBio,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (profileLocation.isNotBlank()) {
            Text(
                text = profileLocation,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isOwnProfile) {
            OutlinedButton(
                onClick = {
                    editedName = userName
                    editedBio = profileBio
                    editedCep = ""
                    requestedCep = null
                    cepCity = ""
                    cepUf = ""
                    cepError = null
                    isCepLoading = false
                    clearDraftPhoto()
                    showEditDialog = true
                }
            ) {
                Text("Editar perfil")
            }
        }

        if (!isOwnProfile) {
            if (isAlreadyFriends) {
                Button(
                    onClick = {},
                    enabled = false,
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor =
                            MaterialTheme.colorScheme.secondary,
                        disabledContentColor =
                            MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text("✓ Vocês são Amigos")
                }
            } else if (hasSentRequest) {
                Button(
                    onClick = {},
                    enabled = false,
                    colors = ButtonDefaults.buttonColors(
                        disabledContainerColor =
                            MaterialTheme.colorScheme.secondary,
                        disabledContentColor =
                            MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text("Convite enviado")
                }
            } else if (hasReceivedRequest) {
                Text(
                    text = "Esta pessoa te enviou um convite. Aceite no Meu Perfil.",
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Button(
                    onClick = onSendFriendRequest
                ) {
                    Text("Adicionar Amigo")
                }
            }
        }

        if (isOwnProfile && acceptedNotifications.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor =
                        MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Notificações de amizade",
                        fontWeight = FontWeight.Bold
                    )

                    acceptedNotifications.forEach { friend ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${friend.name} aceitou seu pedido de amizade!",
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )

                            TextButton(
                                onClick = {
                                    onDismissNotification(friend.email)
                                }
                            ) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        if (isOwnProfile && pendingRequests.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor =
                        MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Solicitações de Amizade Pendentes",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    pendingRequests.forEach { requester ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = requester.name,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = {
                                    onAcceptRequest(requester.email)
                                }
                            ) {
                                Text("Aceitar")
                            }
                        }
                    }
                }
            }
        }

        if (isOwnProfile) {
            Button(
                onClick = onGoToCommunitiesClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Explorar / Criar Comunidades")
            }
        }

        Text(
            text = "Amigos (${friends.size})",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start)
        )

        if (friends.isEmpty()) {
            Text(
                text = "Nenhum amigo ainda.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 110.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(
                    items = friends,
                    key = { it.email }
                ) { friend ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onFriendClick(friend.email)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor =
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = friend.name,
                            modifier = Modifier.padding(10.dp),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Text(
            text = if (isOwnProfile) {
                "Minhas Comunidades"
            } else {
                "Comunidades"
            },
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start)
        )

        if (joinedCommunities.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhuma comunidade encontrada.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(joinedCommunities) { community ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCommunityClick(community)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor =
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = community,
                            modifier = Modifier.padding(16.dp),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showImageSourceDialog && isOwnProfile) {
        AlertDialog(
            onDismissRequest = {
                showImageSourceDialog = false
            },
            title = {
                Text("Escolher foto")
            },
            text = {
                Text("Como deseja adicionar a foto de perfil?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImageSourceDialog = false
                        cameraLauncher.launch(null)
                    }
                ) {
                    Text("Tirar Foto")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImageSourceDialog = false
                        galleryLauncher.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts
                                    .PickVisualMedia
                                    .ImageOnly
                            )
                        )
                    }
                ) {
                    Text("Escolher da Galeria")
                }
            }
        )
    } else if (showEditDialog && isOwnProfile) {
        val editedPhoto = draftPhotoFileName?.let { fileName ->
            BitmapFactory.decodeFile(
                File(context.cacheDir, fileName).absolutePath
            )
        }

        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
                clearDraftPhoto()
            },
            title = {
                Text("Editar perfil")
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val displayedPhoto = editedPhoto ?: profilePhoto

                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (displayedPhoto != null) {
                            Image(
                                bitmap = displayedPhoto.asImageBitmap(),
                                contentDescription = "Foto de perfil",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = editedName.take(1).uppercase(),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            showImageSourceDialog = true
                        }
                    ) {
                        Text("Escolher foto")
                    }

                    OutlinedTextField(
                        value = editedName,
                        onValueChange = {
                            editedName = it
                        },
                        label = {
                            Text("Nome")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = editedBio,
                        onValueChange = {
                            editedBio = it
                        },
                        label = {
                            Text("Bio")
                        },
                        placeholder = {
                            Text("Escreva um pouco sobre você")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )

                    OutlinedTextField(
                        value = editedCep,
                        onValueChange = { value ->
                            editedCep = value.filter { it.isDigit() }.take(8)
                            requestedCep = null
                            cepCity = ""
                            cepUf = ""
                            cepError = null
                            isCepLoading = false
                        },
                        label = {
                            Text("CEP")
                        },
                        placeholder = {
                            Text("Digite os 8 números do CEP")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            requestedCep = editedCep
                            cepSearchAttempt++
                        },
                        enabled = editedCep.length == 8 && !isCepLoading
                    ) {
                        Text("Buscar cidade")
                    }

                    if (isCepLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Buscando localização...")
                        }
                    } else if (cepError != null) {
                        Text(
                            text = cepError.orEmpty(),
                            color = MaterialTheme.colorScheme.error
                        )

                        OutlinedButton(
                            onClick = {
                                requestedCep = editedCep
                                cepSearchAttempt++
                            }
                        ) {
                            Text("Tentar de novo")
                        }
                    } else if (cepCity.isNotBlank() && cepUf.isNotBlank()) {
                        Text("Localização encontrada: $cepCity - $cepUf")
                    } else if (profileLocation.isNotBlank()) {
                        Text("Localização atual: $profileLocation")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (editedName.isNotBlank()) {
                            onSaveProfile(
                                editedName.trim(),
                                editedBio.trim()
                            )

                            editedPhoto?.let { photo ->
                                onProfilePhotoSelected(photo)
                            }

                            if (cepCity.isNotBlank() && cepUf.isNotBlank()) {
                                onSaveLocation(cepCity, cepUf)
                            }

                            showEditDialog = false
                            clearDraftPhoto()
                        }
                    },
                    enabled = editedName.isNotBlank() && !isCepLoading
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEditDialog = false
                        clearDraftPhoto()
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
