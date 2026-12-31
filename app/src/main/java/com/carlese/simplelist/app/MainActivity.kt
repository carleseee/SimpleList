package com.carlese.simplelist.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.navigationBarsPadding
import com.carlese.simplelist.app.ui.components.BottomDock
import com.carlese.simplelist.app.ui.components.HeaderProfile
import com.carlese.simplelist.app.ui.components.LocalHeaderProfile
import com.carlese.simplelist.app.ui.components.LocalQuickSheetHost
import com.carlese.simplelist.app.ui.components.QuickSheetHost
import com.carlese.simplelist.app.ui.components.QuickSheetHostState
import com.carlese.simplelist.app.ui.screens.ContextAction
import com.carlese.simplelist.app.ui.screens.ContextActionsSheet
import com.carlese.simplelist.app.ui.screens.ItemNameSheet
import com.carlese.simplelist.app.ui.screens.TaskEditorSheet
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlese.simplelist.app.data.AppUpdateManager
import com.carlese.simplelist.app.data.AppearanceRepository
import com.carlese.simplelist.app.data.AppearanceSettings
import com.carlese.simplelist.app.data.TodoReminderScheduler
import com.carlese.simplelist.app.data.UpdateCheckScheduler
import androidx.core.graphics.drawable.toDrawable
import com.carlese.simplelist.app.data.backup.RecoveryBackupManager
import com.carlese.simplelist.app.data.calendar.CalendarSyncManager
import com.carlese.simplelist.app.data.firebase.configureAppCheck
import com.carlese.simplelist.app.data.model.Note
import com.carlese.simplelist.app.data.model.SharedImport
import com.carlese.simplelist.app.data.model.SharedImportCodec
import com.carlese.simplelist.app.data.model.ShareTarget
import com.carlese.simplelist.app.data.model.SimpleList
import com.carlese.simplelist.app.data.model.TodoList
import com.carlese.simplelist.app.data.repository.GuestSession
import com.carlese.simplelist.app.data.repository.SimpleListRepository
import com.carlese.simplelist.app.data.repository.authStateFlow
import com.carlese.simplelist.app.data.repository.onGoogleSignInClicked
import com.carlese.simplelist.app.data.repository.signOutUser
import com.carlese.simplelist.app.data.security.ObjectSecurity
import com.carlese.simplelist.app.ui.components.AppSection
import com.carlese.simplelist.app.ui.screens.AuthScreen
import com.carlese.simplelist.app.ui.screens.ListsTab
import com.carlese.simplelist.app.ui.screens.NotesTab
import com.carlese.simplelist.app.ui.screens.SettingsScreen
import com.carlese.simplelist.app.ui.screens.TodosTab
import com.carlese.simplelist.app.ui.theme.AppThemeMode
import com.carlese.simplelist.app.ui.theme.SimpleListTheme
import com.carlese.simplelist.app.ui.viewmodel.PendingUndo
import com.carlese.simplelist.app.ui.viewmodel.SimpleListViewModel
import com.carlese.simplelist.app.util.TodoLogic
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val openUpdatesFromNotif = mutableStateOf(false)
    private val openTodosFromNotif = mutableStateOf(false)
    private val pendingImport = mutableStateOf<SharedImport?>(null)

    override fun attachBaseContext(newBase: Context) {
        val languageCode = AppearanceRepository.getInstance(newBase).settings.value.language.code
        val locale = Locale.forLanguageTag(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATES, false)) {
            openUpdatesFromNotif.value = true
        }
        if (intent.getBooleanExtra(TodoReminderScheduler.EXTRA_OPEN_TODOS, false)) {
            openTodosFromNotif.value = true
        }
        SharedImportCodec.extractFromIntent(intent)?.let { pendingImport.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySplashWindowBackground()
        openUpdatesFromNotif.value =
            intent?.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATES, false) == true
        openTodosFromNotif.value =
            intent?.getBooleanExtra(TodoReminderScheduler.EXTRA_OPEN_TODOS, false) == true
        pendingImport.value = SharedImportCodec.extractFromIntent(intent)

        configureAppCheck(this, intent)
        GuestSession.initialize(this)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val appearanceRepository = remember { AppearanceRepository.getInstance(context) }
            val appearance by appearanceRepository.settings.collectAsStateWithLifecycle()

            SimpleListTheme(
                themeMode = appearance.themeMode,
                accentColor = appearance.accentColor,
                amoledPureBlack = appearance.amoledPureBlack
            ) {
                SimpleListRootApp(
                    appearance = appearance,
                    onUpdateAppearance = { transform ->
                        val previousLanguage = appearanceRepository.settings.value.language
                        appearanceRepository.update(transform)
                        if (appearanceRepository.settings.value.language != previousLanguage) {
                            recreate()
                        }
                    },
                    openUpdatesOnLaunch = openUpdatesFromNotif.value,
                    onConsumeOpenUpdates = { openUpdatesFromNotif.value = false },
                    openTodosOnLaunch = openTodosFromNotif.value,
                    onConsumeOpenTodos = { openTodosFromNotif.value = false },
                    pendingImport = pendingImport.value,
                    onConsumeImport = { pendingImport.value = null }
                )
            }
        }
    }

    private fun applySplashWindowBackground() {
        val appearance = AppearanceRepository.getInstance(this).settings.value
        val systemDark = (resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val dark = when (appearance.themeMode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> systemDark
        }
        val color = when {
            dark && appearance.amoledPureBlack -> AndroidColor.BLACK
            dark -> AndroidColor.rgb(0x0C, 0x0C, 0x0E)
            else -> AndroidColor.WHITE
        }
        window.setBackgroundDrawable(color.toDrawable())
    }
}

@Composable
fun SimpleListRootApp(
    appearance: AppearanceSettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    openUpdatesOnLaunch: Boolean,
    onConsumeOpenUpdates: () -> Unit,
    openTodosOnLaunch: Boolean,
    onConsumeOpenTodos: () -> Unit,
    pendingImport: SharedImport? = null,
    onConsumeImport: () -> Unit = {},
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser?.takeIf { !it.isAnonymous })
    val guestActive by GuestSession.active.collectAsStateWithLifecycle()
    val user = currentUser
    val viewModelStoreOwner = androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner.current
    val sessionId = if (guestActive) GuestSession.uid() else user?.uid
    var previousSessionId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(sessionId) {
        if (sessionId == null && previousSessionId != null) {
            viewModelStoreOwner?.viewModelStore?.clear()
        }
        previousSessionId = sessionId
    }

    if (guestActive) {
        key(GuestSession.uid()) {
            MainShell(
                currentUserId = GuestSession.uid(),
                userDisplayName = stringResource(R.string.guest_badge),
                userEmail = null,
                userPhotoUrl = null,
                isGuest = true,
                appearance = appearance,
                onUpdateAppearance = onUpdateAppearance,
                openUpdatesOnLaunch = openUpdatesOnLaunch,
                onConsumeOpenUpdates = onConsumeOpenUpdates,
                openTodosOnLaunch = openTodosOnLaunch,
                onConsumeOpenTodos = onConsumeOpenTodos,
                pendingImport = pendingImport,
                onConsumeImport = onConsumeImport
            )
        }
    } else if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            MainShell(
                currentUserId = user.uid,
                userDisplayName = when {
                    !user.displayName.isNullOrBlank() -> user.displayName!!
                    !user.email.isNullOrBlank() -> user.email!!.substringBefore("@")
                    else -> "Utente"
                },
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString(),
                isGuest = false,
                appearance = appearance,
                onUpdateAppearance = onUpdateAppearance,
                openUpdatesOnLaunch = openUpdatesOnLaunch,
                onConsumeOpenUpdates = onConsumeOpenUpdates,
                openTodosOnLaunch = openTodosOnLaunch,
                onConsumeOpenTodos = onConsumeOpenTodos,
                pendingImport = pendingImport,
                onConsumeImport = onConsumeImport
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    isGuest: Boolean,
    appearance: AppearanceSettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    openUpdatesOnLaunch: Boolean,
    onConsumeOpenUpdates: () -> Unit,
    openTodosOnLaunch: Boolean,
    onConsumeOpenTodos: () -> Unit,
    pendingImport: SharedImport? = null,
    onConsumeImport: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val securityHolder = remember(currentUserId) {
        val db = FirebaseFirestore.getInstance()
        val guestUid = currentUserId.takeIf { it == GuestSession.uid() }
        val security = ObjectSecurity(context.applicationContext, db, guestUid = guestUid)
        val repository = SimpleListRepository(
            db = db,
            security = security,
            context = context.applicationContext,
            guestUid = guestUid
        )
        SecurityHolder(
            security = security,
            repository = repository,
            recoveryBackup = if (guestUid == null) {
                RecoveryBackupManager(context.applicationContext, security)
            } else null,
            calendarSync = if (guestUid == null) {
                CalendarSyncManager(context.applicationContext, currentUserId)
            } else null
        )
    }
    val security = securityHolder.security
    val repository = securityHolder.repository
    val recoveryBackup = securityHolder.recoveryBackup
    val calendarSync = securityHolder.calendarSync

    val viewModel: SimpleListViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                SimpleListViewModel(
                    repository = repository,
                    context = context.applicationContext,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    isGuest = isGuest,
                    recoveryBackup = recoveryBackup,
                    calendarSync = calendarSync
                )
            }
        }
    )

    val driveConsentIntent by viewModel.driveConsentIntent.collectAsStateWithLifecycle()
    val driveConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            viewModel.completeDriveConsent(result.data)
        } else {
            viewModel.onDriveConsentCancelled()
        }
    }
    LaunchedEffect(driveConsentIntent) {
        val pending = driveConsentIntent ?: return@LaunchedEffect
        viewModel.consumeDriveConsent()
        runCatching {
            driveConsentLauncher.launch(
                IntentSenderRequest.Builder(pending.intentSender).build()
            )
        }
    }

    val calendarConsentIntent by viewModel.calendarConsentIntent.collectAsStateWithLifecycle()
    val calendarConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            viewModel.completeCalendarConsent(result.data)
        } else {
            viewModel.onCalendarConsentCancelled()
        }
    }
    LaunchedEffect(calendarConsentIntent) {
        val pending = calendarConsentIntent ?: return@LaunchedEffect
        viewModel.consumeCalendarConsent()
        runCatching {
            calendarConsentLauncher.launch(
                IntentSenderRequest.Builder(pending.intentSender).build()
            )
        }
    }
    val calendarStatus by viewModel.calendarStatus.collectAsStateWithLifecycle()

    val listsState by viewModel.listsState.collectAsStateWithLifecycle()
    val todosState by viewModel.todosState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val pendingUndo by viewModel.pendingUndo.collectAsStateWithLifecycle()
    val externalShare by viewModel.externalShare.collectAsStateWithLifecycle()
    val sectionSwitch by viewModel.sectionSwitch.collectAsStateWithLifecycle()
    val sharedMembers by viewModel.sharedMembers.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val allTasksLoaded by viewModel.allTasksLoaded.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = AppSection.LISTS.ordinal) { AppSection.entries.size }
    // Nearest page: updates the dock highlight and the "+" target while swiping.
    val visibleSection by remember(pagerState) {
        derivedStateOf {
            val nearest = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .roundToInt()
                .coerceIn(0, AppSection.entries.lastIndex)
            AppSection.entries[nearest]
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val quickSheetHost = remember { QuickSheetHostState() }
    var listsAddRequest by remember { mutableIntStateOf(0) }
    var listsManagerRequest by remember { mutableIntStateOf(0) }
    var todosAddRequest by remember { mutableIntStateOf(0) }
    var todosManagerRequest by remember { mutableIntStateOf(0) }
    var notesAddRequest by remember { mutableIntStateOf(0) }
    var notesManageRequest by remember { mutableIntStateOf(0) }
    var plusMenuSection by remember { mutableStateOf<AppSection?>(null) }

    val updatePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (appearance.todoNotificationsEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            askedNotificationPermission = true
            updatePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(
        allTasks,
        allTasksLoaded,
        appearance.todoNotificationsEnabled,
        appearance.todoReminderHour,
        appearance.todoReminderMinute
    ) {
        if (allTasksLoaded) {
            TodoReminderScheduler.sync(
                context = context.applicationContext,
                tasks = allTasks,
                enabled = appearance.todoNotificationsEnabled,
                defaultHour = appearance.todoReminderHour,
                defaultMinute = appearance.todoReminderMinute
            )
        }
    }

    val updateNotificationTitle = stringResource(R.string.update_notification_title)
    val updateNotificationChannel = stringResource(R.string.update_notification_channel)
    LaunchedEffect(appearance.autoCheckUpdates) {
        UpdateCheckScheduler.sync(
            context.applicationContext,
            appearance.autoCheckUpdates && AppUpdateManager.IS_CONFIGURED
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(appearance.autoCheckUpdates, updateNotificationTitle) {
        if (!appearance.autoCheckUpdates || !AppUpdateManager.IS_CONFIGURED) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            AppUpdateManager.checkAndNotifyIfAvailable(
                context = context.applicationContext,
                title = updateNotificationTitle,
                channelName = updateNotificationChannel
            )
        }
    }

    LaunchedEffect(openTodosOnLaunch) {
        if (openTodosOnLaunch) {
            pagerState.scrollToPage(AppSection.TODOS.ordinal)
            onConsumeOpenTodos()
        }
    }
    LaunchedEffect(pendingImport) {
        val pending = pendingImport ?: return@LaunchedEffect
        onConsumeImport()
        viewModel.importShared(pending)
    }
    LaunchedEffect(sectionSwitch) {
        val target = sectionSwitch ?: return@LaunchedEffect
        viewModel.consumeSectionSwitch()
        pagerState.scrollToPage(target.ordinal)
    }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(externalShare) {
        val share = externalShare ?: return@LaunchedEffect
        viewModel.clearExternalShare()
        val chooserTitle = resources.getString(R.string.share_title)
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, share.title)
                putExtra(Intent.EXTRA_TEXT, share.text)
            }
            context.startActivity(Intent.createChooser(send, chooserTitle))
        }
    }

    LaunchedEffect(pendingUndo) {
        val pending = pendingUndo ?: return@LaunchedEffect
        val label = pending.label.ifBlank {
            resources.getString(
                when (pending) {
                    is PendingUndo.NoteUndo -> R.string.notes_untitled
                    is PendingUndo.ListItemUndo -> R.string.lists_item_name
                    is PendingUndo.TaskUndo -> R.string.todos_task_title
                    is PendingUndo.ListUndo -> R.string.list_default_name
                    is PendingUndo.TodoListUndo -> R.string.todo_default_list
                }
            )
        }
        val message = when (pending) {
            is PendingUndo.ListUndo -> resources.getString(R.string.msg_list_deleted, label)
            is PendingUndo.TodoListUndo -> resources.getString(R.string.msg_todo_list_deleted, label)
            else -> resources.getString(R.string.msg_item_deleted, label)
        }
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = resources.getString(R.string.action_undo),
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoPendingDelete(pending)
        } else {
            viewModel.dismissPendingUndo(pending)
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    if (showSettings) {
        SettingsScreen(
            appearance = appearance,
            onUpdateAppearance = onUpdateAppearance,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            isGuest = isGuest,
            onSync = { viewModel.syncNow() },
            onSignOut = { signOutUser(context, credentialManager, scope) },
            onSignInWithGoogle = {
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = { GuestSession.stop(context) },
                    onAuthError = { msg -> viewModel.showFeedback(msg) },
                    scope = scope
                )
            },
            calendarStatus = calendarStatus,
            onCalendarSyncEnabledChange = viewModel::setCalendarSyncEnabled,
            onCalendarSyncNow = viewModel::syncCalendarNow,
            onBack = { showSettings = false },
            openUpdatesOnLaunch = openUpdatesOnLaunch,
            onConsumeOpenUpdates = onConsumeOpenUpdates
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalHeaderProfile provides HeaderProfile(
                displayName = userDisplayName,
                photoUrl = userPhotoUrl,
                onAccountClick = { showSettings = true }
            ),
            LocalQuickSheetHost provides quickSheetHost
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(start = 12.dp, end = 12.dp, bottom = 76.dp)
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = true
                        ) { page ->
                            when (AppSection.entries[page]) {
                                AppSection.LISTS -> ListsTab(
                                    state = listsState,
                                    currentUserId = currentUserId,
                                    onSelectList = viewModel::selectList,
                                    onCreateList = { name, _, colorKey, iconKey -> viewModel.createList(name, colorKey, iconKey) },
                                    onRenameList = { list, name, colorKey, iconKey -> viewModel.renameList(list, name, colorKey, iconKey) },
                                    onReorderLists = viewModel::reorderLists,
                                    onDeleteList = viewModel::deleteList,
                                    onLeaveList = { list -> viewModel.leaveShared(ShareTarget.LIST, list.id) },
                                    onRemoveMember = { list, memberUid ->
                                        viewModel.removeParticipant(ShareTarget.LIST, list.id, memberUid)
                                    },
                                    onAddItem = viewModel::addListItem,
                                    onUpdateItem = viewModel::updateListItem,
                                    onToggleItem = viewModel::toggleListItem,
                                    onDeleteItem = viewModel::deleteListItem,
                                    onDeleteItems = viewModel::deleteListItems,
                                    onMoveItems = viewModel::moveListItems,
                                    onReorderItems = viewModel::reorderListItems,
                                    onShareExternal = viewModel::shareListLink,
                                    onShareAsText = viewModel::shareListText,
                                    onShareSelected = viewModel::shareLists,
                                    onDeleteSelected = viewModel::deleteLists,
                                    sharedMembers = sharedMembers,
                                    onRetry = { viewModel.reloadData() },
                                    addRequestToken = listsAddRequest,
                                    onAddRequestConsumed = { listsAddRequest = 0 },
                                    listsRequestToken = listsManagerRequest,
                                    onListsRequestConsumed = { listsManagerRequest = 0 },
                                    onTitleClick = { listsManagerRequest += 1 }
                                )

                                AppSection.TODOS -> TodosTab(
                                    state = todosState,
                                    currentUserId = currentUserId,
                                    defaultReminderHour = appearance.todoReminderHour,
                                    defaultReminderMinute = appearance.todoReminderMinute,
                                    onSelectList = viewModel::selectTodoList,
                                    onCreateList = { name, _, colorKey, iconKey -> viewModel.createTodoList(name, colorKey, iconKey) },
                                    onRenameList = { list, name, colorKey, iconKey -> viewModel.renameTodoList(list, name, colorKey, iconKey) },
                                    onReorderLists = viewModel::reorderTodoLists,
                                    onDeleteList = viewModel::deleteTodoList,
                                    onLeaveList = { list -> viewModel.leaveShared(ShareTarget.TODO, list.id) },
                                    onRemoveMember = { list, memberUid ->
                                        viewModel.removeParticipant(ShareTarget.TODO, list.id, memberUid)
                                    },
                                    onAddTask = viewModel::addTask,
                                    onUpdateTask = viewModel::updateTask,
                                    onToggleTask = viewModel::toggleTask,
                                    onToggleTaskStep = viewModel::toggleTaskStep,
                                    onDeleteTask = viewModel::deleteTask,
                                    onDeleteTasks = viewModel::deleteTasks,
                                    onMoveTasks = viewModel::moveTasks,
                                    onReorderTasks = viewModel::reorderTasks,
                                    onShareExternal = viewModel::shareTodoListLink,
                                    onShareAsText = viewModel::shareTodoListText,
                                    onShareSelected = viewModel::shareTodoLists,
                                    onDeleteSelected = viewModel::deleteTodoLists,
                                    sharedMembers = sharedMembers,
                                    onMoveTaskToTomorrow = viewModel::moveTaskToTomorrow,
                                    onSnoozeTask = viewModel::snoozeTaskReminder,
                                    onRetry = { viewModel.reloadData() },
                                    addRequestToken = todosAddRequest,
                                    onAddRequestConsumed = { todosAddRequest = 0 },
                                    listsRequestToken = todosManagerRequest,
                                    onListsRequestConsumed = { todosManagerRequest = 0 },
                                    onTitleClick = { todosManagerRequest += 1 }
                                )

                                AppSection.NOTES -> NotesTab(
                                    state = notesState,
                                    currentUserId = currentUserId,
                                    onTogglePin = viewModel::togglePinnedNote,
                                    onShareExternal = viewModel::shareNoteLink,
                                    onShareAsText = viewModel::shareNoteText,
                                    onReorderNotes = viewModel::reorderNotes,
                                    onShareSelected = viewModel::shareNotes,
                                    onRemoveMember = { note, memberUid ->
                                        viewModel.removeParticipant(ShareTarget.NOTE, note.id, memberUid)
                                    },
                                    onLeaveNote = { note -> viewModel.leaveShared(ShareTarget.NOTE, note.id) },
                                    sharedMembers = sharedMembers,
                                    loadAttachment = viewModel::loadAttachmentBytes,
                                    onCreate = { title, body, colorKey, drafts ->
                                        viewModel.createNote(title, body, colorKey, drafts)
                                    },
                                    onSaveEdit = viewModel::saveNoteEdits,
                                    onUpdate = { note, title, body, colorKey -> viewModel.updateNote(note, title, body, colorKey) },
                                    onDelete = viewModel::deleteNote,
                                    onRetry = { viewModel.reloadData() },
                                    addRequestToken = notesAddRequest,
                                    onAddRequestConsumed = { notesAddRequest = 0 },
                                    manageRequestToken = notesManageRequest,
                                    onManageRequestConsumed = { notesManageRequest = 0 },
                                    onTitleClick = { notesManageRequest += 1 }
                                )
                            }
                        }
                    }
                }
            }
        }

        BottomDock(
            selected = visibleSection,
            onSelect = { section ->
                scope.launch { pagerState.animateScrollToPage(section.ordinal) }
            },
            onAdd = {
                when (visibleSection) {
                    AppSection.LISTS -> {
                        if (listsState.activeList != null) {
                            val sheetId = Any()
                            quickSheetHost.show(
                                id = sheetId,
                                onDismissRequest = { quickSheetHost.dismiss(sheetId) }
                            ) {
                                ItemNameSheet(
                                    title = stringResource(R.string.lists_new_item),
                                    initialName = "",
                                    label = stringResource(R.string.lists_item_name),
                                    placeholder = stringResource(R.string.lists_example_item),
                                    autoFocus = true,
                                    onDismiss = { quickSheetHost.dismiss(sheetId) },
                                    onConfirm = { name ->
                                        viewModel.addListItem(name)
                                        quickSheetHost.dismiss(sheetId)
                                    }
                                )
                            }
                        } else {
                            listsAddRequest += 1
                        }
                    }
                    AppSection.TODOS -> {
                        if (todosState.activeTodoList != null) {
                            val sheetId = Any()
                            quickSheetHost.show(
                                id = sheetId,
                                heightFraction = 0.92f,
                                onDismissRequest = { quickSheetHost.dismiss(sheetId) }
                            ) {
                                TaskEditorSheet(
                                    initial = null,
                                    autoFocusTitle = true,
                                    defaultReminderHour = appearance.todoReminderHour,
                                    defaultReminderMinute = appearance.todoReminderMinute,
                                    onDismiss = { quickSheetHost.dismiss(sheetId) },
                                    onConfirm = { draft ->
                                        viewModel.addTask(draft)
                                        quickSheetHost.dismiss(sheetId)
                                    }
                                )
                            }
                        } else {
                            todosAddRequest += 1
                        }
                    }
                    AppSection.NOTES -> plusMenuSection = visibleSection
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 14.dp, bottom = 30.dp)
        )
        QuickSheetHost(quickSheetHost)
    }

    if (plusMenuSection != null) {
        ContextActionsSheet(
            title = stringResource(R.string.nav_notes),
            subtitle = "",
            icon = Icons.AutoMirrored.Rounded.StickyNote2,
            iconBadge = false,
            actions = buildList {
                add(
                    ContextAction(Icons.Rounded.Add, stringResource(R.string.notes_new)) {
                        notesAddRequest += 1
                    }
                )
                add(
                    ContextAction(Icons.AutoMirrored.Rounded.StickyNote2, stringResource(R.string.notes_manage)) {
                        notesManageRequest += 1
                    }
                )
            },
            onDismiss = { plusMenuSection = null }
        )
    }
}

private data class SecurityHolder(
    val security: ObjectSecurity,
    val repository: SimpleListRepository,
    val recoveryBackup: RecoveryBackupManager?,
    val calendarSync: CalendarSyncManager?
)
