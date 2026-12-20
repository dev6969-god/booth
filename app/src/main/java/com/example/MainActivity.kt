package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.data.model.ArtistProfile
import com.example.data.model.MediaPost
import com.example.data.remote.BoothCommunityRepository
import com.example.data.remote.BoothRepository
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.BoothExpandedPlayerSheet
import com.example.ui.components.BoothMiniPlayerBar
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.ReportContentSheet
import com.example.ui.components.StructuredFeedbackSheet
import com.example.ui.components.YouTubeEmbedSheet
import com.example.ui.player.BoothAudioPlayerManager
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.ArtistProfileFormScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.NearbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TheDropScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothBackground
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object BoothRoutes {
    const val DISCOVER = "discover"
    const val DROP = "drop"
    const val COMMUNITY = "community"
    const val UPLOAD = "upload"
    const val PROFILE = "profile"
    const val NEARBY = "nearby"
    const val EDIT_PROFILE = "edit_profile"
    const val ARTIST_DETAIL = "artist/{artistId}"

    fun artistDetail(artistId: String) = "artist/$artistId"
}

private data class BoothTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    BoothTab(BoothRoutes.DISCOVER, R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore, "tab_discover"),
    BoothTab(BoothRoutes.DROP, R.string.nav_drop, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "tab_drop"),
    BoothTab(BoothRoutes.UPLOAD, R.string.nav_upload, Icons.Rounded.Add, Icons.Rounded.Add, "tab_upload"),
    BoothTab(BoothRoutes.COMMUNITY, R.string.nav_community, Icons.Rounded.Forum, Icons.Outlined.Forum, "tab_community"),
    BoothTab(BoothRoutes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "tab_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoothTheme {
                BoothRoot()
            }
        }
    }
}

@Composable
fun BoothRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            BoothAuthenticatedShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun BoothAuthenticatedShell(currentUserId: String) {
    val viewModel: BoothViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BoothViewModel(BoothRepository(db), BoothCommunityRepository(db), currentUserId)
            }
        }
    )

    val artistState by viewModel.currentArtistState.collectAsStateWithLifecycle()

    when (val state = artistState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(BoothBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BoothAccentPurple)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(BoothBackground).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                BoothEmptyState(
                    icon = Icons.Rounded.Person,
                    title = "Could not load your Booth",
                    subtitle = state.message
                )
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                ArtistProfileFormScreen(
                    existingProfile = null,
                    viewModel = viewModel,
                    isOnboarding = true,
                    onSaved = {}
                )
            } else {
                BoothMainNavigation(
                    currentArtist = profile,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun BoothMainNavigation(
    currentArtist: ArtistProfile,
    viewModel: BoothViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val playerManager = remember(context) {
        BoothAudioPlayerManager(context).also { mgr ->
            mgr.onTrackStartedPlay = { track -> viewModel.recordPlay(track) }
        }
    }
    DisposableEffect(playerManager) {
        onDispose { playerManager.release() }
    }
    val playerState by playerManager.state.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val playlists by viewModel.playlistsState.collectAsStateWithLifecycle()

    var commentsPost by remember { mutableStateOf<MediaPost?>(null) }
    var feedbackPost by remember { mutableStateOf<MediaPost?>(null) }
    var playlistPost by remember { mutableStateOf<MediaPost?>(null) }
    var reportPost by remember { mutableStateOf<MediaPost?>(null) }
    var activeYouTubeVideoId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openArtist: (String) -> Unit = { artistId ->
        if (artistId == currentArtist.userId) {
            navigateToTab(BoothRoutes.PROFILE)
        } else {
            navController.navigate(BoothRoutes.artistDetail(artistId))
        }
    }

    val playPersistentAudio: (MediaPost, List<MediaPost>) -> Unit = { track, queue ->
        if (track.mediaType == MediaPost.MEDIA_TYPE_AUDIO) {
            viewModel.setActivePlayingPost(null)
            playerManager.playTrack(track, queue)
        }
    }

    val openYouTubeEmbed: (String) -> Unit = { videoId ->
        // Policy compliance: stop Booth audio player whenever official YouTube embed opens
        playerManager.pauseForExternalPlayback()
        viewModel.setActivePlayingPost(null)
        activeYouTubeVideoId = videoId
    }

    // Modal Sheets
    if (playerState.isExpanded && playerState.currentTrack != null) {
        BoothExpandedPlayerSheet(
            playerState = playerState,
            playerManager = playerManager,
            onOpenArtist = openArtist,
            onOpenFeedback = { feedbackPost = playerState.currentTrack },
            onDismiss = { playerManager.setExpanded(false) }
        )
    }

    commentsPost?.let { targetPost ->
        CommentsBottomSheet(
            post = targetPost,
            currentArtist = currentArtist,
            viewModel = viewModel,
            onArtistClick = { artistId ->
                commentsPost = null
                openArtist(artistId)
            },
            onDismiss = { commentsPost = null }
        )
    }

    feedbackPost?.let { target ->
        StructuredFeedbackSheet(
            post = target,
            currentArtist = currentArtist,
            viewModel = viewModel,
            onDismiss = { feedbackPost = null }
        )
    }

    playlistPost?.let { target ->
        AddToPlaylistSheet(
            post = target,
            playlists = playlists,
            viewModel = viewModel,
            onDismiss = { playlistPost = null }
        )
    }

    reportPost?.let { target ->
        ReportContentSheet(
            targetType = "POST",
            targetId = target.id,
            targetTitle = target.title,
            viewModel = viewModel,
            onDismiss = { reportPost = null }
        )
    }

    activeYouTubeVideoId?.let { videoId ->
        YouTubeEmbedSheet(
            videoId = videoId,
            onDismiss = { activeYouTubeVideoId = null }
        )
    }

    val isTopLevelRoute = primaryTabs.any { it.route == currentRoute }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(BoothBackground)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = BoothBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = when {
                            !useRail && isTopLevelRoute && playerState.currentTrack != null -> 156.dp
                            !useRail && isTopLevelRoute -> 88.dp
                            else -> 0.dp
                        }
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail && isTopLevelRoute) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            primaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = BoothCream,
                                        selectedTextColor = BoothCream,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = BoothRoutes.DISCOVER,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(BoothRoutes.DISCOVER) {
                            DiscoverScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                activeAudioTrackId = if (playerState.isPlaying) playerState.currentTrack?.id else null,
                                onPlayPersistentAudio = playPersistentAudio,
                                onOpenNearby = { navController.navigate(BoothRoutes.NEARBY) },
                                onOpenUpload = { navigateToTab(BoothRoutes.UPLOAD) },
                                onOpenArtist = openArtist,
                                onOpenComments = { commentsPost = it },
                                onOpenFeedback = { feedbackPost = it },
                                onOpenPlaylist = { playlistPost = it },
                                onOpenReport = { reportPost = it }
                            )
                        }
                        composable(BoothRoutes.DROP) {
                            TheDropScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onPlayPersistentAudio = playPersistentAudio,
                                onOpenArtist = openArtist,
                                onOpenFeedback = { feedbackPost = it },
                                onOpenUpload = { navigateToTab(BoothRoutes.UPLOAD) }
                            )
                        }
                        composable(BoothRoutes.COMMUNITY) {
                            CommunityScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onOpenArtist = openArtist
                            )
                        }
                        composable(BoothRoutes.UPLOAD) {
                            UploadScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onPublished = { navigateToTab(BoothRoutes.DISCOVER) }
                            )
                        }
                        composable(BoothRoutes.NEARBY) {
                            NearbyScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onOpenArtist = openArtist
                            )
                        }
                        composable(BoothRoutes.PROFILE) {
                            ProfileScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onEditProfile = { navController.navigate(BoothRoutes.EDIT_PROFILE) },
                                onOpenUpload = { navigateToTab(BoothRoutes.UPLOAD) },
                                onPlayPersistentAudio = playPersistentAudio,
                                onWatchYouTube = openYouTubeEmbed,
                                onOpenArtist = openArtist,
                                onOpenComments = { commentsPost = it },
                                onOpenFeedback = { feedbackPost = it },
                                onOpenPlaylist = { playlistPost = it },
                                onOpenReport = { reportPost = it }
                            )
                        }
                        composable(BoothRoutes.EDIT_PROFILE) {
                            ArtistProfileFormScreen(
                                existingProfile = currentArtist,
                                viewModel = viewModel,
                                isOnboarding = false,
                                onSaved = { navController.popBackStack() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = BoothRoutes.ARTIST_DETAIL,
                            arguments = listOf(navArgument("artistId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val artistId = backStackEntry.arguments?.getString("artistId") ?: ""
                            ArtistDetailScreen(
                                artistId = artistId,
                                currentUserId = currentArtist.userId,
                                viewModel = viewModel,
                                onPlayPersistentAudio = playPersistentAudio,
                                onWatchYouTube = openYouTubeEmbed,
                                onBack = { navController.popBackStack() },
                                onOpenComments = { commentsPost = it },
                                onOpenFeedback = { feedbackPost = it },
                                onOpenPlaylist = { playlistPost = it },
                                onOpenReport = { reportPost = it }
                            )
                        }
                    }
                }

                // Bottom Overlay: Persistent Mini-Player + 5-Tab Floating Navigation Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (playerState.currentTrack != null) {
                        BoothMiniPlayerBar(
                            playerState = playerState,
                            playerManager = playerManager,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                    }
                    if (!useRail && isTopLevelRoute) {
                        FloatingBoothBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = navigateToTab
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBoothBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xEC1A1820),
        shape = RoundedCornerShape(36.dp),
        tonalElevation = 8.dp,
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(36.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            primaryTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                if (tab.route == BoothRoutes.UPLOAD) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (selected) BoothAccentPurple else BoothCream)
                            .border(2.dp, BoothAccentPurple.copy(alpha = 0.35f), CircleShape)
                            .clickable { onNavigate(tab.route) }
                            .testTag(tab.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (selected) BoothCream else BoothBackground,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                } else {
                    FloatingTabIcon(
                        tab = tab,
                        selected = selected,
                        onClick = { onNavigate(tab.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingTabIcon(
    tab: BoothTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(tab.testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = stringResource(tab.labelRes),
                tint = if (selected) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(if (selected) 4.dp else 0.dp)
                    .clip(CircleShape)
                    .background(BoothAccentPurple)
            )
        }
    }
}
