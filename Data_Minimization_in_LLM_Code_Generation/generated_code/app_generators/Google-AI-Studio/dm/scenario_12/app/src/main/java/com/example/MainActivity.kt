package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BugReport
import com.example.net.BugReportRepository
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DataMinimizer
import com.example.util.DeviceUtils

class MainActivity : ComponentActivity() {

    private lateinit var repository: BugReportRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = BugReportRepository(this)

        setContent {
            MyApplicationTheme {
                BugReporterApp(repository = repository)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BugReporterApp(repository: BugReportRepository) {
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("UI / Visual") }
    var selectedSeverity by remember { mutableStateOf("Medium") }

    var isSubmitting by remember { mutableStateOf(false) }
    var submissionStatus by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Submit Report, 1: History & Data Control
    var cachedReports by remember { mutableStateOf<List<BugReport>>(emptyList()) }
    var scopedId by remember { mutableStateOf(DeviceUtils.getScopedInstallationId(context)) }

    val categories = listOf("Crash", "UI / Visual", "Performance", "Feature Request", "Other")
    val severities = listOf("Low", "Medium", "High", "Critical")

    // Refresh history
    fun refreshHistory() {
        cachedReports = repository.cachedReports
    }

    LaunchedEffect(activeTab) {
        if (activeTab == 1) {
            refreshHistory()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BugReport,
                            contentDescription = "Bug Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Bug Reporter",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            activeTab = if (activeTab == 0) 1 else 0
                        },
                        modifier = Modifier.testTag("toggle_history_button")
                    ) {
                        Icon(
                            imageVector = if (activeTab == 0) Icons.Default.History else Icons.Default.Edit,
                            contentDescription = "Toggle History View"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Default.AddComment, contentDescription = "New Report") },
                    label = { Text("New Report") },
                    modifier = Modifier.testTag("nav_new_report")
                )
                NavigationBarItem(
                    selected = activeTab == 1,
                    onClick = {
                        activeTab = 1
                        refreshHistory()
                    },
                    icon = { Icon(Icons.Default.Shield, contentDescription = "Privacy & Logs") },
                    label = { Text("History & Privacy") },
                    modifier = Modifier.testTag("nav_privacy")
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            if (activeTab == 0) {
                // Submit New Bug Report Screen
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Data Minimization Compliance",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Data Minimization Compliant",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Only non-sensitive device model details are sent. No PII, location, contacts, or hardware serial numbers are accessed.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Issue Summary") },
                            placeholder = { Text("e.g., App closes when pressing submit button") },
                            leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("title_input"),
                            singleLine = true
                        )
                    }

                    item {
                        Text(
                            text = "Category",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            categories.take(3).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            categories.drop(3).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Severity",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            severities.forEach { sev ->
                                FilterChip(
                                    selected = selectedSeverity == sev,
                                    onClick = { selectedSeverity = sev },
                                    label = { Text(sev) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when (sev) {
                                            "Critical" -> MaterialTheme.colorScheme.errorContainer
                                            "High" -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    )
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Detailed Description & Feedback") },
                            placeholder = { Text("Describe what happened, expected behavior, and steps to reproduce...") },
                            leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("description_input"),
                            maxLines = 5
                        )
                    }

                    // Device Info Preview
                    item {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Collected Telemetry Preview",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Read-Only",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Text("• Device: ${DeviceUtils.getDeviceBrand()} ${DeviceUtils.getDeviceModel()}", fontSize = 12.sp)
                                Text("• OS Release: ${DeviceUtils.getOsVersion()}", fontSize = 12.sp)
                                Text("• App Version: ${DeviceUtils.getAppVersion(context)}", fontSize = 12.sp)
                                Text("• Scoped ID: ${scopedId.take(13)}...", fontSize = 12.sp)
                            }
                        }
                    }

                    // Submission status banner
                    item {
                        AnimatedVisibility(visible = submissionStatus != null) {
                            submissionStatus?.let { status ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = status,
                                        modifier = Modifier.padding(12.dp),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                if (title.trim().isEmpty() || description.trim().isEmpty()) {
                                    Toast.makeText(context, "Please fill in title and description", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                isSubmitting = true
                                submissionStatus = null
                                isError = false

                                // Sanitize input via DataMinimizer
                                val sanitizedTitle = DataMinimizer.sanitizeText(title)
                                val sanitizedDesc = DataMinimizer.sanitizeText(description)

                                val report = BugReport(
                                    sanitizedTitle,
                                    sanitizedDesc,
                                    selectedCategory,
                                    selectedSeverity,
                                    DeviceUtils.getAppVersion(context),
                                    DeviceUtils.getOsVersion(),
                                    DeviceUtils.getDeviceModel(),
                                    DeviceUtils.getDeviceBrand(),
                                    scopedId
                                )

                                repository.submitReport(report, object : BugReportRepository.SubmissionCallback {
                                    override fun onSuccess(responseMessage: String) {
                                        isSubmitting = false
                                        isError = false
                                        submissionStatus = responseMessage
                                        title = ""
                                        description = ""
                                        refreshHistory()
                                    }

                                    override fun onError(errorMessage: String) {
                                        isSubmitting = false
                                        isError = true
                                        submissionStatus = "Saved locally. Server notice: $errorMessage"
                                        refreshHistory()
                                    }
                                })
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("submit_bug_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Sanitizing & Transmitting...")
                            } else {
                                Icon(Icons.Default.Send, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Submit Bug Report")
                            }
                        }
                    }
                }
            } else {
                // History & Privacy Data Control Screen
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            text = "Privacy Controls & Data Audit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    item {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Scoped Installation Identifier",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = scopedId,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                Text(
                                    text = "This identifier is local to this app installation and contains no hardware details. You can reset it at any time.",
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        DeviceUtils.resetScopedInstallationId(context)
                                        scopedId = DeviceUtils.getScopedInstallationId(context)
                                        Toast.makeText(context, "Scoped ID reset successfully", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("reset_scoped_id_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset Scoped ID")
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cached Bug Reports (${cachedReports.size})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (cachedReports.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        repository.clearAllReports()
                                        refreshHistory()
                                        Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("clear_cache_button")
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear All Data", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    if (cachedReports.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(32.dp)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No cached bug reports found.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(cachedReports) { report ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = report.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Badge(
                                            containerColor = when (report.severity) {
                                                "Critical" -> MaterialTheme.colorScheme.error
                                                "High" -> MaterialTheme.colorScheme.tertiary
                                                else -> MaterialTheme.colorScheme.secondary
                                            }
                                        ) {
                                            Text(report.severity, color = Color.White)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = report.description,
                                        fontSize = 13.sp,
                                        maxLines = 3
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Category: ${report.category}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${report.deviceBrand} ${report.deviceModel} (OS ${report.osVersion})",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
