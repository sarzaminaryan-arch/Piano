package com.mohamadrezalak.pianolaxpartem.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private const val HOME_ROUTE = "home"

/**
 * مسیرها از روی [FeatureRegistry] ساخته می‌شوند؛ این فایل هیچ بخش مشخصی (feature) را
 * نمی‌شناسد. به همین دلیل با اضافه یا جابه‌جا شدن یک بخش، اینجا تغییری لازم نیست.
 *
 * صفحه‌ها خودشان `SectionScaffold` دارند (عنوان + دکمهٔ بازگشت). `SectionScaffold` یک
 * `LazyColumn` است، پس اسکرول اینجا لازم نیست و عمداً گذاشته نشده.
 */
@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val navigator = remember(navController) {
        SectionNavigator(
            openSection = { section ->
                navController.navigate(section.route) { launchSingleTop = true }
            },
            openLesson = { lessonId ->
                LocalPendingLesson.value = lessonId
                navController.navigate(AppSection.LEARN.route) { launchSingleTop = true }
            },
        )
    }

    CompositionLocalProvider(LocalSectionNavigator provides navigator) {
        NavHost(navController = navController, startDestination = HOME_ROUTE) {
            composable(HOME_ROUTE) {
                // صفحهٔ اصلی از همان رجیستری ساخته می‌شود، نه از یک ایمپورت مستقیم.
                FeatureRegistry.homeContent(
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
}
