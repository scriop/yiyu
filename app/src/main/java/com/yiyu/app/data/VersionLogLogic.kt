package com.yiyu.app.data

data class AppVersionLogEntry(
    val version: String,
    val date: String,
    val groups: List<Pair<String, List<String>>>,
    val level: String = "recommended",
    val headline: String = "",
)

private fun parseVersionParts(raw: String): Pair<List<Int>, Int?> {
    val s = raw.trim().substringAfterLast('/').removePrefix("v").removePrefix("V")
    val betaIdx = s.indexOf("-beta.")
    val baseStr = if (betaIdx >= 0) s.substring(0, betaIdx) else s.substringBefore('-')
    val betaNum = if (betaIdx >= 0) s.substring(betaIdx + 6).substringBefore('-').toIntOrNull() ?: 0 else null
    val nums = baseStr.split('.').map { it.toIntOrNull() ?: 0 }
    return nums to betaNum
}



fun compareReleaseVersion(a: String, b: String): Int {
    val (na, ba) = parseVersionParts(a)
    val (nb, bb) = parseVersionParts(b)
    val n = maxOf(na.size, nb.size)
    for (i in 0 until n) {
        val x = na.getOrElse(i) { 0 }
        val y = nb.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    if (ba == null && bb != null) return 1
    if (ba != null && bb == null) return -1
    if (ba != null && bb != null && ba != bb) return ba.compareTo(bb)
    return 0
}

fun resolveCurrentLogEntry(
    logs: List<AppVersionLogEntry>,
    currentVersionName: String,
): Pair<AppVersionLogEntry, Boolean>? {
    val clean = currentVersionName.trim().removePrefix("v").removePrefix("V")
    val base = clean.substringBefore('-')
    logs.firstOrNull { it.version == clean }?.let { return it to true }
    logs.firstOrNull { it.version == base }?.let { return it to true }
    val fallback = logs
        .filter { compareReleaseVersion(it.version, base) <= 0 }
        .maxWithOrNull(Comparator { a, b -> compareReleaseVersion(a.version, b.version) })
    return fallback?.let { it to false }
}

val BUILT_IN_VERSION_LOGS: List<AppVersionLogEntry> = listOf(
    AppVersionLogEntry(
        version = "1.1.4",
        date = "2027-01-01",
        groups = listOf(
            "新增" to listOf(
                "数据页 NBA 新增「球员榜 / 球队榜」切换，球队榜提供 12 列场均数据宽表并支持点表头排序",
                "「交易与流言」新增交易截止倒计时条与球队快切胶囊，单选球队可查看动态汇总并生成汇总海报",
                "主壳新增断网离线轻提示胶囊，在有本地缓存的页面断网时显示缓存时间并支持一键重试",
            ),
            "优化" to listOf(
                "球队详情「薪资」页改用 SalarySwish 台账并与交易模拟共用缓存与更新频率，补全死钱、一土二土空间、硬帽、TPE 与剩余年限及选项标签",
                "首页「关注」频道三类卡片与普通频道顶部关注赛程小卡支持一镜到底展开与收回",
                "「关于 → 数据来源」同步更新球队薪资台账共用说明与球员个人页合同明细范围",
            ),
            "修复" to listOf(
                "修复快速连续收藏或取消收藏帖子时本地缓存重复整块写盘造成的卡顿与延迟",
                "修复快速连点球员卡片可能重复压入两层球员详情的问题",
            ),
        ),
        level = "recommended",
        headline = "薪资台账对齐交易模拟，新增球队榜与交易汇总海报",
    ),
    AppVersionLogEntry(
        version = "1.1.3",
        date = "2027-01-01",
        groups = listOf(
            "新增" to listOf(
                "胜率曲线新增转折点标记与快捷回放胶囊，比分分享海报同步加入本场转折点模块",
                "首页顶栏频道支持开启「关注」频道，聚合关注球队赛程、关注球员动态与关注球队官方资讯",
                "「我的收藏」支持本地关键词搜索、按板块筛选与点亮数排序",
                "交易与流言新增「交易模拟」：读取真实球队薪资台账，校验薪资匹配、硬帽与选秀权规则并生成方案海报",
                "「提醒」页新增 Shams 爆料提醒开关与免打扰时段设置，免打扰期间爆料自动汇总补发",
                "球队详情赛程页新增「未来赛程强度」卡，展示对手胜率、主客场与背靠背安排",
            ),
            "优化" to listOf(
                "更新弹窗与「当前版本日志」展示更新级别胶囊与一句话亮点，便于判断是否升级",
                "下拉菜单统一展开收起动画与勾选样式，交易模拟规则明细支持原地展开收起",
                "交易模拟默认不预选球队，选秀权筹码完整显示年份、轮次与数量",
            ),
            "修复" to listOf(
                "修复开启「关注」频道后冷启动可能闪退的问题",
                "修复部分首轮选秀权名称残留英文词汇的问题",
                "修复交易模拟已生成海报但未弹出预览窗口的问题",
                "修复球员数据页资料未加载完成时偶发显示空态且重试不生效的问题",
            ),
        ),
        level = "major",
        headline = "交易模拟与胜率转折点上线，新增爆料提醒",
    ),
    AppVersionLogEntry(
        version = "1.1.2",
        date = "2027-01-01",
        groups = listOf(
            "新增" to listOf(
                "新增球员外号搜索直达（如浓眉、萌神、死神、小卡等），搜索结果副标标注对应外号",
                "「我的」新增「本地备份与恢复」，支持将关注、收藏与偏好导出为本地文件并合并去重或完全覆盖恢复",
                "支持长按桌面图标快捷进入比赛赛程、搜索球员、交易流言与伤病速览",
                "数据页 NBA 球队排名支持全联盟、东西部与赛区视图切换，并可查看近 10 个赛季常规赛排名",
            ),
            "优化" to listOf(
                "数据页 NBA 球队排名扩充为 13 列横滑宽表，新增赛区内、联盟内战绩与走势列",
                "球员头像加载中、失败或无图片地址时统一展示本地默认头像",
            ),
            "修复" to listOf(
                "修复桌面快捷方式先显示默认首页再跳转的问题，冷启动与后台唤醒均可直接落到目标页面或比赛页",
            ),
        ),
        level = "recommended",
        headline = "外号搜索直达、本地备份恢复与桌面快捷方式",
    ),
    AppVersionLogEntry(
        version = "1.1.1",
        date = "2026-12-31",
        groups = listOf(
            "新增" to listOf(
                "NBA 球队详情新增「资讯」页签，聚合官方篮球资讯，支持最新与热门排序及分页加载",
                "关于页新增「当前版本日志」，支持查看当前版本与全部历史版本离线日志",
                "新增「数据清理中心」（位于「我的」页），白名单清理图片与网络缓存，谨慎项需二次确认且不触碰收藏与个人设置",
                "全局搜索新增本地搜索历史，支持点击立即搜索、单条删除与一键清空，记录仅保存在本机",
                "数据页球队排名扩充为 10 列横滑宽表，新增近 10 场、主客场、场均得失分与净胜分列",
            ),
            "优化" to listOf(
                "队史页接入虎扑球队资料展示常规赛与季后赛数据王，补全 30 队退役球衣离线名单并合并最新冠军与 NBA 杯记录",
                "图片缓存升级为本地 30 天持久化与 128MB 磁盘缓存，球员详情支持本地缓存首帧秒开",
                "海报队徽与头像并发预载并多轮补拉，出图前头像队徽更齐全",
                "完赛比分提醒优先使用系统精确闹钟，打开 App、回到前台或进提醒页会立即补查已到预计时间的提醒",
                "数据清理中心入口移至「我的」页并支持一镜到底，两组默认不勾选且按钮实时显示所选大小",
            ),
            "修复" to listOf(
                "修复数据页球队排名横滑到头或从队名列滑动时误切换到其他主页的问题",
            ),
        ),
        level = "recommended",
        headline = "球队官方资讯页、版本日志与数据清理中心",
    ),
    AppVersionLogEntry(
        version = "1.1.0",
        date = "2026-12-30",
        groups = listOf(
            "新增" to listOf(
                "季后赛模拟对阵页（含附加赛待定位、点队进详情与带队徽海报）",
                "球员数据榜扩至 10 项指标",
                "球员榜 Top 10 海报",
            ),
            "优化" to listOf(
                "球员榜指标改单行横滑胶囊且点击不改滚动位置",
                "比赛与帖子顶栏分享在左、四处入口图标统一",
                "海报保存或拉起分享后自动关预览返回上一页",
            ),
            "修复" to listOf(
                "帖子海报保留段落换行、标题正文放全且高度自适应",
            ),
        ),
        level = "recommended",
        headline = "季后赛模拟对阵、球员 PK 与 10 指标球员榜",
    ),
    AppVersionLogEntry(
        version = "1.0.10",
        date = "2026-12-30",
        groups = listOf(
            "新增" to listOf(
                "球员对比与海报（场均/热图/薪资可切赛季阶段）",
                "伤病速览与专区快捷入口 NBA 置顶",
                "标题屏蔽词与阅读位置记忆",
            ),
            "优化" to listOf(
                "Shams 确认交易与官方合并",
                "按需翻译与比分牌滑轨解耦",
            ),
            "修复" to listOf(
                "完赛首查提前约 2 小时、每 5 分钟复查并固定首查时间显示",
            ),
        ),
        level = "recommended",
        headline = "球员对比海报、伤病速览与标题屏蔽词",
    ),
    AppVersionLogEntry(
        version = "1.0.9",
        date = "2026-12-29",
        groups = listOf(
            "新增" to listOf(
                "球员五页签与基础进阶/生涯极值数据",
                "赛季逐场页",
                "交易与球员球队新款海报",
            ),
            "优化" to listOf(
                "热图合同按需加载",
                "30 队中文名词库补全",
            ),
            "修复" to listOf(
                "历史比赛误显现队、串筛选与换队逐场归属",
            ),
        ),
        level = "recommended",
        headline = "球员详情五页签、生涯极值与赛季逐场页",
    ),
    AppVersionLogEntry(
        version = "1.0.8",
        date = "2026-12-29",
        groups = listOf(
            "新增" to listOf(
                "交易与流言聚合、翻译与通知",
                "球员 14 区热图与薪水荣誉",
                "球队六页签",
            ),
            "优化" to listOf(
                "球队数据薪资队史排版统一",
            ),
            "修复" to listOf(
                "球队赛程回今天、季后赛空态与筹码叠字空白",
            ),
        ),
        level = "major",
        headline = "交易与流言聚合上线，新增 14 区热图与球队六页签",
    ),
    AppVersionLogEntry(
        version = "1.0.7",
        date = "2026-12-29",
        groups = listOf(
            "新增" to listOf(
                "完赛提醒与比分通知",
                "关注高亮、亮评排序、收藏与视频全屏",
                "投篮分布与统一联赛显示",
            ),
            "优化" to listOf(
                "我的页独立圆角卡一镜到底",
            ),
            "修复" to listOf(
                "联赛显示同步比赛页",
            ),
        ),
        level = "recommended",
        headline = "完赛比分提醒、帖子收藏与亮评排序",
    ),
    AppVersionLogEntry(
        version = "1.0.6",
        date = "2026-12-28",
        groups = listOf(
            "新增" to listOf(
                "热区本赛季/近 10 场",
                "搜索直达球队球员",
                "文字直播按节自动更新",
                "比赛卡排名战绩",
            ),
            "优化" to listOf(
                "比分胜负置灰同步海报、神帖图宽与骨架对齐",
            ),
            "修复" to listOf(
                "未开赛文字直播误报与日期栏卡顿",
            ),
        ),
        level = "major",
        headline = "文字直播自动跟新与球队球员搜索直达，修复卡顿误报",
    ),
)
