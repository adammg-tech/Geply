package com.adammg.geply.ui.messages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.data.SmsLogMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class MessageFilter {
    ALL,
    RECEIVED_COMMANDS,
    SENT_REPLIES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    repository: GeplyRepository
) {
    val messageLogs by repository.messageLogs.collectAsState()
    var selectedFilter by remember { mutableStateOf(MessageFilter.ALL) }
    var selectedMsgForDetail by remember { mutableStateOf<SmsLogMessage?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(messageLogs.size) {
        if (messageLogs.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(3000L)
            repository.refreshLogs()
        }
    }

    val filteredMessages = remember(messageLogs, selectedFilter) {
        messageLogs.filter { msg ->
            when (selectedFilter) {
                MessageFilter.ALL -> true
                MessageFilter.RECEIVED_COMMANDS -> msg.isIncoming
                MessageFilter.SENT_REPLIES -> !msg.isIncoming
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("SMS Messages & Log", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${messageLogs.size} Messages Transmitted",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (messageLogs.isNotEmpty()) {
                        IconButton(onClick = { repository.clearMessageLogs() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear messages")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    repository.refreshLogs()
                    delay(300)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == MessageFilter.ALL,
                        onClick = { selectedFilter = MessageFilter.ALL },
                        label = { Text("All (${messageLogs.size})") }
                    )
                    FilterChip(
                        selected = selectedFilter == MessageFilter.RECEIVED_COMMANDS,
                        onClick = { selectedFilter = MessageFilter.RECEIVED_COMMANDS },
                        label = { Text("Commands") }
                    )
                    FilterChip(
                        selected = selectedFilter == MessageFilter.SENT_REPLIES,
                        onClick = { selectedFilter = MessageFilter.SENT_REPLIES },
                        label = { Text("Sent Replies") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No SMS transaction history logged.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredMessages, key = { it.id }) { msg ->
                            SmsMessageCard(
                                msg = msg,
                                onClick = { selectedMsgForDetail = msg }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedMsgForDetail?.let { msg ->
        MessageDetailDialog(
            msg = msg,
            onDismiss = { selectedMsgForDetail = null }
        )
    }
}

@Composable
private fun SmsMessageCard(
    msg: SmsLogMessage,
    onClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (msg.isIncoming) Icons.AutoMirrored.Filled.CallReceived else Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = if (msg.isIncoming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(msg.contactName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(msg.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "SIM ${msg.simSlot} • ${msg.status}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Command: ${msg.command}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = msg.replyText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = dateFormat.format(Date(msg.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MessageDetailDialog(
    msg: SmsLogMessage,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SMS Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Sender / Recipient", msg.contactName)
                DetailRow("Phone Number", msg.phoneNumber)
                DetailRow("Command Received", msg.command)
                DetailRow("SIM Slot", "SIM ${msg.simSlot}")
                DetailRow("Transmission Status", msg.status)
                DetailRow("Timestamp", dateFormat.format(Date(msg.timestamp)))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Full Reply Payload Text:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg.replyText,
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}
