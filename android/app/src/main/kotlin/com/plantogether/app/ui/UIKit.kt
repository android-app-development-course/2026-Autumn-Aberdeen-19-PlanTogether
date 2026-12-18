package com.plantogether.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import com.plantogether.app.R
import com.plantogether.app.ui.theme.BrandColors

/**
 * 全 App 的小组件库。
 *
 * 设计基调（参考墨刀那批旅游模板提炼出来的，不是照抄某一套）：
 * - 底色是暖米色，卡片是白的 —— 靠底色差让卡片浮起来，不靠重阴影；
 * - 圆角一律 20dp 上下，不用小尖角；
 * - 一屏只有一个「重色」落点，其余留白；
 * - 金额一律走 secondary（珊瑚色）且加粗，别的文字不许抢色。
 */

/** 卡片：白底 + 极细描边 + 20dp 圆角。比 Material 默认的 Card 更轻。 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            // 很轻的一层投影：让白卡片从暖米色纸底上「浮」起来，但不要重到像弹窗
            .shadow(
                elevation = 2.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x16084B53),
                spotColor = Color(0x22084B53),
            )
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content,
    )
}

/**
 * 品牌标志（圆角方块 + 路线图钉）。启动页、登录页用大号；其它地方别到处都是。
 * 传 contentDescription = null 时表示纯装饰（旁边已经有文字说明）。
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Int = 44,
    contentDescription: String? = "PlanTogether 标志",
) {
    Image(
        painter = painterResource(R.drawable.ic_brand_mark),
        contentDescription = contentDescription,
        modifier = modifier.size(size.dp),
    )
}

/** 透明底的白色路线图钉，只放在青绿/深色底上。 */
@Composable
fun BrandPin(
    modifier: Modifier = Modifier,
    size: Int = 34,
) {
    Image(
        painter = painterResource(R.drawable.ic_brand_pin),
        contentDescription = null,
        modifier = modifier.size(size.dp),
    )
}

/**
 * 全 App 统一的主按钮：青绿渐变 + 细软投影 + 54dp 高 + 18dp 圆角。
 * 比 Material 默认 Button 多一点点层次，同时保留禁用态和加载态。
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val shape = MaterialTheme.shapes.medium
    val active = enabled || loading
    val brush = if (active) {
        Brush.horizontalGradient(listOf(BrandColors.TealLight, BrandColors.Teal))
    } else {
        Brush.horizontalGradient(
            listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant),
        )
    }
    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(
                elevation = if (active) 8.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = BrandColors.Teal.copy(alpha = 0.30f),
                spotColor = BrandColors.Teal.copy(alpha = 0.40f),
            )
            .clip(shape)
            .background(brush)
            .clickable(
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.4.dp,
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
            )
        } else {
            Text(
                text,
                style = MaterialTheme.typography.titleSmall,
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

/** 胶囊标签。用于「创建者」「3 天」「未读」这类短状态。 */
@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    bold: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = if (bold) FontWeight.SemiBold else null,
            maxLines = 1,
        )
    }
}

/** 金额。全 App 只允许这一种涨红方式：珊瑚色 + 加粗。 */
@Composable
fun PriceTag(
    amount: Double?,
    modifier: Modifier = Modifier,
    emphasize: Boolean = true,
) {
    val text = formatMoney(amount) ?: return
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.titleSmall,
        color = if (emphasize) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}

/** 小标题：分组用，左侧一小段色条 + 文字，比纯文字更「有领属感」。 */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 14.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/** 空状态：一句主文案 + 一句怎么做。不再用居中的灰色小字，改成卡片里左对齐。 */
@Composable
fun EmptyState(
    title: String,
    hint: String? = null,
    modifier: Modifier = Modifier,
    icon: String? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppCard {
            Column(
                Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (icon != null) {
                    Box(
                        Modifier
                            .size(60.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    ),
                                ),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            icon,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                if (hint != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** 分隔线：比默认 HorizontalDivider 淡一档，卡片内部用它不显吵。 */
@Composable
fun SoftDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/**
 * 目的地「封面块」：没有图片资源，就用色块 + 目的地首字代替。
 * 模板里那种大图头部在这里会被换成这个，视觉上仍然有落点。
 */
@Composable
fun DestinationBadge(
    destination: String?,
    modifier: Modifier = Modifier,
    size: Int = 52,
    tint: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val letter = destination?.trim()?.takeIf { it.isNotEmpty() }?.take(1) ?: "行"
    Box(
        modifier
            .size(size.dp)
            .background(
                Brush.linearGradient(listOf(tint, tint.copy(alpha = tint.alpha * 0.58f))),
                RoundedCornerShape((size * 0.32f).dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter,
            style = MaterialTheme.typography.headlineSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** 一行「标签 : 值」，用来排卡片里的次要信息，避免每行字号乱跳。 */
@Composable
fun MetaLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 数字徽章：行程里的序号、成员数都用它。 */
@Composable
fun NumberBadge(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    Box(
        modifier
            .size(26.dp)
            .background(container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** 屏幕级标题区：大标题 + 副标题 + 右侧动作。 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            actions?.invoke()
        }
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
