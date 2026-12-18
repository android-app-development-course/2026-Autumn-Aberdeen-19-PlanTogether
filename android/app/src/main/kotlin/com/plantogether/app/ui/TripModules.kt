package com.plantogether.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.plantogether.app.data.ChecklistResponse
import com.plantogether.app.data.CommentResponse
import com.plantogether.app.data.DecisionResponse
import com.plantogether.app.data.LinkResponse
import com.plantogether.app.data.PlaceResponse
import com.plantogether.app.data.TripResponse
import com.plantogether.app.ui.theme.BrandColors

/**
 * 行程主页的「快捷入口」。
 *
 * 以前七个功能挤在顶部一条横滑的胶囊页签里，一屏只能看到五六个。
 * 现在行程主页只放行程封面 + 大卡片：
 *   - 六张等大的彩色方块（2 列 × 3 行）：行程 / 地图 / 链接 / 讨论 / 投票 / 清单
 *   - 「预算」用同色系的通栏横幅，正好凑齐整屏的节奏（也避免 7 张放成 2 列时落单）
 * 点任意一张卡片，才进入对应功能的完整界面，顶栏会换成该功能标题 + 「‹ 总览」。
 */
enum class TripModuleIcon { Route, Map, Link, Chat, Vote, Checklist, Budget }

data class TripModule(
    val index: Int,
    val label: String,
    val icon: TripModuleIcon,
    val start: Color,
    val end: Color,
)

/** index 与以前 tripTabs 的下标一一对应，未读映射不用改。 */
private val shortcutModules = listOf(
    TripModule(0, "行程", TripModuleIcon.Route, Color(0xFF1C9A91), Color(0xFF0A5C63)),
    TripModule(1, "地图", TripModuleIcon.Map, Color(0xFF4A8CF0), Color(0xFF2454B8)),
    TripModule(2, "链接", TripModuleIcon.Link, Color(0xFF8666E0), Color(0xFF5737B5)),
    TripModule(3, "讨论", TripModuleIcon.Chat, Color(0xFFE06587), Color(0xFFAD3458)),
    TripModule(4, "投票", TripModuleIcon.Vote, Color(0xFFDCA032), Color(0xFFA86712)),
    TripModule(5, "清单", TripModuleIcon.Checklist, Color(0xFF38B383), Color(0xFF147A57)),
)

private val budgetModule =
    TripModule(6, "预算", TripModuleIcon.Budget, Color(0xFFE07A58), Color(0xFFA8452C))

@Composable
fun TripModuleOverview(
    trip: TripResponse?,
    places: List<PlaceResponse>,
    links: List<LinkResponse>,
    comments: List<CommentResponse>,
    checklist: List<ChecklistResponse>,
    decisions: List<DecisionResponse>,
    unseenTabs: Set<Int>,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val located = places.count { it.latitude != null && it.longitude != null }
    val doneCount = checklist.count { it.done }
    val openDecisions = decisions.count { it.status == "OPEN" }
    val summaries = mapOf(
        0 to if (places.isEmpty()) "还没有地点" else "${places.size} 个地点",
        1 to if (located == 0) "还没有坐标" else "$located 个地点已定位",
        2 to if (links.isEmpty()) "还没有收藏" else "${links.size} 条收藏",
        3 to if (comments.isEmpty()) "还没有发言" else "${comments.size} 条发言",
        4 to when {
            decisions.isEmpty() -> "还没有投票"
            openDecisions > 0 -> "$openDecisions 个进行中"
            else -> "共 ${decisions.size} 个决策"
        },
        5 to if (checklist.isEmpty()) "还没有事项" else "已完成 $doneCount / ${checklist.size}",
    )

    val planned = places.mapNotNull { it.budget }.sum()
    val budgetSummary = buildString {
        append("已计划 ")
        append(formatMoney(planned) ?: "¥0")
        val target = trip?.budgetTarget
        if (target != null && target > 0) append(" · 目标 ${formatMoney(target)}")
    }

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "快捷入口",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "点一下卡片，进入对应的页面",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp),
        )
        Spacer(Modifier.height(14.dp))

        shortcutModules.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                pair.forEach { module ->
                    TripModuleTile(
                        module = module,
                        summary = summaries[module.index].orEmpty(),
                        hasUpdate = module.index in unseenTabs,
                        onClick = { onOpen(module.index) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
        }

        BudgetBanner(
            module = budgetModule,
            summary = budgetSummary,
            onClick = { onOpen(budgetModule.index) },
        )
    }
}

@Composable
private fun TripModuleTile(
    module: TripModule,
    summary: String,
    hasUpdate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            // 比正方形略扁一点，像参考图里的大方块；常见手机上一屏刚好放得下 6 张
            .aspectRatio(1.2f)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = module.end.copy(alpha = 0.30f),
                spotColor = module.end.copy(alpha = 0.38f),
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(module.start, module.end)))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        ModuleBackdrop(Modifier.matchParentSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    ModuleGlyph(module.icon, Color.White, Modifier.size(24.dp))
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "›",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.94f),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    module.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                if (hasUpdate) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(BrandColors.Sun, CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BudgetBanner(
    module: TripModule,
    summary: String,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(100.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = module.end.copy(alpha = 0.32f),
                spotColor = module.end.copy(alpha = 0.38f),
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(module.start, module.end)))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        ModuleBackdrop(Modifier.matchParentSize())
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                ModuleGlyph(module.icon, Color.White, Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    module.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "›",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.94f),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** 卡片背景上的两团柔光，让渐变看起来有光影而不是纯色块。 */
@Composable
private fun ModuleBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val base = minOf(w, h)
        drawCircle(
            color = Color.White.copy(alpha = 0.10f),
            radius = base * 0.62f,
            center = Offset(w * 0.96f, h * 0.03f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = base * 0.46f,
            center = Offset(w * 0.04f, h * 1.02f),
        )
    }
}

/**
 * 七个模块的线性图标，全部用 Canvas 手绘（24×24 网格、圆头描边），
 * 不为了几个图标引入图标库，也和页面的路线/圆角风格一致。
 */
@Composable
fun ModuleGlyph(
    icon: TripModuleIcon,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val line = Stroke(
            width = 1.9f * u,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        when (icon) {
            TripModuleIcon.Route -> {
                val route = Path().apply {
                    moveTo(4.5f * u, 17.5f * u)
                    cubicTo(8f * u, 5f * u, 12.5f * u, 19f * u, 19.5f * u, 7.5f * u)
                }
                drawPath(route, color, style = line)
                drawCircle(color, radius = 2.1f * u, center = Offset(4.5f * u, 17.5f * u))
                drawCircle(
                    color,
                    radius = 2.4f * u,
                    center = Offset(19.5f * u, 7.5f * u),
                    style = Stroke(width = 1.9f * u),
                )
            }

            TripModuleIcon.Map -> {
                val map = Path().apply {
                    moveTo(3.5f * u, 6.5f * u)
                    lineTo(9f * u, 4.5f * u)
                    lineTo(15f * u, 6.5f * u)
                    lineTo(20.5f * u, 4.5f * u)
                    lineTo(20.5f * u, 17.5f * u)
                    lineTo(15f * u, 19.5f * u)
                    lineTo(9f * u, 17.5f * u)
                    lineTo(3.5f * u, 19.5f * u)
                    close()
                }
                drawPath(map, color, style = line)
                drawLine(
                    color,
                    Offset(9f * u, 4.5f * u),
                    Offset(9f * u, 17.5f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(15f * u, 6.5f * u),
                    Offset(15f * u, 19.5f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
            }

            TripModuleIcon.Link -> {
                rotate(-45f, pivot = Offset(12f * u, 12f * u)) {
                    drawRoundRect(
                        color,
                        topLeft = Offset(2.5f * u, 9f * u),
                        size = Size(11f * u, 6f * u),
                        cornerRadius = CornerRadius(3f * u),
                        style = line,
                    )
                    drawRoundRect(
                        color,
                        topLeft = Offset(10.5f * u, 9f * u),
                        size = Size(11f * u, 6f * u),
                        cornerRadius = CornerRadius(3f * u),
                        style = line,
                    )
                }
            }

            TripModuleIcon.Chat -> {
                drawRoundRect(
                    color,
                    topLeft = Offset(3.5f * u, 4.5f * u),
                    size = Size(17f * u, 12.5f * u),
                    cornerRadius = CornerRadius(5f * u),
                    style = line,
                )
                val tail = Path().apply {
                    moveTo(8f * u, 17f * u)
                    lineTo(6.5f * u, 21f * u)
                    lineTo(12.5f * u, 17f * u)
                }
                drawPath(tail, color, style = line)
                drawCircle(color, radius = 1.2f * u, center = Offset(8.5f * u, 10.75f * u))
                drawCircle(color, radius = 1.2f * u, center = Offset(12f * u, 10.75f * u))
                drawCircle(color, radius = 1.2f * u, center = Offset(15.5f * u, 10.75f * u))
            }

            TripModuleIcon.Vote -> {
                drawRoundRect(
                    color,
                    topLeft = Offset(4f * u, 3.5f * u),
                    size = Size(16f * u, 17f * u),
                    cornerRadius = CornerRadius(4.5f * u),
                    style = line,
                )
                val check = Path().apply {
                    moveTo(8.2f * u, 11.8f * u)
                    lineTo(11f * u, 14.5f * u)
                    lineTo(16f * u, 9f * u)
                }
                drawPath(
                    check,
                    color,
                    style = Stroke(width = 2.1f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            TripModuleIcon.Checklist -> {
                listOf(6f, 12f, 18f).forEach { y ->
                    val check = Path().apply {
                        moveTo(4f * u, (y + 0.3f) * u)
                        lineTo(6.3f * u, (y + 2.5f) * u)
                        lineTo(10f * u, (y - 2.2f) * u)
                    }
                    drawPath(
                        check,
                        color,
                        style = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawLine(
                        color,
                        Offset(12.5f * u, y * u),
                        Offset(20f * u, y * u),
                        strokeWidth = line.width,
                        cap = StrokeCap.Round,
                    )
                }
            }

            TripModuleIcon.Budget -> {
                drawCircle(
                    color,
                    radius = 8.3f * u,
                    center = Offset(12f * u, 12f * u),
                    style = line,
                )
                drawLine(
                    color,
                    Offset(8.3f * u, 7.4f * u),
                    Offset(12f * u, 12.2f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(15.7f * u, 7.4f * u),
                    Offset(12f * u, 12.2f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(12f * u, 12.2f * u),
                    Offset(12f * u, 17f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(8.5f * u, 12.6f * u),
                    Offset(15.5f * u, 12.6f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(8.5f * u, 14.9f * u),
                    Offset(15.5f * u, 14.9f * u),
                    strokeWidth = line.width,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
