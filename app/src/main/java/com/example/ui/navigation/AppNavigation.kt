package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.model.WorkOrder
import com.example.data.repository.AuthRepository
import com.example.data.repository.WorkOrderRepository
import com.example.ui.screens.auth.LoginScreen
import com.example.ui.screens.order.OrderDetailScreen
import com.example.ui.screens.order.WorkOrderFormScreen
import com.example.ui.screens.order.WorkOrderListScreen
import com.example.ui.screens.supervisor.SupervisorDashboardScreen
import com.example.util.OrderWorkflowHelper

enum class Screen {
    LOGIN,
    ORDER_LIST,
    NEW_ORDER,
    ORDER_DETAIL,
    SUPERVISOR_DASHBOARD
}

@Composable
fun AppNavigation(
    authRepository: AuthRepository,
    workOrderRepository: WorkOrderRepository
) {
    val currentUser by authRepository.currentUser.collectAsState()
    var currentScreen by remember { mutableStateOf(if (currentUser == null) Screen.LOGIN else Screen.ORDER_LIST) }
    var selectedOrder by remember { mutableStateOf<WorkOrder?>(null) }
    var listInitialFilter by remember { mutableStateOf("TODOS") }
    var formInitialStep by remember { mutableIntStateOf(1) }
    var formMaxEnabledStep by remember { mutableIntStateOf(1) }

    LaunchedEffect(currentUser) {
        if (currentUser == null) {
            currentScreen = Screen.LOGIN
            selectedOrder = null
            listInitialFilter = "TODOS"
            formInitialStep = 1
            formMaxEnabledStep = 1
        }
    }

    AnimatedContent(
        targetState = if (currentUser == null) Screen.LOGIN else currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            Screen.LOGIN -> {
                LoginScreen(
                    authRepository = authRepository,
                    onLoginSuccess = {
                        listInitialFilter = "TODOS"
                        currentScreen = Screen.ORDER_LIST
                    }
                )
            }
            Screen.ORDER_LIST -> {
                val user = currentUser ?: return@AnimatedContent
                WorkOrderListScreen(
                    currentUser = user,
                    workOrderRepository = workOrderRepository,
                    initialFilter = listInitialFilter,
                    onCreateNewOrder = {
                        selectedOrder = null
                        formInitialStep = 1
                        formMaxEnabledStep = 1
                        currentScreen = Screen.NEW_ORDER
                    },
                    onOpenSupervisorDashboard = {
                        currentScreen = Screen.SUPERVISOR_DASHBOARD
                    },
                    onLogout = {
                        authRepository.logout()
                        currentScreen = Screen.LOGIN
                    },
                    onOrderSelected = { order ->
                        selectedOrder = order
                        currentScreen = Screen.ORDER_DETAIL
                    },
                    onContinueOrder = { pendingOrder ->
                        val resumeStep = OrderWorkflowHelper.computeResumeStep(pendingOrder)
                        selectedOrder = pendingOrder
                        formInitialStep = resumeStep
                        formMaxEnabledStep = resumeStep
                        currentScreen = Screen.NEW_ORDER
                    }
                )
            }
            Screen.NEW_ORDER -> {
                val user = currentUser ?: return@AnimatedContent
                WorkOrderFormScreen(
                    currentUser = user,
                    workOrderRepository = workOrderRepository,
                    existingOrder = selectedOrder,
                    initialStep = if (selectedOrder != null) formInitialStep else 1,
                    initialMaxEnabledStep = if (selectedOrder != null) formMaxEnabledStep else 1,
                    onNavigateBack = {
                        selectedOrder = null
                        listInitialFilter = "TODOS"
                        currentScreen = Screen.ORDER_LIST
                    },
                    onSavedAsPending = {
                        selectedOrder = null
                        listInitialFilter = "PENDIENTES"
                        currentScreen = Screen.ORDER_LIST
                    },
                    onOrderCompleted = { completed ->
                        selectedOrder = completed
                        listInitialFilter = "TODOS"
                        currentScreen = Screen.ORDER_DETAIL
                    }
                )
            }
            Screen.ORDER_DETAIL -> {
                val order = selectedOrder
                if (order != null) {
                    OrderDetailScreen(
                        order = order,
                        workOrderRepository = workOrderRepository,
                        onNavigateBack = {
                            selectedOrder = null
                            currentScreen = Screen.ORDER_LIST
                        },
                        onContinueOrder = { pendingOrder, startStep ->
                            val resumeStep = OrderWorkflowHelper.computeResumeStep(pendingOrder)
                            selectedOrder = pendingOrder
                            formInitialStep = startStep
                            formMaxEnabledStep = maxOf(resumeStep, startStep)
                            currentScreen = Screen.NEW_ORDER
                        }
                    )
                } else {
                    currentScreen = Screen.ORDER_LIST
                }
            }
            Screen.SUPERVISOR_DASHBOARD -> {
                val user = currentUser ?: return@AnimatedContent
                SupervisorDashboardScreen(
                    currentUser = user,
                    workOrderRepository = workOrderRepository,
                    onNavigateBack = {
                        currentScreen = Screen.ORDER_LIST
                    }
                )
            }
        }
    }
}
