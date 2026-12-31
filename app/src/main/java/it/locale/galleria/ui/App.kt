package it.locale.galleria.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import it.locale.galleria.GalleryApp
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.common.AlbumTransferHost
import it.locale.galleria.ui.common.DeleteAlbumDialog
import it.locale.galleria.ui.common.NavStack
import it.locale.galleria.ui.common.Navigator
import it.locale.galleria.ui.common.PageMotion
import it.locale.galleria.ui.screens.AddPhotosScreen
import it.locale.galleria.ui.screens.AlbumKind
import it.locale.galleria.ui.screens.AlbumScreen
import it.locale.galleria.ui.screens.HomeScreen
import it.locale.galleria.ui.screens.PermissionScreen
import it.locale.galleria.ui.screens.Screen
import it.locale.galleria.ui.screens.SettingsScreen
import it.locale.galleria.ui.theme.GalleryTheme
import it.locale.galleria.ui.viewer.Viewer
import it.locale.galleria.ui.viewer.ViewerMode
import it.locale.galleria.ui.viewer.ViewerRequest

@Immutable
data class ExternalRequest(val uri: Uri, val mimeType: String?)

enum class MediaAccess { None, Partial, Full }

@Composable
fun GalleryRoot(external: ExternalRequest?, onFinish: () -> Unit) {
    val app = LocalContext.current.applicationContext as GalleryApp
    GalleryTheme(app.settings) {
        val haptics = rememberHaptics(app.settings)
        val snackbar = remember { SnackbarHostState() }
        val actions = rememberMediaActions(haptics, snackbar)
        val lift = remember { SnackbarLift() }
        val liftPadding by animateDpAsState(lift.extra, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "lift")
        CompositionLocalProvider(
            LocalHaptics provides haptics,
            LocalSnackbar provides snackbar,
            LocalSnackbarLift provides lift,
            LocalMediaActions provides actions,
        ) {
            Surface(
                color = if (external != null) Color.Black else MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(Modifier.fillMaxSize()) {
                    if (external != null) ExternalViewer(external, onFinish) else MediaAccessGate()
                    SnackbarHost(
                        snackbar,
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                            .padding(bottom = 96.dp + liftPadding),
                    )
                }
            }
        }
    }
}

private fun requiredPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
    else -> arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
}

private fun Context.granted(permission: String) =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun checkAccess(context: Context): MediaAccess = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> when {
        context.granted(Manifest.permission.READ_MEDIA_IMAGES) ||
            context.granted(Manifest.permission.READ_MEDIA_VIDEO) -> MediaAccess.Full
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            context.granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> MediaAccess.Partial
        else -> MediaAccess.None
    }
    else -> if (context.granted(Manifest.permission.READ_EXTERNAL_STORAGE)) MediaAccess.Full else MediaAccess.None
}

@Composable
private fun MediaAccessGate() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var access by remember { mutableStateOf(checkAccess(context)) }
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        access = checkAccess(context)
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        access = checkAccess(context)
        if (access == MediaAccess.None && activity != null) {
            permanentlyDenied = requiredPermissions().none { activity.shouldShowRequestPermissionRationale(it) }
        }
    }
    val request = { launcher.launch(requiredPermissions()) }

    AnimatedContent(
        targetState = access == MediaAccess.None,
        transitionSpec = { PageMotion.fadeThrough() },
        label = "gate",
    ) { none ->
        if (none) {
            PermissionScreen(
                permanentlyDenied = permanentlyDenied,
                onRequest = request,
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            )
        } else {
            MainUi(partialAccess = access == MediaAccess.Partial, onManageAccess = request)
        }
    }
}

@Composable
private fun MainUi(partialAccess: Boolean, onManageAccess: () -> Unit) {
    val app = LocalContext.current.applicationContext as GalleryApp
    val settings = app.settings
    val vm: GalleryViewModel = viewModel()
    LifecycleResumeEffect(partialAccess) {
        vm.start()
        onPauseOrDispose { }
    }
    val library = vm.library.collectAsStateWithLifecycle()
    val trash = vm.trash.collectAsStateWithLifecycle()
    val navigator = remember { Navigator<Screen>(Screen.Home) }
    var viewer by remember { mutableStateOf<ViewerRequest?>(null) }
    val openViewer: (ViewerRequest) -> Unit = { if (viewer == null) viewer = it }
    val actions = LocalMediaActions.current
    var deleting by remember { mutableStateOf<AlbumKind.Folder?>(null) }

    fun deleteAlbum(album: AlbumKind.Folder) {
        val content = library.value.all.filter { it.bucketId == album.id }
        val done = {
            vm.forgetEmptyAlbum(album.path)
            // Se si stava guardando proprio quell'album si torna all'elenco.
            if (navigator.top == Screen.Album(album)) navigator.pop()
        }
        val text = "Album «${album.name}» eliminato"
        if (content.isEmpty()) {
            done()
            actions.notify(text)
        } else {
            actions.trash(content, doneText = text) { failed -> if (failed == 0) done() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavStack(navigator, enabled = viewer == null) { screen ->
            when (screen) {
                Screen.Home -> HomeScreen(
                    library = library,
                    settings = settings,
                    partialAccess = partialAccess,
                    onManageAccess = onManageAccess,
                    onOpenAlbum = { navigator.push(Screen.Album(it)) },
                    onCreateAlbum = { navigator.push(Screen.Album(AlbumKind.Folder(vm.createAlbum(it)))) },
                    onAddPhotos = { navigator.push(Screen.AddPhotos(it)) },
                    onDeleteAlbum = { deleting = it },
                    onOpenSettings = { navigator.push(Screen.Settings) },
                    openViewer = openViewer,
                )
                is Screen.Album -> AlbumScreen(
                    kind = screen.kind,
                    library = library,
                    trash = trash,
                    settings = settings,
                    onRequestTrash = { vm.requestTrash() },
                    onAddPhotos = { navigator.push(Screen.AddPhotos(it)) },
                    onDeleteAlbum = { deleting = it },
                    onBack = { navigator.pop() },
                    openViewer = openViewer,
                )
                is Screen.AddPhotos -> AddPhotosScreen(
                    album = screen.album,
                    library = library,
                    settings = settings,
                    onBack = { navigator.pop() },
                )
                Screen.Settings -> SettingsScreen(settings = settings, onBack = { navigator.pop() })
            }
        }
        viewer?.let { request ->
            key(request) { Viewer(request) { viewer = null } }
        }
        AlbumTransferHost(library.value.albums)
        deleting?.let { album ->
            DeleteAlbumDialog(
                name = album.name,
                count = library.value.all.count { it.bucketId == album.id },
                onDismiss = { deleting = null },
                onConfirm = {
                    deleting = null
                    deleteAlbum(album)
                },
            )
        }
    }
}

/** Apertura di un'immagine o un video da un'altra app ("Apri con Galleria"). */
@Composable
private fun ExternalViewer(external: ExternalRequest, onFinish: () -> Unit) {
    val context = LocalContext.current
    val request = remember(external) {
        val name = runCatching {
            context.contentResolver.query(external.uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull().orEmpty()
        val mime = external.mimeType ?: context.contentResolver.getType(external.uri) ?: "image/*"
        val item = MediaItem(
            id = -1L,
            uri = external.uri,
            isVideo = mime.startsWith("video"),
            mimeType = mime,
            name = name,
            dateTaken = System.currentTimeMillis(),
            dateModified = 0L,
            width = 0,
            height = 0,
            orientation = 0,
            size = 0L,
            duration = 0L,
            bucketId = 0L,
            bucketName = "",
            relativePath = "",
            isFavorite = false,
        )
        ViewerRequest(mutableStateOf(listOf(item)), 0, null, ViewerMode.External)
    }
    Viewer(request, onClosed = onFinish)
}
