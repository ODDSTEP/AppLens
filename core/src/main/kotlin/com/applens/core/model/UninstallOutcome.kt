package com.applens.core.model

/**
 * 卸载结果三态（REQ-004）：不依赖系统返回码单一来源，以「卸载后包存在性复核」为最终判据。
 */
sealed interface UninstallOutcome {
    /** 复核确认包已不存在。 */
    data object Confirmed : UninstallOutcome
    /** 复核确认包仍在 + 用户在系统界面取消。 */
    data object Cancelled : UninstallOutcome
    /** 未卸载（含具体原因，与 strings.xml 的 uninstall_failed_* 文案一一对应）。 */
    data class Failed(val reason: String) : UninstallOutcome
}

/**
 * 失败原因常量：与 app/src/main/res/values/strings.xml 的 uninstall_failed_* 中文值逐字一致。
 * 双源一致性由 UninstallOutcomeTest 断言（防漂移）。
 */
object UninstallReasons {
    const val NOT_FOUND = "应用不存在或已卸载"
    const val SYSTEM_DENIED = "系统拒绝卸载：目标为系统应用或被设备管理策略限制"
    const val UNKNOWN = "卸载未完成，原因未知"
}

/**
 * 结果判定（REQ-004）：存在性 > 返回码。
 * 部分 ROM 在用户取消时也回 RESULT_OK，因此返回码只用于区分「取消」与「未知失败」，
 * 成功与否一律以包存在性复核为准。
 *
 * @param resultCode ActivityResult.resultCode 原值（RESULT_OK=-1 / RESULT_CANCELED=0 / 其他）
 * @param packageStillExists 卸载后 getPackageInfo 复核结果；true 表示包仍在设备上
 * @param selfUninstall 卸载 AppLens 自身（进程被系统结束收不到回调，理论不可达，防御分支）
 */
fun resolveUninstallOutcome(
    resultCode: Int,
    packageStillExists: Boolean,
    selfUninstall: Boolean = false,
): UninstallOutcome {
    // 自卸载防御分支：进程被杀属预期，不判失败（REQ-006）
    if (selfUninstall) return UninstallOutcome.Confirmed
    return when {
        !packageStillExists -> UninstallOutcome.Confirmed
        resultCode == RESULT_OK -> UninstallOutcome.Failed(UninstallReasons.SYSTEM_DENIED)
        resultCode == RESULT_CANCELED -> UninstallOutcome.Cancelled
        else -> UninstallOutcome.Failed(UninstallReasons.UNKNOWN)
    }
}

/** android.app.Activity.RESULT_OK（:core 纯 JVM 不能引 Android 常量，此处原值对齐）。 */
const val ACTIVITY_RESULT_OK: Int = -1

/** android.app.Activity.RESULT_CANCELED 原值。 */
const val ACTIVITY_RESULT_CANCELED: Int = 0

private const val RESULT_OK = ACTIVITY_RESULT_OK
private const val RESULT_CANCELED = ACTIVITY_RESULT_CANCELED
