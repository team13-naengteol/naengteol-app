package com.team13.naengteol.ui

// 담당: 뭉흐오르길우수흐자르갈 (3번) — 추천 메뉴 화면
// 디자인 통합(공통 테마·공통 부품 적용), API 레시피 추천·사진 표시: 윤정민 (1번)

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.team13.naengteol.data.RecipeRepository
import com.team13.naengteol.data.emojiOf
import com.team13.naengteol.logic.RecommendResult
import com.team13.naengteol.logic.recommend
import com.team13.naengteol.ui.components.MissingLabel
import com.team13.naengteol.ui.components.NaengteolCard
import com.team13.naengteol.ui.components.RemoteImage
import com.team13.naengteol.ui.components.YellowHeader
import com.team13.naengteol.ui.theme.NaengteolTheme

@Composable
fun RecommendationScreen(
    selected: Set<String>,
    onRecipeClick: (Int) -> Unit,
    onBack: () -> Unit
) {
    // 우리 레시피 22개 추천
    val ourResults = remember(selected) { recommend(selected) }
    // 식품안전나라 API 레시피 추천 (상위 20개만)
    val apiRecipes = RecipeRepository.apiRecipes
    val apiResults = remember(selected, apiRecipes) {
        recommend(selected, apiRecipes).take(MAX_API_RESULTS)
    }
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
    ) {
        // 상단 노란 영역 + 내 재료
        YellowHeader(
            title = "오늘 뭐 먹지?",
            subtitle = "냉장고 속 재료로 맛있는 한 끼를 만들어 봐요.",
            onBack = onBack,
            bottomContent = { SelectedIngredients(selected) }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 32.dp)
        ) {
            // 우리 레시피
            SectionTitle(
                title = "추천 메뉴",
                description = "소금·간장 같은 기본 양념은 있다고 가정했어요.",
                count = ourResults.size
            )
            Spacer(Modifier.height(16.dp))

            if (ourResults.isEmpty()) {
                EmptyRecommendation()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ourResults.forEach { r ->
                        RecipeCard(result = r, onClick = { onRecipeClick(r.recipe.id) })
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            // 식품안전나라 API 레시피
            SectionTitle(
                title = "더 많은 레시피",
                description = "출처: 식품의약품안전처 식품안전나라",
                count = if (RecipeRepository.isLoading) null else apiResults.size
            )
            Spacer(Modifier.height(16.dp))

            when {
                RecipeRepository.isLoading -> InfoMessage(loading = true, text = "레시피를 불러오고 있어요...")
                RecipeRepository.loadFailed -> InfoMessage(
                    text = "인터넷에 연결되지 않아 더 많은 레시피를 불러오지 못했어요."
                )
                apiResults.isEmpty() -> InfoMessage(text = "선택한 재료로 찾은 레시피가 없어요.")
                else -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    apiResults.forEach { r ->
                        RecipeCard(result = r, onClick = { onRecipeClick(r.recipe.id) })
                    }
                }
            }
        }
    }
}

private const val MAX_API_RESULTS = 20

/** 섹션 제목 + 개수 */
@Composable
private fun SectionTitle(title: String, description: String, count: Int?) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
        if (count != null) {
            Surface(shape = CircleShape, color = colors.primaryContainer) {
                Text(
                    text = "${count}개",
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onPrimaryContainer
                )
            }
        }
    }
}

/** 레시피 카드 (우리 레시피·API 레시피 공통) */
@Composable
private fun RecipeCard(result: RecommendResult, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val recipe = result.recipe

    NaengteolCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val firstEmoji = emojiOf(recipe.ingredients.firstOrNull()?.name ?: "")
            val imageUrl = recipe.imageUrl
            if (imageUrl != null) {
                // API 레시피: 요리 사진
                RemoteImage(
                    url = imageUrl,
                    contentDescription = recipe.name,
                    placeholder = firstEmoji,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                // 우리 레시피: 대표 재료 이모지 (첫 번째 재료 기준)
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .background(colors.secondaryContainer, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = firstEmoji, style = MaterialTheme.typography.headlineMedium)
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(text = recipe.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "보유 재료 ${result.owned.size}개 · 부족한 재료 ${result.missing.size}개",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "자세히 보기 →",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondary
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = colors.outlineVariant)
        Spacer(Modifier.height(10.dp))

        Text(
            text = "보유 재료",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Text(text = result.owned.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(8.dp))

        if (result.missing.isNotEmpty()) {
            MissingLabel(text = "부족한 재료 · ${result.missing.joinToString(", ")}")
        } else {
            Text(
                text = "✓ 지금 있는 재료로 바로 만들 수 있어요",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondary
            )
        }
    }
}

/** 불러오는 중, 실패, 결과 없음 안내 */
@Composable
private fun InfoMessage(text: String, loading: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    NaengteolCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colors.secondary
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

/** 상단 노란 영역 안의 "내 재료" 흰 카드 */
@Composable
private fun SelectedIngredients(selected: Set<String>) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLowest
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "내 재료",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(text = "${selected.size}개", style = MaterialTheme.typography.labelMedium)
            }

            Spacer(Modifier.height(12.dp))

            if (selected.isEmpty()) {
                Text(
                    text = "아직 선택한 재료가 없어요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selected.sorted().forEach { name ->
                        Surface(shape = CircleShape, color = colors.secondaryContainer) {
                            Text(
                                text = "${emojiOf(name)} $name",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 추천 결과가 없을 때 */
@Composable
private fun EmptyRecommendation() {
    val colors = MaterialTheme.colorScheme
    NaengteolCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(colors.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🍳", style = MaterialTheme.typography.headlineLarge)
            }
            Spacer(Modifier.height(18.dp))
            Text(text = "아직 추천 메뉴가 없어요", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "재료를 조금 더 선택하면\n맛있는 메뉴를 찾아드릴게요.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecommendationScreenPreview() {
    NaengteolTheme {
        RecommendationScreen(
            selected = setOf("달걀", "대파", "밥"),
            onRecipeClick = {},
            onBack = {}
        )
    }
}
