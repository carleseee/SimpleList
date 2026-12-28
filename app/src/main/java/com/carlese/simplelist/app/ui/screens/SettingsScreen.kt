package com.carlese.simplelist.app.ui.screens

import android.Manifest
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.carlese.simplelist.app.BuildConfig
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.AppLanguage
import com.carlese.simplelist.app.data.AppUpdateManager
import com.carlese.simplelist.app.data.AppearanceSettings
import com.carlese.simplelist.app.data.TodoReminderScheduler
import com.carlese.simplelist.app.data.UpdateCheckScheduler
import com.carlese.simplelist.app.ui.components.DispensaSwitch
import com.carlese.simplelist.app.ui.theme.AppAccentColor
import com.carlese.simplelist.app.ui.theme.AppThemeMode
import com.carlese.simplelist.app.ui.theme.LocalDispensaAccent
import com.carlese.simplelist.app.ui.theme.LocalOnDispensaAccent
import com.carlese.simplelist.app.ui.viewmodel.CalendarSyncStatus
import com.carlese.simplelist.app.util.DateFormatting
import java.util.Locale
import kotlinx.coroutines.launch

private const val KO_FI_URL = "https://ko-fi.com/carlese"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appearance: AppearanceSettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    userDisplayName: String,
    userEmail: String?,
    isGuest: Boolean,
    onSync: () -> Unit,
    onSignOut: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    calendarStatus: CalendarSyncStatus = CalendarSyncStatus(),
    onCalendarSyncEnabledChange: (Boolean) -> Unit = {},
    onCalendarSyncNow: () -> Unit = {},
    onBack: () -> Unit,
    openUpdatesOnLaunch: Boolean = false,
    onConsumeOpenUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val accent = LocalDispensaAccent.current
    val onAccent = LocalOnDispensaAccent.current
    val canUseAmoled = appearance.themeMode != AppThemeMode.LIGHT
    val snackbarHostState = remember { SnackbarHostState() }
    val syncStarted = stringResource(R.string.settings_sync_started)

    var langMenuExpanded by remember { mutableStateOf(false) }
    var reminderTimeExpanded by remember { mutableStateOf(false) }

    var showUpdateDialog by remember { mutableStateOf(false) }
    var forceUpdateCheck by remember { mutableStateOf(true) }

    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    fun showMessage(text: String) {
        scope.launch { snackbarHostState.showSnackbar(text) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        if (granted) {
            onUpdateAppearance { it.copy(todoNotificationsEnabled = true) }
            TodoReminderScheduler.ensureChannel(context)
        } else {
            showMessage(resources.getString(R.string.settings_notifications_permission_denied))
        }
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openUpdatesOnLaunch) {
        if (openUpdatesOnLaunch) {
            forceUpdateCheck = false
            showUpdateDialog = true
            onConsumeOpenUpdates()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ----- ACCOUNT -----
                item(key = "account") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(
                            if (isGuest) {
                                stringResource(R.string.settings_account)
                            } else {
                                stringResource(R.string.settings_google_account)
                            }
                        )
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                                        text = if (isGuest) {
                                            stringResource(R.string.settings_account)
                                        } else {
                                            stringResource(R.string.settings_google_account)
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(
                                        Icons.Rounded.Cloud,
                                        contentDescription = null,
                                        tint = accent
                                    )
                                }
                                Text(
                                    text = userDisplayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        if (isGuest) R.string.settings_guest_sync
                                        else R.string.settings_connected_firebase
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isGuest) {
                                    Button(
                                        onClick = onSignInWithGoogle,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = onAccent
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(stringResource(R.string.settings_sign_in_google))
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                onSync()
                                                scope.launch { snackbarHostState.showSnackbar(syncStarted) }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = onAccent
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Sync,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.settings_sync_button))
                                        }
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.settings_disconnect))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ----- LANGUAGE -----
                item(key = "language") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_language_title))
                        val current = appearance.language
                        Surface(
                            onClick = { langMenuExpanded = !langMenuExpanded },
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = current.flag,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = current.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(
                                    imageVector = if (langMenuExpanded) Icons.Rounded.KeyboardArrowUp
                                    else Icons.Rounded.ArrowDropDown,
                                    contentDescription = stringResource(R.string.settings_language_title)
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = langMenuExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    AppLanguage.entries.forEachIndexed { index, language ->
                                        val selected = language == appearance.language
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (selected) accent else Color.Transparent
                                                )
                                                .clickable {
                                                    onUpdateAppearance { it.copy(language = language) }
                                                    langMenuExpanded = false
                                                }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = language.flag,
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    text = language.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) onAccent
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = onAccent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (index < AppLanguage.entries.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                thickness = 0.5.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ----- THEME + AMOLED + ACCENT -----
                item(key = "theme") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_theme_title))
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val themeOptions = listOf(
                                    AppThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                                    AppThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                                    AppThemeMode.LIGHT to stringResource(R.string.settings_theme_light)
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    themeOptions.forEachIndexed { index, (mode, label) ->
                                        SegmentedButton(
                                            shape = SegmentedButtonDefaults.itemShape(index, themeOptions.size),
                                            selected = appearance.themeMode == mode,
                                            onClick = { onUpdateAppearance { it.copy(themeMode = mode) } },
                                            colors = SegmentedButtonDefaults.colors(
                                                activeContainerColor = accent,
                                                activeContentColor = onAccent,
                                                activeBorderColor = accent,
                                                inactiveContainerColor = Color.Transparent,
                                                inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                                                inactiveBorderColor = MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            Text(label)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canUseAmoled) {
                                            onUpdateAppearance {
                                                it.copy(amoledPureBlack = !it.amoledPureBlack)
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_amoled_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (canUseAmoled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    DispensaSwitch(
                                        checked = appearance.amoledPureBlack,
                                        onCheckedChange = null,
                                        enabled = canUseAmoled
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_accent_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        AppAccentColor.entries.forEach { color ->
                                            val selected = appearance.accentColor == color
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(color.swatch)
                                                    .then(
                                                        if (selected) Modifier.border(
                                                            2.dp,
                                                            MaterialTheme.colorScheme.onSurface,
                                                            CircleShape
                                                        ) else Modifier
                                                    )
                                                    .clickable {
                                                        onUpdateAppearance { it.copy(accentColor = color) }
                                                    }
                                                    .testTag("accent_${color.name}")
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = stringResource(color.labelRes),
                                                        tint = color.checkOnSwatch,
                                                        modifier = Modifier.size(18.dp)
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

                // ----- TO-DO REMINDERS -----
                item(key = "todo_reminders") {
                    val reminderSlots = remember {
                        buildList {
                            for (hour in 0..23) {
                                add(hour to 0)
                                add(hour to 30)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_todo_notifications_title))
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SupportHeader(
                                    icon = Icons.Rounded.NotificationsActive,
                                    text = stringResource(R.string.settings_todo_notifications_desc)
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SwitchRow(
                                    label = stringResource(R.string.settings_todo_notifications_title),
                                    checked = appearance.todoNotificationsEnabled,
                                    onCheckedChange = { enabled ->
                                        if (!enabled) {
                                            onUpdateAppearance { it.copy(todoNotificationsEnabled = false) }
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                                            ensureNotificationPermission()
                                        } else {
                                            onUpdateAppearance { it.copy(todoNotificationsEnabled = true) }
                                            TodoReminderScheduler.ensureChannel(context)
                                        }
                                    }
                                )
                                if (appearance.todoNotificationsEnabled) {
                                    ExposedDropdownMenuBox(
                                        expanded = reminderTimeExpanded,
                                        onExpandedChange = { reminderTimeExpanded = it }
                                    ) {
                                        OutlinedTextField(
                                            value = DateFormatting.formatTime(
                                                appearance.todoReminderHour,
                                                appearance.todoReminderMinute
                                            ),
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text(stringResource(R.string.settings_todo_reminder_time)) },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(
                                                    expanded = reminderTimeExpanded
                                                )
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = reminderTimeExpanded,
                                            onDismissRequest = { reminderTimeExpanded = false }
                                        ) {
                                            reminderSlots.forEach { (hour, minute) ->
                                                DropdownMenuItem(
                                                    text = { Text(DateFormatting.formatTime(hour, minute)) },
                                                    onClick = {
                                                        onUpdateAppearance {
                                                            it.copy(
                                                                todoReminderHour = hour,
                                                                todoReminderMinute = minute
                                                            )
                                                        }
                                                        reminderTimeExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = stringResource(R.string.settings_todo_reminder_time_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                                        Text(
                                            text = stringResource(R.string.settings_notifications_permission_denied),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedButton(
                                            onClick = { ensureNotificationPermission() },
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                Icons.Rounded.NotificationsActive,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.settings_notifications_allow))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ----- GOOGLE CALENDAR SYNC -----
                item(key = "calendar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_calendar_title))
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SupportHeader(
                                    icon = Icons.Rounded.CalendarMonth,
                                    text = stringResource(
                                        if (isGuest) R.string.settings_calendar_signin_required
                                        else R.string.settings_calendar_desc
                                    )
                                )
                                if (!isGuest) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    SwitchRow(
                                        label = stringResource(R.string.settings_calendar_enable),
                                        checked = calendarStatus.enabled,
                                        onCheckedChange = onCalendarSyncEnabledChange
                                    )
                                    if (calendarStatus.enabled) {
                                        calendarStatus.message?.let { message ->
                                            Text(
                                                text = message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (calendarStatus.isError) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onCalendarSyncNow,
                                            enabled = !calendarStatus.syncing,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (calendarStatus.syncing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Sync,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.calendar_sync_now))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ----- SUPPORT / KO-FI -----
                item(key = "support") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.settings_support))
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_kofi),
                                        contentDescription = stringResource(R.string.settings_donate),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_support_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SupportButton(
                                    icon = Icons.Rounded.LocalCafe,
                                    label = stringResource(R.string.settings_donate),
                                    onClick = { openUrl(context, KO_FI_URL) }
                                )
                            }
                        }
                    }
                }

                // ----- UPDATES -----
                item(key = "updates") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitle(stringResource(R.string.settings_updates_title))
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedCard(
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!AppUpdateManager.IS_CONFIGURED) {
                                    SupportHeader(
                                        icon = Icons.Rounded.SystemUpdate,
                                        text = stringResource(R.string.settings_updates_not_configured)
                                    )
                                } else {
                                    SupportHeader(
                                        icon = Icons.Rounded.SystemUpdate,
                                        text = stringResource(R.string.settings_updates_subtitle)
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    SwitchRow(
                                        label = stringResource(R.string.update_auto_check),
                                        checked = appearance.autoCheckUpdates,
                                        onCheckedChange = { enabled ->
                                            onUpdateAppearance { it.copy(autoCheckUpdates = enabled) }
                                            UpdateCheckScheduler.sync(
                                                context.applicationContext,
                                                enabled && AppUpdateManager.IS_CONFIGURED
                                            )
                                        }
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            forceUpdateCheck = true
                                            showUpdateDialog = true
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.update_check_button))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        AppUpdateDialog(forceFreshCheck = forceUpdateCheck, onDismiss = { showUpdateDialog = false })
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun SupportHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SupportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        DispensaSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    }
}
