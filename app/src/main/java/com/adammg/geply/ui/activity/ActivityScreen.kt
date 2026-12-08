package com.adammg.geply.ui.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adammg.geply.data.ActivityItem
import com.adammg.geply.data.ActivityStatus
import com.adammg.geply.data.GeplyRepository
import com.adammg.geply.ui.onboarding.StatusBadge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class ActivityFilter {
    ALL,
    SUCCESSFUL,
    FAILED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    repository: GeplyRepository
) {
    val activityLogs by repository.activityLogs.collectAsState()
    var selectedFilter by remember { mutableStateOf(ActivityFilter.ALL) }
    var selectedItemForDetail by remember { mutableStateOf<ActivityItem?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    LaunchedEffect(activityLogs.size) {
        if (activityLogs.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(3000L)
            repository.refreshLogs()
        }
    }

    val filteredLogs = remember(activityLogs, selectedFilter) {
        activityLogs.filter { log ->
            when (selectedFilter) {
                ActivityFilter.ALL -> true
                ActivityFilter.SUCCESSFUL -> log.status == ActivityStatus.SUCCESS
                ActivityFilter.FAILED -> log.status == ActivityStatus.FAILED
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Location Request History", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${activityLogs.size} Total Log Entries",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (activityLogs.isNotEmpty()) {
                        IconButton(onClick = { repository.clearActivityLogs() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs")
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
                // Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == ActivityFilter.ALL,
                        onClick = { selectedFilter = ActivityFilter.ALL },
                        label = { Text("All (${activityLogs.size})") }
                    )
                    FilterChip(
                        selected = selectedFilter == ActivityFilter.SUCCESSFUL,
                        onClick = { selectedFilter = ActivityFilter.SUCCESSFUL },
                        label = { Text("Successful (${activityLogs.count { it.status == ActivityStatus.SUCCESS }})") }
                    )
                    FilterChip(
                        selected = selectedFilter == ActivityFilter.FAILED,
                        onClick = { selectedFilter = ActivityFilter.FAILED },
                        label = { Text("Failed (${activityLogs.count { it.status == ActivityStatus.FAILED }})") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No request activity logs found.",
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
                        items(filteredLogs, key = { it.id }) { log ->
                            ActivityLogCard(
                                log = log,
                                onClick = { selectedItemForDetail = log }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedItemForDetail?.let { item ->
        ActivityDetailDialog(
            item = item,
            onDismiss = { selectedItemForDetail = null }
        )
    }
}

@Composable
private fun ActivityLogCard(
    log: ActivityItem,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(log.contactName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(log.phoneNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusBadge(isGranted = log.status == ActivityStatus.SUCCESS, falseLabel = "Failed")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Command: ${log.requestType} • SIM ${log.simSlot}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )

            log.coordinatesStr?.let { coords ->
                Text(
                    text = "Payload: $coords",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            log.failureReason?.let { reason ->
                Text(
                    text = "Reason: $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateFormat.format(Date(log.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ActivityDetailDialog(
    item: ActivityItem,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request Activity Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Requester Contact", item.contactName)
                DetailRow("Phone Number", item.phoneNumber)
                DetailRow("Request Type", item.requestType)
                DetailRow("Timestamp", dateFormat.format(Date(item.timestamp)))
                DetailRow("SIM Slot Used", "SIM ${item.simSlot}")
                DetailRow("Execution Status", item.status.name)

                item.coordinatesStr?.let { DetailRow("Coordinates", it) }
                item.accuracyMeters?.let { DetailRow("GPS Accuracy", "${it}m") }
                item.batteryPct?.let { DetailRow("Battery at Response", "${it}%") }
                item.failureReason?.let { DetailRow("Failure Reason", it) }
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
