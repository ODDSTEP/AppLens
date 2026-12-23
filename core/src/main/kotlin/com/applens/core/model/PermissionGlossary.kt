package com.applens.core.model

/** 权限词典条目：完整权限名、中文名、一句话用途、Android 定义的保护级别（normal/dangerous/signature/special）。 */
data class PermissionInfo(
    val permission: String,
    val displayName: String,
    val description: String,
    val protectionLevel: String,
)

/**
 * 本地权限说明词典（纯 Kotlin，无 Android 依赖；用于权限行点击弹窗的解释）。
 * 未收录的权限返回 null，由 UI 显示「自定义 / 未收录权限」的诚实说明，不猜测其含义。
 */
object PermissionGlossary {

    private fun p(name: String, label: String, desc: String, level: String): PermissionInfo =
        PermissionInfo("android.permission.$name", label, desc, level)

    val entries: List<PermissionInfo> = listOf(
        // —— 相机 / 麦克风 ——
        p("CAMERA", "相机", "使用摄像头拍摄照片或录制视频。", "dangerous"),
        p("RECORD_AUDIO", "录音", "使用麦克风录制音频。", "dangerous"),
        p("MODIFY_AUDIO_SETTINGS", "修改音频设置", "调整全局音频路由与音量等设置。", "normal"),
        // —— 联系人 / 账户 ——
        p("READ_CONTACTS", "读取联系人", "读取设备中的联系人信息。", "dangerous"),
        p("WRITE_CONTACTS", "修改联系人", "新增、修改或删除联系人信息。", "dangerous"),
        p("GET_ACCOUNTS", "读取账户", "读取设备上已登录的账户列表。", "dangerous"),
        p("AUTHENTICATE_ACCOUNTS", "账户认证", "为账户管理器提供账户认证能力。", "normal"),
        p("MANAGE_ACCOUNTS", "管理账户", "添加或删除账户（旧接口）。", "normal"),
        p("USE_CREDENTIALS", "使用账户凭据", "使用账户管理器中的登录凭据获取令牌（已废弃）。", "normal"),
        // —— 存储 / 媒体 ——
        p("READ_EXTERNAL_STORAGE", "读取外部存储", "读取外部存储中的公共文件（Android 13 起被媒体细分权限替代）。", "dangerous"),
        p("WRITE_EXTERNAL_STORAGE", "写入外部存储", "写入外部存储中的公共文件（Android 11 起基本失效）。", "dangerous"),
        p("READ_MEDIA_IMAGES", "读取图片", "读取设备上的图片文件（Android 13+）。", "dangerous"),
        p("READ_MEDIA_VIDEO", "读取视频", "读取设备上的视频文件（Android 13+）。", "dangerous"),
        p("READ_MEDIA_AUDIO", "读取音频", "读取设备上的音频文件（Android 13+）。", "dangerous"),
        p("READ_MEDIA_VISUAL_USER_SELECTED", "读取用户所选照片/视频", "仅访问用户在系统选择器中授权的部分照片和视频（Android 14+）。", "dangerous"),
        p("ACCESS_MEDIA_LOCATION", "读取照片位置信息", "读取照片 EXIF 中的地理位置信息。", "dangerous"),
        p("MANAGE_EXTERNAL_STORAGE", "所有文件访问", "访问共享存储中的全部文件（需在系统设置中单独授权，特殊权限）。", "special"),
        // —— 位置 ——
        p("ACCESS_FINE_LOCATION", "精确位置", "获取基于 GPS 等来源的精确定位信息。", "dangerous"),
        p("ACCESS_COARSE_LOCATION", "大致位置", "获取基于网络等来源的粗略定位信息。", "dangerous"),
        p("ACCESS_BACKGROUND_LOCATION", "后台位置", "应用在后台时也可获取位置信息（Android 10+）。", "dangerous"),
        p("ACCESS_LOCATION_EXTRA_COMMANDS", "额外定位指令", "向定位提供者发送额外控制指令。", "normal"),
        // —— 短信 / 电话 ——
        p("READ_SMS", "读取短信", "读取设备中的短信内容。", "dangerous"),
        p("SEND_SMS", "发送短信", "以本机号码发送短信。", "dangerous"),
        p("RECEIVE_SMS", "接收短信", "接收并读取新到达的短信。", "dangerous"),
        p("RECEIVE_MMS", "接收彩信", "接收彩信消息。", "dangerous"),
        p("RECEIVE_WAP_PUSH", "接收 WAP 推送", "接收运营商 WAP 推送消息。", "dangerous"),
        p("READ_PHONE_STATE", "读取电话状态", "读取设备标识、SIM 状态与通话状态。", "dangerous"),
        p("READ_PHONE_NUMBERS", "读取本机号码", "读取设备中的电话号码（Android 8+）。", "dangerous"),
        p("CALL_PHONE", "拨打电话", "直接发起电话呼叫（无需用户再确认）。", "dangerous"),
        p("ANSWER_PHONE_CALLS", "接听电话", "接听来电（Android 8+）。", "dangerous"),
        p("READ_CALL_LOG", "读取通话记录", "读取设备的通话记录。", "dangerous"),
        p("WRITE_CALL_LOG", "修改通话记录", "写入或删除通话记录。", "dangerous"),
        p("ADD_VOICEMAIL", "添加语音信箱", "向系统语音信箱添加消息。", "dangerous"),
        p("USE_SIP", "使用 SIP", "使用 SIP 协议进行网络通话。", "dangerous"),
        p("PROCESS_OUTGOING_CALLS", "拦截外拨电话", "监听并改写即将拨出的电话。", "special"),
        // —— 通知 / 传感器 / 生物识别 ——
        p("POST_NOTIFICATIONS", "发送通知", "向用户展示通知（Android 13+，需要运行时授权）。", "dangerous"),
        p("BODY_SENSORS", "身体传感器", "读取心率等身体相关传感器数据。", "dangerous"),
        p("BODY_SENSORS_BACKGROUND", "后台身体传感器", "在后台读取身体传感器数据（Android 13+）。", "dangerous"),
        p("ACTIVITY_RECOGNITION", "活动识别", "识别走路、跑步等身体活动状态。", "dangerous"),
        p("HIGH_SAMPLING_RATE_SENSORS", "高采样率传感器", "以高于常规的频率读取传感器。", "normal"),
        p("USE_BIOMETRIC", "生物识别", "使用指纹、面容等生物识别能力。", "normal"),
        p("USE_FINGERPRINT", "指纹", "使用指纹识别（Android 9 前的旧接口）。", "normal"),
        p("VIBRATE", "振动", "控制设备振动马达。", "normal"),
        p("WAKE_LOCK", "保持唤醒", "保持 CPU 或屏幕处于唤醒状态。", "normal"),
        // —— 网络 / 连接 ——
        p("INTERNET", "网络访问", "打开网络套接字并访问互联网。", "normal"),
        p("ACCESS_NETWORK_STATE", "读取网络状态", "读取当前网络连接与流量状态。", "normal"),
        p("CHANGE_NETWORK_STATE", "修改网络状态", "改变网络连接状态。", "normal"),
        p("ACCESS_WIFI_STATE", "读取 Wi-Fi 状态", "读取 Wi-Fi 连接状态与信息。", "normal"),
        p("CHANGE_WIFI_STATE", "修改 Wi-Fi 状态", "连接或断开 Wi-Fi 网络。", "normal"),
        p("CHANGE_WIFI_MULTICAST_STATE", "Wi-Fi 组播", "接收 Wi-Fi 组播数据包。", "normal"),
        p("BLUETOOTH", "蓝牙", "使用蓝牙进行连接与数据传输（Android 12 前）。", "normal"),
        p("BLUETOOTH_ADMIN", "蓝牙管理", "发现并配对蓝牙设备（Android 12 前）。", "normal"),
        p("BLUETOOTH_SCAN", "蓝牙扫描", "扫描附近的蓝牙设备（Android 12+）。", "dangerous"),
        p("BLUETOOTH_CONNECT", "蓝牙连接", "与已配对的蓝牙设备连接（Android 12+）。", "dangerous"),
        p("BLUETOOTH_ADVERTISE", "蓝牙广播", "向附近的蓝牙设备广播自身（Android 12+）。", "dangerous"),
        p("NFC", "NFC", "通过 NFC 读写标签或进行近场通信。", "normal"),
        p("TRANSMIT_IR", "红外发射", "使用设备的红外发射器。", "normal"),
        // —— 前台服务 / 后台 ——
        p("FOREGROUND_SERVICE", "前台服务", "启动带有常驻通知的前台服务。", "normal"),
        p("FOREGROUND_SERVICE_CAMERA", "前台服务（相机）", "在后台以相机类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_MICROPHONE", "前台服务（麦克风）", "在后台以麦克风类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_LOCATION", "前台服务（定位）", "在后台以定位类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_MEDIA_PROJECTION", "前台服务（录屏）", "以屏幕录制类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_CONNECTED_DEVICE", "前台服务（已连接设备）", "以连接的设备类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_DATA_SYNC", "前台服务（数据同步）", "以数据同步类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_MEDIA_PLAYBACK", "前台服务（媒体播放）", "以媒体播放类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_PHONE_CALL", "前台服务（通话）", "以电话通话类型运行前台服务（Android 14+）。", "normal"),
        p("FOREGROUND_SERVICE_SPECIAL_USE", "前台服务（特殊用途）", "以特殊用途类型运行前台服务（Android 14+）。", "normal"),
        p("RECEIVE_BOOT_COMPLETED", "开机自启", "接收系统开机完成广播。", "normal"),
        p("REORDER_TASKS", "任务重排", "调整任务在最近任务列表中的顺序。", "normal"),
        p("KILL_BACKGROUND_PROCESSES", "结束后台进程", "结束后台应用进程。", "normal"),
        p("BROADCAST_STICKY", "粘性广播", "发送粘性广播（已废弃）。", "normal"),
        // —— 特殊 / 系统 ——
        p("SYSTEM_ALERT_WINDOW", "悬浮窗", "在其他应用上层显示内容（需在系统设置中单独授权）。", "special"),
        p("REQUEST_INSTALL_PACKAGES", "安装未知应用", "请求安装应用安装包（需用户确认）。", "special"),
        p("REQUEST_DELETE_PACKAGES", "请求卸载", "请求卸载其他应用。", "normal"),
        p("DELETE_PACKAGES", "卸载应用", "直接删除已安装的应用包。", "signature"),
        p("QUERY_ALL_PACKAGES", "查询全部应用", "查看设备上已安装的全部应用列表。", "special"),
        p("PACKAGE_USAGE_STATS", "应用使用统计", "读取应用使用时长等统计信息（需在系统设置中授权）。", "special"),
        p("SCHEDULE_EXACT_ALARM", "精确闹钟", "设置精确到点的闹钟或提醒（Android 12+，需用户授权）。", "special"),
        p("USE_EXACT_ALARM", "精确闹钟（默认授予）", "使用精确闹钟能力（Android 13+，面向闹钟/日历类应用，安装即授予）。", "normal"),
        p("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", "忽略电池优化", "请求用户将应用加入电池优化白名单。", "normal"),
        p("EXPAND_STATUS_BAR", "展开状态栏", "展开或收起系统状态栏。", "normal"),
        p("FLASHLIGHT", "手电筒", "控制设备闪光灯。", "normal"),
        p("SET_WALLPAPER", "设置壁纸", "设置系统壁纸。", "normal"),
        p("WRITE_SETTINGS", "修改系统设置", "修改系统级设置项（需在系统设置中单独授权）。", "special"),
        p("READ_SYNC_SETTINGS", "读取同步设置", "读取账户同步相关设置。", "normal"),
        p("WRITE_SYNC_SETTINGS", "修改同步设置", "修改账户同步相关设置。", "normal"),
        p("READ_SYNC_STATS", "读取同步统计", "读取账户同步的统计信息。", "normal"),
        p("READ_CALENDAR", "读取日历", "读取日历事件。", "dangerous"),
        p("WRITE_CALENDAR", "写入日历", "添加或修改日历事件。", "dangerous"),
        p("READ_LOGS", "读取系统日志", "读取系统日志缓冲区（仅系统应用可用）。", "signature"),
        p("DUMP", "转储系统信息", "从系统服务获取 dumpsys 调试信息。", "signature"),
        // —— BIND_* 绑定类（通常为系统组件绑定，签名级） ——
        p("BIND_ACCESSIBILITY_SERVICE", "绑定无障碍服务", "使本应用的辅助功能服务可被系统绑定。", "signature"),
        p("BIND_DEVICE_ADMIN", "绑定设备管理器", "使本应用的设备管理组件可被系统绑定。", "signature"),
        p("BIND_NOTIFICATION_LISTENER_SERVICE", "绑定通知监听", "使本应用可接收系统通知列表。", "signature"),
        p("BIND_INPUT_METHOD", "绑定输入法", "使本应用的输入法服务可被系统绑定。", "signature"),
        p("BIND_VPN_SERVICE", "绑定 VPN 服务", "使本应用的 VPN 服务可被系统绑定。", "signature"),
        p("BIND_WALLPAPER", "绑定壁纸服务", "使本应用的动态壁纸服务可被系统绑定。", "signature"),
        p("BIND_AUTOFILL_SERVICE", "绑定自动填充服务", "使本应用的自动填充服务可被系统绑定。", "signature"),
    )

    private val byName: Map<String, PermissionInfo> = entries.associateBy { it.permission }

    /** 精确查找；不带包名前缀的短名自动补 `android.permission.` 后再查。未收录返回 null。 */
    fun find(permission: String): PermissionInfo? {
        val trimmed = permission.trim()
        if (trimmed.isEmpty()) return null
        return byName[trimmed] ?: if (!trimmed.contains('.')) byName["android.permission.$trimmed"] else null
    }

    val size: Int get() = entries.size
}
