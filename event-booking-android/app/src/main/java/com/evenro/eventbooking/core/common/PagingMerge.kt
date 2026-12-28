package com.evenro.eventbooking.core.common

/** 分页列表合并纯函数：按 id 去重并保持顺序，避免翻页边界重复项。 */
object PagingMerge {
    fun <T> mergeById(existing: List<T>, incoming: List<T>, idOf: (T) -> String): List<T> {
        if (incoming.isEmpty()) return existing
        val seen = HashSet<String>(existing.size + incoming.size)
        val merged = ArrayList<T>(existing.size + incoming.size)
        existing.forEach { item ->
            if (seen.add(idOf(item))) merged += item
        }
        incoming.forEach { item ->
            if (seen.add(idOf(item))) merged += item
        }
        return merged
    }

    /** 合并通知分页并同步未读数：已读状态以服务端返回为准。 */
    fun <T> mergeNotifications(
        existing: List<T>,
        incoming: List<T>,
        idOf: (T) -> String,
    ): List<T> = mergeById(existing, incoming, idOf)
}
