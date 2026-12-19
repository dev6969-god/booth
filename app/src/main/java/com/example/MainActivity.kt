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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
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
import com.example.data.remote.BoothRepository
import com.example.ui.BoothViewModel
import com.example.ui.UiState
import com.example.ui.components.BoothEmptyState
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.ArtistProfileFormScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NearbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.UploadDropSheet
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
    const val HOME = "home"
    const val DISCOVER = "discover"
    const val NEARBY = "nearby"
    const val PROFILE = "profile"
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

private val boothTabs = listOf(
    BoothTab(BoothRoutes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    BoothTab(BoothRoutes.DISCOVER, R.string.nav_discover, Icons.Rounded.Search, Icons.Outlined.Search, "tab_discover"),
    BoothTab(BoothRoutes.NEARBY, R.string.nav_nearby, Icons.Rounded.LocationOn, Icons.Outlined.LocationOn, "tab_nearby"),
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
                BoothViewModel(BoothRepository(db), currentUserId)
            }
        }
    )

    val artistState by viewModel.currentArtistState.collectAsStateWithLifecycle()

    when (val state = artistState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BoothBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BoothAccentPurple)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BoothBackground)
                    .padding(24.dp),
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
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var showUploadSheet by remember { mutableStateOf(false) }
    var commentsPost by remember { mutableStateOf<MediaPost?>(null) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    if (showUploadSheet) {
        UploadDropSheet(
            currentArtist = currentArtist,
            viewModel = viewModel,
            onDismiss = { showUploadSheet = false }
        )
    }

    commentsPost?.let { targetPost ->
        CommentsBottomSheet(
            post = targetPost,
            currentArtist = currentArtist,
            viewModel = viewModel,
            onArtistClick = { artistId ->
                commentsPost = null
                if (artistId == currentArtist.userId) {
                    navController.navigate(BoothRoutes.PROFILE) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                } else {
                    navController.navigate(BoothRoutes.artistDetail(artistId))
                }
            },
            onDismiss = { commentsPost = null }
        )
    }

    val isTopLevelRoute = boothTabs.any { it.route == currentRoute }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BoothBackground)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = BoothBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (!useRail && isTopLevelRoute) 88.dp else 0.dp)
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
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                FloatingActionButton(
                                    onClick = { showUploadSheet = true },
                                    shape = CircleShape,
                                    containerColor = BoothCream,
                                    contentColor = BoothBackground,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Drop track or video")
                                }
                            }
                        ) {
                            boothTabs.forEach { tab ->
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
                        startDestination = BoothRoutes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(BoothRoutes.HOME) {
                            HomeScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onOpenUpload = { showUploadSheet = true },
                                onOpenDiscover = { navigateToTab(BoothRoutes.DISCOVER) },
                                onOpenNearby = { navigateToTab(BoothRoutes.NEARBY) },
                                onOpenArtist = openArtist,
                                onOpenComments = { commentsPost = it }
                            )
                        }
                        composable(BoothRoutes.DISCOVER) {
                            DiscoverScreen(
                                currentArtist = currentArtist,
                                viewModel = viewModel,
                                onOpenArtist = openArtist,
                                onOpenComments = { commentsPost = it }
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
                                onOpenUpload = { showUploadSheet = true },
                                onOpenArtist = openArtist,
                                onOpenComments = { commentsPost = it }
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
                                onBack = { navController.popBackStack() },
                                onOpenComments = { commentsPost = it }
                            )
                        }
                    }
                }

                // Floating Frosted Pill Bottom Navigation Bar with Center Cream "+" Button
                if (!useRail && isTopLevelRoute) {
                    FloatingBoothBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateToTab,
                        onOpenUpload = { showUploadSheet = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingBoothBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onOpenUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xE81C1B20),
        shape = RoundedCornerShape(36.dp),
        tonalElevation = 8.dp,
        shadowElevation = 14.dp,
        modifier = modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(36.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BoothDimens.ButtonSpacing, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(BoothDimens.ButtonSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftTabs = boothTabs.take(2)
            val rightTabs = boothTabs.drop(2)

            leftTabs.forEach { tab ->
                FloatingTabIcon(
                    tab = tab,
                    selected = currentRoute == tab.route,
                    onClick = { onNavigate(tab.route) }
                )
            }

            // Center Circular Cream "+" Upload CTA (inspired directly by screenshot)
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(BoothCream)
                    .border(2.dp, BoothAccentPurple.copy(alpha = 0.35f), CircleShape)
                    .clickable(onClick = onOpenUpload)
                    .testTag("floating_upload_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.upload_drop),
                    tint = BoothBackground,
                    modifier = Modifier.size(26.dp)
                )
            }

            rightTabs.forEach { tab ->
                FloatingTabIcon(
                    tab = tab,
                    selected = currentRoute == tab.route,
                    onClick = { onNavigate(tab.route) }
                )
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
                modifier = Modifier.size(23.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .size(if (selected) 4.dp else 0.dp)
                    .clip(CircleShape)
                    .background(BoothAccentPurple)
            )
        }
    }
}
