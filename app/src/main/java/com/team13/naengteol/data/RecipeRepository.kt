package com.team13.naengteol.data

// 담당: 윤정민 (1번) — 식품안전나라 API 레시피를 앱 레시피 형식(Recipe)으로 바꿔서 보관
// API 호출 코드(RecipeApi.kt)는 뭉흐오르길우수흐자르갈이 만든 것을 그대로 사용해요.
//
// - API 레시피 번호는 우리 레시피(1~22번)와 겹치지 않게 100000번부터 시작
// - 인터넷이 안 되거나 API 키가 없으면 우리 레시피 22개만으로 동작

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object RecipeRepository {

    const val API_ID_OFFSET = 100000

    /** 불러온 API 레시피 (화면에서 바로 쓸 수 있게 Compose 상태로 보관) */
    var apiRecipes by mutableStateOf<List<Recipe>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var loadFailed by mutableStateOf(false)
        private set

    /** 앱 시작할 때 한 번 호출. 이미 불러왔으면 다시 부르지 않아요. */
    suspend fun loadApiRecipes() {
        if (isLoading || apiRecipes.isNotEmpty()) return
        isLoading = true
        loadFailed = false
        try {
            val dtos = RecipeApi.getRecipes()
            apiRecipes = withContext(Dispatchers.Default) {
                dtos.mapNotNull { it.toRecipe() }
            }
        } catch (e: Exception) {
            // 인터넷 없음, API 키 없음 등 → 우리 레시피만 사용
            loadFailed = true
        } finally {
            isLoading = false
        }
    }

    fun findApiRecipe(id: Int): Recipe? = apiRecipes.find { it.id == id }
}

/** API 응답(RecipeDto)을 앱 레시피(Recipe)로 바꾸기 */
private fun RecipeDto.toRecipe(): Recipe? {
    val parsedIngredients = parseIngredients(ingredients)
    val cleanedSteps = instructions.map { cleanStep(it) }.filter { it.isNotBlank() }
    if (parsedIngredients.isEmpty() || cleanedSteps.isEmpty()) return null

    return Recipe(
        id = RecipeRepository.API_ID_OFFSET + id,
        name = name.trim(),
        ingredients = parsedIngredients,
        steps = cleanedSteps,
        imageUrl = imageUrl.trim().ifBlank { null },
        calories = calories.trim().ifBlank { null },
        fromApi = true
    )
}

/**
 * API 재료 글자를 재료 목록으로 나누기
 * 예: "새우두부계란찜\n연두부 75g(3/4모), 칵테일새우 20g(5마리)"
 *   → [연두부 / 75g(3/4모)], [칵테일새우 / 20g(5마리)]
 * 분량이 없는 줄(요리 이름, "고명" 같은 소제목)은 건너뛰어요.
 */
internal fun parseIngredients(text: String): List<IngredientAmount> =
    text.split('\n', ',')
        .map { part -> part.trim() }
        .map { part -> if (':' in part) part.substringAfter(':').trim() else part }
        // "재료 파프리카(10g)", "[양념] 간장 1큰술"처럼 앞에 붙은 소제목을 떼요.
        .map { part -> part.replace(SECTION_LABEL, "").trim() }
        .filter { part ->
            part.isNotEmpty() &&
                (part.any { it.isDigit() } || "약간" in part || "적당" in part || "조금" in part)
        }
        .mapNotNull { part ->
            val rawName = part.takeWhile { !it.isDigit() && it != '(' && it != '[' }
            var name = rawName.trim().trimStart { !it.isLetter() }.trim()
            var amount = part.drop(rawName.length).trim()
            // "간장 약간"처럼 숫자 없이 분량이 붙은 경우 → 이름 "간장", 분량 "약간"
            val vague = VAGUE_AMOUNTS.firstOrNull { name.endsWith(it) && name != it }
            if (vague != null) {
                name = name.removeSuffix(vague).trim()
                amount = (vague + " " + amount).trim()
            }
            if (name.isEmpty()) return@mapNotNull null
            IngredientAmount(name = name, amount = amount.ifBlank { "적당량" })
        }
        .distinctBy { it.name }

private val VAGUE_AMOUNTS = listOf("적당량", "적당히", "약간", "조금", "소량")

/** 재료 앞에 붙는 소제목. 괄호로 감쌌거나 뒤에 띄어쓰기가 있을 때만 떼요. ("양념게장"은 그대로) */
private val SECTION_LABEL = Regex(
    """^(?:[\[(<【]\s*(?:주재료|부재료|양념장|양념|재료|소스|고명)\s*[\])>】]|(?:주재료|부재료|양념장|양념|재료|소스|고명)(?=\s))\s*[:：]?\s*"""
)

/** "1. 두부를 썬다.a" → "두부를 썬다." (앞 번호와 끝에 붙은 영어 글자 정리) */
internal fun cleanStep(step: String): String =
    step.trim()
        .replace(Regex("""^\d+\s*[.)]\s*"""), "")
        .replace(Regex("""(?<=[.가-힣])[a-z]$"""), "")
        .trim()
