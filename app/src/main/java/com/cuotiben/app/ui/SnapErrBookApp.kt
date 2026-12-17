package com.cuotiben.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cuotiben.app.SnapErrBookApplication
import com.cuotiben.app.R
import com.cuotiben.app.navigation.Routes
import com.cuotiben.app.ui.screens.AiSettingsScreen
import com.cuotiben.app.ui.screens.BackupScreen
import com.cuotiben.app.ui.screens.CameraScreen
import com.cuotiben.app.ui.screens.CropScreen
import com.cuotiben.app.ui.screens.EditScreen
import com.cuotiben.app.ui.screens.ProbeScreen
import com.cuotiben.app.ui.screens.ExportScreen
import com.cuotiben.app.ui.screens.QuestionDetailScreen
import com.cuotiben.app.ui.screens.QuestionsScreen
import com.cuotiben.app.ui.screens.ResultScreen
import com.cuotiben.app.ui.screens.ReviewScreen
import com.cuotiben.app.ui.screens.ScanScreen
import com.cuotiben.app.ui.screens.SettingsScreen
import com.cuotiben.app.ui.screens.SubjectsScreen
import com.cuotiben.app.ui.screens.TagsScreen
import com.cuotiben.app.ui.screens.TrashScreen
import com.cuotiben.app.ui.viewmodel.AiSettingsViewModel
import com.cuotiben.app.ui.viewmodel.BackupViewModel
import com.cuotiben.app.ui.viewmodel.CropViewModel
import com.cuotiben.app.ui.viewmodel.EditViewModel
import com.cuotiben.app.ui.viewmodel.ProbeViewModel
import com.cuotiben.app.ui.viewmodel.ExportViewModel
import com.cuotiben.app.ui.viewmodel.QuestionDetailViewModel
import com.cuotiben.app.ui.viewmodel.QuestionsViewModel
import com.cuotiben.app.ui.viewmodel.ResultViewModel
import com.cuotiben.app.ui.viewmodel.ReviewViewModel
import com.cuotiben.app.ui.viewmodel.ScanViewModel
import com.cuotiben.app.ui.viewmodel.SettingsViewModel
import com.cuotiben.app.ui.viewmodel.SubjectsViewModel
import com.cuotiben.app.ui.viewmodel.TagsViewModel
import com.cuotiben.app.ui.viewmodel.TrashViewModel

private enum class Tab(
    val route: String,
    @param:DrawableRes val iconRes: Int,
    val labelRes: Int,
) {
    Scan(Routes.SCAN, R.drawable.ic_tab_scan, R.string.tab_scan),
    Questions(Routes.QUESTIONS, R.drawable.ic_tab_questions, R.string.tab_questions),
    Review(Routes.REVIEW, R.drawable.ic_tab_review, R.string.tab_review),
    Settings(Routes.SETTINGS, R.drawable.ic_tab_settings, R.string.tab_settings),
}

@Composable
fun SnapErrBookApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val container = (LocalContext.current.applicationContext as SnapErrBookApplication).container

    val switchTab: (String) -> Unit = { route ->
        // 不使用 saveState/restoreState：与嵌套路由（result/crop/edit/detail）组合时
        // 会把已保存的其他 Tab 栈恢复回来（真机复现：点「拍照」落到「错题」）。
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
            launchSingleTop = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { switchTab(tab.route) },
                        icon = {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = null,
                            )
                        },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SCAN,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(Routes.SCAN) {
                val vm: ScanViewModel = viewModel(factory = ScanViewModel.factory(container))
                ScanScreen(
                    viewModel = vm,
                    onSaved = { navController.navigate(Routes.RESULT) },
                    onNeedsCrop = { navController.navigate(Routes.CROP) },
                    onOpenCamera = { navController.navigate(Routes.CAMERA) },
                )
            }
            composable(Routes.QUESTIONS) {
                val vm: QuestionsViewModel = viewModel(factory = QuestionsViewModel.factory(container))
                QuestionsScreen(
                    viewModel = vm,
                    onOpenQuestion = { id -> navController.navigate(Routes.question(id)) },
                )
            }
            composable(
                route = Routes.QUESTION_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: 0L
                val vm: QuestionDetailViewModel = viewModel(factory = QuestionDetailViewModel.factory(container, id))
                QuestionDetailScreen(viewModel = vm, onClosed = { navController.popBackStack() })
            }
            composable(Routes.CAMERA) {
                CameraScreen(
                    onCaptured = {
                        navController.navigate(Routes.CROP) {
                            popUpTo(Routes.CAMERA) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.CROP) {
                val vm: CropViewModel = viewModel(factory = CropViewModel.factory(container))
                CropScreen(
                    viewModel = vm,
                    onDone = {
                        navController.navigate(Routes.RESULT) {
                            popUpTo(Routes.CROP) { inclusive = true }
                        }
                    },
                    onCancel = { navController.popBackStack() },
                )
            }
            composable(Routes.RESULT) {
                val vm: ResultViewModel = viewModel(factory = ResultViewModel.factory(container))
                ResultScreen(
                    viewModel = vm,
                    onSaved = { switchTab(Routes.QUESTIONS) },
                    onEdit = { index -> navController.navigate(Routes.edit(index)) },
                )
            }
            composable(
                route = Routes.EDIT,
                arguments = listOf(navArgument("index") { type = NavType.IntType }),
            ) { entry ->
                val index = entry.arguments?.getInt("index") ?: 0
                val vm: EditViewModel = viewModel(factory = EditViewModel.factory(container, index))
                EditScreen(viewModel = vm, onDone = { navController.popBackStack() })
            }
            composable(Routes.REVIEW) {
                val vm: ReviewViewModel = viewModel(factory = ReviewViewModel.factory(container))
                ReviewScreen(viewModel = vm)
            }
            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
                SettingsScreen(
                    viewModel = vm,
                    onOpenSubjects = { navController.navigate(Routes.SUBJECTS) },
                    onOpenTags = { navController.navigate(Routes.TAGS) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenExport = { navController.navigate(Routes.EXPORT) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) },
                    onOpenAi = { navController.navigate(Routes.AI_SETTINGS) },
                    onOpenProbe = { navController.navigate(Routes.PROBE) },
                )
            }
            composable(Routes.SUBJECTS) {
                val vm: SubjectsViewModel = viewModel(factory = SubjectsViewModel.factory(container))
                SubjectsScreen(viewModel = vm)
            }
            composable(Routes.TAGS) {
                val vm: TagsViewModel = viewModel(factory = TagsViewModel.factory(container))
                TagsScreen(viewModel = vm)
            }
            composable(Routes.PROBE) {
                val vm: ProbeViewModel = viewModel(factory = ProbeViewModel.factory(container))
                ProbeScreen(viewModel = vm)
            }
            composable(Routes.AI_SETTINGS) {
                val vm: AiSettingsViewModel = viewModel(factory = AiSettingsViewModel.factory(container))
                AiSettingsScreen(viewModel = vm)
            }
            composable(Routes.BACKUP) {
                val vm: BackupViewModel = viewModel(factory = BackupViewModel.factory(container))
                BackupScreen(viewModel = vm)
            }
            composable(Routes.EXPORT) {
                val vm: ExportViewModel = viewModel(factory = ExportViewModel.factory(container))
                ExportScreen(viewModel = vm)
            }
            composable(Routes.TRASH) {
                val vm: TrashViewModel = viewModel(factory = TrashViewModel.factory(container))
                TrashScreen(viewModel = vm)
            }
        }
    }
}
