package com.applens.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.applens.core.model.AppFilter
import com.applens.core.model.AppSorting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.applensDataStore: DataStore<Preferences> by preferencesDataStore(name = "applens_settings")

interface SettingsRepository {
    val themeMode: Flow<Int>
    suspend fun setThemeMode(mode: Int)
    val appFilter: Flow<AppFilter>
    suspend fun setAppFilter(filter: AppFilter)

    /** R2：排序键（0 名称 / 1 更新时间 / 2 大小）+ 升序标记。 */
    val sortKey: Flow<Int>
    val sortAscending: Flow<Boolean>
    suspend fun setSortKey(key: Int)
    suspend fun setSortAscending(ascending: Boolean)

    /** R7-A：全局「长文字滚动显示」开关（默认开）。 */
    val marqueeEnabled: Flow<Boolean>
    suspend fun setMarqueeEnabled(enabled: Boolean)

    /** 二次确认后永久隐藏「支持开发者」入口（默认 false；不提供恢复途径）。 */
    val supportHidden: Flow<Boolean>
    suspend fun setSupportHidden(hidden: Boolean)

    /** 1.2.6：实时运行日志开关，key=log_enabled，默认开启。 */
    val logEnabled: Flow<Boolean>
    suspend fun setLogEnabled(enabled: Boolean)
}

/** 主题模式（-1 跟随系统 / 0 日间 / 1 夜间）、筛选（0 全部 / 1 用户 / 2 系统 / 3 安装包）与排序偏好持久化。 */
class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {

    private object Keys {
        val THEME_MODE = intPreferencesKey("theme_mode")
        val APP_FILTER = intPreferencesKey("app_filter")
        val SORT_KEY = intPreferencesKey("sort_key")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val MARQUEE_ENABLED = booleanPreferencesKey("marquee_enabled")
        val SUPPORT_HIDDEN = booleanPreferencesKey("support_hidden")
        val LOG_ENABLED = booleanPreferencesKey("log_enabled")
    }

    private object LogMirror {
        const val PREFS_NAME = "applens_runtime"
        const val KEY_LOG_ENABLED = "log_enabled"
    }

    override val themeMode: Flow<Int> = context.applensDataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE] ?: -1
    }

    override suspend fun setThemeMode(mode: Int) {
        context.applensDataStore.edit { it[Keys.THEME_MODE] = mode.coerceIn(-1, 1) }
    }

    override val appFilter: Flow<AppFilter> = context.applensDataStore.data.map { prefs ->
        when (prefs[Keys.APP_FILTER] ?: 0) {
            1 -> AppFilter.USER
            2 -> AppFilter.SYSTEM
            3 -> AppFilter.ARCHIVE
            else -> AppFilter.ALL
        }
    }

    override suspend fun setAppFilter(filter: AppFilter) {
        context.applensDataStore.edit {
            it[Keys.APP_FILTER] = when (filter) {
                AppFilter.ALL -> 0
                AppFilter.USER -> 1
                AppFilter.SYSTEM -> 2
                AppFilter.ARCHIVE -> 3
            }
        }
    }

    override val sortKey: Flow<Int> = context.applensDataStore.data.map { prefs ->
        AppSorting.sanitizeKey(prefs[Keys.SORT_KEY] ?: AppSorting.KEY_NAME)
    }

    override val sortAscending: Flow<Boolean> = context.applensDataStore.data.map { prefs ->
        val key = AppSorting.sanitizeKey(prefs[Keys.SORT_KEY] ?: AppSorting.KEY_NAME)
        prefs[Keys.SORT_ASCENDING] ?: AppSorting.defaultAscending(key)
    }

    override suspend fun setSortKey(key: Int) {
        context.applensDataStore.edit { it[Keys.SORT_KEY] = AppSorting.sanitizeKey(key) }
    }

    override suspend fun setSortAscending(ascending: Boolean) {
        context.applensDataStore.edit { it[Keys.SORT_ASCENDING] = ascending }
    }

    override val marqueeEnabled: Flow<Boolean> = context.applensDataStore.data.map { prefs ->
        prefs[Keys.MARQUEE_ENABLED] ?: true
    }

    override suspend fun setMarqueeEnabled(enabled: Boolean) {
        context.applensDataStore.edit { it[Keys.MARQUEE_ENABLED] = enabled }
    }

    override val supportHidden: Flow<Boolean> = context.applensDataStore.data.map { prefs ->
        prefs[Keys.SUPPORT_HIDDEN] ?: false
    }

    override suspend fun setSupportHidden(hidden: Boolean) {
        context.applensDataStore.edit { it[Keys.SUPPORT_HIDDEN] = hidden }
    }

    override val logEnabled: Flow<Boolean> = context.applensDataStore.data.map { prefs ->
        prefs[Keys.LOG_ENABLED] ?: true
    }

    override suspend fun setLogEnabled(enabled: Boolean) {
        context.applensDataStore.edit { it[Keys.LOG_ENABLED] = enabled }
        // 同步镜像，供 Application 启动时同步读取（DataStore 为异步读取）
        context.getSharedPreferences(LogMirror.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(LogMirror.KEY_LOG_ENABLED, enabled).apply()
    }

    companion object {
        /** 启动时同步读取日志开关镜像，默认 true。 */
        fun readLogEnabledSync(context: Context): Boolean =
            context.getSharedPreferences(LogMirror.PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(LogMirror.KEY_LOG_ENABLED, true)
    }
}
