package com.jlsw.calorietracker.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jlsw.calorietracker.AppContainer
import com.jlsw.calorietracker.data.update.ApkInstaller
import com.jlsw.calorietracker.ui.body.BodyScreen
import com.jlsw.calorietracker.ui.body.BodyViewModel
import com.jlsw.calorietracker.ui.camera.CameraCaptureScreen
import com.jlsw.calorietracker.ui.camera.CameraViewModel
import com.jlsw.calorietracker.ui.camera.ImageCropScreen
import com.jlsw.calorietracker.ui.camera.RecognitionResultScreen
import com.jlsw.calorietracker.ui.fasting.FastingScreen
import com.jlsw.calorietracker.ui.fasting.FastingViewModel
import com.jlsw.calorietracker.ui.food.FoodSearchScreen
import com.jlsw.calorietracker.ui.food.FoodSearchViewModel
import com.jlsw.calorietracker.ui.home.HomeScreen
import com.jlsw.calorietracker.ui.home.HomeViewModel
import com.jlsw.calorietracker.ui.onboarding.OnboardingScreen
import com.jlsw.calorietracker.ui.onboarding.OnboardingViewModel
import com.jlsw.calorietracker.ui.settings.SettingsScreen
import com.jlsw.calorietracker.ui.settings.SettingsViewModel
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import com.jlsw.calorietracker.ui.update.AppUpdateDialog
import com.jlsw.calorietracker.ui.update.AppUpdateViewModel

object AppRoutes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val CAMERA = "camera"
    const val CROP = "crop"
    const val RESULT = "result"
    const val FOOD_SEARCH = "food_search"
    const val FASTING = "fasting"
    const val BODY = "body"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val profile by container.healthRepository.profileFlow.collectAsStateWithLifecycle(initialValue = null)
    val loadedProfile = profile
    if (loadedProfile == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CalorieTrackerColors.Background)
        )
        return
    }

    val context = LocalContext.current
    val currentVersionName = remember { ApkInstaller.currentVersionName(context) }
    val navController = rememberNavController()
    val sharedCameraViewModel: CameraViewModel = viewModel(
        factory = CameraViewModel.factory(
            repository = container.healthRepository,
            visionClient = container.foodVisionClient,
            imagePreprocessor = container.imagePreprocessor
        )
    )
    val sharedUpdateViewModel: AppUpdateViewModel = viewModel(
        factory = AppUpdateViewModel.factory(
            repository = container.healthRepository,
            updater = container.releaseUpdater,
            currentVersion = currentVersionName
        )
    )

    LaunchedEffect(loadedProfile.onboardingCompleted) {
        if (loadedProfile.onboardingCompleted) {
            sharedUpdateViewModel.checkSilentlyOnce()
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(AppRoutes.HOME, AppRoutes.FASTING, AppRoutes.BODY)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CalorieTrackerColors.Background)
    ) {
        NavHost(
            navController = navController,
            startDestination = if (loadedProfile.onboardingCompleted) AppRoutes.HOME else AppRoutes.ONBOARDING,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(AppRoutes.ONBOARDING) {
                val vm: OnboardingViewModel = viewModel(
                    factory = OnboardingViewModel.factory(container.healthRepository)
                )
                OnboardingScreen(
                    viewModel = vm,
                    onCompleted = {
                        navController.navigate(AppRoutes.HOME) {
                            popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(AppRoutes.HOME) {
                val vm: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(
                        container.healthRepository,
                        container.stepCounterManager
                    )
                )
                HomeScreen(
                    viewModel = vm,
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                    onOpenCamera = {
                        sharedCameraViewModel.resetSession()
                        navController.navigate(AppRoutes.CAMERA)
                    },
                    onOpenFoodSearch = { navController.navigate(AppRoutes.FOOD_SEARCH) }
                )
            }
            composable(AppRoutes.CAMERA) {
                CameraCaptureScreen(
                    viewModel = sharedCameraViewModel,
                    onClose = { navController.popBackStack() },
                    onNavigateToCrop = {
                        navController.navigate(AppRoutes.CROP)
                    },
                    onNavigateToResult = {
                        navController.navigate(AppRoutes.RESULT)
                    },
                    onQuickManualSaved = {
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }
            composable(AppRoutes.CROP) {
                val camState by sharedCameraViewModel.uiState.collectAsStateWithLifecycle()
                ImageCropScreen(
                    imageUri = camState.pendingCropUri,
                    onBack = {
                        sharedCameraViewModel.clearPendingCropAndCleanup()
                        navController.popBackStack()
                    },
                    onSkipCrop = { uri ->
                        sharedCameraViewModel.processImageAndAnalyze(uri, cropRect = null) {
                            navController.navigate(AppRoutes.RESULT) {
                                popUpTo(AppRoutes.CROP) { inclusive = true }
                            }
                        }
                    },
                    onConfirmCrop = { uri, rect ->
                        sharedCameraViewModel.processImageAndAnalyze(uri, cropRect = rect) {
                            navController.navigate(AppRoutes.RESULT) {
                                popUpTo(AppRoutes.CROP) { inclusive = true }
                            }
                        }
                    }
                )
            }
            composable(AppRoutes.RESULT) {
                RecognitionResultScreen(
                    viewModel = sharedCameraViewModel,
                    customBowlGrams = loadedProfile.customBowlGrams,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                    onSaved = {
                        navController.popBackStack(AppRoutes.HOME, inclusive = false)
                    }
                )
            }
            composable(AppRoutes.FOOD_SEARCH) {
                val vm: FoodSearchViewModel = viewModel(
                    factory = FoodSearchViewModel.factory(
                        container.foodLibraryRepository,
                        container.healthRepository
                    )
                )
                FoodSearchScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onAnalyzeTextMeal = { mealType, desc ->
                        sharedCameraViewModel.analyzeTextMeal(desc, mealType) {
                            navController.navigate(AppRoutes.RESULT)
                        }
                    }
                )
            }
            composable(AppRoutes.FASTING) {
                val vm: FastingViewModel = viewModel(
                    factory = FastingViewModel.factory(
                        container.healthRepository,
                        container.fastingNotificationScheduler
                    )
                )
                FastingScreen(
                    viewModel = vm,
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
                )
            }
            composable(AppRoutes.BODY) {
                val vm: BodyViewModel = viewModel(
                    factory = BodyViewModel.factory(container.healthRepository)
                )
                BodyScreen(
                    viewModel = vm,
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
                )
            }
            composable(AppRoutes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        container.healthRepository,
                        container.foodVisionClient,
                        container.reminderScheduler
                    )
                )
                SettingsScreen(
                    viewModel = vm,
                    updateViewModel = sharedUpdateViewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (showBottomBar) {
            FloatingPillBottomBar(
                currentRoute = currentRoute ?: AppRoutes.HOME,
                onSelectTab = { route ->
                    if (route != currentRoute) {
                        navController.navigate(route) {
                            popUpTo(AppRoutes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                onOpenCamera = {
                    sharedCameraViewModel.resetSession()
                    navController.navigate(AppRoutes.CAMERA)
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    AppUpdateDialog(viewModel = sharedUpdateViewModel)
}

@Composable
private fun FloatingPillBottomBar(
    currentRoute: String,
    onSelectTab: (String) -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Zumo-inspired floating dark charcoal pill dock
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = CalorieTrackerColors.DockBackground,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTabPill(
                    icon = Icons.Rounded.Home,
                    label = "首页",
                    selected = currentRoute == AppRoutes.HOME,
                    onClick = { onSelectTab(AppRoutes.HOME) }
                )
                DockTabPill(
                    icon = Icons.Rounded.Timer,
                    label = "轻断食",
                    selected = currentRoute == AppRoutes.FASTING,
                    onClick = { onSelectTab(AppRoutes.FASTING) }
                )
                DockTabPill(
                    icon = Icons.Rounded.AccessibilityNew,
                    label = "身体",
                    selected = currentRoute == AppRoutes.BODY,
                    onClick = { onSelectTab(AppRoutes.BODY) }
                )
            }
        }

        // Macro-Tracker / Zumo detached soft-violet log action pill
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(32.dp))
                .clickable(onClick = onOpenCamera),
            shape = RoundedCornerShape(32.dp),
            color = CalorieTrackerColors.Primary,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "拍餐记录",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "记餐",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DockTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) CalorieTrackerColors.DockActivePill else Color.Transparent
    val fg = if (selected) CalorieTrackerColors.DockActiveContent else CalorieTrackerColors.DockContent
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (selected) 14.dp else 12.dp,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            if (selected) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg
                )
            }
        }
    }
}
