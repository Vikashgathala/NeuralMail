package com.vikash.neuralmail.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vikash.neuralmail.ui.theme.NeuralMailTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLogin: (String, String) -> Unit,
    errorMessage: String?,
    isLoading: Boolean,
    isAutoLogin: Boolean
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val emailScaleAnim = remember { Animatable(1f) }
    val passScaleAnim = remember { Animatable(1f) }

    val effectiveLoading = isLoading && !isAutoLogin
    val canLogin = email.isNotBlank() && password.isNotBlank() && !effectiveLoading && !isAutoLogin

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Top-left brand
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mail,
                    contentDescription = "Neural Mail",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Neural Mail",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Fast • Secure • Minimal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Auto-login status row
            AnimatedVisibility(
                visible = isAutoLogin,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Trying auto login…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val cardColor = MaterialTheme.colorScheme.surfaceVariant

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = cardColor
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                        .blur(if (isAutoLogin) 6.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome to",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Neural Mail",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val scope = rememberCoroutineScopeSafe()

                    OutlinedTextField(
                        value = email,
                        onValueChange = { new ->
                            email = new
                            bounce(scope, emailScaleAnim)
                        },
                        enabled = !isAutoLogin,
                        label = { Text("Email") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth(0.96f)
                            .scale(emailScaleAnim.value)
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { new ->
                            password = new
                            bounce(scope, passScaleAnim)
                        },
                        enabled = !isAutoLogin,
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible)
                                        Icons.Default.VisibilityOff
                                    else
                                        Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible)
                            VisualTransformation.None
                        else
                            PasswordVisualTransformation(),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth(0.96f)
                            .scale(passScaleAnim.value)
                    )

                    if (errorMessage != null && !isAutoLogin) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))


                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxW = maxWidth
                        val targetWidth =
                            if (effectiveLoading) 56.dp else maxW
                        val targetHeight =
                            if (effectiveLoading) 56.dp else 52.dp

                        val animatedWidth by androidx.compose.animation.core.animateDpAsState(
                            targetValue = targetWidth,
                            animationSpec = tween(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing
                            ),
                            label = "loginWidth"
                        )
                        val animatedHeight by androidx.compose.animation.core.animateDpAsState(
                            targetValue = targetHeight,
                            animationSpec = tween(
                                durationMillis = 220,
                                easing = FastOutSlowInEasing
                            ),
                            label = "loginHeight"
                        )

                        Button(
                            onClick = { onLogin(email.trim(), password) },
                            enabled = canLogin,
                            modifier = Modifier
                                .width(animatedWidth)
                                .height(animatedHeight),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            if (effectiveLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(
                                    text = "Login",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {val uriHandler = LocalUriHandler.current
                TextButton(
                    onClick = { uriHandler.openUri("https://docs.google.com/forms/d/e/1FAIpQLSe4rVASkFoD_XNkTe9Ppnd01BcXp-AJA7y0KlBqL3DKuS4tZw/viewform?usp=publish-editor") },

                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = cardColor,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("Need help?")
                }

                TextButton(
                    onClick = { uriHandler.openUri("https://docs.google.com/forms/d/e/1FAIpQLSdg6NZlaU0FIDjWJ9eO-KKdrpcUOOBoFSVcu8HGOCJCcYtMwg/viewform?usp=header") },

                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = cardColor,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("Request account")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Neural Mail · Experimental version.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


@Composable
private fun rememberCoroutineScopeSafe(): CoroutineScope {
    return androidx.compose.runtime.rememberCoroutineScope()
}


private fun bounce(scope: CoroutineScope, anim: Animatable<Float, *>) {
    scope.launch {
        anim.snapTo(1f)
        anim.animateTo(
            targetValue = 1.03f,
            animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing)
        )
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginScreenPreview() {
    NeuralMailTheme {
        LoginScreen(
            onLogin = { _, _ -> },
            errorMessage = "Invalid credentials",
            isLoading = false,
            isAutoLogin = false
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginScreenAutoPreview() {
    NeuralMailTheme {
        LoginScreen(
            onLogin = { _, _ -> },
            errorMessage = null,
            isLoading = true,
            isAutoLogin = true
        )
    }
}
