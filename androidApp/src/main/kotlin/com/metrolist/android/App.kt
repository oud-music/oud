/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android

import android.app.Application
import android.app.UiModeManager
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.quicksettings.TileService
import android.util.Log
import android.webkit.WebView
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.metrolist.android.backup.TelegramRestore
import com.metrolist.android.backup.observeLibraryChanges
import com.metrolist.android.backup.BackupRestoreManager
import com.metrolist.android.carlights.CarLights
import com.metrolist.android.deviceconnect.AndroidDeviceConnect
import com.metrolist.android.di.appModule
import com.metrolist.android.locale.AppLocale
import com.metrolist.android.onboarding.LegacyInstallMigration
import com.metrolist.android.onboarding.OnboardingManager
import com.metrolist.android.onboarding.shouldApplyTvContinuePlaybackDefault
import com.metrolist.android.playback.AudioCacheManager
import com.metrolist.android.playback.DownloadService
import com.metrolist.android.playback.MusicService
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.playback.SongDownloadManager
import com.metrolist.android.playlistimport.AndroidPlaylistImportNotifier
import com.metrolist.android.quicksettings.MusicRecognizerTileService
import com.metrolist.android.recognition.MusicRecognitionService
import com.metrolist.android.scrobble.LastFmSessionNotification
import com.metrolist.android.ui.GlobalPlaybackNetworkMonitor
import com.metrolist.android.update.AppUpdateManager
import com.metrolist.android.utils.CrashHandler
import com.metrolist.android.utils.IconUtils
import com.metrolist.android.utils.SentryManager
import com.metrolist.android.utils.createAppImageLoader
import com.metrolist.android.utils.isAndroidTv
import com.metrolist.android.widget.ExpressiveWidgetReceiver
import com.metrolist.android.widget.MetrolistWidgetManager
import com.metrolist.android.widget.MusicWidgetReceiver
import com.metrolist.android.widget.PlaylistWidgetReceiver
import com.metrolist.android.widget.RecognizerWidgetReceiver
import com.metrolist.android.widget.RecognizerWidgets
import com.metrolist.android.widget.TurntableWidgetReceiver
import com.metrolist.android.widget.WidgetThemeConfig
import com.metrolist.shared.api.lastfm.LastFM
import com.metrolist.shared.api.lastfm.LastFmGalleryBrowser
import com.metrolist.shared.auth.AuthManager
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.discord.DiscordRpcManager
import com.metrolist.shared.discord.DiscordTokenStore
import com.metrolist.shared.discord.observeDiscordInitialization
import com.metrolist.shared.equalizer.EqualizerProfiles
import com.metrolist.shared.listentogether.network.isAllowedListenTogetherServerUrl
import com.metrolist.shared.playlist.PendingPlaylistAdds
import com.metrolist.shared.settings.BlockedContent
import com.metrolist.shared.settings.PlayerBackgroundStyle
import com.metrolist.shared.settings.ResumeOnOpenMode
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTube
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.state.SongMetadataState
import com.metrolist.shared.state.coreModule
import com.metrolist.shared.utils.isCrashReportingAvailable
import com.metrolist.shared.youtube.di.sharedModule
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import com.metrolist.shared.youtube.playback.PlaybackEventLevel
import com.metrolist.shared.youtube.playback.PlaybackEventLog
import com.metrolist.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttp
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.setResourceReaderAndroidContext
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import com.metrolist.shared.BuildConfig as SharedBuildConfig

class App :
    Application(),
    SingletonImageLoader.Factory {
    internal val startup = AppStartup()
    internal lateinit var recovery: StartupRecovery
        private set
    internal var infrastructureReady = false

    /** Milliseconds from process start to a ready UI, set once startup completes. */
    internal var startupReadyMs: Long = -1L
        private set
    internal var restoringBackup = false
        private set

    val playbackNetworkMonitor by lazy { GlobalPlaybackNetworkMonitor(this) }

    lateinit var onboardingManager: OnboardingManager
        private set
    lateinit var legacyInstallMigration: LegacyInstallMigration
        private set

    var hadLegacyInstallationAtStartup: Boolean = false
        private set

    companion object {
        private const val TAG = "App"
        lateinit var instance: App
            private set

        private var startupUpdateCheckClaimed = false

        @Synchronized
        fun claimStartupUpdateCheck(): Boolean {
            if (startupUpdateCheckClaimed) return false
            startupUpdateCheckClaimed = true
            return true
        }
    }

    override fun attachBaseContext(base: Context) {
        val process = currentProcessName()
        if (process != "${base.packageName}:crash") CrashHandler.install(base)
        if (process == "${base.packageName}:crash") {
            super.attachBaseContext(base)
            return
        }
        if (currentProcessName() == "${base.packageName}:potoken") {
            super.attachBaseContext(base)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) WebView.setDataDirectorySuffix("potoken")
        } else if (process == base.packageName) {
            recovery =
                StartupRecovery(CrashHandler.store(base).pendingReportId()) {
                    infrastructureReady = false
                    CrashHandler.record(base, it)
                }
            var context = base
            recovery.run { context = AppLocale.wrap(base) }
            super.attachBaseContext(context)
        } else {
            super.attachBaseContext(AppLocale.wrap(base))
        }
    }

    @OptIn(ExperimentalResourceApi::class)
    override fun onCreate() {
        super.onCreate()
        StartupTrace.mark("process-start")
        Timber.plant(AppFailureTree())
        instance = this
        AndroidContextProvider.applicationContext = applicationContext
        val processName = currentProcessName()
        if (processName == packageName) {
            Settings.shared.hasCanvasToggle = true
            recovery.run { initializeMainProcess() }
            // Oud: onCreate is done here, whether the startup work suspended above or not.
            StartupTrace.mark("application-onCreate-end")
            return
        }
        setResourceReaderAndroidContext(applicationContext)
        if (processName == "$packageName:potoken" || processName == "$packageName:crash") {
            OkHttp.initialize(this)
        }
        if (processName == "$packageName:potoken" && BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
    }

    @OptIn(ExperimentalResourceApi::class)
    private fun initializeMainProcess() {
        setResourceReaderAndroidContext(applicationContext)
        val appStart = SystemClock.elapsedRealtime()
        // Oud: hasPendingRestore reads the disk. It used to do that on the main thread before the
        // first frame; now the coroutine does it off the main thread and comes straight back.
        var hasPendingRestore = false
        CoroutineScope(Dispatchers.Main.immediate).launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                startup.initialize(
                    restore = {
                        hasPendingRestore = withContext(Dispatchers.IO) { BackupRestoreManager.hasPendingRestore(this@App) }
                        restoringBackup = hasPendingRestore
                        if (hasPendingRestore) {
                            withContext(Dispatchers.IO) { BackupRestoreManager.applyPendingRestore(this@App) }
                            Settings.shared.androidLastStorageAudit = 0L
                            Settings.shared.androidLastTrackedPlaylistSync = 0L
                        }
                    },
                    start = {
                        initializeApp(appStart)
                        infrastructureReady = true
                        // Oud: the UI opens as soon as the app graph exists. Session restore and the
                        // database-dependent services run in the background, so a slow disk or a slow
                        // network can never hold the splash screen.
                        startupReadyMs = SystemClock.elapsedRealtime() - appStart
                        Timber.tag(TAG).i("startup ready in %d ms", startupReadyMs)
                        get<CoroutineScope>().launch {
                            withContext(Dispatchers.IO) {
                                Snapshot.withMutableSnapshot { SongLikeState.initialize() }
                                AuthManager().restorePersistedSession()
                            }
                            if (onboardingManager.isComplete) {
                                withContext(Dispatchers.Main) { startDatabaseDependentServices() }
                            }
                            // Oud: downloads used to be app-private, where an uninstall deletes them.
                            // The default is the shared Music folder now, so move the old ones out once.
                            if (!Settings.shared.downloadsMovedToShared) {
                                runCatching {
                                    get<AudioCacheManager>().migrateDownloadsToConfiguredLocation()
                                    Settings.shared.downloadsMovedToShared = true
                                    Settings.shared.flush()
                                }
                            }
                            // Oud: neither of these may sit on the startup path; they run a few
                            // seconds after the UI is ready so a slow database or network can
                            // never hold the app back.
                            get<CoroutineScope>().launch {
                                delay(5_000)
                                runCatching {
                                    observeLibraryChanges(get<MusicDatabase>(), get<CoroutineScope>(), this@App)
                                }
                                runCatching {
                                    TelegramRestore.restoreIfEmpty(this@App, get<MusicDatabase>())
                                }
                            }
                        }
                    },
                )
                restoringBackup = false
                if (hasPendingRestore) refreshWidgetsAfterRestore()
            } catch (error: Throwable) {
                recovery.capture(error)
            }
        }
    }

    private var wallpaperColorsListener: WallpaperManager.OnColorsChangedListener? = null
    private var widgetThemeObservationStarted = false

    private fun refreshWidgetsAfterRestore() {
        val manager = AppWidgetManager.getInstance(this) ?: return
        listOf(
            MusicWidgetReceiver::class.java,
            ExpressiveWidgetReceiver::class.java,
            PlaylistWidgetReceiver::class.java,
            TurntableWidgetReceiver::class.java,
            RecognizerWidgetReceiver::class.java,
        ).forEach { receiver ->
            val component = ComponentName(this, receiver)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                sendBroadcast(
                    Intent(
                        AppWidgetManager.ACTION_APPWIDGET_UPDATE,
                    ).setComponent(component).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
                )
            }
        }
    }

    private fun observeWidgetThemeChanges() {
        if (widgetThemeObservationStarted) return
        widgetThemeObservationStarted = true
        get<CoroutineScope>().launch {
            snapshotFlow { WidgetThemeConfig.fromSettings() }
                .distinctUntilChanged()
                .collectLatest {
                    refreshInstalledWidgetsTheme()
                }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            getSystemService(UiModeManager::class.java)?.addContrastChangeListener(mainExecutor) {
                get<CoroutineScope>().launch { refreshInstalledWidgetsTheme() }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && wallpaperColorsListener == null) {
            runCatching {
                val listener =
                    WallpaperManager.OnColorsChangedListener { _, _ ->
                        if (Settings.shared.materialYouEnabled) {
                            get<CoroutineScope>().launch { refreshInstalledWidgetsTheme() }
                        }
                    }
                WallpaperManager.getInstance(this).addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
                wallpaperColorsListener = listener
            }.onFailure { error ->
                Timber.tag(TAG).w(error, "Could not observe wallpaper color changes for widgets")
            }
        }
    }

    private suspend fun refreshInstalledWidgetsTheme() {
        runCatching {
            get<MetrolistWidgetManager>().refreshWidgetsTheme()
        }.onFailure { error ->
            if (error is CancellationException) throw error
            Timber.tag(TAG).w(error, "Failed to refresh widgets after theme change")
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (!infrastructureReady) return
        get<CoroutineScope>().launch { refreshInstalledWidgetsTheme() }
    }

    private fun initializeApp(appStart: Long) {
        // Oud: every step below that can run later runs later. The first frame needs the Koin
        // graph, the locale and the onboarding decision; it does not need LastFM, the network
        // monitor, the equalizer defaults or the car UI. Each step logs its own duration so a
        // slow start names the culprit instead of leaving it a guess.
        var stepStart = SystemClock.elapsedRealtime()
        fun step(name: String) {
            val now = SystemClock.elapsedRealtime()
            Timber.tag(TAG).d("startup step %s %dms", name, now - stepStart)
            StartupTrace.mark(name)
            stepStart = now
        }

        // Oud: the version check lives in getDatabaseBuilder, which runs on the database's own
        // background context. Opening song.db on the main thread here bought nothing.
        AppLocale.sync(this)
        step("locale")
        legacyInstallMigration = LegacyInstallMigration(this)
        hadLegacyInstallationAtStartup = legacyInstallMigration.hasLegacyInstallation()
        step("legacy-install-check")
        onboardingManager = OnboardingManager(this, hadLegacyInstallationAtStartup)
        applyTvContinuePlaybackDefault()
        if (hadLegacyInstallationAtStartup) Settings.shared.migrateLegacyV13AccountSettings()
        step("onboarding")
        migrateTelemetryConsent()
        migrateCleartextIntegrations()
        migrateLegacyEqualizerProfiles()
        // Oud: installs that stored the old SOLID default move to the cover gradient once. After
        // this, whatever the user picks in settings stays.
        if (!Settings.shared.oudGradientBackgroundApplied) {
            if (Settings.shared.playerBackgroundStyle == PlayerBackgroundStyle.SOLID) {
                Settings.shared.playerBackgroundStyle = PlayerBackgroundStyle.GRADIENT
            }
            Settings.shared.oudGradientBackgroundApplied = true
        }
        step("migrations")

        // Oud: no crash reporting is initialised.

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        val koinStart = SystemClock.elapsedRealtime()
        startKoin {
            androidContext(this@App)
            modules(coreModule, sharedModule, appModule)
        }
        step("koin")
        Timber.tag(TAG).d("Koin init complete elapsed=%dms", SystemClock.elapsedRealtime() - koinStart)

        // Oud: enabling the playback services is two PackageManager binder calls, and the first
        // frame needs neither of them. They run behind it.
        get<CoroutineScope>().launch(Dispatchers.IO) {
            runCatching { setPlaybackServicesEnabled(onboardingManager.isComplete) }
                .onFailure { Timber.tag(TAG).w(it, "Playback service toggle failed") }
        }

        // Oud: none of this is needed to draw the first frame.
        get<CoroutineScope>().launch(Dispatchers.IO) {
            runCatching {
                LastFM.initialize(SharedBuildConfig.LASTFM_API_KEY, SharedBuildConfig.LASTFM_SECRET)
                LastFM.renderedPageLoader = LastFmGalleryBrowser::load
            }.onFailure { Timber.tag(TAG).w(it, "LastFM init failed") }
            runCatching { playbackNetworkMonitor.start() }
                .onFailure { Timber.tag(TAG).w(it, "Network monitor start failed") }
            withContext(Dispatchers.Main) {
                runCatching { EqualizerProfiles.ensureDefaultProfile() }
                    .onFailure { Timber.tag(TAG).w(it, "Equalizer defaults failed") }
                runCatching {
                    CarLights.start(
                        context = this@App,
                        applicationScope = get<CoroutineScope>(),
                        playerConnection = { get<PlayerConnection>() },
                        imageLoader = { get<ImageLoader>() },
                    )
                }.onFailure { Timber.tag(TAG).w(it, "CarLights start failed") }
            }
            step("background-services")
        }

        get<CoroutineScope>().launch(Dispatchers.Main.immediate) {
            ProcessLifecycleOwner
                .get()
                .lifecycle.currentStateFlow
                .map { it.isAtLeast(Lifecycle.State.STARTED) }
                .distinctUntilChanged()
                .collect(DiscordRpcManager::setForeground)
        }
        get<CoroutineScope>().launch(Dispatchers.Main.immediate) {
            observeDiscordInitialization {
                DiscordTokenStore.init(this@App)
                DiscordRpcManager.init(GlobalYouTube.client)
            }
        }

        get<CoroutineScope>().launch {
            IconUtils.syncWithPreference(this@App)
        }

        get<CoroutineScope>().launch {
            BlockedContent.refreshAiSlopBlocklist()
        }

        AppUpdateManager.ensureNotificationChannel(this)
        val nm = NotificationManagerCompat.from(this)
        nm.createNotificationChannel(
            NotificationChannelCompat
                .Builder(SongDownloadManager.CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(getString(R.string.downloads))
                .build(),
        )
        nm.createNotificationChannel(
            NotificationChannelCompat
                .Builder(SongDownloadManager.COMPLETION_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(getString(R.string.completed_downloads))
                .build(),
        )
        AndroidPlaylistImportNotifier.ensureChannel(this)
        LastFmSessionNotification.register(this)

        Timber.tag(TAG).d("App onCreate complete elapsed=%dms", SystemClock.elapsedRealtime() - appStart)
    }

    private fun migrateLegacyEqualizerProfiles() {
        if (Settings.shared.equalizerProfilesJson.isNotEmpty()) return
        val legacy = getSharedPreferences("nanosonic_eq_profiles", MODE_PRIVATE)
        EqualizerProfiles.migrateLegacy(legacy.getString("eq_profiles", null), legacy.getString("active_profile_id", null))
    }

    private fun migrateCleartextIntegrations() {
        if (!isAllowedListenTogetherServerUrl(Settings.shared.listenTogetherServerUrl)) {
            Settings.shared.listenTogetherServerUrl = Settings.DEFAULT_LISTEN_TOGETHER_SERVER_URL
        }
        Settings.shared.listenTogetherCustomServers =
            Settings.shared.listenTogetherCustomServers
                .lineSequence()
                .filter(::isAllowedListenTogetherServerUrl)
                .joinToString("\n")
    }

    private fun migrateTelemetryConsent() {
        if (!isCrashReportingAvailable()) return
        val preferences = getSharedPreferences("metrolist_security_migrations", MODE_PRIVATE)
        if (!preferences.getBoolean("telemetry_consent_v1", false)) {
            Settings.shared.sentryEnabled = false
            preferences.edit { putBoolean("telemetry_consent_v1", true) }
        }
    }

    private fun applyTvContinuePlaybackDefault() {
        val preferences = getSharedPreferences("metrolist_onboarding", MODE_PRIVATE)
        val applied = preferences.getBoolean("tv_continue_playback_default_v1", false)
        if (
            shouldApplyTvContinuePlaybackDefault(
                isTv = isAndroidTv(),
                hasLegacyInstallation = hadLegacyInstallationAtStartup,
                onboardingComplete = onboardingManager.isComplete,
                migrationApplied = applied,
            )
        ) {
            Settings.shared.resumeOnOpenMode = ResumeOnOpenMode.ASK
            preferences.edit { putBoolean("tv_continue_playback_default_v1", true) }
        }
    }

    fun completeOnboarding(sendCrashReports: Boolean) {
        if (isCrashReportingAvailable()) Settings.shared.sentryEnabled = sendCrashReports
        onboardingManager.complete()
        setPlaybackServicesEnabled(true)
        startDatabaseDependentServices()
    }

    private fun setPlaybackServicesEnabled(enabled: Boolean) {
        val state =
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        listOf(MusicService::class.java, DownloadService::class.java).forEach { service ->
            packageManager.setComponentEnabledSetting(
                ComponentName(this, service),
                state,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    internal fun restoreDeviceConnectIfEnabled() {
        val canUseLocalNetwork = AndroidDeviceConnect.canUseLocalNetwork(this)
        get<CoroutineScope>().launch {
            AndroidDeviceConnect.manager.restoreIfEnabled(applicationContext, canUseLocalNetwork)
        }
    }

    private fun startDatabaseDependentServices() {
        get<CoroutineScope>().launch(Dispatchers.IO) {
            SongLikeState.recoverDatabaseLikes(get<MusicDatabase>())
        }
        get<CoroutineScope>().launch {
            MusicRecognitionService.status.collect {
                try {
                    TileService.requestListeningState(this@App, ComponentName(this@App, MusicRecognizerTileService::class.java))
                } catch (_: IllegalArgumentException) {
                    // Android rejects tile refreshes from a profile that is not the current user.
                } catch (error: SecurityException) {
                    Timber.tag(TAG).w(error, "Quick Settings tile refresh denied for this app or profile")
                }
            }
        }
        get<CoroutineScope>().launch {
            MusicRecognitionService.status.collectLatest {
                RecognizerWidgets.update(this@App)
            }
        }
        observeWidgetThemeChanges()
        SongMetadataState.bind(get<MusicDatabase>(), get<CoroutineScope>())
        PendingPlaylistAdds.bind(get<MusicDatabase>(), get<CoroutineScope>())
        get<SongDownloadManager>().observeTrackedPlaylists(get<CoroutineScope>())
        get<CoroutineScope>().launch {
            PlaybackNetworkStateStore.state
                .map { it.connected }
                .distinctUntilChanged()
                .collectLatest { connected ->
                    if (connected) get<AudioCacheManager>().repairDownloadedArtwork()
                }
        }
        get<CoroutineScope>().launch {
            val settings = Settings.shared
            val location = Json.encodeToString(listOf(settings.audioCacheLocation, settings.downloadLocation, settings.customDownloadPath))
            val now = System.currentTimeMillis()
            if (get<AudioCacheManager>().needsLegacyAudioImport() ||
                startupMaintenanceDue(settings.androidLastStorageAudit, now, STORAGE_AUDIT_INTERVAL_MS) ||
                settings.androidStorageAuditLocation != location
            ) {
                runStartupStorageAudit(
                    audit = { get<AudioCacheManager>().reconcileStorage() },
                    onSuccess = {
                        settings.androidStorageAuditLocation = location
                        settings.androidLastStorageAudit = now
                    },
                    onFailure = { Timber.tag(TAG).w(it, "Startup storage audit failed; retrying on next startup") },
                )
            }
        }
        get<CoroutineScope>().launch {
            val now = System.currentTimeMillis()
            if (PlaybackNetworkStateStore.current.connected &&
                startupMaintenanceDue(Settings.shared.androidLastTrackedPlaylistSync, now, TRACKED_PLAYLIST_SYNC_INTERVAL_MS)
            ) {
                if (get<SongDownloadManager>().syncTrackedPlaylists()) Settings.shared.androidLastTrackedPlaylistSync = now
            }
        }
        get<CoroutineScope>().launch {
            SongLikeState.newLikes.collect { song ->
                if (Settings.shared.autoDownloadOnLike) get<SongDownloadManager>().download(song)
            }
        }
        get<CoroutineScope>().launch(Dispatchers.IO) {
            if (get<SongDownloadManager>().hasRunnableDownloads()) DownloadService.start(this@App)
        }
    }

    override fun newImageLoader(context: Context): ImageLoader = createAppImageLoader(context)
}

private class AppFailureTree : Timber.Tree() {
    override fun isLoggable(
        tag: String?,
        priority: Int,
    ): Boolean = priority == Log.WARN || priority == Log.ERROR

    override fun log(
        priority: Int,
        tag: String?,
        message: String,
        t: Throwable?,
    ) {
        val level =
            when (priority) {
                Log.ERROR -> PlaybackEventLevel.ERROR
                Log.WARN -> PlaybackEventLevel.WARN
                else -> return
            }
        if (message.startsWith("[YtLogger] ")) return
        val messageWithoutThrowable =
            t?.let { throwable ->
                val stackTrace =
                    StringWriter(256)
                        .also { writer ->
                            throwable.printStackTrace(PrintWriter(writer, false))
                        }.toString()
                message.removeSuffix("\n$stackTrace").removeSuffix(stackTrace).removeSuffix("\n")
            } ?: message
        PlaybackEventLog.captureApplicationFailure(level, tag ?: "Android", messageWithoutThrowable, t)
    }
}

private fun currentProcessName(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        Application.getProcessName()
    } else {
        File("/proc/self/cmdline").readText().substringBefore('\u0000')
    }
