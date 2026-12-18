package com.plantogether.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.plantogether.app.data.PlaceResponse
import com.plantogether.app.data.TripResponse

/**
 * 「地图」Tab：真实瓦片地图 + 所有地点的编号图钉。
 *
 * 一开始这里是自研的示意图（只按坐标相对位置画点连线），
 * 但它既不告诉你地点在城市的哪儿，也看不出街道和地标，
 * 唯一的点是「序号对不对」，实际用不起来。现在换成真实地图：
 * 瓦片走 data/MapTiles.kt（和选点器共用缓存），零 SDK、零权限。
 */
@Composable
fun MapTab(trip: TripResponse?, places: List<PlaceResponse>) {
    val plotted = remember(places) {
        places.filter { it.latitude != null && it.longitude != null }.sortedBy { it.sortOrder }
    }
    val unplotted = remember(places) {
        places.filter { it.latitude == null || it.longitude == null }.sortedBy { it.sortOrder }
    }
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf<Long?>(null) }

    val selected = plotted.firstOrNull { it.id == selectedId }
    // 图钉、连线、列表编号共用同一套「按天配色」；图例只列有坐标的日期。
    val dayGroups = remember(plotted, trip?.startDate) { groupPlaces(plotted, trip) }
    val dayIndexByPlaceId = remember(dayGroups) {
        buildMap {
            dayGroups.forEachIndexed { index, group ->
                group.places.forEach { put(it.id, index) }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxSize(),
            ) {
                TripMap(
                    places = places,
                    trip = trip,
                    selectedId = selectedId,
                    onSelect = { selectedId = it?.id },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (dayGroups.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dayGroups.forEachIndexed { index, group ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(mapDayColor(index)),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            group.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        LazyColumn(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 240.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            items(plotted, key = { it.id }) { place ->
                val index = plotted.indexOfFirst { it.id == place.id } + 1
                val isSelected = place.id == selectedId
                val dayColor = mapDayColor(dayIndexByPlaceId[place.id] ?: 0)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { selectedId = if (isSelected) null else place.id }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberBadge(
                        "$index",
                        container = if (isSelected) MaterialTheme.colorScheme.secondary
                        else dayColor,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondary
                        else Color.White,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(place.name, style = MaterialTheme.typography.bodyLarge)
                        val dateLabel = formatDayLabel(place.date, trip?.startDate)
                        Text(
                            listOfNotNull(dateLabel, place.startTime, place.address)
                                .joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!place.mapLink.isNullOrBlank()) {
                        Text(
                            "导航 ›",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .heightIn(min = 44.dp)
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(place.mapLink)),
                                        )
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            if (unplotted.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionLabel("没有坐标的地点（${unplotted.size}）")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        unplotted.joinToString("、") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "补上经纬度（编辑地点时搜店名最快），它们就会出现在上图。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (selected != null) {
                        "已选中「${selected.name}」，点列表里另一条可以换。"
                    } else {
                        "点列表里的地点可以在地图上高亮；拖动地图移动视野，右侧 ＋/－ 缩放，同色图钉按当天顺序连成路线。"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
