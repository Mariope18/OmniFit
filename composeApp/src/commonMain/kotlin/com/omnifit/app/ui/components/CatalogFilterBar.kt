package com.omnifit.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnifit.app.theme.LocalOmniFitTokens
import com.omnifit.shared.model.EquipmentType
import com.omnifit.shared.model.MuscleGroup
import com.omnifit.shared.model.MuscleSubGroup

private val FILTERABLE_EQUIPMENTS = listOf(
    EquipmentType.BILANCIERE,
    EquipmentType.MANUBRI,
    EquipmentType.MACCHINE,
    EquipmentType.CAVI,
    EquipmentType.CORPO_LIBERO,
    EquipmentType.KETTLEBELL,
    EquipmentType.ELASTICI
)

@Composable
fun CatalogFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedMuscle: MuscleGroup?,
    onSelectMuscle: (MuscleGroup?) -> Unit,
    selectedSubGroup: MuscleSubGroup?,
    onSelectSubGroup: (MuscleSubGroup?) -> Unit,
    selectedEquipment: EquipmentType?,
    onSelectEquipment: (EquipmentType?) -> Unit,
    resultCount: Int,
    modifier: Modifier = Modifier,
    availableEquipments: List<EquipmentType> = FILTERABLE_EQUIPMENTS
) {
    val t = LocalOmniFitTokens.current
    var equipMenuOpen by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = t.accent,
        unfocusedBorderColor = t.border,
        focusedTextColor = t.text,
        unfocusedTextColor = t.text,
        focusedContainerColor = t.surface2,
        unfocusedContainerColor = t.surface2,
        cursorColor = t.accent
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Search input + compact combinable Equipment dropdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Cerca esercizio...", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Pulisci ricerca",
                                tint = t.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null,
                shape = RoundedCornerShape(t.inputRadius),
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )

            Box {
                val equipActive = selectedEquipment != null
                Surface(
                    shape = RoundedCornerShape(t.inputRadius),
                    color = if (equipActive) t.accentSoft else t.surface2,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (equipActive) t.accent.copy(alpha = 0.7f) else t.border
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(t.inputRadius))
                        .clickable { equipMenuOpen = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = selectedEquipment?.label ?: "Attrezzo",
                            color = if (equipActive) t.accentSoftFg else t.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = "Filtra attrezzo",
                            tint = if (equipActive) t.accentSoftFg else t.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = equipMenuOpen,
                    onDismissRequest = { equipMenuOpen = false },
                    containerColor = t.surface
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Tutti gli attrezzi",
                                color = if (selectedEquipment == null) t.accent else t.text,
                                fontWeight = if (selectedEquipment == null) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            onSelectEquipment(null)
                            equipMenuOpen = false
                        }
                    )
                    availableEquipments.forEach { eq ->
                        val isSel = selectedEquipment == eq
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = eq.label,
                                    color = if (isSel) t.accent else t.text,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                onSelectEquipment(eq)
                                equipMenuOpen = false
                            }
                        )
                    }
                }
            }
        }

        // Row 2: Main muscle groups ("Tutti" + 8 groups)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CatalogChip(
                label = "Tutti",
                selected = selectedMuscle == null,
                onClick = {
                    onSelectMuscle(null)
                    onSelectSubGroup(null)
                }
            )
            MuscleGroup.entries.forEach { group ->
                CatalogChip(
                    label = group.label,
                    selected = selectedMuscle == group,
                    onClick = {
                        onSelectMuscle(group)
                        if (selectedSubGroup?.parent != group) {
                            onSelectSubGroup(null)
                        }
                    }
                )
            }
        }

        // Row 3: Dynamic secondary selector for Braccia (Bicipiti/Tricipiti) and Gambe (Quadricipiti/Femorali)
        val subGroups = selectedMuscle?.subGroups().orEmpty()
        if (subGroups.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CatalogSubChip(
                    label = "Tutti",
                    selected = selectedSubGroup == null,
                    onClick = { onSelectSubGroup(null) }
                )
                subGroups.forEach { sub ->
                    CatalogSubChip(
                        label = sub.label,
                        selected = selectedSubGroup == sub,
                        onClick = { onSelectSubGroup(sub) }
                    )
                }
            }
        }

        // Row 4: Discreet result count + clear filters shortcut
        val hasAnyFilter = searchQuery.isNotBlank() || selectedMuscle != null || selectedSubGroup != null || selectedEquipment != null
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (resultCount == 1) "1 esercizio" else "$resultCount esercizi",
                color = t.muted,
                fontSize = 11.sp
            )
            if (hasAnyFilter) {
                Text(
                    text = "Azzera filtri",
                    color = t.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        onSearchQueryChange("")
                        onSelectMuscle(null)
                        onSelectSubGroup(null)
                        onSelectEquipment(null)
                    }
                )
            }
        }
    }
}

@Composable
private fun CatalogChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) t.surface3 else t.surface2,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 1.dp,
            color = if (selected) t.text.copy(alpha = 0.85f) else t.border
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) t.text else t.muted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CatalogSubChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val t = LocalOmniFitTokens.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) t.accentSoft else t.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) t.accent.copy(alpha = 0.65f) else t.border
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) t.accentSoftFg else t.muted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
