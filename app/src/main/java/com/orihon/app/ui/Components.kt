package com.orihon.app.ui

import com.orihon.app.BuildConfig

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.orihon.app.data.FoldContent
import com.orihon.app.data.OrihonRepository
import com.orihon.app.platform.openSubject
import com.orihon.app.platform.WallpaperRenderer
import com.orihon.app.platform.WallpaperScene
import com.orihon.app.platform.WallpaperSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .72f))
}

@Composable
fun PageHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Eyebrow(subtitle)
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.width(36.dp).height(3.dp).background(Shu))
    }
}

@Composable
fun PaperPreview(scene: WallpaperScene, now: ZonedDateTime, modifier: Modifier = Modifier,
                 surface: WallpaperSurface = WallpaperSurface.PREVIEW,
                 accessible: Boolean = true, animateLastCrease: Boolean = false) {
    val context = LocalContext.current
    val inspecting = LocalInspectionMode.current
    val inspectionBitmap = if (inspecting) remember(scene, now.toEpochSecond() / 60, surface) {
        WallpaperRenderer(context).use { it.renderBitmap(720, 1120, scene, now, surface) }
    } else null
    val bitmap by produceState<Bitmap?>(null, scene, now.toEpochSecond() / 60, surface) {
        if (!inspecting) value = withContext(Dispatchers.Default) {
            WallpaperRenderer(context).use { it.renderBitmap(720, 1120, scene, now, surface) }
        }
    }
    val description = listOf(scene.name, scene.fieldNote).filter { it.isNotBlank() }.joinToString(". ")
    Box(modifier.clip(RoundedCornerShape(4.dp)).background(if (scene.dark) Sumi else Kozo)
        .clearAndSetSemantics { if (accessible) contentDescription = description }) {
        (inspectionBitmap ?: bitmap)?.let { LastCreaseImage(it, animateLastCrease && !inspecting) }
    }
}

/** One closing paper plane, never a looping wallpaper animation. System motion-off is immediate. */
@Composable
private fun LastCreaseImage(bitmap: Bitmap, animate: Boolean) {
    var completed by rememberSaveable { mutableStateOf(!animate || !ValueAnimator.areAnimatorsEnabled()) }
    val progress = remember { Animatable(if (completed) 1f else 0f) }
    LaunchedEffect(bitmap) {
        if (!completed) {
            if (ValueAnimator.areAnimatorsEnabled()) progress.animateTo(1f, tween(1000)) else progress.snapTo(1f)
            completed = true
        }
    }
    if (completed) {
        Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    } else {
        val left = remember { GenericShape { size, _ ->
            moveTo(0f, 0f); lineTo(size.width / 2, 0f); lineTo(size.width / 2, size.height); lineTo(0f, size.height); close()
        } }
        val right = remember { GenericShape { size, _ ->
            moveTo(size.width / 2, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(size.width / 2, size.height); close()
        } }
        Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize().clip(left), contentScale = ContentScale.Fit)
        Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize().graphicsLayer {
            shape = right; clip = true
            transformOrigin = TransformOrigin(.5f, .5f)
            rotationY = -160f * (1f - progress.value)
            cameraDistance = 16f * density
        }, contentScale = ContentScale.Fit)
    }
}

fun FoldContent.accessibilityLabel(): String = listOf(displayName, note).filter { it.isNotBlank() }.joinToString(". ")

@Composable
fun FoldThumbnail(entry: FoldContent?, modifier: Modifier = Modifier, accessible: Boolean = true) {
    val context = LocalContext.current
    val inspecting = LocalInspectionMode.current
    val path = entry?.takeIf { it.artAvailable }?.assetPath()
    val inspectionBitmap = if (inspecting) remember(path) { path?.let {
        openSubject(context.assets.open(it), BuildConfig.ART_KEY).use { input -> BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = 4 }) }
    } } else null
    val bitmap by produceState<Bitmap?>(null, path) {
        value = path?.let {
            withContext(Dispatchers.IO) { runCatching {
                openSubject(context.assets.open(it), BuildConfig.ART_KEY).use { input -> BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = 4 }) }
            }.getOrNull() }
        }
    }
    Box(modifier.background(if (BuildConfig.PAPER_VARIANT == "dark") Sumi else Kozo).clearAndSetSemantics {
        if (accessible && entry != null) contentDescription = entry.accessibilityLabel()
    }) {
        (inspectionBitmap ?: bitmap)?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
    }
}

@Composable
fun SettingSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Eyebrow(title)
        content()
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .35f))
    }
}

@Composable
fun ChoiceRow(choices: List<String>, selected: Int, onSelect: (Int) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEachIndexed { i, text ->
            FilterChip(selected = i == selected, onClick = { onSelect(i) }, label = { Text(text) }, enabled = enabled)
        }
    }
}

@Composable
fun SwitchRow(title: String, detail: String? = null, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
