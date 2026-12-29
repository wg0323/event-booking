package com.evenro.eventbooking.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.evenro.eventbooking.core.designsystem.component.BottomTab
import com.evenro.eventbooking.core.model.UserProfile
import com.evenro.eventbooking.feature.auth.ResetPasswordRoute
import com.evenro.eventbooking.feature.auth.SignInRoute
import com.evenro.eventbooking.feature.auth.SignUpRoute
import com.evenro.eventbooking.feature.auth.VerifyEmailRoute
import com.evenro.eventbooking.feature.eventdetail.EventDetailRoute
import com.evenro.eventbooking.feature.events.EventsRoute
import com.evenro.eventbooking.feature.filters.FiltersRoute
import com.evenro.eventbooking.feature.home.HomeRoute
import com.evenro.eventbooking.feature.notifications.NotificationsRoute
import com.evenro.eventbooking.feature.onboarding.OnboardingRoute
import com.evenro.eventbooking.feature.onboarding.SelectCityRoute
import com.evenro.eventbooking.feature.onboarding.SelectInterestsRoute
import com.evenro.eventbooking.feature.organizer.OrganizerRoute
import com.evenro.eventbooking.feature.order.BuyTicketRoute
import com.evenro.eventbooking.feature.order.CashierRoute
import com.evenro.eventbooking.feature.order.OrderDetailRoute
import com.evenro.eventbooking.feature.order.OrdersRoute
import com.evenro.eventbooking.feature.profile.EditProfileRoute
import com.evenro.eventbooking.feature.profile.ProfileRoute
import com.evenro.eventbooking.feature.search.SearchRoute
import com.evenro.eventbooking.feature.splash.SplashDestination
import com.evenro.eventbooking.feature.splash.SplashRoute
import com.evenro.eventbooking.feature.subscriptions.SubscriptionsRoute

@Composable
fun EvenroApp(
    modifier: Modifier = Modifier,
    viewModel: AppViewModel = hiltViewModel(),
    deps: NavigationDepsViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val filters = deps.filterStore
    val pendingStore = deps.pendingNavigationStore

    // 会话失效（任意业务接口 401）→ 回登录页并提示
    LaunchedEffect(Unit) {
        viewModel.sessionExpired.collect {
            navController.navigate(AppRoutes.signIn(expired = true)) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun navigateAfterAuthenticated(user: UserProfile, pendingRoute: String?) {
        val target = when {
            !pendingRoute.isNullOrBlank() -> pendingRoute
            !user.onboardingCompleted -> AppRoutes.SELECT_INTERESTS
            else -> AppRoutes.HOME
        }
        navController.navigate(target) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun requireLogin(pendingRoute: String?) {
        pendingRoute?.let { pendingStore.set(it) }
        navController.navigate(AppRoutes.signIn()) {
            launchSingleTop = true
        }
    }

    fun navigateHomeClearingStack() {
        navController.navigate(AppRoutes.HOME) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun switchTab(tab: BottomTab) {
        when (tab) {
            BottomTab.Home -> navController.navigate(AppRoutes.HOME) {
                popUpTo(AppRoutes.HOME) { inclusive = true }
                launchSingleTop = true
            }
            BottomTab.Profile -> navController.navigate(AppRoutes.PROFILE) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH,
        modifier = modifier,
    ) {
        composable(AppRoutes.SPLASH) {
            SplashRoute(
                onResolved = { destination ->
                    val target = when (destination) {
                        SplashDestination.Onboarding -> AppRoutes.ONBOARDING
                        SplashDestination.SignIn -> AppRoutes.signIn()
                        SplashDestination.SelectInterests -> AppRoutes.SELECT_INTERESTS
                        SplashDestination.Home -> AppRoutes.HOME
                    }
                    navController.navigate(target) {
                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(AppRoutes.ONBOARDING) {
            OnboardingRoute(
                onIntroFinished = {
                    navController.navigate(AppRoutes.signIn()) {
                        popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = AppRoutes.SIGN_IN_PATTERN,
            arguments = listOf(
                navArgument("expired") { type = NavType.BoolType; defaultValue = false },
                navArgument("reset") { type = NavType.BoolType; defaultValue = false },
            ),
        ) { entry ->
            SignInRoute(
                expired = entry.arguments?.getBoolean("expired") ?: false,
                resetDone = entry.arguments?.getBoolean("reset") ?: false,
                onBack = {
                    navController.navigate(AppRoutes.ONBOARDING) {
                        popUpTo(AppRoutes.SIGN_IN_PATTERN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onSignUp = { navController.navigate(AppRoutes.SIGN_UP) },
                onForgotPassword = { navController.navigate(AppRoutes.RESET_PASSWORD) },
                onGuestBrowse = { navigateHomeClearingStack() },
                onAuthenticated = { user, pendingRoute -> navigateAfterAuthenticated(user, pendingRoute) },
            )
        }

        composable(AppRoutes.SIGN_UP) {
            SignUpRoute(
                onBack = { navController.popBackStack() },
                onGoSignIn = { navController.popBackStack() },
                onRegistered = { email, resendAfter ->
                    navController.navigate(AppRoutes.verifyEmail(email, resendAfter))
                },
            )
        }

        composable(
            route = AppRoutes.VERIFY_EMAIL_PATTERN,
            arguments = listOf(
                navArgument("email") { type = NavType.StringType },
                navArgument("resendAfter") { type = NavType.StringType; defaultValue = "60" },
            ),
        ) {
            VerifyEmailRoute(
                onBack = { navController.popBackStack() },
                onChangeEmail = { navController.popBackStack() },
                onBackToSignIn = {
                    navController.navigate(AppRoutes.signIn()) {
                        popUpTo(AppRoutes.SIGN_IN_PATTERN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onAuthenticated = { user, pendingRoute -> navigateAfterAuthenticated(user, pendingRoute) },
            )
        }

        composable(AppRoutes.RESET_PASSWORD) {
            ResetPasswordRoute(
                onBack = { navController.popBackStack() },
                onBackToSignIn = {
                    navController.popBackStack()
                },
                onResetSuccess = {
                    navController.navigate(AppRoutes.signIn(reset = true)) {
                        popUpTo(AppRoutes.SIGN_IN_PATTERN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(AppRoutes.SELECT_INTERESTS) {
            SelectInterestsRoute(
                onBack = {
                    navController.navigate(AppRoutes.signIn()) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNext = { navController.navigate(AppRoutes.SELECT_CITY) },
            )
        }

        composable(AppRoutes.SELECT_CITY) {
            SelectCityRoute(
                onBack = { navController.popBackStack() },
                onDone = { navigateHomeClearingStack() },
            )
        }

        composable(AppRoutes.HOME) {
            HomeRoute(
                onSearchClick = {
                    filters.clear()
                    navController.navigate(AppRoutes.SEARCH)
                },
                onFilterClick = { navController.navigate(AppRoutes.FILTERS) },
                onEventClick = { eventId -> navController.navigate(AppRoutes.eventDetail(eventId)) },
                onViewAllClick = { navController.navigate(AppRoutes.EVENTS) },
                onSubscriptionsClick = { navController.navigate(AppRoutes.SUBSCRIPTIONS) },
                onNotificationsClick = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onRequireLogin = { pendingRoute -> requireLogin(pendingRoute) },
                onTabClick = { tab -> switchTab(tab) },
            )
        }

        composable(AppRoutes.PROFILE) {
            ProfileRoute(
                onLoginClick = { requireLogin(null) },
                onSubscriptionsClick = { navController.navigate(AppRoutes.SUBSCRIPTIONS) },
                onNotificationsClick = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onOrdersClick = { tab -> navController.navigate(AppRoutes.orders(tab)) },
                onEditClick = { navController.navigate(AppRoutes.EDIT_PROFILE) },
                onLoggedOut = {
                    navController.navigate(AppRoutes.signIn()) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onTabClick = { tab -> switchTab(tab) },
            )
        }

        composable(AppRoutes.EVENTS) {
            EventsRoute(
                onBack = { navController.popBackStack() },
                onSearchClick = { navController.navigate(AppRoutes.SEARCH) },
                onFilterClick = { navController.navigate(AppRoutes.FILTERS) },
                onEventClick = { eventId -> navController.navigate(AppRoutes.eventDetail(eventId)) },
                onRequireLogin = { requireLogin(AppRoutes.EVENTS) },
            )
        }

        composable(AppRoutes.SEARCH) {
            SearchRoute(
                onBack = { navController.popBackStack() },
                onFilterClick = { navController.navigate(AppRoutes.FILTERS) },
                onEventClick = { eventId -> navController.navigate(AppRoutes.eventDetail(eventId)) },
            )
        }

        composable(AppRoutes.FILTERS) {
            FiltersRoute(
                onBack = { navController.popBackStack() },
                onApplied = { navController.popBackStack() },
            )
        }

        composable(
            route = AppRoutes.EVENT_DETAIL_PATTERN,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) {
            EventDetailRoute(
                onBack = { navController.popBackStack() },
                onOrganizerClick = { organizerId -> navController.navigate(AppRoutes.organizer(organizerId)) },
                onRequireLogin = { eventId -> requireLogin(AppRoutes.eventDetail(eventId)) },
                onBuyClick = { eventId -> navController.navigate(AppRoutes.buyTicket(eventId)) },
            )
        }

        composable(
            route = AppRoutes.ORGANIZER_PATTERN,
            arguments = listOf(navArgument("organizerId") { type = NavType.StringType }),
        ) {
            OrganizerRoute(
                onBack = { navController.popBackStack() },
                onEventClick = { eventId -> navController.navigate(AppRoutes.eventDetail(eventId)) },
                onRequireLogin = { organizerId -> requireLogin(AppRoutes.organizer(organizerId)) },
                onOpenSubscriptions = { navController.navigate(AppRoutes.SUBSCRIPTIONS) },
            )
        }

        composable(AppRoutes.SUBSCRIPTIONS) {
            SubscriptionsRoute(
                onBack = { navController.popBackStack() },
                onNotificationsClick = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                onDiscoverClick = { navigateHomeClearingStack() },
                onEventClick = { eventId -> navController.navigate(AppRoutes.eventDetail(eventId)) },
                onOrganizerClick = { organizerId -> navController.navigate(AppRoutes.organizer(organizerId)) },
            )
        }

        composable(AppRoutes.NOTIFICATIONS) {
            NotificationsRoute(
                onBack = { navController.popBackStack() },
                onEventClick = { eventId -> navController.navigate(AppRoutes.eventDetail(eventId)) },
                onDiscoverClick = { navigateHomeClearingStack() },
            )
        }

        composable(AppRoutes.EDIT_PROFILE) {
            EditProfileRoute(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable(
            route = AppRoutes.BUY_TICKET_PATTERN,
            arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
        ) {
            BuyTicketRoute(
                onBack = { navController.popBackStack() },
                onOpenCashier = { orderId, paymentNo ->
                    navController.navigate(AppRoutes.cashier(orderId, paymentNo))
                },
                onOpenOrder = { orderId ->
                    navController.navigate(AppRoutes.orderDetail(orderId))
                },
            )
        }

        composable(
            route = AppRoutes.CASHIER_PATTERN,
            arguments = listOf(
                navArgument("orderId") { type = NavType.StringType },
                navArgument("paymentNo") { type = NavType.StringType },
            ),
        ) {
            CashierRoute(
                onBack = { navController.popBackStack() },
                onPaid = { orderId ->
                    navController.navigate(AppRoutes.orderDetail(orderId)) {
                        launchSingleTop = true
                    }
                },
                onOpenOrder = { orderId ->
                    navController.navigate(AppRoutes.orderDetail(orderId)) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = AppRoutes.ORDER_DETAIL_PATTERN,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) {
            OrderDetailRoute(
                onBack = { navController.popBackStack() },
                onOpenCashier = { orderId, paymentNo ->
                    navController.navigate(AppRoutes.cashier(orderId, paymentNo))
                },
            )
        }

        composable(
            route = AppRoutes.ORDERS_PATTERN,
            arguments = listOf(navArgument("tab") { type = NavType.StringType; defaultValue = "orders" }),
        ) {
            OrdersRoute(
                onBack = { navController.popBackStack() },
                onOpenOrder = { orderId -> navController.navigate(AppRoutes.orderDetail(orderId)) },
            )
        }
    }
}
