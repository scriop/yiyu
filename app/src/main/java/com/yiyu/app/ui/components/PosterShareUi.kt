package com.yiyu.app.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yiyu.app.poster.buildMatchShareText
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private tailrec fun findActivityContext(ctx: Context): Activity? = when (ctx) {
    is Activity -> ctx
    is ContextWrapper -> findActivityContext(ctx.baseContext)
    else -> null
}

// shortcut: Manifest declares FileProvider with android:resource instead of android.support.FILE_PROVIDER_PATHS meta-data; seed FileProvider's own sCache so getUriForFile and provider openFile both resolve without editing Manifest (remove once manifest meta-data is fixed).
private fun getPosterFileProviderUri(context: Context, file: File): android.net.Uri {
    val authority = "${context.packageName}.fileprovider"
    try {
        return FileProvider.getUriForFile(context, authority, file)
    } catch (_: IllegalArgumentException) {
        seedFileProviderStrategy(context.applicationContext, authority)
        return FileProvider.getUriForFile(context, authority, file)
    }
}

private fun seedFileProviderStrategy(appContext: Context, authority: String) {
    val rootDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return
    val fpCls = FileProvider::class.java
    val cacheField = fpCls.getDeclaredField("sCache").apply { isAccessible = true }
    @Suppress("UNCHECKED_CAST")
    val cache = cacheField.get(null) as java.util.HashMap<Any, Any>
    synchronized(cache) {
        if (cache.containsKey(authority)) return
        val strategyCls = Class.forName("androidx.core.content.FileProvider\$SimplePathStrategy")
        val ctor = strategyCls.getDeclaredConstructor(String::class.java).apply { isAccessible = true }
        val strategy = ctor.newInstance(authority)
        val addRoot = strategyCls.getDeclaredMethod("addRoot", String::class.java, File::class.java).apply { isAccessible = true }
        addRoot.invoke(strategy, "apk_downloads", rootDir)
        cache[authority] = strategy
    }
}

object PosterShareFiles {
    fun sanitizePosterFileName(raw: String): String {
        val mapped = buildString(raw.length) {
            for (c in raw) {
                append(if (c in "/\\:*?\"<>|" || c.isWhitespace()) '_' else c)
            }
        }.replace(Regex("_+"), "_")
            .trim { it == '_' }
            .take(60)
            .trim { it == '_' }
        return mapped.ifEmpty { "poster" }
    }

    suspend fun savePosterToAlbum(context: Context, bmp: Bitmap, nameHint: String): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "OneField_${sanitizePosterFileName(nameHint)}.png"
            if (Build.VERSION.SDK_INT >= 29) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/OneField")
                }
                val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = resolver.insert(collection, values)
                if (uri == null) {
                    null
                } else {
                    var ok = false
                    try {
                        val out = resolver.openOutputStream(uri, "w") ?: throw IOException("null output stream")
                        out.use { stream ->
                            if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                throw IOException("png compress failed")
                            }
                            stream.flush()
                        }
                        ok = true
                    } catch (_: Exception) {
                        ok = false
                    }
                    if (ok) {
                        "已保存到相册"
                    } else {
                        runCatching { resolver.delete(uri, null, null) }
                        null
                    }
                }
            } else {
                val base = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                val clean = sanitizePosterFileName(nameHint)
                val file = File(base, "OneField/OneField_${clean}.png")
                var ok = false
                try {
                    file.parentFile?.mkdirs()
                    file.outputStream().use { stream ->
                        if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            throw IOException("png compress failed")
                        }
                        stream.flush()
                    }
                    ok = true
                } catch (_: Exception) {
                    ok = false
                    runCatching { file.delete() }
                }
                if (ok) "已保存到应用图片目录" else null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun sharePosterImage(context: Context, bmp: Bitmap, title: String, nameHint: String): Boolean {
        val file = withContext(Dispatchers.IO) {
            try {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "share")
                if (!dir.exists()) dir.mkdirs()
                val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
                dir.listFiles()?.forEach { old ->
                    if (old.isFile && old.name.startsWith("poster_") && old.name.endsWith(".png") && old.lastModified() < cutoff) {
                        runCatching { old.delete() }
                    }
                }
                val f = File(dir, "poster_${sanitizePosterFileName(nameHint)}.png")
                f.outputStream().use { out ->
                    if (!bmp.compress(Bitmap.CompressFormat.PNG, 100, out)) throw IOException("png compress failed")
                    out.flush()
                }
                f
            } catch (_: Exception) {
                null
            }
        } ?: return false

        return withContext(Dispatchers.Main) {
            try {
                val uri = getPosterFileProviderUri(context, file)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri("poster", uri)
                    putExtra(Intent.EXTRA_TITLE, title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(send, title)
                val act = findActivityContext(context)
                if (act != null) {
                    act.startActivity(chooser)
                } else {
                    context.startActivity(chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                true
            } catch (e: Exception) {
                android.util.Log.w("PosterShare", "sharePosterImage startActivity failed", e)
                false
            }
        }
    }
}

@Composable
fun PosterPreviewDialog(
    title: String = "分享图片",
    bitmap: Bitmap?,
    loading: Boolean,
    error: Boolean,
    fileNameHint: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgBase)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp)) {
                    TopBarIconButton(
                        iconPath = AppIcons.Back,
                        contentDescription = "返回",
                        onClick = onDismiss,
                        backdrop = null,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    BasicText(
                        text = title,
                        modifier = Modifier.align(Alignment.Center),
                        style = TextStyle(
                            color = colors.text1,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Center,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                    )
                    Box(modifier = Modifier.align(Alignment.CenterEnd).size(44.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    when {
                        bitmap != null -> {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .widthIn(max = 340.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(1.dp, colors.edgeRing, RoundedCornerShape(20.dp)),
                            )
                            Spacer(Modifier.height(10.dp))
                            BasicText(
                                text = "${bitmap.width} × ${bitmap.height} px · PNG · 本地生成不上传",
                                style = TextStyle(
                                    color = colors.text3,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    textAlign = TextAlign.Center,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                            )
                        }
                        loading -> {
                            BasicText(
                                text = "正在生成分享图…",
                                style = TextStyle(
                                    color = colors.text2,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    textAlign = TextAlign.Center,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                            )
                        }
                        error || !loading -> {
                            BasicText(
                                text = if (error) "分享图生成失败" else "分享图生成未完成",
                                style = TextStyle(
                                    color = colors.text1,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    textAlign = TextAlign.Center,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onRetry,
                                    )
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = "点击重试",
                                    style = TextStyle(
                                        color = colors.accentText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 20.sp,
                                        textAlign = TextAlign.Center,
                                        letterSpacing = 0.sp,
                                        lineHeightStyle = LiquidLineHeightStyle,
                                    ),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidDialogButton(
                        text = "保存图片",
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val bmp = bitmap
                            if (bmp != null && !busy) {
                                busy = true
                                scope.launch {
                                    var savedMsg: String? = null
                                    try {
                                        savedMsg = PosterShareFiles.savePosterToAlbum(context, bmp, fileNameHint)
                                    } catch (ce: kotlinx.coroutines.CancellationException) {
                                        throw ce
                                    } catch (e: Exception) {
                                        savedMsg = null
                                    } finally {
                                        busy = false
                                    }
                                    if (savedMsg != null) {
                                        LiquidToastBus.show(savedMsg!!)
                                        onDismiss()
                                    } else {
                                        LiquidToastBus.show("保存失败，请稍后重试")
                                    }
                                }
                            }
                        },
                    )
                    LiquidDialogButton(
                        text = "分享图片",
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val bmp = bitmap
                            if (bmp != null && !busy) {
                                busy = true
                                scope.launch {
                                    var sharedOk = false
                                    try {
                                        sharedOk = PosterShareFiles.sharePosterImage(context, bmp, title, fileNameHint)
                                    } catch (ce: kotlinx.coroutines.CancellationException) {
                                        throw ce
                                    } catch (e: Exception) {
                                        sharedOk = false
                                    } finally {
                                        busy = false
                                    }
                                    if (sharedOk) {
                                        onDismiss()
                                    } else {
                                        LiquidToastBus.show("未找到可分享的应用")
                                    }
                                }
                            }
                        },
                    )
                }
            }
            LiquidToastHost(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun MatchShareActionSheet(
    homeName: String,
    awayName: String,
    startTimeMs: Long,
    leagueLabel: String,
    onGenerate: () -> Unit,
    onDismiss: () -> Unit,
    onPlayerPoster: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val clipboard = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismiss() },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
                    .fillMaxWidth(),
            ) {
                LiquidDialogPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(if (colors.isDark) Color(0xFF636366) else Color(0xFFC7C7CC)),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp)) {
                            BasicText(
                                text = "分享本场比赛",
                                style = TextStyle(
                                    color = colors.text1,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 22.sp,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(10.dp))
                            BasicText(
                                text = "$homeName vs $awayName · ${formatFullDateTime(startTimeMs)}",
                                style = TextStyle(
                                    color = colors.text2,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    lineHeight = 22.sp,
                                    letterSpacing = 0.sp,
                                    lineHeightStyle = LiquidLineHeightStyle,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidDialogButton(
                                text = "生成比分分享图",
                                primary = true,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onDismiss()
                                    onGenerate()
                                },
                            )
                            LiquidDialogButton(
                                text = "球员数据海报",
                                primary = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onDismiss()
                                    onPlayerPoster()
                                },
                            )
                            LiquidDialogButton(
                                text = "复制文字赛程信息",
                                primary = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val text = buildMatchShareText(leagueLabel, homeName, awayName, startTimeMs)
                                    clipboard.setText(AnnotatedString(text))
                                    onDismiss()
                                    LiquidToastBus.show("已复制赛程信息")
                                },
                            )
                            LiquidDialogButton(
                                text = "取消",
                                primary = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onDismiss,
                            )
                        }
                    }
                }
            }
        }
    }
}
