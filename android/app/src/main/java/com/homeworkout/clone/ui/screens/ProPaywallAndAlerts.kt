package com.homeworkout.clone.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.remote.BillingStatusResponse
import com.homeworkout.clone.data.remote.EntitlementDto
import com.homeworkout.clone.data.remote.SmartReminderSlotDto
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray

private val ProGold = Color(0xFFF5B82E)
private val ProGoldDark = Color(0xFF9C6908)
private val ProGrad = Brush.linearGradient(listOf(Color(0xFF0D1426), Color(0xFF172546)))

fun formatRemainingShort(mins: Int?): String {
    if (mins == null) return "Unlimited"
    if (mins <= 0) return "Expired"
    val d = mins / (60 * 24)
    val h = (mins % (60 * 24)) / 60
    val m = mins % 60
    return when {
        d > 0 -> "${d}d ${h}h left"
        h > 0 -> "${h}h ${m}m left"
        else -> "${m}m left"
    }
}

/**
 * Full-screen paywall lock shown when 24h Free trial or 30d/365d PRO period expires.
 */
@Composable
fun TrialExpiredLockScreen(
    entitlement: EntitlementDto,
    onUpgrade: (planCode: String) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    var selectedPlan by remember { mutableStateOf("PRO_YEARLY") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProGrad)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(ProGold.copy(alpha = 0.2f))
                .border(2.dp, ProGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = ProGold, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (entitlement.proExpiresAt != null) "Your PRO Plan Ended" else "1-Day Free Trial Ended",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Upgrade to VONE PRO to unlock workouts, unlimited smart alerts, AI Daily Coach, GPS Walking Tracker, custom songs & Live AI Camera.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Unlimited Morning / Afternoon / Evening smart alerts",
                    "Unlimited Daily Coach & pain-relief plans",
                    "Unlimited Custom Workouts & 500-exercise library",
                    "GPS Walking Tracker + slowdown alerts + custom songs",
                    "Live Camera AI Pose Coach with auto-pause check-in"
                ).forEach { perk ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = ProGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(perk, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        PlanOptionCard(
            title = "PRO Yearly",
            price = "₹999 / year",
            sub = "365 days · Best value",
            badge = "SAVE 58%",
            selected = selectedPlan == "PRO_YEARLY",
            onClick = { selectedPlan = "PRO_YEARLY" }
        )
        Spacer(Modifier.height(10.dp))
        PlanOptionCard(
            title = "PRO Monthly",
            price = "₹199 / month",
            sub = "30 days · Auto-locks at expiry",
            badge = null,
            selected = selectedPlan == "PRO_MONTHLY",
            onClick = { selectedPlan = "PRO_MONTHLY" }
        )

        Spacer(Modifier.height(22.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFFFCA46), Color(0xFFE69D14))))
                .clickable { onUpgrade(selectedPlan) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "UNLOCK PRO (SANDBOX)",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                color = Color(0xFF1A1405),
                letterSpacing = 0.8.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            TextButton(onClick = onOpenSettings) {
                Text("Edit Profile / Manage", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
            TextButton(onClick = onSignOut) {
                Icon(Icons.Default.Logout, contentDescription = null, tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sign Out", color = Color(0xFFFF8A80), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    sub: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ProGold.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ProGold else Color.White.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = ProGold) {
                            Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A1405), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                Text(sub, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            }
            Text(price, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = if (selected) ProGold else Color.White)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageSubscriptionDialog(
    entitlement: EntitlementDto,
    billingStatus: BillingStatusResponse?,
    onDismiss: () -> Unit,
    onUpgrade: (String) -> Unit,
    onCancelPro: () -> Unit,
    onSandboxMode: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ProGoldDark, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Subscription & Trial", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (entitlement.isPro) Color(0xFFFFF8E1) else if (entitlement.accessState == "EXPIRED") Color(0xFFFFEBEE) else Color(0xFFEEF4FF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = when (entitlement.accessState) {
                                "PRO" -> "PRO ACTIVE"
                                "TRIAL" -> "1-DAY FREE TRIAL"
                                else -> "EXPIRED — LOCKED"
                            },
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = if (entitlement.isPro) ProGoldDark else if (entitlement.accessState == "EXPIRED") Color(0xFFC62828) else RealBlueAction
                        )
                        Text(
                            text = formatRemainingShort(entitlement.minutesRemaining),
                            fontSize = 13.sp,
                            color = RealGuideTextBlack
                        )
                        val expIso = if (entitlement.isPro) entitlement.proExpiresAt else entitlement.trialEndsAt
                        if (!expIso.isNullOrBlank()) {
                            Text("Ends: ${expIso.take(16).replace("T", " ")} UTC", fontSize = 11.sp, color = RealGuideTextGray)
                        }
                    }
                }

                if (!entitlement.isPro) {
                    Button(
                        onClick = { onUpgrade("PRO_MONTHLY"); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Upgrade PRO Monthly · ₹199", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onUpgrade("PRO_YEARLY"); onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = ProGoldDark),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Upgrade PRO Yearly · ₹999 (Save 58%)", fontWeight = FontWeight.Bold) }
                } else {
                    TextButton(onClick = { onCancelPro(); onDismiss() }) {
                        Text("Cancel PRO Plan", color = Color(0xFFC62828))
                    }
                }

                HorizontalDivider(color = RealDivider)
                Text("QA Test Modes (Instant Simulation)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RealGuideTextGray)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "TRIAL_DAY_1" to "Day 1 Trial",
                        "LAST_20_MIN" to "20m Warning",
                        "EXPIRED_FREE" to "Trial Expired",
                        "PRO_MONTHLY_30D" to "PRO 30d",
                        "PRO_LAST_20_MIN" to "PRO 20m Left",
                        "PRO_EXPIRED" to "PRO Expired"
                    ).forEach { (code, label) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF1F3F7),
                            modifier = Modifier.clickable { onSandboxMode(code) }
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RealGuideTextBlack, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                val orders = billingStatus?.orders.orEmpty()
                if (orders.isNotEmpty()) {
                    HorizontalDivider(color = RealDivider)
                    Text("Recent Orders", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RealGuideTextGray)
                    orders.take(3).forEach { o ->
                        Text("${o.planCode} · ₹${o.amountMinor / 100} · ${o.status}", fontSize = 11.5.sp, color = RealGuideTextBlack)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun SmartWorkoutAlertsDialog(
    initialSlots: List<SmartReminderSlotDto>,
    isPro: Boolean,
    alertsLimit: Int?,
    onDismiss: () -> Unit,
    onSave: (List<SmartReminderSlotDto>) -> Unit
) {
    val context = LocalContext.current
    val slots = remember(initialSlots) {
        val base = if (initialSlots.isNotEmpty()) initialSlots else listOf(
            SmartReminderSlotDto("MORNING", "07:00", true),
            SmartReminderSlotDto("AFTERNOON", "13:00", false),
            SmartReminderSlotDto("EVENING", "18:30", true)
        )
        mutableStateListOf<SmartReminderSlotDto>().apply { addAll(base) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = RealBlueAction)
                Spacer(Modifier.width(8.dp))
                Text("Smart Workout Alerts", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isPro) "PRO: Unlimited smart missed-slot alerts active."
                    else "Free Day 1: max ${alertsLimit ?: 1} alert/day. Upgrade to PRO for all slots.",
                    fontSize = 12.5.sp,
                    color = if (isPro) Color(0xFF15803D) else RealGuideTextGray
                )
                slots.forEachIndexed { idx, slot ->
                    val icon = when (slot.timeSlot) {
                        "MORNING" -> Icons.Default.WbTwilight
                        "AFTERNOON" -> Icons.Default.WbSunny
                        else -> Icons.Default.NightsStay
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF6F8FC),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f).clickable {
                                val parts = slot.timeHhmm.split(":")
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        slots[idx] = slot.copy(timeHhmm = String.format("%02d:%02d", h, m))
                                    },
                                    parts.getOrNull(0)?.toIntOrNull() ?: 7,
                                    parts.getOrNull(1)?.toIntOrNull() ?: 0,
                                    true
                                ).show()
                            }) {
                                Text(slot.timeSlot.lowercase().replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RealGuideTextBlack)
                                Text("${slot.timeHhmm} (tap to change)", fontSize = 12.sp, color = RealBlueAction)
                            }
                            Switch(
                                checked = slot.enabled,
                                onCheckedChange = { slots[idx] = slot.copy(enabled = it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = RealBlueAction)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(slots.toList()); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
            ) { Text("Save Alerts") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
