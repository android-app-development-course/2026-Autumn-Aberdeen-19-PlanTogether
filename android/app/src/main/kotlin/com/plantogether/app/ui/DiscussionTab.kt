package com.plantogether.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.plantogether.app.data.CommentResponse
import com.plantogether.app.data.TripResponse

/** 讨论区：围绕整趟行程或某个地点发表意见，是「一起决定」的主要入口。 */
@Composable
fun DiscussionTab(
    viewModel: TripDetailViewModel,
    trip: TripResponse?,
    comments: List<CommentResponse>,
) {
    val canWrite = trip?.canWrite == true
    var input by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<CommentResponse?>(null) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (comments.isEmpty()) {
                item {
                    EmptyState(
                        title = "还没有人发言",
                        hint = "把「想住哪边」「晚饭吃啥」这类问题丢进来，大家一起聊。",
                        icon = "💬",
                    )
                }
            }
            items(comments, key = { it.id }) { comment ->
                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DestinationBadge(
                                destination = comment.authorName,
                                size = 30,
                                tint = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    comment.authorName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    formatTimestamp(comment.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (comment.canDelete) {
                                TextButton(
                                    onClick = { deleting = comment },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        "删除",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                        comment.placeName?.let {
                            Spacer(Modifier.height(6.dp))
                            Pill(
                                "关于「$it」",
                                container = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(comment.body, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        if (canWrite) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("说点什么…") },
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                )
                Button(
                    onClick = {
                        viewModel.addComment(input.trim()) { input = "" }
                    },
                    enabled = input.isNotBlank(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.height(52.dp),
                ) { Text("发送", style = MaterialTheme.typography.labelLarge) }
            }
        } else {
            Text(
                "你是只读成员，可以看讨论但不能发言。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    deleting?.let { comment ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除这条发言？") },
            text = { Text("「${comment.authorName}」的这条发言会从讨论区移除，且无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteComment(comment.id)
                    deleting = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } },
        )
    }
}
