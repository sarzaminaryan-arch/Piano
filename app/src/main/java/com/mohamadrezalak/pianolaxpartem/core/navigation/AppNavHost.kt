package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mohamadrezalak.pianolaxpartem.feature.home.HomeScreen

private const val HOME_ROUTE = "home"

/**
 * مسیرهای اپ: صفحهٔ اصلی + یک صفحه برای هر بخش ثبت‌شده در [FeatureRegistry].
 *
 * تنها وابستگی این فایل به بخش‌ها، صفحهٔ اصلی است (که خودش از رجیستری ساخته می‌شود)؛
 * بقیهٔ صفحه‌ها از روی [FeatureRegistry] ساخته می‌شوند، پس این فایل با اضافه شدن بخش تازه
 * عوض نمی‌شود.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = HOME_ROUTE) {
        composable(HOME_ROUTE) {
            HomeScreen(
                sections = FeatureRegistry.modules.map { it.section },
                onOpenSection = { section ->
                    navController.navigate(section.route) { launchSingleTop = true }
                },
            )
        }
        for (module in FeatureRegistry.modules) {
            composable(module.section.route) {
                module.Content(onBack = { navController.popBackStack() })
            }
        }
    }
}
