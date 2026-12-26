package com.example

import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.AttendanceViewModel
import com.example.ui.screens.EmployeesScreen
import com.example.ui.screens.ExportExcelScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MarkAttendanceScreen
import com.example.ui.screens.SitesScreen
import com.example.ui.theme.ActionEmerald
import com.example.ui.theme.TRFAttendanceTheme
import com.example.util.DeviceBinding

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TRFAttendanceTheme {
                if (DeviceBinding.isThisDeviceActivated(this)) {
                    val vm: AttendanceViewModel = viewModel(
                        factory = AttendanceViewModel.Factory(application)
                    )
                    TrfAttendanceApp(viewModel = vm)
                } else {
                    DeviceNotActivatedScreen(DeviceBinding.activationCode(this))
                }
            }
        }
    }
}

@Composable
private fun DeviceNotActivatedScreen(activationCode: String) {
    val clipboardManager = LocalClipboardManager.current
    var codeCopied by remember { mutableStateOf(false) }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("This app is locked to another device.", style = MaterialTheme.typography.titleLarge)
            Text(
                "Send this activation code to the app owner to prepare this phone's APK.",
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                activationCode,
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(activationCode))
                    codeCopied = true
                },
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(if (codeCopied) "Activation code copied" else "Copy activation code")
            }
        }
    }
}

@Composable
fun TrfAttendanceApp(viewModel: AttendanceViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val sitesWithCounts by viewModel.sitesWithCounts.collectAsStateWithLifecycle()
    val allSites by viewModel.allSites.collectAsStateWithLifecycle()
    val allDesignations by viewModel.allDesignations.collectAsStateWithLifecycle()
    val allEmployees by viewModel.allEmployees.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val savedEmployeeIds by viewModel.savedEmployeeIdsForMonth.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = current.text,
            duration = SnackbarDuration.Short
        )
        viewModel.clearMessage()
    }

    val isErrorMessage = message?.isError == true

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = maxWidth >= 720.dp

            val contentForScreen: @Composable (AppScreen, Boolean) -> Unit = { screen, showBack ->
                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        siteCount = sitesWithCounts.size,
                        employeeCount = allEmployees.size,
                        onNavigate = viewModel::navigateTo
                    )

                    AppScreen.ADD_SITE -> SitesScreen(
                        sites = sitesWithCounts,
                        onAddSite = viewModel::addSite,
                        onUpdateSite = viewModel::updateSite,
                        onBack = viewModel::navigateBackHome,
                        showTopBarBack = showBack
                    )

                    AppScreen.ADD_EMPLOYEE -> EmployeesScreen(
                        sites = allSites,
                        designations = allDesignations,
                        employees = allEmployees,
                        onAddEmployee = viewModel::addEmployee,
                        onUpdateEmployee = viewModel::updateEmployee,
                        onGoToAddSite = { viewModel.navigateTo(AppScreen.ADD_SITE) },
                        onBack = viewModel::navigateBackHome,
                        showTopBarBack = showBack
                    )

                    AppScreen.MARK_ATTENDANCE -> MarkAttendanceScreen(
                        sites = allSites,
                        allEmployees = allEmployees,
                        savedEmployeeIds = savedEmployeeIds,
                        state = attendanceState,
                        onSelectSite = viewModel::selectAttendanceSite,
                        onSelectEmployee = viewModel::selectAttendanceEmployee,
                        onSelectMonthYear = viewModel::selectAttendanceMonthYear,
                        onStepMonth = viewModel::stepAttendanceMonth,
                        onOpenDayEditor = viewModel::openDayEditor,
                        onCloseDayEditor = viewModel::closeDayEditor,
                        onUpdateDayHours = viewModel::updateDayHours,
                        onClearAllDays = viewModel::clearAllDays,
                        onFillAllPresent = viewModel::fillAllPresent,
                        onFillFirstHalf = viewModel::fillFirstHalfPresent,
                        onFillSecondHalf = viewModel::fillSecondHalfPresent,
                        onUpdateAdvance = viewModel::updateAdvanceAmount,
                        onSaveAttendance = { viewModel.saveAttendance() },
                        onGoToAddSite = { viewModel.navigateTo(AppScreen.ADD_SITE) },
                        onGoToAddEmployee = { viewModel.navigateTo(AppScreen.ADD_EMPLOYEE) },
                        onBack = viewModel::navigateBackHome,
                        showTopBarBack = showBack
                    )

                    AppScreen.EXPORT_EXCEL -> ExportExcelScreen(
                        sites = allSites,
                        state = exportState,
                        onSelectSite = viewModel::selectExportSite,
                        onSelectMonthYear = viewModel::selectExportMonthYear,
                        onExportAndShare = {
                            viewModel.exportExcelAndShare(context) { chooserIntent ->
                                try {
                                    context.startActivity(chooserIntent)
                                } catch (_: ActivityNotFoundException) {
                                    // Graceful no-op fallback if no share handler exists on device
                                }
                            }
                        },
                        onGoToAddSite = { viewModel.navigateTo(AppScreen.ADD_SITE) },
                        onBack = viewModel::navigateBackHome,
                        showTopBarBack = showBack
                    )
                }
            }

            if (isWideLayout) {
                val activeWideScreen = if (currentScreen == AppScreen.HOME) {
                    AppScreen.MARK_ATTENDANCE
                } else {
                    currentScreen
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(96.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationRailItem(
                            selected = activeWideScreen == AppScreen.ADD_SITE,
                            onClick = { viewModel.navigateTo(AppScreen.ADD_SITE) },
                            icon = { Icon(Icons.Filled.Domain, contentDescription = "Add Class") },
                            label = { Text("Classes") }
                        )
                        NavigationRailItem(
                            selected = activeWideScreen == AppScreen.ADD_EMPLOYEE,
                            onClick = { viewModel.navigateTo(AppScreen.ADD_EMPLOYEE) },
                            icon = { Icon(Icons.Filled.PersonAdd, contentDescription = "Add Student") },
                            label = { Text("Student") }
                        )
                        NavigationRailItem(
                            selected = activeWideScreen == AppScreen.MARK_ATTENDANCE,
                            onClick = { viewModel.navigateTo(AppScreen.MARK_ATTENDANCE) },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Mark Attendance") },
                            label = { Text("Attend") }
                        )
                        NavigationRailItem(
                            selected = activeWideScreen == AppScreen.EXPORT_EXCEL,
                            onClick = { viewModel.navigateTo(AppScreen.EXPORT_EXCEL) },
                            icon = { Icon(Icons.Filled.TableChart, contentDescription = "Export Excel") },
                            label = { Text("Export") }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        Crossfade(targetState = activeWideScreen, label = "wide_screen_fade") { target ->
                            contentForScreen(target, false)
                        }
                    }
                }
            } else {
                Crossfade(targetState = currentScreen, label = "screen_fade") { target ->
                    contentForScreen(target, true)
                }
            }
        }

        // Global Snackbar positioned cleanly above system navigation bars
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = if (isErrorMessage) {
                    MaterialTheme.colorScheme.error
                } else {
                    ActionEmerald
                },
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
