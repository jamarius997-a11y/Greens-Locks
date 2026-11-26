package com.greenslocks.iptv

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

/** Small panel in the corner of the player with live numbers, so "why is it choppy?" has an answer on screen. */
@Composable
fun BoxScope.StatsOverlay(player: ExoPlayer, visible: Boolean) {
    if (!visible) return
    val ctx = LocalContext.current
    var lines by remember { mutableStateOf(listOf("Collecting…")) }
    LaunchedEffect(player) {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        var lastDropped = Diag.dropped
        while (true) {
            val v = player.videoFormat
            val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            val droppedNow = Diag.dropped
            val dropRate = droppedNow - lastDropped
            lastDropped = droppedNow
            val live = player.currentLiveOffset
            lines = listOfNotNull(
                streamBadge(player).ifEmpty { "no video yet" },
                if (v != null && v.width > 0) "${v.width}×${v.height}" + (if (v.bitrate > 0) "  ·  %.1f Mbps".format(v.bitrate / 1_000_000f) else "") else null,
                "Buffer %.1fs".format(player.totalBufferedDuration / 1000.0) +
                    (if (live != C.TIME_UNSET) "  ·  %.1fs behind live".format(live / 1000.0) else ""),
                "Dropped $droppedNow total  ·  $dropRate in the last second",
                "Stalls ${Diag.stalls}  ·  reconnects ${Diag.reconnects}",
                "Free memory ${mem.availMem shr 20} MB" + (if (mem.lowMemory) "  ·  LOW" else ""),
            )
            delay(1000)
        }
    }
    Column(
        Modifier.align(Alignment.TopStart).padding(24.dp)
            .clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Palette.text) }
    }
}
