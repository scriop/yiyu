package com.yiyu.app.data

import java.text.Normalizer
import java.util.Locale

data class PlayerNicknameRule(val aliases: List<String>, val enKey: String, val cnKey: String)

private const val NICKNAME_RULE_RAW = """
老詹,詹皇,勒布朗,LBJ|lebronjames|勒布朗詹姆斯
萌神,小学生,库日天|stephencurry|斯蒂芬库里
死神,KD,阿杜,小帅|kevindurant|凯文杜兰特
登哥,大胡子,胡子登|jamesharden|詹姆斯哈登
字母哥,扬尼斯|antetokounmpo|阿德托昆博
约老师,五花肉,约胖子|nikolajokic|尼古拉约基奇
东子,七七,77,东77|lukadoncic|卢卡东契奇
SGA,鸭梨,压力山大|gilgeousalexander|吉尔杰斯亚历山大
獭兔,图图,懒兔|jaysontatum|杰森塔图姆
浓眉,浓眉哥,AD|anthonydavis|安东尼戴维斯
大帝,彼得大帝|joelembiid|乔尔恩比德
欧神仙,德鲁大叔|kyrieirving|凯里欧文
利指导,表哥,戴表|damianlillard|达米安利拉德
老炮,炮哥,CP3|chrispaul|克里斯保罗
威少,神龟,龟龟|russellwestbrook|拉塞尔威斯布鲁克
泡椒,乔大将军|paulgeorge|保罗乔治
小卡,卡哇伊,机器人|kawhileonard|科怀伦纳德
JB,硬汉吉米|jimmybutler|吉米巴特勒
华子,蚁人|anthonyedwards|安东尼爱德华兹
枪王,腰王|jamorant|贾莫兰特
胖虎,虎子|zionwilliamson|锡安威廉姆森
文班,斑马|wembanyama|文班亚马
哈利,魔法师|tyresehaliburton|泰瑞斯哈利伯顿
三球|lameloball|拉梅洛鲍尔
大头|jalenbrunson|杰伦布伦森
OG|ognunoby|阿奴诺比
米球|donovanmitchell|多诺万米切尔
吹杨,市长|traeyoung|特雷杨
汤神,佛祖,克莱|klaythompson|克莱汤普森
嘴哥|andrewiggins|安德鲁维金斯
追梦|draymondgreen|德雷蒙德格林
卢姥爷|kevonlooney|凯文卢尼
猪哥,假日哥|jrueholiday|朱霍勒迪
小白|derrickwhite|德里克怀特
波神,独角兽|kristapsporzingis|波尔津吉斯
热巴|bamadebayo|巴姆阿德巴约
水拉|dangelorussell|丹吉洛拉塞尔
八村|ruihachimura|八村塁
小李|austinreaves|奥斯汀里夫斯
范德彪|jarredvanderbilt|贾里德范德比尔特
阿赞|demarderozan|德玛尔德罗赞
庄神|andredrummond|安德烈德拉蒙德
卡皇,饼皇|clintcapela|克林特卡佩拉
海王|stevenadams|史蒂文亚当斯
狄龙|dillonbrooks|狄龙布鲁克斯
西帝|bensimmons|本西蒙斯
切特|chetholmgren|切特霍姆格伦
"""

val PLAYER_NICKNAME_RULES: List<PlayerNicknameRule> = NICKNAME_RULE_RAW
    .trim()
    .lines()
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .mapNotNull { line ->
        val parts = line.split('|')
        if (parts.size != 3) return@mapNotNull null
        val aliases = parts[0].split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (aliases.isEmpty()) null else PlayerNicknameRule(aliases, parts[1].trim(), parts[2].trim())
    }

object PlayerNicknameLogic {

    fun triggeredRules(query: String): List<PlayerNicknameRule> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val qCn = cnKey(q)
        return PLAYER_NICKNAME_RULES.filter { rule ->
            val exact = rule.aliases.any { it.equals(q, ignoreCase = true) }
            val cnMatch = qCn.length >= 2 && rule.aliases.any { alias ->
                if (!alias.any { ch -> ch in '\u4e00'..'\u9fff' }) return@any false
                val aCn = cnKey(alias)
                aCn.isNotEmpty() && ((aCn.contains(qCn) && qCn.length >= 2) || (qCn.contains(aCn) && aCn.length >= 2))
            }
            exact || cnMatch
        }
    }

    fun matchLabel(rule: PlayerNicknameRule, query: String): String =
        rule.aliases.firstOrNull { it.equals(query.trim(), ignoreCase = true) } ?: rule.aliases.first()

    fun matchesPlayer(rule: PlayerNicknameRule, nameEn: String, nameCn: String): Boolean {
        val en = enKey(nameEn)
        val cn = cnKey(nameCn)
        return (rule.enKey.isNotEmpty() && en.contains(rule.enKey)) ||
            (rule.cnKey.isNotEmpty() && cn.contains(rule.cnKey))
    }

    private fun cnKey(s: String): String =
        s.filter { it != '·' && it != '-' && !it.isWhitespace() }.lowercase(Locale.ROOT)

    private fun enKey(s: String): String {
        val nfd = Normalizer.normalize(s, Normalizer.Form.NFD)
        val sb = StringBuilder(nfd.length)
        for (ch in nfd) {
            if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
            if (ch.isLetterOrDigit()) sb.append(ch.lowercaseChar())
        }
        return sb.toString()
    }
}
