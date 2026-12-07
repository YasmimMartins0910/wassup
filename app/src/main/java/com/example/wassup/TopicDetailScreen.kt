
package com.example.wassup

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopicDetailScreen(
    topicTitle: String,
    topicContent: String,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    topicPost: TopicPost? = null,
    currentUserEmail: String = "",
    userProfiles: Map<String, UserProfileData> = emptyMap(),
    onUserClick: (String) -> Unit = {},
    onEditTopic: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteTopic: (String) -> Unit = {},
    onAddComment: (String, String) -> Unit = { _, _ -> },
    onEditComment: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteComment: (String, String) -> Unit = { _, _ -> }
) {
    var commentText by rememberSaveable(topicPost?.id) {
        mutableStateOf("")
    }

    var editingTopic by rememberSaveable(topicPost?.id) {
        mutableStateOf(false)
    }

    var editedTitle by rememberSaveable(topicPost?.id) {
        mutableStateOf("")
    }

    var editedContent by rememberSaveable(topicPost?.id) {
        mutableStateOf("")
    }

    var editingCommentId by rememberSaveable(topicPost?.id) {
        mutableStateOf<String?>(null)
    }

    var editedCommentText by rememberSaveable(topicPost?.id) {
        mutableStateOf("")
    }

    val isTopicAuthor =
        topicPost != null &&
                currentUserEmail.isNotBlank() &&
                topicPost.authorEmail == currentUserEmail

    val isMember =
        topicPost != null &&
                currentUserEmail.isNotBlank() &&
                (
                        topicPost.communityName == "Wassup" ||
                                topicPost.communityName == "FAQ" ||
                                topicPost.communityName in userProfiles[currentUserEmail]
                            ?.joinedCommunities.orEmpty()
                        )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = topicPost?.title ?: topicTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        if (topicPost != null) {
            TopicAuthorRow(
                email = topicPost.authorEmail,
                createdAt = topicPost.createdAt,
                userProfiles = userProfiles,
                onUserClick = onUserClick
            )

            if (isTopicAuthor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            editedTitle = topicPost.title
                            editedContent = topicPost.content
                            editingTopic = true
                        },
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 0.dp
                        )
                    ) {
                        Text(
                            text = "Editar",
                            fontSize = 14.sp
                        )
                    }

                    TextButton(
                        onClick = {
                            onDeleteTopic(topicPost.id)
                        },
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 0.dp
                        )
                    ) {
                        Text(
                            text = "Apagar",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = topicPost?.content ?: topicContent,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (topicPost?.editedAt != null) {
                    Text(
                        text = "editado",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (topicPost != null) {
            HorizontalDivider()

            Text(
                text = "Respostas (${topicPost.comments.size})",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (topicPost.comments.isEmpty()) {
                Text(
                    text = "Nenhuma resposta ainda.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            topicPost.comments.forEach { comment ->
                val isCommentAuthor =
                    currentUserEmail.isNotBlank() &&
                            comment.authorEmail == currentUserEmail

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TopicAuthorRow(
                            email = comment.authorEmail,
                            createdAt = comment.createdAt,
                            userProfiles = userProfiles,
                            onUserClick = onUserClick
                        )

                        if (comment.deleted) {
                            Text(
                                text = "Comentário apagado",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = comment.content,
                                fontSize = 16.sp
                            )

                            if (comment.editedAt != null) {
                                Text(
                                    text = "editado",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isCommentAuthor) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            editingCommentId = comment.id
                                            editedCommentText = comment.content
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = 8.dp,
                                            vertical = 0.dp
                                        )
                                    ) {
                                        Text(
                                            text = "Editar",
                                            fontSize = 14.sp
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            onDeleteComment(
                                                topicPost.id,
                                                comment.id
                                            )
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = 8.dp,
                                            vertical = 0.dp
                                        )
                                    ) {
                                        Text(
                                            text = "Apagar",
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isMember) {
                HorizontalDivider()

                Text(
                    text = "Escrever resposta",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = commentText,
                    onValueChange = {
                        commentText = it
                    },
                    label = {
                        Text("Sua resposta")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    minLines = 3
                )

                Button(
                    onClick = {
                        if (isMember && commentText.isNotBlank()) {
                            onAddComment(
                                topicPost.id,
                                commentText.trim()
                            )
                            commentText = ""
                        }
                    },
                    enabled = commentText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Publicar Resposta")
                }
            }
        }

        OutlinedButton(
            onClick = onBackClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Voltar")
        }
    }

    if (editingTopic && topicPost != null) {
        AlertDialog(
            onDismissRequest = {
                editingTopic = false
            },
            title = {
                Text("Editar tópico")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = {
                            editedTitle = it
                        },
                        label = {
                            Text("Título do tópico")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editedContent,
                        onValueChange = {
                            editedContent = it
                        },
                        label = {
                            Text("Conteúdo")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEditTopic(
                            topicPost.id,
                            editedTitle.trim(),
                            editedContent.trim()
                        )
                        editingTopic = false
                    },
                    enabled = editedTitle.isNotBlank() &&
                            editedContent.isNotBlank()
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingTopic = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (editingCommentId != null && topicPost != null) {
        AlertDialog(
            onDismissRequest = {
                editingCommentId = null
            },
            title = {
                Text("Editar comentário")
            },
            text = {
                OutlinedTextField(
                    value = editedCommentText,
                    onValueChange = {
                        editedCommentText = it
                    },
                    label = {
                        Text("Comentário")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        editingCommentId?.let { commentId ->
                            onEditComment(
                                topicPost.id,
                                commentId,
                                editedCommentText.trim()
                            )
                        }
                        editingCommentId = null
                    },
                    enabled = editedCommentText.isNotBlank()
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingCommentId = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun TopicAuthorRow(
    email: String,
    createdAt: Long,
    userProfiles: Map<String, UserProfileData>,
    onUserClick: (String) -> Unit
) {
    val userName = userProfiles[email]?.name
        ?: if (email.isBlank()) {
            "Autor não identificado"
        } else {
            email.substringBefore("@")
        }

    val canOpenProfile =
        email.isNotBlank() && userProfiles.containsKey(email)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canOpenProfile) {
                onUserClick(email)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = userName.take(1).uppercase(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = userName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = formatPublicationDate(createdAt),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatPublicationDate(timestamp: Long): String {
    if (timestamp <= 0L) {
        return "Data não registrada"
    }

    val formatter = SimpleDateFormat(
        "dd/MM/yyyy 'às' HH:mm",
        Locale("pt", "BR")
    )

    return formatter.format(Date(timestamp))
}
