
package com.example.wassup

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CommunityDetailScreen(
    communityName: String,
    modifier: Modifier = Modifier,
    communityImage: Bitmap? = null,
    onCreateTopicClick: () -> Unit,
    onTopicClick: (String, String) -> Unit,
    onBackClick: () -> Unit,
    topicsList: List<Pair<String, String>>,
    topicPosts: List<TopicPost>? = null,
    currentUserEmail: String = "",
    userProfiles: Map<String, UserProfileData> = emptyMap(),
    onTopicPostClick: (String) -> Unit = {},
    onUserClick: (String) -> Unit = {},
    onDeleteTopic: (String) -> Unit = {},
    isMember: Boolean = true,
    onJoinCommunity: () -> Unit = {},
    communityDescription: String = "",
    isCreator: Boolean = false,
    onChangeCommunityPhoto: (Bitmap) -> Unit = {},
    onSaveCommunityDescription: (String) -> Unit = {}
) {
    val context = LocalContext.current

    var showImageSourceDialog by rememberSaveable(communityName) {
        mutableStateOf(false)
    }

    var showDescriptionDialog by rememberSaveable(communityName) {
        mutableStateOf(false)
    }

    var editedDescription by rememberSaveable(communityName) {
        mutableStateOf(communityDescription)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null && isCreator) {
            onChangeCommunityPhoto(bitmap)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && isCreator) {
            val bitmap = try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Exception) {
                null
            }

            if (bitmap != null) {
                onChangeCommunityPhoto(bitmap)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(88.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (communityImage != null) {
                        Image(
                            bitmap = communityImage.asImageBitmap(),
                            contentDescription = "Foto da comunidade",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = communityName.take(1).uppercase(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isCreator) {
                Surface(
                    modifier = Modifier
                        .size(28.dp)
                        .clickable {
                            showImageSourceDialog = true
                        },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 4.dp
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar foto",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = communityName,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bio da comunidade",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    if (isCreator) {
                        IconButton(
                            onClick = {
                                editedDescription = communityDescription
                                showDescriptionDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar bio"
                            )
                        }
                    }
                }

                Text(
                    text = if (communityDescription.isNotBlank()) {
                        communityDescription
                    } else {
                        "Sem descrição."
                    },
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isMember) {
            Button(
                onClick = onCreateTopicClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Criar Novo Tópico")
            }
        } else {
            Button(
                onClick = onJoinCommunity,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Entrar na Comunidade")
            }
        }

        HorizontalDivider()

        Text(
            text = "Tópicos da Comunidade",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
        ) {
            if (topicPosts != null) {
                if (topicPosts.isEmpty()) {
                    Text(
                        text = "Nenhum tópico criado ainda.",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(
                            items = topicPosts,
                            key = { it.id }
                        ) { topic ->
                            val authorName =
                                userProfiles[topic.authorEmail]?.name
                                    ?: if (topic.authorEmail.isBlank()) {
                                        "Autor não identificado"
                                    } else {
                                        topic.authorEmail.substringBefore("@")
                                    }

                            val isAuthor =
                                currentUserEmail.isNotBlank() &&
                                        currentUserEmail == topic.authorEmail

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onTopicPostClick(topic.id)
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = topic.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.weight(1f)
                                        )

                                        if (isAuthor) {
                                            IconButton(
                                                onClick = {
                                                    onDeleteTopic(topic.id)
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Apagar tópico",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement =
                                            Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    MaterialTheme.colorScheme.primaryContainer
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = authorName
                                                    .take(1)
                                                    .uppercase(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }

                                        Column(
                                            verticalArrangement =
                                                Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = authorName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = if (
                                                    topic.authorEmail.isNotBlank()
                                                ) {
                                                    Modifier.clickable {
                                                        onUserClick(topic.authorEmail)
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )

                                            Text(
                                                text = formatTopicDate(
                                                    topic.createdAt
                                                ),
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (topic.editedAt != null) {
                                        Text(
                                            text = "editado",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (topicsList.isEmpty()) {
                    Text(
                        text = "Nenhum tópico criado ainda.",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(topicsList) { (title, content) ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onTopicClick(title, content)
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text(
                                    text = title,
                                    modifier = Modifier.padding(10.dp),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onBackClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar para a Lista")
        }
    }

    if (showImageSourceDialog && isCreator) {
        AlertDialog(
            onDismissRequest = {
                showImageSourceDialog = false
            },
            title = {
                Text("Escolher foto")
            },
            text = {
                Text("Como deseja alterar a foto da comunidade?")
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

    if (showDescriptionDialog && isCreator) {
        AlertDialog(
            onDismissRequest = {
                showDescriptionDialog = false
            },
            title = {
                Text("Editar bio da comunidade")
            },
            text = {
                OutlinedTextField(
                    value = editedDescription,
                    onValueChange = {
                        editedDescription = it
                    },
                    label = {
                        Text("Bio")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCommunityDescription(
                            editedDescription.trim()
                        )
                        showDescriptionDialog = false
                    }
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDescriptionDialog = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun formatTopicDate(timestamp: Long): String {
    if (timestamp <= 0L) {
        return "Data não registrada"
    }

    val formatter = SimpleDateFormat(
        "dd/MM/yyyy 'às' HH:mm",
        Locale("pt", "BR")
    )

    return formatter.format(Date(timestamp))
}
