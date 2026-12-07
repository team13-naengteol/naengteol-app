package com.team13.naengteol.ui

// 담당: 빌구대이 (4번) — 레시피 상세 화면
// API 레시피 사진·열량·출처 표시, 재료 이름 맞추기 적용: 윤정민 (1번)

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.team13.naengteol.data.findRecipe
import com.team13.naengteol.logic.isBasicSeasoning
import com.team13.naengteol.logic.isOwned
import com.team13.naengteol.ui.components.RemoteImage
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.team13.naengteol.ui.components.YellowHeader
import com.team13.naengteol.ui.components.NaengteolCard
import com.team13.naengteol.ui.components.MissingLabel

@Composable
fun RecipeDetailScreen(
    recipeId: Int,
    selected: Set<String>,
    onBack: () -> Unit
) {
    val recipe = findRecipe(recipeId)
    if (recipe == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            YellowHeader(title = "레시피 상세", onBack = onBack)
            Text(
                text = "레시피를 찾을 수 없어요.",
                modifier = Modifier.padding(20.dp)
            )
        }
        return
    }

    val availableCount = recipe.ingredients.count {
        isOwned(it.name, selected) || isBasicSeasoning(it.name)
    }

    val missingCount = recipe.ingredients.count {
        !isOwned(it.name, selected) && !isBasicSeasoning(it.name)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        YellowHeader(
            title = "레시피 상세",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // 요리 사진 (API 레시피만)
            recipe.imageUrl?.let { url ->
                RemoteImage(
                    url = url,
                    contentDescription = recipe.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            // Recipe title
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = if (missingCount == 0) "지금 있는 재료로 바로 만들 수 있어요" else "재료 ${missingCount}개만 더 있으면 만들 수 있어요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                if (recipe.fromApi) {
                    Text(
                        text = listOfNotNull(
                            recipe.calories?.let { "열량 ${it}kcal" },
                            "출처: 식품의약품안전처 식품안전나라"
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Ingredient summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NaengteolCard(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "보유 재료",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Text(
                            text = "${availableCount}개",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                NaengteolCard(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "부족 재료",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )

                        Text(
                            text = "${missingCount}개",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Ingredients
            NaengteolCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "필요한 재료",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "가지고 있는 재료와 부족한 재료를 확인하세요.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    recipe.ingredients.forEach { ing ->
                        val lacking =
                            !isOwned(ing.name, selected) &&
                                    !isBasicSeasoning(ing.name)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ing.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = ing.amount,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            if (lacking) {
                                MissingLabel(text = "부족")
                            } else {
                                Text(
                                    text = "보유",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Cooking timeline
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "조리 순서",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "순서대로 따라 하며 맛있는 요리를 만들어 보세요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                recipe.steps.forEachIndexed { index, step ->

                    NaengteolCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top
                        ) {

                            // Timeline number
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "%02d".format(index + 1),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                if (index != recipe.steps.lastIndex) {
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(28.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(
                                                    alpha = 0.35f
                                                )
                                            )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "STEP ${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )

                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
