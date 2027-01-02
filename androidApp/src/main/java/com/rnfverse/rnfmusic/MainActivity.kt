package com.rnfverse.rnfmusic

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.eygraber.uri.toKmpUriOrNull
import com.rnfverse.common.FIRST_TIME_MIGRATION
import com.rnfverse.common.SELECTED_LANGUAGE
import com.rnfverse.common.STATUS_DONE
import com.rnfverse.common.SUPPORTED_LANGUAGE
import com.rnfverse.common.SUPPORTED_LOCATION
import com.rnfverse.domain.data.model.intent.GenericIntent
import com.rnfverse.domain.manager.DataStoreManager
import com.rnfverse.domain.mediaservice.handler.MediaPlayerHandler
import com.rnfverse.domain.mediaservice.handler.ToastType
import com.rnfverse.domain.repository.LibrarySyncPhoneRepository
import com.rnfverse.logger.Logger
import com.rnfverse.media3.di.setServiceActivitySession
import com.rnfverse.rnfmusic.di.viewModelModule
import com.rnfverse.rnfmusic.ui.widget.ListeningTimeWidget
import com.rnfverse.rnfmusic.service.rss.RssFeedNotifyWork
import com.rnfverse.rnfmusic.service.test.notification.NotifyWork
import com.rnfverse.rnfmusic.utils.ComposeResUtils
import com.rnfverse.rnfmusic.utils.VersionManager
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module
import org.rnfmusic.crashlytics.pushPlayerError
import pub.devrel.easypermissions.EasyPermissions
import java.util.Locale
import java.util.concurrent.TimeUnit

// Process-wide, so a recreated activity (rotation, theme change) does not count as opening the app.
private var lastLibrarySyncAt = 0L

// Process-wide. SharedViewModel now lives as long as the process, so its init counts only the
// first activity as an app open; later ones (reopened, rotated, theme/language) are counted in
// onCreate, as the old per-activity rebuild did. Main thread only.
private var activityCount = 0

@Suppress("DEPRECATION")
class MainActivity : AppCompatActivity() {
    private val isFirstActivity = ++activityCount == 1
    val viewModel: SharedViewModel by inject()
    val mediaPlayerHandler by inject<MediaPlayerHandler>()
    val dataStoreManager: DataStoreManager by inject()
    private val librarySync: LibrarySyncPhoneRepository by inject()
    private val commonRepository: com.rnfverse.domain.repository.CommonRepository by inject()
    private val cloudLibraryRepository: com.rnfverse.domain.repository.CloudLibraryRepository by inject()

    private var mBound = false
    private var shouldUnbind = false
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
//                mediaPlayerHandler.setActivitySession(this@MainActivity, MainActivity::class.java, service)
                setServiceActivitySession(this@MainActivity, MainActivity::class.java, service)
                Logger.w("MainActivity", "onServiceConnected: ")
                mBound = true
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Logger.w("MainActivity", "onServiceDisconnected: ")
                mBound = false
            }
        }

    override fun onStart() {
        super.onStart()
        startMusicService()
        // Every return to the screen asks; the pass itself runs at most once a day.
        viewModel.runSmartDownloadsIfDue()
        viewModel.runPlaylistUpdatesIfDue()
        syncLibraryIfDue()
    }

    // ponytail: a fixed 5-minute gap between app-open rounds, since a computer that is off costs a
    // LAN sweep each time; WorkManager covers the rest every 15 minutes, and "Sync now" ignores it.
    private fun syncLibraryIfDue() {
        val now = SystemClock.elapsedRealtime()
        if (lastLibrarySyncAt != 0L && now - lastLibrarySyncAt < 5 * 60_000L) return
        lastLibrarySyncAt = now
        lifecycleScope.launch { librarySync.syncNow() }
    }

    override fun onStop() {
        super.onStop()
        // Keep the listening-time widget in step with what was just played.
        lifecycleScope.launch {
            runCatching { ListeningTimeWidget().updateAll(applicationContext) }
        }
        if (shouldUnbind) {
            unbindService(serviceConnection)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Logger.d("MainActivity", "onNewIntent: $intent")
        viewModel.setIntent(
            GenericIntent(
                action = intent.action,
                data = (intent.data ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull(),
                type = intent.type,
            ),
        )
    }

    @ExperimentalFoundationApi
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadKoinModules(
            module {
                single<AppCompatActivity> { this@MainActivity }
            },
        )
        // viewModelModule is loaded once, by the Application. Reloading it here built a new
        // SharedViewModel per activity while the old one's collectors kept running, so every track
        // fetched lyrics, canvas and the AI translation once per leftover instance.
        if (!isFirstActivity) viewModel.countAppOpen()
        VersionManager.initialize()
        checkForUpdate()
        if (viewModel.recreateActivity.value || viewModel.isServiceRunning) {
            viewModel.activityRecreateDone()
        } else {
            startMusicService()
        }
        Logger.d("MainActivity", "onCreate: ")
        val data = (intent?.data ?: intent?.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull()
        if (data != null) {
            viewModel.setIntent(
                GenericIntent(
                    action = intent.action,
                    data = data,
                    type = intent.type,
                ),
            )
        }
        Logger.d("Italy", "Key: ${Locale.ITALY.toLanguageTag()}")

        // Check if the migration has already been done or not
        if (getString(FIRST_TIME_MIGRATION) != STATUS_DONE) {
            Logger.d("Locale Key", "onCreate: ${Locale.getDefault().toLanguageTag()}")
            if (SUPPORTED_LANGUAGE.codes.contains(Locale.getDefault().toLanguageTag())) {
                Logger.d(
                    "Contains",
                    "onCreate: ${
                        SUPPORTED_LANGUAGE.codes.contains(
                            Locale.getDefault().toLanguageTag(),
                        )
                    }",
                )
                putString(SELECTED_LANGUAGE, Locale.getDefault().toLanguageTag())
                if (SUPPORTED_LOCATION.items.contains(Locale.getDefault().country)) {
                    putString("location", Locale.getDefault().country)
                } else {
                    putString("location", "US")
                }
            } else {
                putString(SELECTED_LANGUAGE, "en-US")
            }
            // Fetch the selected language from wherever it was stored. In this case its SharedPref
            getString(SELECTED_LANGUAGE)?.let {
                Logger.d("Locale Key", "getString: $it")
                // Set this locale using the AndroidX library that will handle the storage itself
                val localeList = LocaleListCompat.forLanguageTags(it)
                AppCompatDelegate.setApplicationLocales(localeList)
                // Set the migration flag to ensure that this is executed only once
                putString(FIRST_TIME_MIGRATION, STATUS_DONE)
            }
        }
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags() !=
            getString(
                SELECTED_LANGUAGE,
            )
        ) {
            Logger.d(
                "Locale Key",
                "onCreate: ${AppCompatDelegate.getApplicationLocales().toLanguageTags()}",
            )
            putString(SELECTED_LANGUAGE, AppCompatDelegate.getApplicationLocales().toLanguageTags())
        }

        enableEdgeToEdge(
            navigationBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
            statusBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
        )
        viewModel.checkIsRestoring()
        val request =
            PeriodicWorkRequestBuilder<NotifyWork>(
                3L,
                TimeUnit.HOURS,
            ).addTag("Worker Test")
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "Artist Worker",
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
        com.rnfverse.rnfmusic.service.push.RnfPush.start(this)
        val cloudStore = com.rnfverse.rnfmusic.auth.FirestoreCloudStore(applicationContext)
        com.rnfverse.rnfmusic.auth.CloudBridge.store = cloudStore
        com.rnfverse.data.loginsync.QrLoginRelayConfig.upload = { sessionId, cipher, expiresAtMs ->
            cloudStore.writeQrRelay(sessionId, cipher, expiresAtMs)
        }
        com.rnfverse.data.loginsync.QrLoginRelayConfig.exportRnfAccount = {
            runCatching {
                val fb = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                if (fb == null) {
                    null
                } else {
                    val token =
                        kotlinx.coroutines.suspendCancellableCoroutine<String?> { cont ->
                            fb.getIdToken(false).addOnCompleteListener { task ->
                                if (cont.isActive) cont.resumeWith(Result.success(if (task.isSuccessful) task.result?.token else null))
                            }
                        }
                    val chosenName = dataStoreManager.getString("profile_name").firstOrNull().orEmpty()
                    val photoB64 = com.rnfverse.rnfmusic.auth.ProfilePhotoCloud.exportBase64(applicationContext, dataStoreManager)
                    com.rnfverse.data.loginsync.RnfAccountRelay(
                        uid = fb.uid,
                        name = chosenName.ifBlank { fb.displayName.orEmpty() },
                        email = fb.email.orEmpty(),
                        photoUrl = fb.photoUrl?.toString().orEmpty(),
                        photoBase64 = photoB64,
                        idToken = token,
                    )
                }
            }.getOrNull()
        }
        com.rnfverse.data.loginsync.QrLoginRelayConfig.exportLibraryJson = {
            runCatching { cloudLibraryRepository.exportLibrary() }.getOrNull()
        }
        com.rnfverse.rnfmusic.notifications.AnnouncementsBridge.fetchAll = {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val app = com.google.firebase.FirebaseApp.getApps(applicationContext).firstOrNull()
                val projectId = app?.options?.projectId?.takeIf { it.isNotBlank() } ?: return@withContext emptyList()
                val url = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/announcements?pageSize=50"
                val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                try {
                    conn.connectTimeout = 10_000
                    conn.readTimeout = 10_000
                    conn.requestMethod = "GET"
                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        com.rnfverse.rnfmusic.notifications.parseFirestoreAnnouncements(body)
                    } else {
                        emptyList()
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }
        com.rnfverse.rnfmusic.analytics.GlobalStatsBridge.store = com.rnfverse.rnfmusic.auth.FirestoreGlobalStatsStore(applicationContext)
        com.rnfverse.rnfmusic.auth.CloudBridge.exportProfilePhoto = {
            com.rnfverse.rnfmusic.auth.ProfilePhotoCloud.exportBase64(applicationContext, dataStoreManager)
        }
        com.rnfverse.rnfmusic.auth.CloudBridge.importProfilePhoto = { base64 ->
            com.rnfverse.rnfmusic.auth.ProfilePhotoCloud.importBase64(applicationContext, dataStoreManager, base64)
        }
        com.rnfverse.rnfmusic.auth.CloudBridge.requestImmediateSync = {
            val oneShot =
                androidx.work.OneTimeWorkRequestBuilder<com.rnfverse.rnfmusic.service.sync.CloudAutoSyncWorker>()
                    .setInitialDelay(10L, TimeUnit.SECONDS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                "Cloud Immediate Sync",
                androidx.work.ExistingWorkPolicy.REPLACE,
                oneShot,
            )
        }
        com.rnfverse.rnfmusic.auth.AuthBridge.provider = com.rnfverse.rnfmusic.auth.FirebaseAuthProvider(applicationContext, this)
        com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller =
            com.rnfverse.rnfmusic.auth.AccountVaultManager(applicationContext, commonRepository)
        com.rnfverse.rnfmusic.auth.AccountVaultBridge.controller?.syncActiveUser(com.rnfverse.rnfmusic.auth.AuthBridge.user.value)
        // Android 13+: explicitly ask for notification permission so push & playback alerts work.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // Background WorkManager safety net (15 min minimum allowed by Android). While the app
        // is open, App.kt runs the exact 1-minute auto-sync loop and deletes the old copy after writing.
        val cloudSyncRequest =
            PeriodicWorkRequestBuilder<com.rnfverse.rnfmusic.service.sync.CloudAutoSyncWorker>(
                15L,
                TimeUnit.MINUTES,
            ).addTag("Cloud Auto Sync")
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "Cloud Auto Sync",
            ExistingPeriodicWorkPolicy.UPDATE,
            cloudSyncRequest,
        )
        // RnfMusic: announcements come only from Config.ANNOUNCEMENT_FEED_URL (blank = none, and any
        // job left over from before is cancelled).
        lifecycleScope.launch {
            if (com.rnfverse.common.Config.ANNOUNCEMENT_FEED_URL.isNotBlank()) {
                val rssRequest =
                    PeriodicWorkRequestBuilder<RssFeedNotifyWork>(15L, TimeUnit.MINUTES)
                        .addTag("Blog RSS Worker")
                        .setConstraints(
                            Constraints
                                .Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build(),
                        ).build()
                WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                    "Blog RSS Worker",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    rssRequest,
                )
            } else {
                WorkManager.getInstance(this@MainActivity).cancelUniqueWork("Blog RSS Worker")
            }
        }
        viewModel.getLocation()

        if (!BuildConfig.DEBUG) viewModel.checkOfficialBuild(packageName, signingCertSha256())
        setContent {
            App(viewModel)
        }
    }

    override fun onDestroy() {
        val shouldStopMusicService = viewModel.shouldStopMusicService()
        Logger.w("MainActivity", "onDestroy: Should stop service $shouldStopMusicService")

        // Always unbind service if it was bound to prevent MusicBinder leak
        if (shouldStopMusicService && shouldUnbind && isFinishing) {
            viewModel.isServiceRunning = false
        }
        super.onDestroy()
        Logger.d("MainActivity", "onDestroy: ")
    }

    override fun onRestart() {
        super.onRestart()
        viewModel.activityRecreate()
    }

    private fun startMusicService() {
//        mediaPlayerHandler.startMediaService(this, serviceConnection)
        com.rnfverse.media3.di
            .startService(this@MainActivity, serviceConnection)
        mediaPlayerHandler.pushPlayerError = { it ->
            pushPlayerError(it)
        }
        mediaPlayerHandler.showToast = { type ->
            viewModel.makeToast(
                when (type) {
                    is ToastType.ExplicitContent -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.EXPLICIT_CONTENT_BLOCKED) }
                    }

                    is ToastType.NotDownloaded -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.OFFLINE_ONLY_NOT_DOWNLOADED) }
                    }

                    is ToastType.PlayerError -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.TIME_OUT_ERROR, type.error) }
                    }

                    is ToastType.SponsorBlockSkip -> {
                        runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.SPONSOR_BLOCK_SKIP, type.category) }
                    }
                },
            )
        }
        viewModel.isServiceRunning = true
        shouldUnbind = true
        Logger.d("Service", "Service started")
    }

    private fun checkForUpdate() {
        if (viewModel.shouldCheckForUpdate()) {
            viewModel.checkForUpdate()
        }
    }

    private fun putString(
        key: String,
        value: String,
    ) {
        viewModel.putString(key, value)
    }

    private fun getString(key: String): String? = viewModel.getString(key)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.activityRecreate()
    }
}