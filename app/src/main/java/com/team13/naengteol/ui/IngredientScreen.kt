package com.team13.naengteol.ui

// 담당: 심여진 (2번) — 재료 선택 화면
// 재료 직접 추가·삭제, 선택 저장: 윤정민 (1번)

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.team13.naengteol.data.ALL_INGREDIENTS
import com.team13.naengteol.data.IngredientStore
import com.team13.naengteol.data.emojiOf
import com.team13.naengteol.ui.components.PillButton
import com.team13.naengteol.ui.components.YellowHeader

// 직접 추가할 수 있는 재료 이름 최대 길이
private const val MAX_NAME_LENGTH = 15

@Composable
fun IngredientScreen(
    initial: Set<String> = emptySet(),
    onRecommend: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    var selected by rememberSaveable(initial) { mutableStateOf(ArrayList(initial)) }
    var query by rememberSaveable { mutableStateOf("") }
    var customIngredients by remember { mutableStateOf(IngredientStore.loadCustom(context)) }

    // 기본 재료 + 직접 추가한 재료
    val allIngredients = (ALL_INGREDIENTS + customIngredients).distinct()
    val trimmedQuery = query.trim()
    val visibleIngredients = allIngredients.filter { it.contains(trimmedQuery, ignoreCase = true) }
    // 검색한 이름이 목록에 없으면 바로 추가할 수 있게
    val canAdd = trimmedQuery.isNotEmpty() &&
        trimmedQuery.length <= MAX_NAME_LENGTH &&
        trimmedQuery !in allIngredients

    // 선택이 바뀔 때마다 저장 (앱을 껐다 켜도 그대로 남게)
    LaunchedEffect(selected) {
        IngredientStore.saveSelected(context, selected.toSet())
    }

    fun addCustom(name: String) {
        customIngredients = customIngredients + name
        IngredientStore.saveCustom(context, customIngredients)
        selected = ArrayList(selected + name)
        query = ""
    }

    fun removeCustom(name: String) {
        customIngredients = customIngredients - name
        IngredientStore.saveCustom(context, customIngredients)
        selected = ArrayList(selected - name)
    }

    val colors = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxSize().background(colors.background).imePadding()
    ) {
        YellowHeader(
            title = "냉장고에 뭐가 있나요?",
            trailing = {
                Text("냉털", color = colors.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
            }
        ) {
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("재료 검색 · 없는 재료는 바로 추가") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerLowest,
                    unfocusedContainerColor = colors.surfaceContainerLowest,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface,
                    focusedLabelColor = colors.onSurface,
                    unfocusedLabelColor = colors.onSurface,
                    cursorColor = colors.onSurface,
                    focusedIndicatorColor = colors.surfaceContainerLowest,
                    unfocusedIndicatorColor = colors.surfaceContainerLowest
                )
            )
        }

        if (visibleIngredients.isEmpty() && !canAdd) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (trimmedQuery.length > MAX_NAME_LENGTH) "재료 이름은 ${MAX_NAME_LENGTH}자까지 입력할 수 있어요"
                    else "검색 결과가 없어요",
                    color = colors.onBackground
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (canAdd) {
                    item(key = "__add_ingredient__", span = { GridItemSpan(maxLineSpan) }) {
                        AddIngredientCard(trimmedQuery) { addCustom(trimmedQuery) }
                    }
                }
                items(visibleIngredients, key = { it }) { name ->
                    IngredientCard(
                        name = name,
                        selected = name in selected,
                        onRemove = if (name in customIngredients) {
                            { removeCustom(name) }
                        } else null
                    ) { checked ->
                        selected = ArrayList(if (checked) selected + name else selected - name)
                    }
                }
            }
        }

        Surface(color = colors.surfaceContainerLowest, contentColor = colors.onSurface, shadowElevation = 4.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("재료 ${selected.size}개 선택", style = MaterialTheme.typography.titleSmall)
                    if (selected.isNotEmpty()) {
                        TextButton(onClick = { selected = arrayListOf() }) {
                            Text("선택 초기화", color = colors.secondary)
                        }
                    }
                }
                PillButton(
                    text = "레시피 추천받기",
                    onClick = { onRecommend(selected.toSet()) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** 검색한 재료가 목록에 없을 때 나오는 "추가하기" 카드 */
@Composable
private fun AddIngredientCard(name: String, onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onAdd)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("+", style = MaterialTheme.typography.headlineSmall)
            Column(Modifier.padding(start = 12.dp)) {
                Text("'$name' 재료 추가하기", style = MaterialTheme.typography.titleSmall)
                Text(
                    "목록에 없는 재료도 추가할 수 있어요",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun IngredientCard(
    name: String,
    selected: Boolean,
    onRemove: (() -> Unit)?,          // 직접 추가한 재료만 삭제 가능 (기본 재료는 null)
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerLowest,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
        border = BorderStroke(1.dp, if (selected) colors.secondary else colors.outlineVariant)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 108.dp)
                .toggleable(value = selected, role = Role.Checkbox, onValueChange = onCheckedChange)
                .padding(12.dp)
        ) {
            Text(
                if (selected) "✓" else "○",
                modifier = Modifier.align(Alignment.TopEnd).clearAndSetSemantics {}
            )
            if (onRemove != null) {
                Text(
                    "✕",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove)
                        .padding(4.dp)
                        .semantics { contentDescription = "$name 삭제" }
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    emojiOf(name),
                    modifier = Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(name, style = MaterialTheme.typography.titleSmall)
                if (onRemove != null) {
                    Text("직접 추가", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}
