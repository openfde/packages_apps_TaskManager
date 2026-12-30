package com.fde.taskmanager

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Window
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fde.taskmanager.ui.AppRoute
import com.fde.taskmanager.ui.DisplayMode
import com.fde.taskmanager.ui.FileSystemView
import com.fde.taskmanager.ui.LogoBar
import com.fde.taskmanager.ui.NavOuterBox
import com.fde.taskmanager.ui.ProcessView
import com.fde.taskmanager.ui.ResourceView
import com.fde.taskmanager.ui.WindowButtonsBar
import com.fde.taskmanager.ui.theme.LocalTaskColors
import com.fde.taskmanager.ui.theme.TaskmanagerTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    lateinit var mWindowingMode: MutableState<Int>
    lateinit var mIsSystemBarVisible: MutableState<Boolean>
    var context: Context = this
    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        context  = this
        // This method is only available when `SystemUISharedLib` 
        // is imported when using Soong to compile under the 
        // Android source tree and keep in sync with 
        // `isTitleBarHidden` in `NavigationView`
//        setWindowDecorationStatus(Window.WINDOW_DECORATION_FORCE_HIDE);
        setContentView(R.layout.base_layout)
        val toolbar_compose_view = findViewById<ComposeView>(R.id.toolbar_compose_view)
        val main_frame_compose_view = findViewById<ComposeView>(R.id.main_frame_compose_view)
        val toolbarViewModel by viewModels<ToolbarViewModel>()
        mWindowingMode = mutableIntStateOf(
            5
        )
        mIsSystemBarVisible = mutableStateOf(true)

        BackgroundTask.startBackgroundTask(context =  this)
        toolbar_compose_view!!.setContent {
            TaskmanagerTheme {
            var isHidden = remember { mutableStateOf(true) }
            var isSimple = remember { mutableStateOf(false) }
            val searchBarValueState = remember { mutableStateOf("") }

            LaunchedEffect(Unit) {
                toolbarViewModel.navigationEvents.collect { route ->
                    isHidden.value = route == AppRoute.Process.route
                    isSimple.value = route == AppRoute.Resource.route
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .height(44.dp)
                    .fillMaxWidth()
                    .background(LocalTaskColors.current.toolbar)
            ) {
                // 右侧给系统窗口按钮（恢复/最小化/最大化/关闭）预留的宽度
                val captionReservedWidth = 160.dp
                // 导航标签（进程/资源/文件系统）固定宽度
                val navBoxWidth = 295.dp
                // 窗口选项按钮及其内边距占用的宽度
                // （Row 左右 padding 12 + 间距 8 + 按钮 26 + 按钮右侧 padding 8 + 搜索框右侧 padding 8）
                val optionsButtonWidth = 74.dp
                val minSearchGap = 8.dp
                val availableWidth = maxWidth - captionReservedWidth
                // 窗口变窄时搜索框动态收缩，避免与导航标签重叠
                val searchBarWidth: Dp =
                    ((availableWidth - navBoxWidth) / 2 - optionsButtonWidth - minSearchGap)
                        .coerceIn(0.dp, 160.dp)

                // 左侧标题
                /*Text(
                    text = context.getString(R.string.app_name),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 36.dp),
                    fontSize = 14.sp,
                    color = Color.Black
                )*/

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(end = captionReservedWidth)
                ) {
                    NavOuterBox(toolbarViewModel)
                }

                Box(
                    modifier = Modifier
                        .padding(end = captionReservedWidth)
                        .align(Alignment.CenterEnd)
                ) {
                    WindowButtonsBar(
                        toolbarViewModel,
                        isHidden,
                        isSimple,
                        mWindowingMode,
                        mIsSystemBarVisible,
                        searchBarWidth
                    )
                }
            }
            }
        }

        main_frame_compose_view!!.setContent {
            TaskmanagerTheme {
            val navController = rememberNavController()
            val displayModeState = remember { mutableStateOf(DisplayMode.ALL_PROCESSES) }
            // `isToolbarHidden` should be synchronized with 
            // `setWindowDecorationStatus` method in MainActivity
            val searchBarValueState = remember { mutableStateOf("") }
            val snackbarHostState = remember { SnackbarHostState() }
            val isServiceAvailable = remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                toolbarViewModel.navigationEvents.collect { route ->
                    if (!isServiceAvailable.value) {
                        launch {
                            snackbarHostState.showSnackbar(
                                message = getString(R.string.service_not_available),
                            )
                        }
                        return@collect
                    }
                    navController.navigate(route) {
                        if (navController.navigatorProvider != null) {
                            // safe
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                        }

                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            LaunchedEffect(toolbarViewModel) {
                toolbarViewModel.displayModeChangeEvents.collect { displayMode ->
                    if (!isServiceAvailable.value) {
                        launch {
                            snackbarHostState.showSnackbar(
                                message = getString(R.string.service_not_available),
                            )
                        }
                        return@collect
                    }
                    displayModeState.value = displayMode
                }
            }

            LaunchedEffect(toolbarViewModel) {
                toolbarViewModel.searchBarValueChangeEvents.collect { value ->
                    if (!isServiceAvailable.value) {
                        launch {
                            snackbarHostState.showSnackbar(
                                message = getString(R.string.service_not_available),
                            )
                        }
                        return@collect
                    }
                    searchBarValueState.value = value
                }
            }

            LaunchedEffect(toolbarViewModel) {
                toolbarViewModel.refreshTaskInfoListEvents.collect { value ->
                    if (!isServiceAvailable.value) {
                        launch {
                            snackbarHostState.showSnackbar(
                                message = getString(R.string.service_not_available),
                            )
                        }
                        return@collect
                    }
                    BackgroundTask.refreshTaskInfoList(context)
                }
            }

            LaunchedEffect(Unit) {
                coroutineScope {
                    val userName = TaskManagerBinder.getUserName()
                    if (userName == null) {
                        isServiceAvailable.value = false
                        launch {
                            snackbarHostState.showSnackbar(
                                message = getString(R.string.service_not_available),
                            )
                        }
                    } else isServiceAvailable.value = true
                }
            }
            Scaffold(
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState)
                }
            ) { _ ->
                if (isServiceAvailable.value) {
                    NavHost(navController, startDestination = AppRoute.Process.route) {
                        composable(AppRoute.Process.route) {
                            ProcessView(
                                displayModeState.value, searchBarValueState.value,
                                toolbarViewModel
                            )
                        }
                        composable(AppRoute.Resource.route) {
                            ResourceView()
                        }
                        composable(AppRoute.FileSystem.route) {
                            FileSystemView(searchBarValueState.value)
                        }
                    }
                }
            }
            }
        }
        setupTransparentCaptionBar()
    }


    private fun setupTransparentCaptionBar() {
        window.insetsController?.setSystemBarsAppearance(
            WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
            WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
        )
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    class ToolbarViewModel : ViewModel() {
        private val _navigationEvents = MutableSharedFlow<String>()
        val navigationEvents = _navigationEvents.asSharedFlow()

        fun navigateTo(route: String) {
            viewModelScope.launch {
                _navigationEvents.emit(route)
            }
        }

        private val _displayModeChangeEvents = MutableSharedFlow<DisplayMode>()
        val displayModeChangeEvents = _displayModeChangeEvents.asSharedFlow()

        fun changeDisplayMode(mode: DisplayMode) {
            viewModelScope.launch {
                _displayModeChangeEvents.emit(mode)
            }
        }

        private val _searchBarValueChangeEvents = MutableSharedFlow<String>()
        val searchBarValueChangeEvents = _searchBarValueChangeEvents.asSharedFlow()

        fun changeSearchBarValue(value: String) {
            viewModelScope.launch {
                _searchBarValueChangeEvents.emit(value)
            }
        }

        private val _refreshTaskInfoListEvents = MutableSharedFlow<Unit>()
        val refreshTaskInfoListEvents = _refreshTaskInfoListEvents.asSharedFlow()

        fun refreshTaskInfoList() {
            viewModelScope.launch {
                _refreshTaskInfoListEvents.emit(Unit)
            }
        }
    }
}






