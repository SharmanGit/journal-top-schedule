package ru.topacademy.journal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.topacademy.journal.domain.model.GamificationSummary
import ru.topacademy.journal.ui.theme.ActiveGreen
import ru.topacademy.journal.ui.theme.ActiveGreenBg
import ru.topacademy.journal.ui.theme.AmberPrimary
import ru.topacademy.journal.ui.theme.BlueAccent
import ru.topacademy.journal.ui.theme.BlueBg
import ru.topacademy.journal.ui.theme.CyanAccent
import ru.topacademy.journal.ui.theme.LocalJournalColors

@Composable
fun GamificationScreen(summary: GamificationSummary?) {
    val colors = LocalJournalColors.current
    if (summary == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Нет данных о рейтинге и достижениях", color = colors.textSecondary)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CurrencyCard(
                    label = "Топкойны",
                    value = summary.topCoins.toString(),
                    icon = { Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(20.dp)) },
                    accent = AmberPrimary,
                    modifier = Modifier.weight(1f)
                )
                CurrencyCard(
                    label = "Кристаллы",
                    value = summary.diamonds.toString(),
                    icon = { Icon(Icons.Rounded.Diamond, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp)) },
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BlueBg)
                    .border(1.dp, BlueAccent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Место в группе", color = colors.textSecondary, fontSize = 12.sp)
                        Text(
                            "${summary.rankInGroup} из ${summary.groupSize}",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text("${summary.totalPoints} баллов", color = BlueAccent, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Text(
                text = "Рейтинг группы",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(summary.leaderboard, key = { it.rank }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (entry.isCurrentUser) BlueBg else colors.card)
                    .border(
                        1.dp,
                        if (entry.isCurrentUser) BlueAccent else colors.border,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "#${entry.rank}",
                        color = if (entry.rank <= 3) AmberPrimary else colors.textMuted,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(34.dp)
                    )
                    Text(
                        text = entry.studentName + if (entry.isCurrentUser) " (вы)" else "",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = if (entry.isCurrentUser) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${entry.points}",
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        item {
            Text(
                text = "Достижения",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(summary.achievements, key = { it.id }) { ach ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card)
                    .border(1.dp, if (ach.unlocked) ActiveGreen.copy(alpha = 0.6f) else colors.border, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(ach.title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(ach.description, color = colors.textSecondary, fontSize = 12.sp)
                }
                MiniPill(
                    text = ach.progressText,
                    bg = if (ach.unlocked) ActiveGreenBg else Color(0x1F64748B),
                    fg = if (ach.unlocked) ActiveGreen else colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun CurrencyCard(
    label: String,
    value: String,
    icon: @Composable () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalJournalColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            icon()
            Text(label, color = colors.textSecondary, fontSize = 12.sp)
        }
        Text(value, color = accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}
