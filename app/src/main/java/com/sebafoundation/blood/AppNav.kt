package com.sebafoundation.blood

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private val PUBLIC_ROUTES = setOf("home", "login", "applicant_login", "campaign/{id}", "blood_request", "register", "forgot", "donation", "password_reset/{token}")

@Composable
fun AppNav(initialResetToken: String? = null) {
    val nav = rememberNavController()
    val token = Session.token

    // সেশন শেষ/লগআউট হলে হোমে ফিরে যাওয়া
    LaunchedEffect(token) {
        if (token == null) {
            val route = nav.currentDestination?.route
            if (route != null && route !in PUBLIC_ROUTES) {
                nav.navigate("home") { popUpTo(0) { inclusive = true } }
            }
        }
    }

    val back: () -> Unit = { nav.popBackStack() }
    val go: (String) -> Unit = { nav.navigate(it) }

    val start = if (!initialResetToken.isNullOrBlank()) "password_reset/$initialResetToken" else "home"
    NavHost(nav, startDestination = start) {
        composable("home") {
            HomeScreen(
                onAccount = { if (Session.token == null) nav.navigate("login") else nav.navigate("account") },
                onApplicantLogin = { if (Session.token != null && Session.kind == "applicant") nav.navigate("account") else nav.navigate("applicant_login") },
                onCampaign = { nav.navigate("campaign/$it") },
                onRequest = { nav.navigate("blood_request") },
                onRegister = { nav.navigate("register") },
                onDonate = { nav.navigate("donation") }
            )
        }
        composable("campaign/{id}", listOf(navArgument("id") { type = NavType.IntType })) {
            CampaignDetailScreen(it.arguments?.getInt("id") ?: 0, back)
        }
        composable("login") {
            LoginScreen(back, { nav.navigate("account") { popUpTo("login") { inclusive = true } } },
                { nav.navigate("forgot") }, { nav.navigate("register") })
        }
        composable("blood_request") { BloodRequestScreen(back) }
        composable("register") { RegisterScreen(back) { nav.navigate("account") { popUpTo("home") } } }
        composable("forgot") { ForgotPasswordScreen(back) }
        composable("password_reset/{token}", listOf(navArgument("token") { type = NavType.StringType })) { entry ->
            val resetToken = entry.arguments?.getString("token").orEmpty()
            ResetPasswordScreen(resetToken, back) { nav.navigate("login") { popUpTo("home") { inclusive = true } } }
        }
        composable("donation") { DonationScreen(back) }
        composable("applicant_login") { ApplicantLoginScreen(back) { nav.navigate("account") { popUpTo("applicant_login") { inclusive = true } } } }

        composable("account") {
            when {
                Session.token == null -> {}
                Session.kind == "applicant" -> ApplicantHome()
                Session.isAdmin -> AdminHome(go)
                else -> MemberHome(go)
            }
        }
        composable("m_profile") { ProfileScreen(back) }
        composable("m_open") { OpenRequestsScreen(back) }
        composable("m_report") { DonationReportScreen(back) }
        composable("m_idcard") { MyIdCardScreen(back) }
        composable("m_certs") { MyCertificatesScreen(back) }
        composable("m_gallery") { MyGalleryScreen(back) }
        composable("pw_change") { PasswordChangeScreen(back) }
        composable("m_assign") { AssignmentsScreen(back) }
        composable("m_history") { HistoryScreen(back) }
        composable("m_notif") { NotificationsScreen(back) }
        composable("m_volunteer") { VolunteerApplyScreen(back) }

        composable("a_reports") { AdminReportScreen(back) }
        composable("a_visitors") { VisitorReportScreen(back) }
        composable("a_list/{kind}", listOf(navArgument("kind") { type = NavType.StringType })) {
            AdminListScreen(it.arguments?.getString("kind") ?: "donors", back, go)
        }
        val idArg = listOf(navArgument("id") { type = NavType.IntType })
        composable("a_donor/{id}", idArg) { e -> val x = e.arguments?.getInt("id") ?: 0; AdminDonorDetail(x, back) { nav.navigate("a_donor_form/$x") } }
        composable("a_donor_form/{id}", idArg) { AdminDonorFormScreen(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_request/{id}", idArg) { AdminRequestDetail(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_volunteer/{id}", idArg) { e -> val x = e.arguments?.getInt("id") ?: 0; AdminVolunteerDetail(x, back) { nav.navigate("a_volunteer_form/$x") } }
        composable("a_volunteer_form/{id}", idArg) { AdminVolunteerFormScreen(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_request_form") { AdminRequestFormScreen(back) }
        composable("a_donreports") { AdminDonationReportsScreen(back) }
        composable("a_settings") { AdminSettingsScreen(back) }
        composable("a_users") { AdminUsersScreen(back) }
        composable("a_admins") { AdminAdminsScreen(back) { nav.navigate("a_permissions/$it") } }
        composable("a_permissions/{id}", idArg) { AdminPermissionsScreen(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_signature") { AdminSignatureScreen(back) }
        composable("a_smstpl") { AdminSmsTemplatesScreen(back) }
        composable("a_smsdash") { AdminSmsDashboardScreen(back) }
        composable("a_sms_settings") { AdminSmsSettingsNative(back) }
        composable("a_sms_broadcast") { AdminSmsBroadcastNative(back) }
        composable("a_emergency_sms") { AdminEmergencySmsNative(back) }
        composable("a_security") { AdminSecurityHub(back, go) }
        composable("a_backup") { AdminBackupScreen(back) }
        composable("a_security_sessions") { AdminSecuritySessionsScreen(back) }
        composable("a_activity_logs") { AdminActivityLogsScreen(back) }
        composable("a_email_center") { AdminEmailCenterScreen(back) }
        composable("a_bulk_email") { AdminBulkEmailCampaignScreen(back) }
        composable("a_email_settings") { AdminEmailSettingsScreen(back) }
        composable("a_profile") { AdminProfileScreen(back) { nav.navigate("pw_change") } }
        composable("a_campaign/{id}", idArg) { e -> val cid = e.arguments?.getInt("id") ?: 0; AdminCampaignDetail(cid, back, { nav.navigate("a_regs/$cid") }, { nav.navigate("a_campaign_form/$cid") }) }
        composable("a_campaign_form/{id}", idArg) { AdminCampaignFormScreen(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_message/{id}", idArg) { AdminMessageDetail(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_regs/{id}", idArg) { AdminRegistrationsScreen(it.arguments?.getInt("id") ?: 0, back) }
        composable("a_idcards") { AdminIdCardsScreen(back) }
        composable("a_certs") { AdminCertificatesScreen(back) }
    }
}
