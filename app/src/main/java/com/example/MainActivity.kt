package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.health.HealthConnectAvailability
import com.example.data.health.HealthConnectManager
import com.example.data.local.SupplementEntity
import com.example.data.model.MealType
import com.example.ui.TrackBratViewModel
import com.example.ui.screens.AddMealPrepBatchDialog
import com.example.ui.screens.AddProteinShakeDialog
import com.example.ui.screens.AddSupplementDialog
import com.example.ui.screens.AddWaterDialog
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.CreateCustomFoodDialog
import com.example.data.backup.DateOrder
import com.example.data.backup.RestoreSelection
import com.example.ui.screens.BackupRestoreCard
import com.example.ui.screens.DiaryCsvOptionsDialog
import com.example.ui.screens.HealthConnectImportDialog
import com.example.ui.screens.HistoryFullscreenSheet
import com.example.ui.screens.HistoryMetric
import com.example.ui.screens.RestoreOptionsDialog
import com.example.ui.screens.WeightCsvOptionsDialog
import com.example.ui.screens.DiaryScreen
import com.example.ui.screens.FoodDetailBottomSheet
import com.example.ui.screens.FoodSearchScreen
import com.example.ui.screens.FoodsLibraryScreen
import com.example.ui.screens.LogWeightDialog
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SaveMealComboDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.TrendsScreen
import com.example.ui.theme.AppTheme
import com.example.ui.theme.CustomThemeColors
import com.example.ui.theme.TrackBratTheme
import com.example.ui.theme.TrackBratTokens
import kotlinx.coroutines.launch

private object Routes {
    const val TODAY = "today"
    const val DIARY = "diary"
    const val TRENDS = "trends"
    const val FOODS = "foods"
    const val SEARCH = "search"
    const val SCANNER = "scanner"
    const val SETTINGS = "settings"
    const val ONBOARDING = "onboarding"
}

/** v1.3.0: which import flow is waiting for a picked file. */
private enum class PendingImport { BACKUP, WEIGHT, DIARY }

private data class NavTab(
    val route: String,
    val label: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector
)

private val mainTabs = listOf(
    NavTab(Routes.TODAY, "Nutrition", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(Routes.DIARY, "Diary", Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday),
    NavTab(Routes.TRENDS, "Trends", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    NavTab(Routes.FOODS, "Foods", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        setContent {
            val vm: TrackBratViewModel = viewModel()
            val goals by vm.goals.collectAsStateWithLifecycle()
            val appTheme = remember(goals.appTheme) { AppTheme.entries.firstOrNull { it.name == goals.appTheme } ?: AppTheme.MATTE }
            val customColors = remember(goals.customAccent, goals.customAccent2, goals.customAccent3) {
                CustomThemeColors(
                    accent = Color(goals.customAccent),
                    accent2 = Color(goals.customAccent2),
                    accent3 = Color(goals.customAccent3)
                )
            }
            TrackBratTheme(appTheme = appTheme, customColors = customColors) {
                TrackBratApp(vm = vm)
            }
        }
    }
}

@Composable
private fun TrackBratApp(vm: TrackBratViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.TODAY

    val dailyState by vm.dailyState.collectAsStateWithLifecycle()
    val searchState by vm.searchState.collectAsStateWithLifecycle()
    val targetMeal by vm.targetMealForAdd.collectAsStateWithLifecycle()
    val selectedFood by vm.selectedFoodForDetail.collectAsStateWithLifecycle()
    val offlineFoods by vm.offlineFoods.collectAsStateWithLifecycle()
    val favoriteFoods by vm.favoriteFoods.collectAsStateWithLifecycle()
    val customFoods by vm.customFoods.collectAsStateWithLifecycle()
    val savedMeals by vm.savedMeals.collectAsStateWithLifecycle()
    val mealPrepBatches by vm.mealPrepBatches.collectAsStateWithLifecycle()
    val trendSummaries by vm.trendSummaries.collectAsStateWithLifecycle()
    val trendRangeDays by vm.trendRangeDays.collectAsStateWithLifecycle()
    val weightLogs by vm.weightLogs.collectAsStateWithLifecycle()
    val allDaySummaries by vm.allDaySummaries.collectAsStateWithLifecycle()
    val hcStatus by vm.hcStatus.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var forceShowOnboarding by remember { mutableStateOf(false) }

    val toastAction by vm.toastAction.collectAsStateWithLifecycle()
    val toastActionLabel by vm.toastActionLabel.collectAsStateWithLifecycle()
    // v1.3.0: snackbars may carry an action (e.g. Undo after a mis-tapped drink)
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            val action = toastAction
            val label = toastActionLabel
            val result = if (action != null && label != null) {
                snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = label,
                    duration = SnackbarDuration.Short
                )
            } else {
                snackbarHostState.showSnackbar(msg)
            }
            if (result == SnackbarResult.ActionPerformed) action?.invoke()
            vm.clearToast()
        }
    }

    // Show first-start body & target calculator automatically on fresh install
    if (!dailyState.goals.onboardingCompleted || forceShowOnboarding) {
        OnboardingScreen(
            existingGoals = dailyState.goals,
            onComplete = { profileGoals, initialWeightKg ->
                vm.completeOnboarding(profileGoals, initialWeightKg)
                forceShowOnboarding = false
            }
        )
        return
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        vm.refreshHealthConnectStatus()
        if (granted.isNotEmpty()) {
            vm.syncHealthConnect(silent = false)
        } else {
            vm.showToast("Health Connect permissions were not granted")
        }
    }

    fun triggerConnectOrSync() {
        when (hcStatus.availability) {
            HealthConnectAvailability.UNAVAILABLE -> {
                vm.showToast("Google Health Connect is unavailable on this device")
            }
            HealthConnectAvailability.UPDATE_REQUIRED -> {
                runCatching { context.startActivity(vm.healthConnect.buildInstallOrSettingsIntent()) }
            }
            HealthConnectAvailability.AVAILABLE -> {
                if (hcStatus.isConnected) {
                    vm.syncHealthConnect(silent = false)
                } else {
                    runCatching {
                        hcPermissionLauncher.launch(HealthConnectManager.REQUIRED_PERMISSIONS)
                    }.onFailure {
                        vm.showToast("Could not launch Health Connect permissions")
                    }
                }
            }
        }
    }

    // Modal dialog states
    var showWaterDialog by remember { mutableStateOf(false) }
    var showShakeDialog by remember { mutableStateOf(false) }
    var showAddSupplementDialog by remember { mutableStateOf(false) }
    var editingSupplement by remember { mutableStateOf<SupplementEntity?>(null) }
    var showAddMealPrepDialog by remember { mutableStateOf(false) }
    var showSaveMealDialog by remember { mutableStateOf(false) }
    var saveMealInitialType by remember { mutableStateOf(MealType.LUNCH) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showCreateCustomDialog by remember { mutableStateOf(false) }
    // v1.3.0: fullscreen history sheet (null = closed)
    var historyMetric by remember { mutableStateOf<HistoryMetric?>(null) }
    // v1.3.0: backup / restore / import flows
    var showRestoreOptions by remember { mutableStateOf(false) }
    var showWeightCsvOptions by remember { mutableStateOf(false) }
    var showDiaryCsvOptions by remember { mutableStateOf(false) }
    var showHcImport by remember { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.exportBackup(it) }
    }
    val createWeightCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { vm.exportWeightCsv(it) }
    }
    val createDiaryCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { vm.exportDiaryCsv(it) }
    }
    var pendingCsvImport by remember { mutableStateOf<PendingImport?>(null) }
    var pendingRestoreSelection by remember { mutableStateOf(RestoreSelection()) }
    var pendingDateOrder by remember { mutableStateOf(DateOrder.AUTO) }
    var pendingPreferPounds by remember { mutableStateOf<Boolean?>(null) }
    var pendingSourceLabel by remember { mutableStateOf("CSV import") }
    val openDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        when (pendingCsvImport) {
            PendingImport.BACKUP -> uri?.let { vm.restoreBackup(it, pendingRestoreSelection) }
            PendingImport.WEIGHT -> uri?.let { vm.importWeightCsv(it, pendingDateOrder, pendingPreferPounds) }
            PendingImport.DIARY -> uri?.let { vm.importDiaryCsv(it, pendingDateOrder, pendingSourceLabel) }
            null -> Unit
        }
        pendingCsvImport = null
    }
    val stamp = remember { java.time.LocalDate.now().toString() }

    val showChrome = currentRoute in setOf(Routes.TODAY, Routes.DIARY, Routes.TRENDS, Routes.FOODS)
    val c = TrackBratTokens.colors
    val scope = rememberCoroutineScope()

    // v1.3.0: every tab owns its list state so the tab bar can always bring a page back
    // to the top — tapping the current tab scrolls it up, switching to a tab lands at
    // the top, and the Diary tab always opens on today.
    val todayListState = rememberLazyListState()
    val diaryListState = rememberLazyListState()
    val trendsListState = rememberLazyListState()
    val foodsListState = rememberLazyListState()

    fun scrollTabToTop(route: String) {
        val state = when (route) {
            Routes.TODAY -> todayListState
            Routes.DIARY -> diaryListState
            Routes.TRENDS -> trendsListState
            else -> foodsListState
        }
        scope.launch { state.scrollToItem(0) }
    }

    fun navigateToTab(route: String) {
        if (route == Routes.DIARY) vm.selectToday()
        if (currentRoute == route) {
            scrollTabToTop(route)
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
        scrollTabToTop(route)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        // v1.1: ambient backdrop — a very soft emerald aura at the top of the app,
        // drawn once behind the whole scaffold. Gradient-only => zero scroll cost.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            c.ambientGlow.copy(alpha = 0.35f),
                            Color.Transparent,
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = 1400f
                    )
                )
        ) {}

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                // v1.2 fix: explicit snackbar colors — on older devices the
                // default M3 snackbar came out white-on-white; force the dark
                // container + light text (or inverse on light theme)
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (dailyState.goals.appTheme != "LIGHT") {
                            Color(0xFF202022)
                        } else {
                            Color(0xFF2A2A2E)
                        },
                        contentColor = Color(0xFFF4F4F5),
                        actionColor = TrackBratTokens.colors.water
                    )
                }
            },
            floatingActionButton = {
                if (showChrome && currentRoute != Routes.TODAY) {
                    FloatingActionButton(
                        onClick = { navController.navigate(Routes.SEARCH) },
                        containerColor = c.ctaBackground,
                        contentColor = c.ctaContent,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(2.dp),
                        modifier = Modifier.testTag("main_fab_add_food")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Search and add food"
                        )
                    }
                }
            },
            bottomBar = {
                if (showChrome && !isExpanded) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.iconSelected else tab.iconUnselected,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = c.cardElevated,
                                    unselectedIconColor = c.textMuted,
                                    unselectedTextColor = c.textMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                if (showChrome && isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.iconSelected else tab.iconUnselected,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.TODAY
                    ) {
                        composable(Routes.TODAY) {
                            TodayScreen(
                                state = dailyState,
                                favoriteFoods = favoriteFoods,
                                savedMeals = savedMeals,
                                mealPrepBatches = mealPrepBatches,
                                weekSummaries = trendSummaries.takeLast(7),
                                weightLogs = weightLogs,
                                hcStatus = hcStatus,
                                onSelectDate = { vm.selectDate(it) },
                                onOpenFavoritesTab = { navigateToTab(Routes.FOODS) },
                                onOpenSavedMealsTab = { navigateToTab(Routes.FOODS) },
                                onOpenDiaryTab = { navigateToTab(Routes.DIARY) },
                                onOpenSearch = { meal ->
                                    vm.setTargetMeal(meal)
                                    navController.navigate(Routes.SEARCH)
                                },
                                onOpenCreateCustomFood = { showCreateCustomDialog = true },
                                onOpenScanner = { navController.navigate(Routes.SCANNER) },
                                onOpenTrendsTab = { navigateToTab(Routes.TRENDS) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onUndoWater = { vm.undoWater() },
                                onDeleteWater = { vm.deleteWater(it) },
                                onOpenHistory = { historyMetric = it },
                                onDeleteSavedMeal = { vm.deleteSavedMeal(it.id); vm.showToast("Meal plan removed") },
                                listState = todayListState,
                                onQuickAddWater = { ml -> vm.addWater(ml) },
                                onOpenWaterDialog = { showWaterDialog = true },
                                onQuickAddShake = { vm.addProteinShake(1f) },
                                onOpenShakeDialog = { showShakeDialog = true },
                                onToggleSupplement = { vm.toggleSupplement(it) },
                                onOpenAddSupplement = { showAddSupplementDialog = true },
                                onRestockSupplement = { vm.restockSupplement(it.id, 30) },
                                onEditSupplement = { editingSupplement = it },
                                onDeleteSupplement = { vm.deleteSupplement(it) },
                                onOpenAddMealPrep = { showAddMealPrepDialog = true },
                                onLogMealPrepServing = { batch, mt -> vm.logMealPrepServing(batch, mt) },
                                onDeleteMealPrep = { vm.deleteMealPrepBatch(it) },
                                onLogSavedMeal = { vm.logSavedMeal(it) },
                                onOpenSaveMealDialog = { mt ->
                                    saveMealInitialType = mt
                                    showSaveMealDialog = true
                                },
                                onSyncHealthConnect = { triggerConnectOrSync() },
                                onOpenWeightDialog = { showWeightDialog = true }
                            )
                        }

                        composable(Routes.DIARY) {
                            DiaryScreen(
                                state = dailyState,
                                onSelectDate = { vm.selectDate(it) },
                                onAddFoodToMeal = { meal ->
                                    vm.setTargetMeal(meal)
                                    navController.navigate(Routes.SEARCH)
                                },
                                onOpenScanner = { meal ->
                                    vm.setTargetMeal(meal)
                                    navController.navigate(Routes.SCANNER)
                                },
                                onUpdateEntryGrams = { entry, g -> vm.updateDiaryGrams(entry, g) },
                                onDeleteEntry = { vm.deleteDiaryEntry(it) },
                                onSaveMealCombo = { meal ->
                                    saveMealInitialType = meal
                                    showSaveMealDialog = true
                                },
                                listState = diaryListState
                            )
                        }

                        composable(Routes.TRENDS) {
                            TrendsScreen(
                                summaries = trendSummaries,
                                rangeDays = trendRangeDays,
                                goals = dailyState.goals,
                                weightLogs = weightLogs,
                                onSelectRange = { vm.setTrendRange(it) },
                                onLogWeight = { showWeightDialog = true },
                                onOpenHistory = { historyMetric = it },
                                listState = trendsListState
                            )
                        }

                        composable(Routes.FOODS) {
                            FoodsLibraryScreen(
                                offlineFoods = offlineFoods,
                                favoriteFoods = favoriteFoods,
                                customFoods = customFoods,
                                savedMeals = savedMeals,
                                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                onOpenScanner = { navController.navigate(Routes.SCANNER) },
                                onOpenCreateCustom = { showCreateCustomDialog = true },
                                onFoodClick = { vm.openFoodDetail(it) },
                                onToggleFavoriteFood = { vm.toggleFavoriteFood(it) },
                                onLogSavedMeal = { vm.logSavedMeal(it) },
                                onToggleFavoriteMeal = { vm.toggleSavedMealFavorite(it) },
                                onDeleteSavedMeal = { vm.deleteSavedMeal(it) },
                                listState = foodsListState
                            )
                        }

                        composable(Routes.SEARCH) {
                            FoodSearchScreen(
                                searchState = searchState,
                                targetMeal = targetMeal,
                                offlineFoods = offlineFoods,
                                favoriteFoods = favoriteFoods,
                                onBack = { navController.popBackStack() },
                                onQueryChange = { vm.updateSearchQuery(it) },
                                onSelectFilter = { vm.setSearchFilter(it) },
                                onSelectTargetMeal = { vm.setTargetMeal(it) },
                                onOpenScanner = { navController.navigate(Routes.SCANNER) },
                                onOpenCreateCustom = { showCreateCustomDialog = true },
                                onFoodClick = { vm.openFoodDetail(it) },
                                onToggleFavorite = { vm.toggleFavoriteFood(it) }
                            )
                        }

                        composable(Routes.SCANNER) {
                            BarcodeScannerScreen(
                                isLoading = searchState.barcodeLookupLoading,
                                errorMessage = searchState.barcodeLookupError,
                                onBack = { navController.popBackStack() },
                                onBarcodeDetected = { barcode ->
                                    vm.lookupBarcode(barcode) { foundFood ->
                                        navController.popBackStack()
                                        vm.openFoodDetail(foundFood)
                                    }
                                },
                                onClearError = { vm.clearBarcodeError() }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                goals = dailyState.goals,
                                hcStatus = hcStatus,
                                onBack = { navController.popBackStack() },
                                onSaveGoals = {
                                    vm.updateGoals(it)
                                    navController.popBackStack()
                                },
                                // v1.3.0: body profile Edit → Save (only changed values; a changed
                                // weight is written to today's weigh-in)
                                onSaveBodyProfile = { g, weightChanged, changeCount ->
                                    vm.saveBodyProfile(g, weightChanged, changeCount)
                                },
                                onExportBackup = {
                                    createBackupLauncher.launch("TrackBrat-backup-$stamp.json")
                                },
                                onExportWeightCsv = {
                                    createWeightCsvLauncher.launch("TrackBrat-weight-$stamp.csv")
                                },
                                onExportDiaryCsv = {
                                    createDiaryCsvLauncher.launch("TrackBrat-diary-$stamp.csv")
                                },
                                onRestoreBackup = { showRestoreOptions = true },
                                onImportWeightCsv = { showWeightCsvOptions = true },
                                onImportDiaryCsv = { showDiaryCsvOptions = true },
                                onImportHealthConnect = { showHcImport = true },
                                onSetAppTheme = { themeId, a1, a2, a3 ->
                                    vm.setAppTheme(themeId, a1, a2, a3)
                                },
                                onOpenOnboardingCalculator = { forceShowOnboarding = true },
                                onRequestHcPermissions = {
                                    if (hcStatus.availability == HealthConnectAvailability.AVAILABLE) {
                                        runCatching {
                                            hcPermissionLauncher.launch(HealthConnectManager.REQUIRED_PERMISSIONS)
                                        }.onFailure {
                                            vm.showToast("Health Connect permissions unavailable")
                                        }
                                    } else {
                                        vm.showToast("Health Connect is unavailable on this device")
                                    }
                                },
                                onSyncHcNow = { vm.syncHealthConnect(silent = false) },
                                onOpenHcSettings = {
                                    runCatching {
                                        context.startActivity(vm.healthConnect.buildInstallOrSettingsIntent())
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedFood?.let { food ->
        FoodDetailBottomSheet(
            food = food,
            initialMealType = targetMeal,
            onDismiss = { vm.closeFoodDetail() },
            onToggleFavorite = { vm.toggleFavoriteFood(food) },
            onToggleOffline = { vm.toggleOfflineCache(food) },
            onAdd = { meal, grams ->
                vm.logFood(food, meal, grams)
                if (currentRoute == Routes.SEARCH) {
                    navController.popBackStack()
                }
            }
        )
    }

    if (showWaterDialog) {
        AddWaterDialog(
            onDismiss = { showWaterDialog = false },
            onAdd = { ml, label -> vm.addWater(ml, label) },
            entries = dailyState.waterLogs,
            onDelete = { vm.deleteWater(it) },
            onRemoveLast = { vm.undoWater() }
        )
    }

    if (showShakeDialog) {
        AddProteinShakeDialog(
            defaultProteinG = dailyState.goals.defaultScoopProteinG,
            defaultKcal = dailyState.goals.defaultScoopKcal,
            defaultLabel = dailyState.goals.defaultShakeLabel,
            onDismiss = { showShakeDialog = false },
            onAdd = { scoops, p, k, label -> vm.addProteinShake(scoops, p, k, label) }
        )
    }

    if (showAddSupplementDialog || editingSupplement != null) {
        AddSupplementDialog(
            editing = editingSupplement,
            onDismiss = {
                showAddSupplementDialog = false
                editingSupplement = null
            },
            onAdd = { name, dose, timing, stock, trackStock, colorHex, scheduleType, scheduleDays, intervalDays, iconType, waterMl, nutrientCsv ->
                val current = editingSupplement
                if (current != null) {
                    // keep id / logs history intact; preserve createdAt for INTERVAL math
                    vm.updateSupplement(
                        current.copy(
                            name = name, dose = dose, timing = timing,
                            stockCount = stock, trackStock = trackStock, colorHex = colorHex,
                            scheduleType = scheduleType, scheduleDays = scheduleDays,
                            intervalDays = intervalDays, iconType = iconType,
                            waterWithTakeMl = waterMl, nutrientContentCsv = nutrientCsv
                        )
                    )
                } else {
                    vm.addSupplement(
                        name, dose, timing, stock, trackStock, colorHex,
                        scheduleType, scheduleDays, intervalDays, iconType, waterMl, nutrientCsv
                    )
                }
                editingSupplement = null
            }
        )
    }

    if (showAddMealPrepDialog) {
        AddMealPrepBatchDialog(
            onDismiss = { showAddMealPrepDialog = false },
            onAdd = { name, servings, kcal, p, cb, f ->
                vm.addMealPrepBatch(name, servings, kcal, p, cb, f)
            }
        )
    }

    if (showSaveMealDialog) {
        SaveMealComboDialog(
            initialMealType = saveMealInitialType,
            onDismiss = { showSaveMealDialog = false },
            onSave = { name, mealType -> vm.saveMealFromDiary(name, mealType) }
        )
    }

    if (showWeightDialog) {
        LogWeightDialog(
            currentWeightKg = dailyState.latestWeight?.weightKg ?: dailyState.goals.weightKg,
            useMetric = dailyState.goals.useMetricUnits,
            onDismiss = { showWeightDialog = false },
            onLog = { kg -> vm.logWeight(kg) }
        )
    }

    // v1.3.0: fullscreen weight / calorie history (BODYWEIGHT & THIS WEEK cards, Trends)
    historyMetric?.let { metric ->
        HistoryFullscreenSheet(
            metric = metric,
            weightLogs = weightLogs,
            daySummaries = allDaySummaries,
            goals = dailyState.goals,
            onDismiss = { historyMetric = null },
            onEditWeight = { entry, kg -> vm.updateWeight(entry.id, kg) },
            onDeleteWeight = { entry -> vm.deleteWeight(entry.id) },
            onLogWeight = {
                historyMetric = null
                showWeightDialog = true
            },
            onOpenDay = { date ->
                historyMetric = null
                vm.selectDate(date)
                navigateToTab(Routes.DIARY)
            },
            onDeleteDay = { date -> vm.deleteDayLogs(date.toString()) }
        )
    }

    if (showRestoreOptions) {
        RestoreOptionsDialog(
            onDismiss = { showRestoreOptions = false },
            onConfirm = { selection ->
                pendingRestoreSelection = selection
                pendingCsvImport = PendingImport.BACKUP
                // "*/*": file managers label CSV/JSON exports inconsistently
                openDocumentLauncher.launch(arrayOf("*/*"))
            }
        )
    }
    if (showWeightCsvOptions) {
        WeightCsvOptionsDialog(
            onDismiss = { showWeightCsvOptions = false },
            onConfirm = { order, preferPounds ->
                pendingDateOrder = order
                pendingPreferPounds = preferPounds
                pendingCsvImport = PendingImport.WEIGHT
                openDocumentLauncher.launch(arrayOf("*/*"))
            }
        )
    }
    if (showDiaryCsvOptions) {
        DiaryCsvOptionsDialog(
            onDismiss = { showDiaryCsvOptions = false },
            onConfirm = { order, sourceLabel ->
                pendingDateOrder = order
                pendingSourceLabel = sourceLabel
                pendingCsvImport = PendingImport.DIARY
                openDocumentLauncher.launch(arrayOf("*/*"))
            }
        )
    }
    if (showHcImport) {
        HealthConnectImportDialog(
            onDismiss = { showHcImport = false },
            onConfirm = { days ->
                vm.importFromHealthConnect(days)
            }
        )
    }

    if (showCreateCustomDialog) {
        CreateCustomFoodDialog(
            onDismiss = { showCreateCustomDialog = false },
            onCreate = { name, brand, barcode, serving, kcal, p, cVal, f, fib, sug, sod, cat, fav ->
                vm.createCustomFood(
                    name, brand, barcode, serving, kcal, p, cVal, f, fib, sug, sod, cat, fav,
                    andOpenDetail = true
                )
            }
        )
    }
}
