
package com.example.wassup

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun validateCommunity(name: String, description: String): Boolean {
    return name.isNotBlank() && description.isNotBlank()
}

@Composable
fun CreateCommunityScreen(
    modifier: Modifier = Modifier,
    onCommunityClick: (String) -> Unit,
    onSaveCommunity: (String, String, Bitmap?) -> Boolean,
    joinedCommunities: List<String> = listOf("Wassup", "FAQ"),
    availableCommunities: List<String> = listOf("Wassup", "FAQ"),
    createdCommunities: List<String> = emptyList()
) {
    val context = LocalContext.current

    var communityName by rememberSaveable {
        mutableStateOf("")
    }

    var communityDescription by rememberSaveable {
        mutableStateOf("")
    }

    var submissionAttempt by rememberSaveable {
        mutableStateOf(false)
    }

    var capturedImage by rememberSaveable {
        mutableStateOf<Bitmap?>(null)
    }

    var showImageSourceDialog by rememberSaveable {
        mutableStateOf(false)
    }

    var isSearchActive by rememberSaveable {
        mutableStateOf(false)
    }

    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }

    var creationError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val myCreatedCommunities = createdCommunities.distinct()

    val myJoinedCommunities = joinedCommunities
        .distinct()
        .filterNot { community ->
            community in myCreatedCommunities
        }

    val searchTerm = searchQuery.trim()

    val filteredCommunities = if (searchTerm.isBlank()) {
        emptyList()
    } else {
        availableCommunities
            .distinct()
            .filter { community ->
                community.startsWith(
                    searchTerm,
                    ignoreCase = true
                ) || community.split(' ', '-', '_').any { word ->
                    word.startsWith(
                        searchTerm,
                        ignoreCase = true
                    )
                }
            }
            .sorted()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedImage = bitmap
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            capturedImage = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(
                        ImageDecoder.createSource(
                            context.contentResolver,
                            uri
                        )
                    )
                } else {
                    MediaStore.Images.Media.getBitmap(
                        context.contentResolver,
                        uri
                    )
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    val nameError = communityName.isBlank()
    val descriptionError = communityDescription.isBlank()

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedButton(
                onClick = {
                    searchQuery = ""
                    isSearchActive = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar",
                    modifier = Modifier.padding(end = 8.dp)
                )

                Text("Buscar Comunidades")
            }

            Text(
                text = "Nova Comunidade",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Surface(
                modifier = Modifier
                    .size(80.dp)
                    .clickable {
                        showImageSourceDialog = true
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val image = capturedImage

                    if (image != null) {
                        Image(
                            bitmap = image.asImageBitmap(),
                            contentDescription = "Foto da comunidade",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Adicionar foto da comunidade",
                            modifier = Modifier.padding(24.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Foto da Comunidade",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = communityName,
                onValueChange = {
                    communityName = it
                    creationError = null
                },
                label = {
                    Text("Nome da Comunidade")
                },
                modifier = Modifier.fillMaxWidth(),
                isError = submissionAttempt && nameError,
                supportingText = {
                    if (submissionAttempt && nameError) {
                        Text("Digite o nome da comunidade")
                    }
                }
            )

            OutlinedTextField(
                value = communityDescription,
                onValueChange = {
                    communityDescription = it
                    creationError = null
                },
                label = {
                    Text("Descrição (Ex: Tópicos sobre backend)")
                },
                modifier = Modifier.fillMaxWidth(),
                isError = submissionAttempt && descriptionError,
                supportingText = {
                    if (submissionAttempt && descriptionError) {
                        Text("Digite a descrição da comunidade")
                    }
                }
            )

            if (creationError != null) {
                Text(
                    text = creationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
            }

            Button(
                onClick = {
                    submissionAttempt = true
                    creationError = null

                    if (
                        validateCommunity(
                            communityName,
                            communityDescription
                        )
                    ) {
                        val name = communityName.trim()
                        val description = communityDescription.trim()

                        val alreadyExists = availableCommunities.any {
                            it.equals(name, ignoreCase = true)
                        }

                        if (alreadyExists) {
                            creationError =
                                "Já existe uma comunidade com esse nome."
                        } else {
                            val saved = onSaveCommunity(
                                name,
                                description,
                                capturedImage
                            )

                            if (saved) {
                                communityName = ""
                                communityDescription = ""
                                capturedImage = null
                                submissionAttempt = false
                            } else {
                                creationError =
                                    "Não foi possível salvar a comunidade."
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Ícone de adicionar nova comunidade",
                    modifier = Modifier.padding(end = 8.dp)
                )

                Text("Criar Comunidade")
            }

            HorizontalDivider()

            Text(
                text = "Comunidades que criei",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )

            if (myCreatedCommunities.isEmpty()) {
                Text(
                    text = "Você ainda não criou nenhuma comunidade.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(myCreatedCommunities) { community ->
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

            HorizontalDivider()

            Text(
                text = "Comunidades que participo",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )

            if (myJoinedCommunities.isEmpty()) {
                Text(
                    text = "Você ainda não participa de nenhuma comunidade.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 250.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(myJoinedCommunities) { community ->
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

        if (showImageSourceDialog) {
            AlertDialog(
                onDismissRequest = {
                    showImageSourceDialog = false
                },
                title = {
                    Text("Escolher foto")
                },
                text = {
                    Text("Como deseja adicionar a foto da comunidade?")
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
        }

        if (isSearchActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)
                    )
                    .clickable {
                        isSearchActive = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(400.dp)
                        .clickable(enabled = false) {},
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Buscar Comunidade",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                            },
                            label = {
                                Text("Digite o nome...")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        if (searchTerm.isBlank()) {
                            Text(
                                text = "Digite o nome de uma comunidade para buscar.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (filteredCommunities.isEmpty()) {
                            Text(
                                text = "Nenhuma comunidade encontrada.",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredCommunities) { community ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                isSearchActive = false
                                                searchQuery = ""
                                                onCommunityClick(community)
                                            }
                                    ) {
                                        Text(
                                            text = community,
                                            modifier = Modifier.padding(16.dp),
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
