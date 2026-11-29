package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.PathMeasure
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.flagsmith.FlagsmithExperimentManager
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaDetail
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceWithQuotas
import com.example.data.model.VisibilityState
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.dialogs.ReminderTimeConfigDialog
import com.example.ui.dialogs.ServiceConfigDialog
import com.example.ui.theme.AccentElectricCyan
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondarySlate
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.Terracotta

@Composable
fun DashboardScreen(
    providersWithPlans: List<ProviderWithPlans>,
    experimentUserId: String,
    experimentVariant: String,
    onSimulateNewUser: () -> Unit,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit,
    onToggleReminder: (QuotaEntity, Boolean) -> Unit,
    onUpdateUserNote: (QuotaEntity, String) -> Unit,
    onTriggerTestReminder: (String, QuotaEntity) -> Unit,
    onUpdateQuota: (QuotaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var quotaToConfigure by remember { mutableStateOf<Pair<String, QuotaEntity>?>(null) }
    var quotaReminderToConfigure by remember { mutableStateOf<Pair<String, QuotaEntity>?>(null) }

    var hasNotifPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val openNotificationSettings = {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotifPermission = isGranted || ReminderNotificationHelper.hasNotificationPermission(context)
        if (hasNotifPermission) {
            pendingNotificationAction?.invoke()
        } else if (permissionRequestedOnce) {
            openNotificationSettings()
        }
        pendingNotificationAction = null
        permissionRequestedOnce = true
    }

    // Refresh permission state when returning from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = ReminderNotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Automatically request POST_NOTIFICATIONS permission on first load (Android 13+)
    LaunchedEffect(Unit) {
        ReminderNotificationHelper.ensureChannelCreated(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val ensureNotificationAccessAndRun: (() -> Unit) -> Unit = { action ->
        hasNotifPermission = ReminderNotificationHelper.hasNotificationPermission(context)
        if (hasNotifPermission) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }

    val visibleProviders = remember(providersWithPlans) {
        providersWithPlans.mapNotNull { providerWithPlans ->
            val filteredPlans = providerWithPlans.plans.mapNotNull { planWithServices ->
                val matchingServices = planWithServices.services.filter { serviceWithQuotas ->
                    serviceWithQuotas.service.visibility == VisibilityState.SHOW
                }
                if (matchingServices.isNotEmpty()) planWithServices.copy(services = matchingServices) else null
            }
            if (filteredPlans.isNotEmpty()) providerWithPlans.copy(plans = filteredPlans) else null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top Header Row: Grey Sand Timer Icon + Large "LastDrop" + Smaller "Active Services Cycles" on Left | "Simulate New User" Button on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassBottom,
                            contentDescription = "Sand Timer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "LastDrop",
                            style = MaterialTheme.typography.headlineSmall,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Active Services Cycles",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }

                // "Simulate New User" button for live Flagsmith A/B test demos
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clickable { onSimulateNewUser() }
                        .testTag("btn_simulate_new_user")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAddAlt1,
                            contentDescription = "Simulate New User",
                            tint = PrimaryTeal,
                            modifier = Modifier.size(15.dp)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Simulate New User",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryTeal
                            )
                            Text(
                                text = "$experimentUserId • $experimentVariant",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!hasNotifPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceContainer,
                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionRequestedOnce) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings()
                            }
                        }
                        .testTag("banner_enable_notifications")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Enable Notifications",
                                tint = PrimaryTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Allow notifications to receive cycle alerts even when app is closed",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Allow",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryTeal,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (visibleProviders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Services Turned On",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Turn on any service in the Subscriptions tab to start tracking its cycles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 128.dp)
                ) {
                    visibleProviders.forEach { providerWithPlans ->
                        providerWithPlans.plans.forEach { planWithServices ->
                            item(key = "plan_hdr_${planWithServices.plan.id}") {
                                Text(
                                    text = planWithServices.plan.name.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryTeal.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            planWithServices.services.forEach { serviceWithQuotas ->
                                item(key = "svc_card_${serviceWithQuotas.service.id}") {
                                    ServiceCardView(
                                        serviceWithQuotas = serviceWithQuotas,
                                        currentVariant = experimentVariant,
                                        onEditQuotaResetTime = { quota ->
                                            quotaToConfigure = Pair(serviceWithQuotas.service.name, quota)
                                        },
                                        onEditQuotaReminderTime = { quota ->
                                            quotaReminderToConfigure = Pair(serviceWithQuotas.service.name, quota)
                                        },
                                        onToggleMarkedUsed = onToggleMarkedUsed,
                                        onToggleReminder = { quota, enabled ->
                                            if (enabled) {
                                                ensureNotificationAccessAndRun {
                                                    onToggleReminder(quota, true)
                                                }
                                            } else {
                                                onToggleReminder(quota, false)
                                            }
                                        },
                                        onUpdateUserNote = onUpdateUserNote,
                                        onTriggerTestReminder = { quota ->
                                            ensureNotificationAccessAndRun {
                                                onTriggerTestReminder(serviceWithQuotas.service.name, quota)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    quotaToConfigure?.let { (serviceName, quota) ->
        ServiceConfigDialog(
            serviceName = serviceName,
            quota = quota,
            onDismiss = { quotaToConfigure = null },
            onSaveQuota = { q -> onUpdateQuota(q) }
        )
    }

    quotaReminderToConfigure?.let { (serviceName, quota) ->
        ReminderTimeConfigDialog(
            serviceName = serviceName,
            quota = quota,
            onDismiss = { quotaReminderToConfigure = null },
            onSaveQuota = { q -> onUpdateQuota(q) }
        )
    }
}

@Composable
private fun ServiceCardView(
    serviceWithQuotas: ServiceWithQuotas,
    currentVariant: String,
    onEditQuotaResetTime: (QuotaEntity) -> Unit,
    onEditQuotaReminderTime: (QuotaEntity) -> Unit,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit,
    onToggleReminder: (QuotaEntity, Boolean) -> Unit,
    onUpdateUserNote: (QuotaEntity, String) -> Unit,
    onTriggerTestReminder: (QuotaEntity) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val editableQuotas = remember(serviceWithQuotas.quotas) {
        serviceWithQuotas.quotas.map { it.quota }.filter { it.cycleDurationHours > 0 }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_card_${serviceWithQuotas.service.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainer),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = serviceWithQuotas.service.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (editableQuotas.isNotEmpty()) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "${serviceWithQuotas.service.name} Menu",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            val passiveGrey = MaterialTheme.colorScheme.onSurfaceVariant
                            val subtleGrey = passiveGrey.copy(alpha = 0.72f)

                            editableQuotas.forEachIndexed { index, quota ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                                    )
                                }
                                DropdownMenuItem(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = "Edit ${quota.name}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = passiveGrey
                                            )
                                            Text(
                                                text = "Reset Time",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.5.sp,
                                                color = subtleGrey
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = passiveGrey,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEditQuotaResetTime(quota)
                                    }
                                )
                                DropdownMenuItem(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = "Edit ${quota.name}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = passiveGrey
                                            )
                                            Text(
                                                text = "Reminder Timer (${quota.reminderLeadMinutes}m)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.5.sp,
                                                color = subtleGrey
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = passiveGrey,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEditQuotaReminderTime(quota)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            serviceWithQuotas.quotas.forEach { quotaDetail ->
                QuotaDetailItem(
                    quotaDetail = quotaDetail,
                    currentVariant = currentVariant,
                    onToggleMarkedUsed = { isUsed -> onToggleMarkedUsed(quotaDetail.quota, isUsed) },
                    onToggleReminder = { enabled -> onToggleReminder(quotaDetail.quota, enabled) },
                    onUpdateUserNote = { note -> onUpdateUserNote(quotaDetail.quota, note) },
                    onTriggerTestReminder = { onTriggerTestReminder(quotaDetail.quota) }
                )
            }
        }
    }
}

@Composable
private fun QuotaDetailItem(
    quotaDetail: QuotaDetail,
    currentVariant: String,
    onToggleMarkedUsed: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onUpdateUserNote: (String) -> Unit,
    onTriggerTestReminder: () -> Unit
) {
    val quota = quotaDetail.quota
    var noteDraft by remember(quota.id, quota.userNote) { mutableStateOf(quota.userNote) }

    val progressTarget = quotaDetail.timeProgressPct.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "quotaTimeProgress"
    )

    val totalSecondsRemaining = (quotaDetail.millisRemaining / 1000L).coerceAtLeast(0L)
    val totalMinutesRemaining = totalSecondsRemaining / 60L
    val totalHours = (totalMinutesRemaining / 60L).toInt()
    val remMinutes = (totalMinutesRemaining % 60L).toInt()
    val remSeconds = (totalSecondsRemaining % 60L).toInt()
    val days = totalHours / 24
    val remHoursInDay = totalHours % 24

    val containerBg by animateColorAsState(
        targetValue = if (quotaDetail.isMarkedUsed)
            SurfaceContainerHigh.copy(alpha = 0.65f)
        else
            SurfaceContainerHigh.copy(alpha = 0.42f),
        label = "quotaCardBg"
    )

    val borderColor by animateColorAsState(
        targetValue = if (quotaDetail.isMarkedUsed)
            MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
        else
            MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
        label = "quotaBorderColor"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Main Row: Left Half (Smaller Quota Name + Parallel Bell Reminder & Done Toggle Switches) | Right Half (Flip Clock or Next Cycle Badge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = quota.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (quotaDetail.isMarkedUsed)
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    else
                        MaterialTheme.colorScheme.onSurface
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReminderBellToggleSwitch(
                        isEnabled = quota.reminderEnabled,
                        onToggle = { onToggleReminder(it) },
                        testTag = "btn_reminder_toggle_${quota.id}"
                    )

                    DoneToggleSwitch(
                        isDone = quotaDetail.isMarkedUsed,
                        onToggle = { onToggleMarkedUsed(it) },
                        testTag = "btn_mark_done_${quota.id}"
                    )
                }
            }

            if (quotaDetail.isMarkedUsed) {
                val nextCycleTimeText = when {
                    days > 0 -> "${days}d ${remHoursInDay}h ${remMinutes}m"
                    totalHours > 0 -> "${totalHours}h ${remMinutes}m"
                    else -> "${remMinutes.coerceAtLeast(1)}m"
                }
                val greyishTextColor = MaterialTheme.colorScheme.onSurfaceVariant

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(BackgroundDark.copy(alpha = 0.48f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Next cycle starts in",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = greyishTextColor
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = greyishTextColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = nextCycleTimeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = greyishTextColor
                        )
                    }
                }
            } else {
                FlipClockWithPerimeterBar(
                    days = days,
                    hours = if (days > 0) remHoursInDay else totalHours,
                    minutes = remMinutes,
                    seconds = remSeconds,
                    showDays = days > 0,
                    progress = animatedProgress
                )
            }
        }

        // Only show Personal Task Note Input Field when in "notes-reminder" variant
        if (currentVariant == FlagsmithExperimentManager.VARIANT_NOTES) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(BackgroundDark.copy(alpha = 0.55f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = "Task Note",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (noteDraft.isEmpty()) {
                        Text(
                            text = "Add a task note for this cycle...",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    BasicTextField(
                        value = noteDraft,
                        onValueChange = { updated ->
                            noteDraft = updated
                            onUpdateUserNote(updated)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(PrimaryTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_task_note_${quota.id}")
                    )
                }
            }
        }

        // "Test Alert" button positioned below notes in notes-reminder, or in the notes spot in normal-reminder
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = AccentElectricCyan.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onTriggerTestReminder() }
                .testTag("btn_test_reminder_${quota.id}")
        ) {
            Text(
                text = "Test Alert",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = PrimaryTeal,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
private fun FlipClockWithPerimeterBar(
    days: Int,
    hours: Int,
    minutes: Int,
    seconds: Int,
    showDays: Boolean,
    progress: Float
) {
    val activeStrokeColor by animateColorAsState(
        targetValue = if (progress < 0.2f) SecondarySlate else PrimaryTeal,
        label = "perimeterStrokeColor"
    )

    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Box(
        modifier = Modifier
            .drawWithContent {
                drawContent()

                val strokeWidthPx = 2.6.dp.toPx()
                val halfStroke = strokeWidthPx / 2f
                val cornerRadiusPx = 12.dp.toPx()

                val rect = Rect(
                    left = halfStroke,
                    top = halfStroke,
                    right = size.width - halfStroke,
                    bottom = size.height - halfStroke
                )

                val fullRoundRect = RoundRect(
                    rect = rect,
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                )

                val fullPath = Path().apply {
                    addRoundRect(fullRoundRect)
                }

                drawPath(
                    path = fullPath,
                    color = trackColor,
                    style = Stroke(width = strokeWidthPx)
                )

                val clampedProgress = progress.coerceIn(0f, 1f)
                if (clampedProgress > 0.005f) {
                    val pathMeasure = PathMeasure(fullPath.asAndroidPath(), false)
                    val totalLength = pathMeasure.length
                    val segmentAndroidPath = android.graphics.Path()
                    pathMeasure.getSegment(
                        0f,
                        totalLength * clampedProgress,
                        segmentAndroidPath,
                        true
                    )

                    drawPath(
                        path = segmentAndroidPath.asComposePath(),
                        color = activeStrokeColor,
                        style = Stroke(
                            width = strokeWidthPx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showDays) {
                FlipCardUnit(
                    valueStr = String.format("%02d", days),
                    unitLabel = "DAY"
                )
                FlipClockColon()
            }

            FlipCardUnit(
                valueStr = String.format("%02d", hours),
                unitLabel = "HRS"
            )

            FlipClockColon()

            FlipCardUnit(
                valueStr = String.format("%02d", minutes),
                unitLabel = "MIN"
            )

            if (!showDays) {
                FlipClockColon()

                FlipCardUnit(
                    valueStr = String.format("%02d", seconds),
                    unitLabel = "SEC"
                )
            }
        }
    }
}

@Composable
private fun FlipCardUnit(
    valueStr: String,
    unitLabel: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(BackgroundDark)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(7.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.White.copy(alpha = 0.03f))
            )

            AnimatedContent(
                targetState = valueStr,
                transitionSpec = {
                    (slideInVertically { height -> -height } + fadeIn(tween(180)))
                        .togetherWith(slideOutVertically { height -> height } + fadeOut(tween(180)))
                        .using(SizeTransform(clip = false))
                },
                label = "flipClockDigit_$unitLabel"
            ) { targetDigits ->
                Text(
                    text = targetDigits,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.55f))
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = unitLabel,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun FlipClockColon() {
    Column(
        modifier = Modifier.padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(3.5.dp)
                .clip(CircleShape)
                .background(PrimaryTeal)
        )
        Box(
            modifier = Modifier
                .size(3.5.dp)
                .clip(CircleShape)
                .background(PrimaryTeal)
        )
    }
}

@Composable
private fun DoneToggleSwitch(
    isDone: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    val trackColor by animateColorAsState(
        targetValue = if (isDone) PrimaryTeal else BackgroundDark,
        animationSpec = tween(220),
        label = "toggle_track_color"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDone)
            PrimaryTeal
        else
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        animationSpec = tween(220),
        label = "toggle_border_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (isDone)
            OnPrimaryDark
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "toggle_thumb_color"
    )
    val textColor by animateColorAsState(
        targetValue = if (isDone)
            OnPrimaryDark
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "toggle_text_color"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isDone) 44.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggle_thumb_offset"
    )

    Box(
        modifier = Modifier
            .width(68.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable { onToggle(!isDone) }
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isDone) 8.dp else 25.dp,
                    end = if (isDone) 25.dp else 8.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Done",
                style = MaterialTheme.typography.labelMedium,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun ReminderBellToggleSwitch(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    val trackColor by animateColorAsState(
        targetValue = if (isEnabled) PrimaryTeal else BackgroundDark,
        animationSpec = tween(220),
        label = "bell_toggle_track_color"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isEnabled)
            PrimaryTeal
        else
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        animationSpec = tween(220),
        label = "bell_toggle_border_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (isEnabled)
            OnPrimaryDark
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "bell_toggle_thumb_color"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isEnabled)
            OnPrimaryDark
        else
            MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "bell_toggle_icon_color"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isEnabled) 28.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bell_toggle_thumb_offset"
    )

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable { onToggle(!isEnabled) }
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isEnabled) 7.dp else 24.dp,
                    end = if (isEnabled) 24.dp else 7.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isEnabled)
                    Icons.Filled.NotificationsActive
                else
                    Icons.Outlined.NotificationsNone,
                contentDescription = "Toggle Reminder Notification",
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
        }

        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

