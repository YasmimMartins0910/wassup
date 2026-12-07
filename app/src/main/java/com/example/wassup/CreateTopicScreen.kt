package com.example.wassup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun validateTopic(title: String, content: String): Boolean {
    return title.isNotBlank() && content.isNotBlank()
}

@Composable
fun CreateTopicScreen(
    communityName: String,
    modifier: Modifier = Modifier,
    onSaveTopic: (String, String) -> Unit
) {
    var topicTitle by rememberSaveable { mutableStateOf("") }
    var topicContent by rememberSaveable { mutableStateOf("") }
    var submissionAttempt by rememberSaveable { mutableStateOf(false) }

    val titleError = topicTitle.isBlank()
    val contentError = topicContent.isBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Novo Tópico em $communityName",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = topicTitle,
            onValueChange = { topicTitle = it },
            label = { Text("Título do Tópico") },
            modifier = Modifier.fillMaxWidth(),
            isError = submissionAttempt && titleError,
            supportingText = {
                if (submissionAttempt && titleError) {
                    Text("Digite o título do tópico")
                }
            }
        )

        OutlinedTextField(
            value = topicContent,
            onValueChange = { topicContent = it },
            label = { Text("Escreva sua mensagem...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            isError = submissionAttempt && contentError,
            supportingText = {
                if (submissionAttempt && contentError) {
                    Text("Digite o conteúdo da mensagem")
                }
            }
        )

        Button(
            onClick = {
                submissionAttempt = true
                if (validateTopic(topicTitle, topicContent)) {
                    onSaveTopic(topicTitle, topicContent)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("Publicar Tópico")
        }
    }
}