package com.fde.taskmanager.ui

import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fde.taskmanager.Adapters
import com.fde.taskmanager.R
import com.fde.taskmanager.TaskManagerBinder
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.core.graphics.drawable.toBitmap

import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fde.taskmanager.BackgroundTask
import com.fde.taskmanager.MainActivity
import com.fde.taskmanager.ui.theme.LocalTaskColors
import android.view.PointerIcon as PointerIcon1
import androidx.compose.ui.input.pointer.PointerIcon as PointerIcon2

@Composable
fun HeaderDivider(
    targetIndex: Int,
    weights: MutableList<Float>,
    headerWidth: Dp,
    minWeight: Float = 0.02f
) {
    val context = LocalContext.current
    val icon: PointerIcon1 =
        PointerIcon1.getSystemIcon(context, PointerIcon1.TYPE_HORIZONTAL_DOUBLE_ARROW)

    VerticalDivider(
        modifier = Modifier
            .pointerHoverIcon(PointerIcon2(icon))
            .height(21.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount.x.toDp() / headerWidth
                    Log.d("HeaderDivider", "delta: $delta")
                    val leftIndex = targetIndex
                    if (leftIndex >= weights.size - 1) return@detectDragGestures
                    val rightIndices = (leftIndex + 1) until weights.size
                    val sumRight = rightIndices.sumOf { weights[it].toDouble() }.toFloat()
                    if (sumRight <= 0f) return@detectDragGestures
                    val newLeft = (weights[leftIndex] + delta).coerceAtLeast(minWeight)
                    val actualDelta = newLeft - weights[leftIndex]
                    val maxPossibleDelta = rightIndices.minOf {
                        weights[it] - minWeight
                    } * (sumRight / weights[rightIndices.first()])
                    if (actualDelta > maxPossibleDelta) return@detectDragGestures
                    weights[leftIndex] = newLeft
                    for (i in rightIndices) {
                        val proportion = weights[i] / sumRight
                        weights[i] -= actualDelta * proportion
                        if (weights[i] < minWeight) weights[i] = minWeight
                    }
                    val total = weights.sum()
                    if (total != 1f && total > 0f) {
                        for (i in weights.indices) {
                            weights[i] /= total
                        }
                    }
                }
            },
        color = LocalTaskColors.current.fieldBorder
    )
}

@Composable
fun TasksTableHeader(
    sortMode: SortMode,
    onSortModeChange: (SortMode) -> Unit,
    weights: MutableList<Float>
) {
    val nameSortedReverseState = remember { mutableStateOf(false) }
    val idSortedReverseState = remember { mutableStateOf(false) }
    val memorySortedReverseState = remember { mutableStateOf(false) }
    val cpuSortedReverseState = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val vectorIconSize = 16.dp
    val headerWidthState = remember { mutableStateOf(960.dp) }
    val density = LocalDensity.current

    HorizontalDivider(
        modifier = Modifier.fillMaxWidth(),
        color = LocalTaskColors.current.divider
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp, horizontal = 10.dp)
            .onSizeChanged({ size ->
                val widthDp = with(density) { size.width.toDp() }
                Log.d("onSizeChanged", "width changed to $widthDp")
                headerWidthState.value = widthDp
            })
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(weights[0])
                    .padding(end = 8.dp)
                    .clickable(onClick = {
                        when (sortMode) {
                            SortMode.BY_ID_SEQUENTIAL, SortMode.BY_ID_REVERSE,
                            SortMode.BY_MEMORY_REVERSE, SortMode.BY_MEMORY_SEQUENTIAL,
                            SortMode.BY_CPU_SEQUENTIAL, SortMode.BY_CPU_REVERSE -> {
                                // 进一步看
                                if (nameSortedReverseState.value) {
                                    // 名称顺序
                                    onSortModeChange(SortMode.BY_NAME_REVERSE)
                                    nameSortedReverseState.value = false
                                } else {
                                    onSortModeChange(SortMode.BY_NAME_REVERSE)
                                    nameSortedReverseState.value = true
                                }
                            }

                            SortMode.BY_NAME_SEQUENTIAL -> onSortModeChange(SortMode.BY_NAME_REVERSE)
                            SortMode.BY_NAME_REVERSE -> onSortModeChange(SortMode.BY_NAME_SEQUENTIAL)
                        }
                    }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = context.getString(R.string.process_name),
                        modifier = Modifier.padding(horizontal = 10.dp),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = when(sortMode){
                            SortMode.BY_NAME_SEQUENTIAL ,
                            SortMode.BY_NAME_REVERSE -> FontWeight.Bold
                            else -> FontWeight.Normal
                        }
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.task_header_down_vector),
                    modifier = Modifier
                        .size(vectorIconSize)
                        .graphicsLayer {
                            rotationX = when (sortMode) {
                                SortMode.BY_NAME_SEQUENTIAL -> 180f
                                else -> 0f
                            }
                        },
                    contentDescription = null,
                )
            }
            HeaderDivider(0, weights, headerWidthState.value)
            Text(
                text = context.getString(R.string.user),
                modifier = Modifier
                    .weight(weights[1])
                    .padding(horizontal = 10.dp),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeaderDivider(1, weights, headerWidthState.value)
            Text(
                text = context.getString(R.string.virtual_memory),
                modifier = Modifier
                    .weight(weights[2])
                    .padding(horizontal = 10.dp),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeaderDivider(2, weights, headerWidthState.value)
            Row(
                modifier = Modifier
                    .weight(weights[3])
                    .padding(horizontal = 8.dp)
                    .clickable(onClick = {
                        when (sortMode) {
                            SortMode.BY_NAME_SEQUENTIAL, SortMode.BY_NAME_REVERSE,
                            SortMode.BY_ID_SEQUENTIAL, SortMode.BY_ID_REVERSE,
                            SortMode.BY_MEMORY_SEQUENTIAL, SortMode.BY_MEMORY_REVERSE -> {
                                if (cpuSortedReverseState.value) {
                                    onSortModeChange(SortMode.BY_CPU_SEQUENTIAL)
                                    cpuSortedReverseState.value = false
                                } else {
                                    onSortModeChange(SortMode.BY_CPU_REVERSE)
                                    cpuSortedReverseState.value = true
                                }
                            }
                            SortMode.BY_CPU_SEQUENTIAL -> onSortModeChange(SortMode.BY_CPU_REVERSE)
                            SortMode.BY_CPU_REVERSE -> onSortModeChange(SortMode.BY_CPU_SEQUENTIAL)
                        }
                    }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "% CPU",
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = when(sortMode){
                        SortMode.BY_CPU_SEQUENTIAL ,
                        SortMode.BY_CPU_REVERSE -> FontWeight.Bold
                        else -> FontWeight.Normal
                        }
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.task_header_down_vector),
                    modifier = Modifier
                        .size(vectorIconSize)
                        .graphicsLayer {
                            rotationX = when (sortMode) {
                                SortMode.BY_CPU_SEQUENTIAL -> 180f
                                else -> 0f
                            }
                        },
                    contentDescription = null
                )
            }

            HeaderDivider(3, weights, headerWidthState.value)
            Row(
                modifier = Modifier
                    .weight(weights[4])
                    .padding(horizontal = 8.dp)
                    .clickable(onClick = {
                        when (sortMode) {
                            SortMode.BY_NAME_SEQUENTIAL, SortMode.BY_NAME_REVERSE,
                            SortMode.BY_MEMORY_SEQUENTIAL, SortMode.BY_MEMORY_REVERSE,
                            SortMode.BY_CPU_SEQUENTIAL, SortMode.BY_CPU_REVERSE -> {
                                if (idSortedReverseState.value) {
                                    onSortModeChange(SortMode.BY_ID_SEQUENTIAL)
                                    idSortedReverseState.value = false
                                } else {
                                    onSortModeChange(SortMode.BY_ID_REVERSE)
                                    idSortedReverseState.value = true
                                }
                            }

                            SortMode.BY_ID_SEQUENTIAL -> onSortModeChange(SortMode.BY_ID_REVERSE)
                            SortMode.BY_ID_REVERSE -> onSortModeChange(SortMode.BY_ID_SEQUENTIAL)
                        }
                    }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ID",
                        modifier = Modifier.padding(horizontal = 10.dp),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = when(sortMode){
                            SortMode.BY_ID_SEQUENTIAL ,
                            SortMode.BY_ID_REVERSE -> FontWeight.Bold
                            else -> FontWeight.Normal
                        }
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.task_header_down_vector),
                    modifier = Modifier
                        .size(vectorIconSize)
                        .graphicsLayer {
                            rotationX = when (sortMode) {
                                SortMode.BY_ID_SEQUENTIAL -> 180f
                                else -> 0f
                            }
                        },
                    contentDescription = null
                )
            }
            HeaderDivider(4, weights, headerWidthState.value)
            Row(
                modifier = Modifier
                    .weight(weights[5])
                    .padding(horizontal = 8.dp)
                    .clickable(onClick = {
                        when (sortMode) {
                            SortMode.BY_NAME_SEQUENTIAL, SortMode.BY_NAME_REVERSE,
                            SortMode.BY_ID_SEQUENTIAL, SortMode.BY_ID_REVERSE,
                            SortMode.BY_CPU_SEQUENTIAL, SortMode.BY_CPU_REVERSE -> {
                                if (memorySortedReverseState.value) {
                                    onSortModeChange(SortMode.BY_MEMORY_SEQUENTIAL)
                                    memorySortedReverseState.value = false
                                } else {
                                    onSortModeChange(SortMode.BY_MEMORY_REVERSE)
                                    memorySortedReverseState.value = true
                                }
                            }

                            SortMode.BY_MEMORY_SEQUENTIAL -> onSortModeChange(SortMode.BY_MEMORY_REVERSE)
                            SortMode.BY_MEMORY_REVERSE -> onSortModeChange(SortMode.BY_MEMORY_SEQUENTIAL)
                        }
                    }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = context.getString(R.string.memory),
                        modifier = Modifier
                            .padding(horizontal = 10.dp),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = when(sortMode){
                            SortMode.BY_MEMORY_SEQUENTIAL ,
                            SortMode.BY_MEMORY_REVERSE -> FontWeight.Bold
                            else -> FontWeight.Normal
                        }
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.task_header_down_vector),
                    modifier = Modifier
                        .size(vectorIconSize)
                        .graphicsLayer {
                            rotationX = when (sortMode) {
                                SortMode.BY_MEMORY_SEQUENTIAL-> 180f
                                else -> 0f
                            }
                        },
                    contentDescription = null
                )
            }
            HeaderDivider(5, weights, headerWidthState.value)
            Text(
                text = context.getString(R.string.disk_read_storage),
                modifier = Modifier
                    .weight(weights[6])
                    .padding(horizontal = 10.dp),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeaderDivider(6, weights, headerWidthState.value)
            Text(
                text = context.getString(R.string.disk_write_storage),
                modifier = Modifier
                    .weight(weights[7])
                    .padding(horizontal = 10.dp),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeaderDivider(7, weights, headerWidthState.value)
            Text(
                text = context.getString(R.string.disk_read),
                modifier = Modifier
                    .weight(weights[8])
                    .padding(horizontal = 10.dp),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeaderDivider(8, weights, headerWidthState.value)
            Text(
                text = context.getString(R.string.disk_write),
                modifier = Modifier
                    .weight(weights[9])
                    .padding(horizontal = 10.dp),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HorizontalDivider(
        modifier = Modifier.fillMaxWidth(),
        color = LocalTaskColors.current.divider
    )
}

enum class DisplayMode {
    ALL_PROCESSES, // 所有进程
    ACTIVE_PROCESSES, // 活动进程
    MY_PROCESSES, // 我的进程
    SEARCH_FILTERED_PROCESSES // 搜索过滤进程
}

enum class SortMode {
    BY_NAME_SEQUENTIAL, BY_NAME_REVERSE, BY_ID_SEQUENTIAL, BY_ID_REVERSE,
    BY_MEMORY_SEQUENTIAL, BY_MEMORY_REVERSE, BY_CPU_SEQUENTIAL, BY_CPU_REVERSE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcessView(
    displayMode: DisplayMode,
    searchBarValue: String,
    toolbarViewModel: MainActivity.ToolbarViewModel
) {
    val taskInfoList = BackgroundTask.taskInfoList.collectAsStateWithLifecycle()
    val userName = TaskManagerBinder.getUserName()
    val sortModeState = remember { mutableStateOf(SortMode.BY_MEMORY_REVERSE) }
    val appResponseState = remember { mutableStateOf<Adapters.AppsResponse?>(null) }
    val taskHeaderItemWeightsState = remember {
        mutableStateListOf<Float>(
            0.16f, 0.08f, 0.09f, 0.12f, 0.09f, 0.09f, 0.09f, 0.09f, 0.09f, 0.09f
        )
    }
    val drawablesMap = remember { mutableStateMapOf<String, Drawable?>() }
    val bitmapsMap = remember { mutableStateMapOf<String, ImageBitmap?>() }
    val listState = remember { LazyListState() }

    LaunchedEffect(sortModeState.value) {
        listState.scrollToItem(0)
    }

    Column(modifier = Modifier.background(LocalTaskColors.current.background)) {

        TasksTableHeader(sortModeState.value, onSortModeChange = {
            sortModeState.value = it
        }, taskHeaderItemWeightsState)
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(state = listState) {
                itemsIndexed(
                    items = when (sortModeState.value) {
                        SortMode.BY_NAME_SEQUENTIAL -> taskInfoList.value.sortedBy { it.name }
                        SortMode.BY_NAME_REVERSE -> taskInfoList.value.sortedByDescending { it.name }
                        SortMode.BY_ID_SEQUENTIAL -> taskInfoList.value.sortedBy { it.pid }
                        SortMode.BY_ID_REVERSE -> taskInfoList.value.sortedByDescending { it.pid }
                        SortMode.BY_MEMORY_SEQUENTIAL -> taskInfoList.value.sortedBy { it.rss }
                        SortMode.BY_MEMORY_REVERSE -> taskInfoList.value.sortedByDescending { it.rss }
                        SortMode.BY_CPU_REVERSE -> taskInfoList.value.sortedByDescending { it.cpuUsage }
                        SortMode.BY_CPU_SEQUENTIAL -> taskInfoList.value.sortedBy { it.cpuUsage }
                    },
                    key = { _, item -> item.pid }
                ) { index, task->
                    TaskItem(
                        taskInfo = task,
                        displayMode = displayMode,
                        userName = userName!!,
                        searchBarValue = searchBarValue,
                        appResponse = appResponseState.value,
                        weights = taskHeaderItemWeightsState,
                        drawablesMap = drawablesMap,
                        bitmapsMap = bitmapsMap,
                        index = index,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (index % 2 == 0) LocalTaskColors.current.surface else LocalTaskColors.current.surfaceAlt // 偶数白色，奇数灰色
                            )
                    )
                }
            }
            VerticalScrollBar(
                listState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(16.dp)
            )
        }

    }
}

fun toStringWithUnit(bytes: Long): String {
    return when {
        bytes >= 1000 * 1000 * 1000 -> "%.1f GB".format(bytes / (1000f * 1000f * 1000f))
        bytes >= 1000 * 1000 -> "%.1f MB".format(bytes / (1000f * 1000f))
        bytes >= 1000 -> "%.1f kB".format(bytes / 1000f)
        else -> "$bytes B"
    }
}

// 1024KiB = 1GiB
// 1000KB  = 1GB
fun toStringWithSpeedUnit(bytesPerSecond: Float, decimalPlaces: Int = 1): String {
    return when {
        bytesPerSecond >= 1000 * 1000 -> "%.${decimalPlaces}f MB/s".format(bytesPerSecond / (1000f * 1000f))
        bytesPerSecond >= 1000 -> "%.${decimalPlaces}f kB/s".format(bytesPerSecond / 1000f)
        else -> "%.${decimalPlaces}f B/s".format(bytesPerSecond)
    }
}

@Composable
fun PrioritySlider(
    sliderValue: Int, onChange: (Int) -> Unit
) {
    val minValue = -19
    val maxValue = 20

    Slider(
        value = sliderValue.toFloat(),
        onValueChange = {
            onChange(it.toInt())
        },
        valueRange = minValue.toFloat()..maxValue.toFloat(),
        steps = maxValue - minValue,
        modifier = Modifier.fillMaxWidth()
    )
}

enum class IconType {
    ANDROID_BITMAP_ICON, ANDROID_DRAWABLE_ICON, ANDROID_NULL_ICON, LINUX_BITMAP_ICON, LINUX_NULL_ICON
}

@Composable
fun TaskItem(
    taskInfo: Adapters.TaskInfo,
    displayMode: DisplayMode,
    userName: String,
    searchBarValue: String,
    appResponse: Adapters.AppsResponse?,
    weights: MutableList<Float>,
    drawablesMap: MutableMap<String, Drawable?>,
    bitmapsMap: MutableMap<String, ImageBitmap?>,
    index: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val floatingMenuPosition = remember { mutableStateOf(Offset.Zero) }
    val floatingMenuExpanded = remember { mutableStateOf(false) }
    val floatingPropertiesWindowShow = remember { mutableStateOf(false) }
    val floatingPriorityModificationWindowShow = remember { mutableStateOf(false) }
    val priorityModificationSliderValue = remember { mutableIntStateOf(taskInfo.nice) }

    val iconSize = 24.dp

    val (iconDrawable, iconBitmap, iconType) =
        remember(taskInfo.name, taskInfo.isAndroidApp) {
            if (taskInfo.isAndroidApp) {
                try {
                    val iconType = IconType.ANDROID_DRAWABLE_ICON
                    if (!drawablesMap.containsKey(taskInfo.name.toString())) {
                        val pm: PackageManager = context.packageManager
                        val iconDrawable = pm.getApplicationIcon(taskInfo.name.toString())
                        drawablesMap.put(taskInfo.name.toString(), iconDrawable)
                        Triple(iconDrawable, null, iconType)
                    } else if (drawablesMap.get(taskInfo.name.toString()) == null) {
                        Triple(null, null, IconType.ANDROID_NULL_ICON)
                    } else {
                        val iconDrawableCache = drawablesMap.get(taskInfo.name.toString())
                        Triple(iconDrawableCache, null, iconType)
                    }
                } catch (e: PackageManager.NameNotFoundException) {
                    drawablesMap.put(taskInfo.name.toString(), null)
                    Triple(null, null, IconType.ANDROID_NULL_ICON)
                }
            } else {
                val iconType = IconType.LINUX_BITMAP_ICON
                if (appResponse == null) {
                    Triple(null, null, IconType.LINUX_NULL_ICON)
                } else {
                    if (!bitmapsMap.containsKey(taskInfo.name.toString())) {
                        val appInfoIndex = appResponse.data.data.indexOfFirst {
                            taskInfo.name!!.lowercase().contains(it.Name.lowercase())
                        }
                        if (appInfoIndex == -1) {
                            bitmapsMap.put(taskInfo.name.toString(), null)
                            Triple(null, null, IconType.LINUX_NULL_ICON)
                        } else {
                            val iconB64String = appResponse.data.data[appInfoIndex].Icon
                            val imageBytes = Base64.decode(iconB64String, Base64.DEFAULT)
                            val iconBitmap =
                                BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                    .asImageBitmap()
                            bitmapsMap.put(taskInfo.name.toString(), iconBitmap)
                            Triple(null, iconBitmap, iconType)
                        }
                    } else if (bitmapsMap.get(taskInfo.name.toString()) == null) {
                        Triple(null, null, IconType.LINUX_NULL_ICON)
                    } else {
                        val iconBitmapCache = bitmapsMap.get(taskInfo.name.toString())
                        Triple(null, iconBitmapCache, iconType)
                    }
                }
            }
        }


    if (floatingPropertiesWindowShow.value) {
        AlertDialog(onDismissRequest = {
            floatingPropertiesWindowShow.value = false
        }, title = {
            Text(
                text = taskInfo.name.toString(),
                fontWeight = FontWeight.W700,
            )
        }, text = {
            Column {
                Row {
                    Text("${context.getString(R.string.user_name)}:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(taskInfo.user.toString())
                }
                Row {
                    Text("${context.getString(R.string.virtual_memory)}:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(toStringWithUnit(taskInfo.vmsize))
                }
                Row {
                    Text("CPU:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(taskInfo.cpuUsage.toString() + "%")
                }
                Row {
                    Text("PID:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(taskInfo.pid.toString())
                }
                Row {
                    Text("${context.getString(R.string.memory)}:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(toStringWithUnit(taskInfo.rss))
                }
                Row {
                    Text("${context.getString(R.string.disk_read_storage)}:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(toStringWithUnit(taskInfo.readBytes))
                }
                Row {
                    Text("写入容量:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(toStringWithUnit(taskInfo.writeBytes))
                }
                Row {
                    Text("${context.getString(R.string.disk_read)}:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(toStringWithUnit(taskInfo.readIssued))
                }
                Row {
                    Text("${context.getString(R.string.disk_write)}:")
                    Spacer(modifier = Modifier.weight(1f))
                    Text(toStringWithUnit(taskInfo.writeIssued))
                }
            }
        }, confirmButton = {}, dismissButton = {
            TextButton(
                onClick = {
                    floatingPropertiesWindowShow.value = false
                }) {
                Text(
                    context.getString(R.string.cancel),
                    fontWeight = FontWeight.W700,
                )
            }
        })
    }

    if (floatingPriorityModificationWindowShow.value) {
        AlertDialog(onDismissRequest = {
            floatingPriorityModificationWindowShow.value = false
        }, title = {
            Text(
                text = taskInfo.name.toString(),
                fontWeight = FontWeight.W700,
            )
        }, text = {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "当前优先级: ${priorityModificationSliderValue.intValue}")
                PrioritySlider(
                    sliderValue = priorityModificationSliderValue.intValue, onChange = { it ->
                        priorityModificationSliderValue.intValue = it
                    })
            }
        }, confirmButton = {
            TextButton(
                onClick = {
                    floatingPriorityModificationWindowShow.value = false
                    TaskManagerBinder.changeTaskPriority(
                        taskInfo.pid, priorityModificationSliderValue.intValue
                    )
                }) {
                Text(
                    "确定",
                    fontWeight = FontWeight.W700,
                )
            }
        }, dismissButton = {
            TextButton(
                onClick = {
                    floatingPriorityModificationWindowShow.value = false
                }) {
                Text(
                    "取消",
                    fontWeight = FontWeight.W700,
                )
            }
        })
    }

    val allProcessBoolean =
        displayMode == DisplayMode.ALL_PROCESSES || displayMode == DisplayMode.ACTIVE_PROCESSES
    val myProcessBoolean = displayMode == DisplayMode.MY_PROCESSES && taskInfo.user == userName
    val searchBarFilteredBoolean =
        displayMode == DisplayMode.SEARCH_FILTERED_PROCESSES && (taskInfo.pid.toString()
            .contains(searchBarValue) || taskInfo.name.toString().contains(searchBarValue))

    val density = LocalDensity.current
    val globalPositionState = remember { mutableStateOf(Offset.Zero) }

    if (allProcessBoolean || myProcessBoolean || searchBarFilteredBoolean) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clickable(onClick = {})
                .background(
                    if (index % 2 == 0) LocalTaskColors.current.surface else LocalTaskColors.current.surfaceAlt
                )
                .onGloballyPositioned { coordinates ->
                    globalPositionState.value = coordinates.positionInRoot()
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                val localOffset = event.changes.first().position
                                val location = IntArray(2)
                                val globalX = location[0] + localOffset.x * density.density
                                val globalY = location[1] + localOffset.y * density.density
                                floatingMenuPosition.value = Offset(globalX, globalY)
                                floatingMenuExpanded.value = true
                            }
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {

            val m = listOf(
                taskInfo.name.toString(),
                taskInfo.user.toString(),
                toStringWithUnit(taskInfo.vmsize),
                taskInfo.cpuUsage.toString() + "%",
                taskInfo.pid.toString(),
                toStringWithUnit(taskInfo.rss),
                toStringWithUnit(taskInfo.readBytes),
                toStringWithUnit(taskInfo.writeBytes),
                toStringWithUnit(taskInfo.readIssued),
                toStringWithUnit(taskInfo.writeIssued)
            )
            for (index in 0 until 10) Row(
                modifier = Modifier
                    .weight(weights[index])
                    .padding(start = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (index == 0) {
                    if (taskInfo.isAndroidApp) {
                        if (iconType == IconType.ANDROID_BITMAP_ICON && iconBitmap != null) {
                            // android bitmap
                            Image(
                                bitmap = iconBitmap,
                                modifier = Modifier.size(iconSize),
                                contentDescription = null
                            )
                        } else if (iconType == IconType.ANDROID_DRAWABLE_ICON && iconDrawable != null) {
                            // android drawable
                            Image(
                                bitmap = iconDrawable.toBitmap().asImageBitmap(),
                                modifier = Modifier.size(iconSize),
                                contentDescription = null
                            )
                        } else if (iconType == IconType.ANDROID_NULL_ICON) {
                            // not found
                            Image(
                                painter = painterResource(id = R.drawable.ic_android),
                                modifier = Modifier.size(iconSize),
                                contentDescription = null
                            )
                        }
                    } else {
                        // linux app
                        if (iconType == IconType.LINUX_BITMAP_ICON && iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                modifier = Modifier.size(iconSize),
                                contentDescription = null
                            )
                        } else if (iconType == IconType.LINUX_NULL_ICON) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_linux),
                                modifier = Modifier.size(iconSize),
                                contentDescription = null
                            )
                        }
                    }
                }
                Text(
                    text = m[index].toString(),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    DropdownMenu(
        expanded = floatingMenuExpanded.value,
        onDismissRequest = { floatingMenuExpanded.value = false },
        offset = with(LocalDensity.current) {
            DpOffset(
                x = floatingMenuPosition.value.x.toDp(),
                y = floatingMenuPosition.value.y.toDp() + globalPositionState.value.y.toDp()
            )
        },
        modifier = Modifier.clip(RoundedCornerShape(8.dp))
    ) {
        // 属性
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.properties)) }, onClick = {
                floatingMenuExpanded.value = false
                floatingPropertiesWindowShow.value = true
            }, modifier = Modifier
                .height(32.dp)
                .width(192.dp)
        )
        HorizontalDivider()
        // 内存映射（隐藏）
//        DropdownMenuItem(
//            text = { Text(text= stringResource(R.string.memory_mapping)) }, onClick = {
//            }, modifier = Modifier
//                .height(32.dp)
//                .width(192.dp)
//        )
        // 打开文件（隐藏）
//        DropdownMenuItem(
//            text = { Text(text= stringResource(R.string.open_file)) }, onClick = {
//            }, modifier = Modifier
//                .height(32.dp)
//                .width(192.dp)
//        )
        // 更改优先级
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.change_priority)) }, onClick = {
                floatingMenuExpanded.value = false
                floatingPriorityModificationWindowShow.value = true
            }, modifier = Modifier
                .height(32.dp)
                .width(192.dp)
        )
        // 设置关联（隐藏）
//        DropdownMenuItem(
//            text = { Text(text= stringResource(R.string.set_association)) }, onClick = {
//            }, modifier = Modifier
//                .height(32.dp)
//                .width(192.dp)
//        )
        HorizontalDivider()
        // 停止进程
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.stop_process)) }, onClick = {
                TaskManagerBinder.killTaskByPid(taskInfo.pid)
            }, modifier = Modifier
                .height(32.dp)
                .width(192.dp)
        )
        //继续（隐藏）
//        DropdownMenuItem(
//            text = { Text(text= stringResource(R.string.resume)) }, onClick = {
//            }, modifier = Modifier
//                .height(32.dp)
//                .width(192.dp)
//        )
        //终止
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.stop)) }, onClick = {
                TaskManagerBinder.killTaskByPid(taskInfo.pid)
            }, modifier = Modifier
                .height(32.dp)
                .width(192.dp)
        )
        HorizontalDivider()
        // 强制终止
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.force_stop)) }, onClick = {
                TaskManagerBinder.killTaskByPid(taskInfo.pid)
            }, modifier = Modifier
                .height(32.dp)
                .width(192.dp)
        )
    }
}


