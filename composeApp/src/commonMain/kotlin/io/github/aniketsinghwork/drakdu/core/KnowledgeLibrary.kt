package io.github.aniketsinghwork.drakdu.core

import kotlinx.serialization.Serializable

@Serializable
data class ArticleSection(
    val heading: String,
    val body: String,
)

@Serializable
data class KnowledgeArticle(
    val id: String,
    val kicker: String,
    val title: String,
    val category: String,
    val summary: String,
    val diagramId: String? = null,
    val diagramCaption: String? = null,
    val sections: List<ArticleSection> = emptyList(),
    val isBuiltIn: Boolean = true,
)

/**
 * Offline-first built-in field reference & survival knowledge library.
 * Merges seamlessly with user-imported `.pack` articles via [PackManager].
 * Supports fast normalized token search with zero network calls.
 */
object KnowledgeLibrary {
    const val DIAGRAM_SOLAR_STILL = "solar_still"

    val builtInArticles: List<KnowledgeArticle> = listOf(
        KnowledgeArticle(
            id = "solar-still",
            kicker = "WIKIPEDIA",
            title = "Solar still",
            category = "water",
            summary = "A solar still distills water using sunlight alone. Evaporated vapor condenses against a cooler transparent cover and collects in a separate basin, leaving salts and most sediment behind.",
            diagramId = DIAGRAM_SOLAR_STILL,
            diagramCaption = "Pit solar still cross-section.",
            sections = listOf(
                ArticleSection(
                    heading = "Construction",
                    body = "Dig a shallow bowl in sunlit soil, place a clean container at the center, and stretch clear plastic tightly over the opening. Weigh the edges with soil and rest a small stone over the center so droplets slide inward.",
                ),
                ArticleSection(
                    heading = "Yield & care",
                    body = "A single pit still produces modest drinking water in warm sun and benefits from damp foliage beneath the plastic. Keep the cover taut and avoid disturbing the rim once condensation begins.",
                ),
            ),
        ),
        KnowledgeArticle(
            id = "water-purification",
            kicker = "FIELD GUIDE",
            title = "Water boiling & disinfection",
            category = "water",
            summary = "Clear water should always be strained before disinfecting. Boiling is the most dependable field method when fuel is available.",
            sections = listOf(
                ArticleSection(
                    heading = "Rolling boil",
                    body = "Filter out visible sediment through clean cloth or let muddy water settle, then bring to a full rolling boil for 1 minute (3 minutes above 2,000 m elevation). Cool in a covered, clean container.",
                ),
                ArticleSection(
                    heading = "Solar disinfection (SODIS)",
                    body = "When fuel is absent, fill clear PET plastic bottles with low-turbidity water, lay them horizontally on a reflective surface in direct sun for at least 6 hours (or 2 full days when mostly cloudy).",
                ),
                ArticleSection(
                    heading = "Storage",
                    body = "Pour into rinsed, lidded containers to avoid recontamination. Mark treated vs untreated bottles clearly.",
                ),
            ),
        ),
        KnowledgeArticle(
            id = "severe-bleeding",
            kicker = "FIRST AID",
            title = "Severe bleeding control",
            category = "medical",
            summary = "Rapidly controlling heavy blood loss saves lives. Use steady direct pressure first and monitor continuously for shock.",
            sections = listOf(
                ArticleSection(
                    heading = "Direct pressure",
                    body = "Press firmly onto the bleeding site using clean cloth or gauze. Do not remove soaked layers — stack additional cloth on top and maintain constant pressure.",
                ),
                ArticleSection(
                    heading = "Limb tourniquet basics",
                    body = "For life-threatening arm or leg bleeding that does not stop with direct pressure, apply a wide band 5–7 cm above the wound (never directly over a joint), tighten until bleeding stops, and write down the exact application time.",
                ),
                ArticleSection(
                    heading = "Preventing shock",
                    body = "Keep the injured person warm, calm, and lying flat. Check breathing and consciousness regularly until professional care is reachable.",
                ),
            ),
        ),
        KnowledgeArticle(
            id = "burns-heat",
            kicker = "FIRST AID",
            title = "Burns & heat illness",
            category = "medical",
            summary = "Cool thermal burns promptly with clean running water and recognize the early warning signs separating heat exhaustion from heat stroke.",
            sections = listOf(
                ArticleSection(
                    heading = "Minor & moderate burns",
                    body = "Hold the burn under cool (not ice-cold) running water for 10–20 minutes. Remove tight rings or watches before swelling begins. Cover loosely with clean, non-fluffy cloth; never apply butter, oil, or toothpaste, and do not pop blisters.",
                ),
                ArticleSection(
                    heading = "Heat exhaustion vs heat stroke",
                    body = "Heat exhaustion causes heavy sweating, dizziness, and nausea — move to shade, loosen clothing, and sip water with electrolytes. Confusion, fainting, or hot flushed skin indicates heat stroke: cool aggressively with wet cloths and fan immediately.",
                ),
            ),
        ),
        KnowledgeArticle(
            id = "essential-knots",
            kicker = "FIELD GUIDE",
            title = "Shelter & essential knots",
            category = "shelter",
            summary = "Three reliable knots cover almost every tarp, ridgeline, and emergency tie-down task without jamming under load.",
            sections = listOf(
                ArticleSection(
                    heading = "Bowline (fixed loop)",
                    body = "Creates a strong non-slip loop at the end of a rope that stays easy to untie after heavy tension. Useful for anchor lines and hauling loads.",
                ),
                ArticleSection(
                    heading = "Clove hitch (quick tie-off)",
                    body = "Two overlapping turns around a post or tree allow fast anchoring and quick length adjustments; finish with two half-hitches for long-term security.",
                ),
                ArticleSection(
                    heading = "Taut-line hitch (adjustable guyline)",
                    body = "Slides smoothly to tighten a rain tarp or tent line when wind shifts, then locks down under tension. Pitch shelters slightly off windward ridges and insulate from cold ground first.",
                ),
            ),
        ),
        KnowledgeArticle(
            id = "sos-signals",
            kicker = "REFERENCE",
            title = "Emergency signals & Morse SOS",
            category = "signals",
            summary = "Three of anything — whistle blasts, flashes, or spaced fires — is the universally recognized distress pattern when phones lose service.",
            sections = listOf(
                ArticleSection(
                    heading = "SOS in Morse code",
                    body = "Three short signals, three long signals, three short signals: ···  ---  ···. Pause a few seconds and repeat at steady intervals to conserve battery and voice.",
                ),
                ArticleSection(
                    heading = "Daylight & ground signals",
                    body = "Use a mirror flash swept gently along the horizon toward aircraft. High-contrast V (require assistance) or X (require medical help) shapes on open ground improve visibility from above.",
                ),
                ArticleSection(
                    heading = "Battery conservation",
                    body = "Enable Airplane Mode when no towers exist, lower screen brightness, close background apps, and turn the device on briefly at top of the hour only when checking for recovered service.",
                ),
            ),
        ),
    )

    fun allArticles(imported: List<KnowledgeArticle>): List<KnowledgeArticle> {
        if (imported.isEmpty()) return builtInArticles
        val merged = LinkedHashMap<String, KnowledgeArticle>()
        builtInArticles.forEach { merged[it.id] = it }
        imported.forEach { merged[it.id] = it }
        return merged.values.toList()
    }

    fun findById(id: String, imported: List<KnowledgeArticle> = emptyList()): KnowledgeArticle =
        allArticles(imported).firstOrNull { it.id == id } ?: builtInArticles.first()

    fun search(query: String, imported: List<KnowledgeArticle> = emptyList()): List<KnowledgeArticle> {
        val all = allArticles(imported)
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return all
        return all.filter { article ->
            val haystack = buildString {
                append(article.title).append(' ')
                append(article.category).append(' ')
                append(article.kicker).append(' ')
                append(article.summary).append(' ')
                article.sections.forEach {
                    append(it.heading).append(' ')
                    append(it.body).append(' ')
                }
            }.lowercase()
            tokens.all { haystack.contains(it) }
        }
    }
}
