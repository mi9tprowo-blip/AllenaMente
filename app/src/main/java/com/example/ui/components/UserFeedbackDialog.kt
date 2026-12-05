package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedbackCategory
import com.example.data.model.UiState

private const val MAX_FEEDBACK_CHARS = 1000
private const val MIN_FEEDBACK_CHARS = 5

/**
 * Simple Material 3 feedback dialog allowing users on the main dashboard to report bugs
 * or suggest improvements directly to the development team (stored in Firestore `/feedback`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserFeedbackDialog(
    submitState: UiState<String>,
    isProvisionalMode: Boolean,
    onSubmit: (FeedbackCategory, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(FeedbackCategory.IMPROVEMENT) }
    var message by remember { mutableStateOf("") }

    val isSubmitting = submitState is UiState.Loading
    val trimmedLength = message.trim().length
    val canSubmit = !isSubmitting && !isProvisionalMode && trimmedLength in MIN_FEEDBACK_CHARS..MAX_FEEDBACK_CHARS

    LaunchedEffect(submitState) {
        if (submitState is UiState.Success) {
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        modifier = Modifier.testTag("user_feedback_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Feedback,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Invia Feedback al Team",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Segnala un problema o proponi un miglioramento: il messaggio viene salvato su Cloud Firestore per gli sviluppatori.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FeedbackCategory.entries.forEach { category ->
                        val catIcon = when (category) {
                            FeedbackCategory.BUG -> Icons.Rounded.BugReport
                            FeedbackCategory.IMPROVEMENT -> Icons.Rounded.Lightbulb
                            FeedbackCategory.OTHER -> Icons.Rounded.ChatBubbleOutline
                        }
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { if (!isSubmitting) selectedCategory = category },
                            leadingIcon = {
                                Icon(
                                    imageVector = catIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(category.shortLabelIt) },
                            modifier = Modifier.testTag("feedback_category_${category.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { incoming ->
                        if (incoming.length <= MAX_FEEDBACK_CHARS) {
                            message = incoming
                        }
                    },
                    enabled = !isSubmitting && !isProvisionalMode,
                    label = { Text(selectedCategory.labelIt) },
                    placeholder = {
                        Text(
                            when (selectedCategory) {
                                FeedbackCategory.BUG -> "Descrivi cosa è successo e in quale schermata o gioco..."
                                FeedbackCategory.IMPROVEMENT -> "Raccontaci la tua idea o funzione desiderata..."
                                FeedbackCategory.OTHER -> "Scrivi qui il tuo messaggio per il team..."
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (trimmedLength in 1 until MIN_FEEDBACK_CHARS) {
                                    "Minimo $MIN_FEEDBACK_CHARS caratteri"
                                } else {
                                    ""
                                }
                            )
                            Text("${message.length}/$MAX_FEEDBACK_CHARS")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_message_input")
                )

                if (isProvisionalMode) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "In modalità provvisoria l'invio cloud è disabilitato. Accedi con Google per inviare il feedback su Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (submitState is UiState.Error) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = submitState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedCategory, message) },
                enabled = canSubmit,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("feedback_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Invio…")
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Invia")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("feedback_cancel_button")
            ) {
                Text("Annulla")
            }
        }
    )
}
