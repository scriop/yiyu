package com.yiyu.app.data

object ThreadReplySortLogic {
    fun displayReplies(
        replies: List<ReplyItem>,
        onlyStarter: Boolean,
        starterName: String,
        hotSort: Boolean,
    ): List<ReplyItem> {
        val filtered = if (onlyStarter) {
            replies.filter { it.quotePid.isBlank() && (it.isStarter || (starterName.isNotBlank() && it.authorName == starterName)) }
        } else {
            replies
        }
        val distinct = filtered.distinctBy { it.pid }
        if (!hotSort) return distinct
        return distinct.sortedWith(
            compareByDescending<ReplyItem> { it.lights }
                .thenBy { if (it.replyNum > 0) it.replyNum else Int.MAX_VALUE }
                .thenBy { it.pid },
        )
    }
}

fun displayReplies(
    replies: List<ReplyItem>,
    onlyStarter: Boolean,
    starterName: String,
    hotSort: Boolean,
): List<ReplyItem> = ThreadReplySortLogic.displayReplies(replies, onlyStarter, starterName, hotSort)
