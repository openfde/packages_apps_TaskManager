package com.fde.taskmanager

import android.content.Context
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.toMutableStateList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.collections.filter
import kotlin.collections.indexOfFirst
import kotlin.properties.Delegates

object BackgroundTask {
    private var supervisorJob = SupervisorJob()
    private var scope = CoroutineScope(Dispatchers.Default + supervisorJob)

    private val _taskInfoList = MutableStateFlow<List<Adapters.TaskInfo>>(emptyList())
    val taskInfoList: StateFlow<List<Adapters.TaskInfo>> = _taskInfoList.asStateFlow()

    private var _cpuPercentState: MutableStateFlow<List<List<Float>>> = MutableStateFlow(emptyList())
    private var _cpuAllDataState: MutableStateFlow<List<List<Float>>> = MutableStateFlow(emptyList())
    val cpuPercentState: StateFlow<List<List<Float>>> = _cpuPercentState.asStateFlow()
    val cpuAllState: StateFlow<List<List<Float>>> = _cpuAllDataState.asStateFlow()

    private var _memoryAndSwapList: MutableStateFlow<List<List<Float>>> = MutableStateFlow(listOf(emptyList(),emptyList()))
    val memoryAndSwapList: StateFlow<List<List<Float>>> = _memoryAndSwapList.asStateFlow()

    private val _memoryAndSwap = MutableStateFlow<Adapters.MemoryInfo>(
        Adapters.MemoryInfo(
            Adapters.MemoryInfo.MemoryDetail(
                0f,0,0,0
            ),
            Adapters.MemoryInfo.SwapDetail(
                0f,0,0
            )
        )
    )
    val memoryAndSwap: StateFlow<Adapters.MemoryInfo> = _memoryAndSwap.asStateFlow()


    private val _networkStatsState = MutableStateFlow<Adapters.NetworkStats>(
        Adapters.NetworkStats(
            Adapters.NetworkStats.TransferStats(
                0f,0
            ),
            Adapters.NetworkStats.TransferStats(
                0f,0
            )
        )
    )

    val networkStatsState = _networkStatsState.asStateFlow()

    private var _networkDownloadAndUploadList: MutableStateFlow<List<List<Float>>> = MutableStateFlow(listOf(emptyList(),emptyList()))
    val networkDownloadAndUploadList: StateFlow<List<List<Float>>> = _networkDownloadAndUploadList.asStateFlow()

    private val _diskReadAndWriteList = MutableStateFlow<List<List<Float>>>(listOf(emptyList(),emptyList()))
    val diskReadAndWriteList = _diskReadAndWriteList.asStateFlow()
    private val _diskStatsState = MutableStateFlow<Adapters.DiskStats>(
        Adapters.DiskStats(
            Adapters.DiskStats.TransferStats(
                0f,0
            ), Adapters.DiskStats.TransferStats(
                0f,0
            )
        )
    )
    val diskStatsState = _diskStatsState.asStateFlow()
    var cpuCount by Delegates.notNull<Int>()

    init {
        cpuCount = TaskManagerBinder.getEachCPUPercent(10).size
        _cpuPercentState.value = List(cpuCount + 1) { emptyList() } // 多1个作平均
        _cpuAllDataState.value = List(cpuCount + 1) { emptyList() } // 多1个作平均
    }

    fun startBackgroundTask(context: Context) {
        startProcessViewBackgroundTask()
        startResourceViewBackgroundTask(context)
    }

    fun startResourceViewBackgroundTask(context: Context) {
        if (supervisorJob.isCancelled) {
            supervisorJob = SupervisorJob()
            scope = CoroutineScope(Dispatchers.Default + supervisorJob)
        }
        // CPU
        scope.launch {
            while (true) {
                try {
                    val eachCPUPercent = TaskManagerBinder.getEachCPUPercent(200)
                    val currentLists = _cpuAllDataState.value
                    val cpuCount = eachCPUPercent.size
                    val updatedCpuLists = currentLists.take(cpuCount).mapIndexed { index, list ->
                        val newPercent = eachCPUPercent[index]
                        val updated = if (list.size >= 20) list.drop(1) else list
                        updated + newPercent
                    }
                    val latestAvg = updatedCpuLists.map { it.lastOrNull() ?: 0f }.average().toFloat()
                    val avgList = currentLists.getOrNull(cpuCount) ?: emptyList()
                    val updatedAvgList = (if (avgList.size >= 20) avgList.drop(1) else avgList) + latestAvg
//                    _cpuPercentState.value = updatedCpuLists + listOf(updatedAvgList)
//                    Log.d("BackgroundTask", "CPU percent updated: $updatedCpuLists")
                    _cpuAllDataState.value = updatedCpuLists + listOf(updatedAvgList)
                    val isSimple = SPUtils.getUserInfo(context, "isSimple")
                    _cpuPercentState.value = if (isSimple == 0) listOf(_cpuAllDataState.value.get(8)) else (updatedCpuLists + listOf(updatedAvgList))
                    Log.d("BackgroundTask", "CPU percent updated: ${_cpuAllDataState.value}")
                } catch (e: Exception) {
                    Log.e("BackgroundTask", "Error updating CPU percent", e)
                }
                delay(1000)
            }
        }
        // 内存和交换
        scope.launch {
            while (true) {
                val memoryAndSwapInfo = TaskManagerBinder.getMemoryAndSwap()
                _memoryAndSwap.value = memoryAndSwapInfo
                val memory  = _memoryAndSwapList.value[0].toMutableStateList().apply {
                    if(size >= 20) removeAt(0)
                    add(memoryAndSwapInfo.memory.percent)
                }.toList()
                val swap = _memoryAndSwapList.value[1].toMutableStateList().apply {
                    if(size >= 20) removeAt(0)
                    add(memoryAndSwapInfo.swap.percent)
                }.toList()
                _memoryAndSwapList.value = listOf(memory,swap)
                delay(1000)
            }
        }
        // 网络
        scope.launch {
            while (true) {
                val networkStats =
                    TaskManagerBinder.getNetworkDownloadAndUpload(200)
                _networkStatsState.value = networkStats
                val download = networkDownloadAndUploadList.value[0].toMutableStateList().apply {
                    if(size >= 20) removeAt(0)
                    add(networkStats.download.speed)
                }.toList()
                val upload = networkDownloadAndUploadList.value[1].toMutableStateList().apply {
                    if(size >= 20) removeAt(0)
                    add(networkStats.upload.speed)
                }.toList()
                _networkDownloadAndUploadList.value = listOf(download,upload)
            }
        }
        // 磁盘
        scope.launch {
            while(true) {
                val diskStats = TaskManagerBinder.getDiskReadAndWrite(200)
                if(diskStats != null) {
                    _diskStatsState.value = diskStats
                    val read = _diskReadAndWriteList.value[0].toMutableStateList().apply {
                        if (size >= 20) removeAt(0)
                        add(_diskStatsState.value.read.speed)
                    }.toList()
                    val write = _diskReadAndWriteList.value[1].toMutableStateList().apply {
                        if (size >= 20) removeAt(0)
                        add(_diskStatsState.value.write.speed)
                    }.toList()
                    _diskReadAndWriteList.value = listOf(read, write)
                }
            }
        }
    }

    fun startProcessViewBackgroundTask() {
        if (supervisorJob.isCancelled) {
            supervisorJob = SupervisorJob()
            scope = CoroutineScope(Dispatchers.Default + supervisorJob)
        }

        scope.launch {
            while (true) {
                try {
                    val tasks = TaskManagerBinder.getTasks()
                    val currentPids = TaskManagerBinder.getTaskPids().toSet()
                    val oldList = _taskInfoList.value
                    // Linear merge (O(n)) instead of the previous O(n^2) indexOfFirst scan.
                    val merged = ArrayList<Adapters.TaskInfo>(tasks.size)
                    val seenPids = HashSet<Int>(tasks.size * 2)
                    for (task in tasks) {
                        merged.add(task)
                        seenPids.add(task.pid)
                    }
                    // Keep previously cached entries that are still alive but were not
                    // included in this poll, so rows don't drop and re-appear mid-refresh.
                    for (cached in oldList) {
                        if (cached.pid in currentPids && cached.pid !in seenPids) {
                            merged.add(cached)
                        }
                    }
                    _taskInfoList.value = merged
                } catch (e: Exception) {
                    Log.e("BackgroundTask", "Error updating task list", e)
                }
                // Throttle the refresh rate. Without this delay the loop re-emits a new
                // list at binder speed, which makes the whole LazyColumn re-compose on
                // every frame and causes janky scrolling.
                delay(1000)
            }
        }
    }

    fun refreshTaskInfoList(context: Context) {
        cancelAllTasks()
        _taskInfoList.value = emptyList()
        startBackgroundTask(context)
    }

    fun cancelAllTasks() {
        supervisorJob.cancel()
    }

}
