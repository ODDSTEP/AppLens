package com.applens.core.error

/** 统一错误模型；UI 只展示 [userMessage]，禁止暴露堆栈。 */
sealed class AppError(val userMessage: String) : RuntimeException(userMessage) {

    class DataRead(reason: String = "应用信息读取失败") : AppError(reason)

    class SignatureRead(reason: String = "签名信息读取失败") : AppError(reason)

    class ImageDecode(reason: String = "图标提取失败") : AppError(reason)

    class EncodeFailed(reason: String = "编码失败") : AppError(reason)

    class ExportDenied(reason: String = "未获得存储写入权限，未写入任何文件") : AppError(reason)

    class Cancelled : AppError("操作已取消")

    class OutOfMemory : AppError("图片过大，请重试或降低增强强度")

    companion object {
        const val OOM_MESSAGE = "图片过大，请重试或降低增强强度"
        const val SVG_TIMEOUT_MESSAGE = "SVG 描摹超时，请降低色彩数或细节"
    }
}
