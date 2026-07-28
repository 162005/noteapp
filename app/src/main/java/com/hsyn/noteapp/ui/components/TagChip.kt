package com.hsyn.noteapp.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import com.hsyn.noteapp.data.local.TagEntity
import com.hsyn.noteapp.ui.theme.TagColors

/**
 * Secilebilir etiket cipi.
 *
 * Hem liste ekranindaki filtre satirinda hem de not duzenleme ekranindaki
 * etiket secicide ayni bilesen kullaniliyor; boylece etiketler uygulamanin
 * her yerinde ayni renkte ve ayni bicimde gorunuyor.
 */
@Composable
fun SelectableTagChip(
    tag: TagEntity,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(tag.name) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TagColors.container(tag.colorIndex),
            selectedLabelColor = TagColors.content(tag.colorIndex),
        ),
    )
}

/** Sadece gosterim amacli, tiklanamayan kucuk etiket rozeti (not kartlarinda). */
@Composable
fun TagBadge(
    tag: TagEntity,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = TagColors.container(tag.colorIndex),
        contentColor = TagColors.content(tag.colorIndex),
        shape = MaterialTheme.shapes.small,
        modifier = modifier,
    ) {
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(PaddingValues(horizontal = 8.dp, vertical = 3.dp)),
        )
    }
}
