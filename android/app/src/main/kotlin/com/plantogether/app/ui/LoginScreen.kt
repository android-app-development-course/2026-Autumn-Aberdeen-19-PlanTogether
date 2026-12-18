package com.plantogether.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * 进入界面。
 *
 * 品牌区用新的「路线图钉」标志 + PlanTogether 字标；
 * 登录/注册收进同一张卡片，用胶囊分段切换；错误提示、加载态都保持原来的逻辑。
 */
@Composable
fun LoginScreen(
    viewModel: MainViewModel,
    onLoggedIn: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var showServerSettings by remember { mutableStateOf(false) }

    val state by viewModel.authState.collectAsStateWithLifecycle()
    val serverAddress by viewModel.serverAddress.collectAsStateWithLifecycle()
    val authFailed = state is MainViewModel.AuthState.Error

    LaunchedEffect(state) {
        if (state is MainViewModel.AuthState.Success) onLoggedIn()
    }

    val loading = state is MainViewModel.AuthState.Loading
    val error = (state as? MainViewModel.AuthState.Error)?.message
    val submit = {
        if (!loading) {
            if (isRegister) viewModel.register(email.trim(), password, displayName.trim())
            else viewModel.login(email.trim(), password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LoginBackdrop(Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
                // 品牌区：新 Logo + 字标 + 一句话
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(size = 74)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            "PlanTogether",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "一起，把旅程排明白",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp,
                        )
                    }
                }

                Spacer(Modifier.height(30.dp))
                Text(
                    if (isRegister) "开始一起规划" else "欢迎回来",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isRegister) "建个账号，把想去的地方都收进来。"
                    else "继续和队友把下一趟行程排明白。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(22.dp))

                AppCard {
                    Column(Modifier.padding(20.dp)) {
                        AuthModeSwitch(
                            isRegister = isRegister,
                            onSelect = { register ->
                                if (register != isRegister) {
                                    isRegister = register
                                    showPassword = false
                                    viewModel.resetAuthState()
                                }
                            },
                        )
                        Spacer(Modifier.height(18.dp))

                        if (isRegister) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("昵称") },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("邮箱") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("密码") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None
                            else PasswordVisualTransformation(),
                            trailingIcon = {
                                Text(
                                    if (showPassword) "隐藏" else "显示",
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { showPassword = !showPassword }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (error != null) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    error,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))
                        PrimaryButton(
                            text = if (isRegister) "注册并开始" else "登录",
                            onClick = submit,
                            enabled = !loading,
                            loading = loading,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                // 服务器地址收进一个安静的小胶囊，既不抢眼又随时找得到
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            serverAddress,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { showServerSettings = true }) {
                            Text(
                                if (authFailed) "连不上？改地址" else "服务器",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "规划，本来就应该一起。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    letterSpacing = 1.sp,
                )
            }
        }
    }

    if (showServerSettings) {
        ServerSettingsDialog(
            viewModel = viewModel,
            onDismiss = { showServerSettings = false },
        )
    }
}

/** 登录 / 注册 胶囊分段开关。 */
@Composable
private fun AuthModeSwitch(
    isRegister: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.fillMaxWidth().padding(4.dp)) {
            AuthTab(
                label = "登录",
                selected = !isRegister,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(false) },
            )
            AuthTab(
                label = "注册",
                selected = isRegister,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(true) },
            )
        }
    }
}

@Composable
private fun AuthTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .height(40.dp)
            .shadow(
                elevation = if (selected) 2.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x22084B53),
                spotColor = Color(0x2A084B53),
            )
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** 登录页背景：两团柔光 + 一条虚线路线，和启动页呼应。 */
@Composable
private fun LoginBackdrop(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val base = minOf(w, h)
        drawCircle(
            color = primary.copy(alpha = 0.07f),
            radius = base * 0.55f,
            center = Offset(w * 0.98f, h * 0.05f),
        )
        drawCircle(
            color = secondary.copy(alpha = 0.05f),
            radius = base * 0.42f,
            center = Offset(w * 0.02f, h * 0.96f),
        )
        val route = Path().apply {
            moveTo(w * 0.04f, h * 0.72f)
            cubicTo(w * 0.32f, h * 0.60f, w * 0.28f, h * 0.45f, w * 0.52f, h * 0.40f)
            cubicTo(w * 0.75f, h * 0.35f, w * 0.78f, h * 0.16f, w * 1.03f, h * 0.12f)
        }
        drawPath(
            path = route,
            color = primary.copy(alpha = 0.13f),
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 10.dp.toPx())),
            ),
        )
        drawCircle(
            color = secondary.copy(alpha = 0.24f),
            radius = 5.dp.toPx(),
            center = Offset(w * 0.52f, h * 0.40f),
        )
        drawCircle(
            color = primary.copy(alpha = 0.22f),
            radius = 7.dp.toPx(),
            center = Offset(w * 0.04f, h * 0.72f),
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}
