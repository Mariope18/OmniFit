package com.omnifit.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.platform.RestTimerState
import com.omnifit.app.theme.LocalOmniFitTokens

@Composable
fun FloatingRestTimerBar(
    state: RestTimerState,
    onMinus15: () -> Unit,
    onPlus15: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(t.cardRadius),
        color = t.surface,
        border = BorderStroke(1.5.dp, t.accent),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(t.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = t.accentFg, modifier = Modifier.size(18.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = fmtClock(state.remainingSec),
                        color = t.text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("Recupero", color = t.muted, fontSize = 11.sp)
                }
                Text(
                    text = state.exerciseName,
                    color = t.muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TimerMiniButton(label = "-15", primary = false, onClick = onMinus15)
            TimerMiniButton(label = "+15", primary = false, onClick = onPlus15)
            TimerMiniButton(label = "Salta", primary = true, onClick = onSkip)
        }
    }
}

@Composable
private fun TimerMiniButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(t.buttonRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(t.buttonRadius),
        color = if (primary) t.accent else t.surface2,
        border = if (primary) null else BorderStroke(1.dp, t.border)
    ) {
        Text(
            text = label,
            color = if (primary) t.accentFg else t.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
