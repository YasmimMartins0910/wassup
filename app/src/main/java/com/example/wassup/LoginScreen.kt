
package com.example.wassup

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun LoginScreen(
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isRegistering by rememberSaveable {
        mutableStateOf(false)
    }

    var name by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var password by rememberSaveable {
        mutableStateOf("")
    }

    var confirmPassword by rememberSaveable {
        mutableStateOf("")
    }

    var nameError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var emailError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var passwordError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var confirmPasswordError by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val wassupFont = FontFamily(
        Font(
            R.font.fredoka_bold,
            weight = FontWeight.Bold
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 80.dp,
                bottom = 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Wassup",
            fontSize = 40.sp,
            fontFamily = wassupFont,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "A sua rede social",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (isRegistering) {
            Text(
                text = "Criar conta",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                    onClearError()
                },
                label = {
                    Text("Nome")
                },
                placeholder = {
                    Text("Seu nome")
                },
                isError = nameError != null,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (nameError != null) {
                Text(
                    text = nameError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
            }
        }

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                emailError = null
                onClearError()
            },
            label = {
                Text("E-mail")
            },
            placeholder = {
                Text("exemplo@email.com")
            },
            isError = emailError != null,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (emailError != null) {
            Text(
                text = emailError.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                passwordError = null
                onClearError()
            },
            label = {
                Text("Senha")
            },
            placeholder = {
                Text("******")
            },
            isError = passwordError != null,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation()
        )

        if (passwordError != null) {
            Text(
                text = passwordError.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        if (isRegistering) {
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    confirmPasswordError = null
                    onClearError()
                },
                label = {
                    Text("Confirmar senha")
                },
                placeholder = {
                    Text("******")
                },
                isError = confirmPasswordError != null,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )

            if (confirmPasswordError != null) {
                Text(
                    text = confirmPasswordError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        Button(
            onClick = {
                onClearError()

                val normalizedEmail = email.trim()
                    .lowercase(Locale.ROOT)

                emailError = when {
                    normalizedEmail.isBlank() ->
                        "Preencha o e-mail!"

                    !Patterns.EMAIL_ADDRESS.matcher(
                        normalizedEmail
                    ).matches() ->
                        "Digite um e-mail válido."

                    else -> null
                }

                passwordError = when {
                    password.isBlank() ->
                        "Preencha a senha!"

                    isRegistering && password.length < 4 ->
                        "A senha deve ter pelo menos 4 caracteres."

                    else -> null
                }

                if (isRegistering) {
                    nameError = if (name.isBlank()) {
                        "Preencha o nome!"
                    } else {
                        null
                    }

                    confirmPasswordError = when {
                        confirmPassword.isBlank() ->
                            "Confirme a senha!"

                        confirmPassword != password ->
                            "As senhas não coincidem."

                        else -> null
                    }
                } else {
                    nameError = null
                    confirmPasswordError = null
                }

                val isValid =
                    emailError == null &&
                            passwordError == null &&
                            nameError == null &&
                            confirmPasswordError == null

                if (isValid) {
                    if (isRegistering) {
                        onRegister(
                            name.trim(),
                            normalizedEmail,
                            password
                        )
                    } else {
                        onLogin(
                            normalizedEmail,
                            password
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = if (isRegistering) {
                    "Criar conta"
                } else {
                    "Entrar"
                },
                fontSize = 18.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isRegistering) {
                    "Já tem uma conta?"
                } else {
                    "Não tem uma conta?"
                },
                fontSize = 18.sp
            )

            TextButton(
                onClick = {
                    isRegistering = !isRegistering
                    password = ""
                    confirmPassword = ""
                    nameError = null
                    emailError = null
                    passwordError = null
                    confirmPasswordError = null
                    onClearError()
                }
            ) {
                Text(
                    text = if (isRegistering) {
                        "Entrar"
                    } else {
                        "Criar conta"
                    },
                    fontSize = 18.sp
                )
            }
        }
    }
}
