package com.team13.naengteol.logic

// 담당: 뭉흐오르길우수흐자르갈 (3번) — 추천 규칙
// API 레시피용 재료 이름 맞추기 추가: 윤정민 (1번)

import com.team13.naengteol.data.RECIPES
import com.team13.naengteol.data.Recipe

data class RecommendResult(
    val recipe: Recipe,
    val owned: List<String>,   // 가지고 있는 재료
    val missing: List<String>  // 부족한 재료
)

// 기본 양념: 부족한 재료로 표시하지 않음
// 물은 양념은 아니지만 어느 집에나 있으니 함께 "있다"고 봐요. (윤정민 1번 추가)
val BASIC_SEASONINGS: Set<String> = setOf("소금", "식용유", "간장", "설탕", "후추", "물")

/**
 * 레시피 재료 이름이 내가 고른 재료와 같은지
 * - 똑같으면 같음 (우리 레시피)
 * - API 재료는 "연두부", "다진 마늘", "칵테일새우"처럼 앞에 말이 붙어 있어서
 *   마지막 단어가 고른 재료로 끝나면 같은 재료로 봐요. (예: 연두부 → 두부)
 *   단, 한 글자 재료는 잘못 맞는 경우가 많아서 똑같을 때만 인정해요. (예: "파"가 "양파"에 맞지 않게)
 */
fun ingredientMatches(ingredientName: String, selectedName: String): Boolean {
    if (ingredientName == selectedName) return true
    val core = ingredientName.substringAfterLast(' ')
    return core == selectedName || (selectedName.length >= 2 && core.endsWith(selectedName))
}

fun isOwned(ingredientName: String, selected: Set<String>): Boolean =
    selected.any { ingredientMatches(ingredientName, it) }

fun isBasicSeasoning(ingredientName: String): Boolean =
    BASIC_SEASONINGS.any { ingredientMatches(ingredientName, it) }

fun recommend(
    selected: Set<String>,
    recipes: List<Recipe> = RECIPES
): List<RecommendResult> {
    return recipes
        .map { recipe ->
            val names = recipe.ingredients.map { it.name }
                .filterNot { isBasicSeasoning(it) }
                .distinct()
            RecommendResult(
                recipe = recipe,
                owned = names.filter { isOwned(it, selected) },
                missing = names.filterNot { isOwned(it, selected) }
            )
        }
        .filter { it.owned.isNotEmpty() }              // 선택한 재료가 1개 이상 들어가는 요리만
        .sortedWith(
            compareByDescending<RecommendResult> { it.owned.size } // 겹치는 재료 많은 순
                .thenBy { it.missing.size }                         // 부족한 재료 적은 순
        )
}
