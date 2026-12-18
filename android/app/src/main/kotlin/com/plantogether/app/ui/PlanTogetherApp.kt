package com.plantogether.app.ui

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun PlanTogetherApp(
    sharedUrl: String? = null,
    sharedTitle: String? = null,
    shareEventId: Long = 0L,
    inviteCode: String? = null,
    inviteEventId: Long = 0L,
    chatZipBytes: ByteArray? = null,
    chatZipName: String? = null,
    chatZipEventId: Long = 0L,
    viewModel: MainViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val bootState by viewModel.bootState.collectAsStateWithLifecycle()
    val pendingShare by viewModel.pendingShare.collectAsStateWithLifecycle()
    val pendingInvite by viewModel.pendingInviteCode.collectAsStateWithLifecycle()
    val joinState by viewModel.joinState.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val tripsState by viewModel.tripsState.collectAsStateWithLifecycle()
    val isLoggedIn = authState is MainViewModel.AuthState.Success

    // 每次从别的 App 分享进来都带一个新的 eventId，保证重复分享同一链接也能再次弹窗
    LaunchedEffect(shareEventId) {
        if (sharedUrl != null) viewModel.setPendingShare(sharedUrl, sharedTitle, shareEventId)
    }

    LaunchedEffect(pendingShare, isLoggedIn) {
        if (pendingShare != null && isLoggedIn) viewModel.loadTrips()
    }

    // 深链邀请：先记下来，登录后自动尝试加入
    LaunchedEffect(inviteEventId) {
        if (inviteCode != null) viewModel.deliverInviteCode(inviteCode)
    }

    LaunchedEffect(pendingInvite, isLoggedIn) {
        val code = pendingInvite
        if (code != null && isLoggedIn && joinState !is MainViewModel.JoinState.Loading) {
            viewModel.joinTrip(code)
        }
    }

    // 加入成功：直接进这趟行程
    LaunchedEffect(joinState) {
        val success = joinState as? MainViewModel.JoinState.Success
        if (success != null && pendingInvite != null) {
            viewModel.clearPendingInviteCode()
            viewModel.resetJoinState()
            navController.navigate("trip/${success.trip.id}")
        }
        val error = joinState as? MainViewModel.JoinState.Error
        if (error != null && pendingInvite != null) {
            Toast.makeText(context, error.message, Toast.LENGTH_LONG).show()
            viewModel.clearPendingInviteCode()
            viewModel.resetJoinState()
        }
    }

    // 微信把聊天记录压缩包转发过来：登录后直接进导入页
    LaunchedEffect(chatZipEventId, isLoggedIn) {
        if (chatZipEventId != 0L && isLoggedIn) {
            navController.navigate("chatImport")
        }
    }

    if (bootState is MainViewModel.BootState.Loading) {
        AppSplash()
        return
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = if (isLoggedIn) "trips" else "login",
        ) {
            composable("login") {
                LoginScreen(
                    viewModel = viewModel,
                    onLoggedIn = {
                        navController.navigate("trips") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                )
            }
            composable("trips") {
                TripListScreen(
                    viewModel = viewModel,
                    onOpenTrip = { id -> navController.navigate("trip/$id") },
                    onCreateTrip = { navController.navigate("create") },
                    onChatImport = { navController.navigate("chatImport") },
                    onJoinedTrip = { id ->
                        navController.navigate("trip/$id") {
                            popUpTo("trips") { inclusive = false }
                        }
                    },
                    onLogout = {
                        viewModel.logout()
                        navController.navigate("login") {
                            popUpTo("trips") { inclusive = true }
                        }
                    },
                )
            }
            composable("create") {
                CreateTripScreen(
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                )
            }
            composable("chatImport") {
                ChatImportScreen(
                    onBack = { navController.popBackStack() },
                    onImported = { id ->
                        navController.navigate("trip/$id") {
                            popUpTo("trips") { inclusive = false }
                        }
                    },
                    initialZipBytes = chatZipBytes,
                    initialZipName = chatZipName,
                    initialZipEventId = chatZipEventId,
                )
            }
            composable("trip/{tripId}") { backStackEntry ->
                val tripId = backStackEntry.arguments?.getString("tripId")?.toLongOrNull() ?: 0L
                TripDetailScreen(
                    viewModel = viewModel,
                    tripId = tripId,
                    onBack = { navController.popBackStack() },
                )
            }
        }

        if (pendingShare != null && isLoggedIn) {
            val trips = (tripsState as? MainViewModel.TripsState.Success)?.trips ?: emptyList()
            SaveLinkDialog(
                viewModel = viewModel,
                trips = trips,
                onOpenTrip = { id -> navController.navigate("trip/$id") },
            )
        }
    }
}

@Composable
private fun AppSplash() {
    val breathe = rememberInfiniteTransition(label = "splash-breathe").animateFloat(
        initialValue = 0.965f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "splash-logo-scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SplashBackdrop(Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                // 两圈很淡的光环，Logo 像贴在手账封面上
                Box(
                    Modifier
                        .size(154.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.045f), CircleShape),
                )
                Box(
                    Modifier
                        .size(122.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.07f), CircleShape),
                )
                BrandMark(
                    modifier = Modifier.graphicsLayer {
                        scaleX = breathe.value
                        scaleY = breathe.value
                    },
                    size = 92,
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "PlanTogether",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                letterSpacing = (-0.3).sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "一起，把旅程排明白",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(34.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.4.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            )
        }

        Text(
            "PLAN  ·  TOGETHER  ·  GO",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 30.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            letterSpacing = 2.6.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** 启动页背景：两团柔光 + 一条若隐若现的虚线路线，暗示「旅行」。 */
@Composable
private fun SplashBackdrop(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val base = minOf(w, h)
        drawCircle(
            color = primary.copy(alpha = 0.06f),
            radius = base * 0.58f,
            center = Offset(w * 0.98f, h * 0.06f),
        )
        drawCircle(
            color = secondary.copy(alpha = 0.05f),
            radius = base * 0.46f,
            center = Offset(w * 0.02f, h * 0.98f),
        )
        val route = Path().apply {
            moveTo(w * 0.03f, h * 0.79f)
            cubicTo(w * 0.30f, h * 0.66f, w * 0.20f, h * 0.47f, w * 0.47f, h * 0.40f)
            cubicTo(w * 0.72f, h * 0.34f, w * 0.68f, h * 0.21f, w * 1.03f, h * 0.17f)
        }
        drawPath(
            path = route,
            color = primary.copy(alpha = 0.16f),
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 11.dp.toPx())),
            ),
        )
        drawCircle(
            color = primary.copy(alpha = 0.30f),
            radius = 4.5.dp.toPx(),
            center = Offset(w * 0.47f, h * 0.40f),
        )
        drawCircle(
            color = primary.copy(alpha = 0.22f),
            radius = 8.dp.toPx(),
            center = Offset(w * 0.03f, h * 0.79f),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}
