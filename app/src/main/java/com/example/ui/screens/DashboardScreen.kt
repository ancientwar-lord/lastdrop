package com.example.ui.screens

import android.graphics.PathMeasure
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProviderWithPlans
import com.example.data.model.QuotaDetail
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceWithQuotas
import com.example.data.model.VisibilityState
import com.example.ui.dialogs.ServiceConfigDialog
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryTeal
import com.example.ui.theme.SecondarySlate
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh

@Composable
fun DashboardScreen(
    providersWithPlans: List<ProviderWithPlans>,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit,
    onUpdateQuota: (QuotaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var quotaToConfigure by remember { mutableStateOf<Pair<String, QuotaEntity>?>(null) }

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

            Text(
                text = "LASTDROP",
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryTeal,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
            Text(
                text = "Active Quotas",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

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
                                        onEditQuotaResetTime = { quota ->
                                            quotaToConfigure = Pair(serviceWithQuotas.service.name, quota)
                                        },
                                        onToggleMarkedUsed = onToggleMarkedUsed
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
}

@Composable
private fun ServiceCardView(
    serviceWithQuotas: ServiceWithQuotas,
    onEditQuotaResetTime: (QuotaEntity) -> Unit,
    onToggleMarkedUsed: (QuotaEntity, Boolean) -> Unit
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
                            editableQuotas.forEach { quota ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (editableQuotas.size == 1) "Edit Reset Time"
                                            else "Edit ${quota.name} Reset Time"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = PrimaryTeal
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onEditQuotaResetTime(quota)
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
                    onToggleMarkedUsed = { isUsed -> onToggleMarkedUsed(quotaDetail.quota, isUsed) }
                )
            }
        }
    }
}

@Composable
private fun QuotaDetailItem(
    quotaDetail: QuotaDetail,
    onToggleMarkedUsed: (Boolean) -> Unit
) {
    val quota = quotaDetail.quota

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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT HALF: Quota/Cycle Name + "Done" Toggle Switch underneath
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = quota.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (quotaDetail.isMarkedUsed)
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    else
                        MaterialTheme.colorScheme.onSurface
                )

                DoneToggleSwitch(
                    isDone = quotaDetail.isMarkedUsed,
                    onToggle = { onToggleMarkedUsed(it) },
                    testTag = "btn_mark_done_${quota.id}"
                )
            }

            // RIGHT HALF: Either "Next cycle starts in" badge (when Done) or Flip Clock Timer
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
        targetValue = if (isDone) 50.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toggle_thumb_offset"
    )

    Box(
        modifier = Modifier
            .width(76.dp)
            .height(30.dp)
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
                    start = if (isDone) 10.dp else 28.dp,
                    end = if (isDone) 28.dp else 10.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Done",
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }

        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
