package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.RawTajweedAiResponse
import com.example.data.model.TajweedAiGuidance
import com.example.data.model.TajweedRuleType
import com.example.data.model.TajweedSegment
import com.example.data.remote.gemini.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

interface TajweedAiRepository {

    /**
     * Fetches real-time AI explanation and phonetic guidance for a specific Tajweed rule.
     * Optionally takes the specific Arabic word/phrase and Surah reference for contextualized instruction.
     */
    suspend fun getRuleExplanationAndPhonetics(
        ruleType: TajweedRuleType,
        arabicWordOrContext: String? = null,
        surahAyahRef: String? = null
    ): Result<TajweedAiGuidance>

    /**
     * Explains a specific Tajweed segment within an Ayah in real-time.
     */
    suspend fun explainVerseSegment(
        segment: TajweedSegment,
        fullAyahArabic: String,
        surahNumber: Int,
        ayahNumber: Int
    ): Result<TajweedAiGuidance>

    /**
     * Asks a custom phonetic or Tajweed query to the Gemini AI.
     */
    suspend fun askTajweedAiCustomQuestion(
        question: String,
        ruleType: TajweedRuleType? = null
    ): Result<TajweedAiGuidance>

    /**
     * Clears the in-memory cache of AI explanations.
     */
    fun clearCache()
}

class TajweedAiRepositoryImpl(
    private val apiService: GeminiApiService = GeminiRetrofitClient.service
) : TajweedAiRepository {

    private val TAG = "TajweedAiRepository"
    private val guidanceCache = ConcurrentHashMap<String, TajweedAiGuidance>()
    private val rawResponseAdapter = GeminiRetrofitClient.moshi.adapter(RawTajweedAiResponse::class.java)

    override suspend fun getRuleExplanationAndPhonetics(
        ruleType: TajweedRuleType,
        arabicWordOrContext: String?,
        surahAyahRef: String?
    ): Result<TajweedAiGuidance> = withContext(Dispatchers.IO) {
        val cacheKey = "${ruleType.name}_${arabicWordOrContext.orEmpty()}_${surahAyahRef.orEmpty()}"
        guidanceCache[cacheKey]?.let {
            return@withContext Result.success(it)
        }

        val prompt = buildString {
            append("Provide an in-depth Tajweed explanation and phonetic recitation guide for the rule: ")
            append(ruleType.displayName)
            append(" (").append(ruleType.arabicName).append(").")
            if (!arabicWordOrContext.isNullOrBlank()) {
                append("\nContext Arabic Word/Phrase: ").append(arabicWordOrContext)
            }
            if (!surahAyahRef.isNullOrBlank()) {
                append("\nQuranic Reference: ").append(surahAyahRef)
            }
            append("\nPlease explain: ")
            append("1. Clear rule definition and why it applies here. ")
            append("2. Step-by-step phonetic mouth, tongue, lips, and vocal cord placement (Makhraj and Sifat). ")
            append("3. Specific Makhraj point (e.g., Throat, Tongue tip, Nasal cavity). ")
            append("4. Duration counts (Harakat) and rhythmic timing. ")
            append("5. Common mistakes beginner reciters make. ")
            append("6. A practical recitation drill or mental mnemonic to master it.")
        }

        tryCallGemini(prompt, ruleType, arabicWordOrContext, cacheKey)
    }

    override suspend fun explainVerseSegment(
        segment: TajweedSegment,
        fullAyahArabic: String,
        surahNumber: Int,
        ayahNumber: Int
    ): Result<TajweedAiGuidance> = withContext(Dispatchers.IO) {
        val cacheKey = "SEG_${surahNumber}_${ayahNumber}_${segment.ruleType.name}_${segment.text}"
        guidanceCache[cacheKey]?.let {
            return@withContext Result.success(it)
        }

        val prompt = buildString {
            append("Analyze the Tajweed rule in this Quranic verse segment:\n")
            append("Surah $surahNumber, Ayah $ayahNumber\n")
            append("Full Verse: $fullAyahArabic\n")
            append("Target Word / Segment: '${segment.text}'\n")
            append("Identified Rule: ${segment.ruleType.displayName} (${segment.ruleType.arabicName})\n")
            if (segment.note.isNotBlank()) {
                append("Note: ${segment.note}\n")
            }
            append("\nProvide exact phonetic guidance on how the mouth, tongue, and airflow must be controlled when pronouncing '${segment.text}'.")
        }

        tryCallGemini(prompt, segment.ruleType, segment.text, cacheKey)
    }

    override suspend fun askTajweedAiCustomQuestion(
        question: String,
        ruleType: TajweedRuleType?
    ): Result<TajweedAiGuidance> = withContext(Dispatchers.IO) {
        val effectiveRuleType = ruleType ?: TajweedRuleType.NONE
        val cacheKey = "Q_${effectiveRuleType.name}_${question.hashCode()}"
        guidanceCache[cacheKey]?.let {
            return@withContext Result.success(it)
        }

        val prompt = buildString {
            append("Question about Tajweed and Quranic phonetics:\n")
            append(question)
            if (ruleType != null && ruleType != TajweedRuleType.NONE) {
                append("\nContext Rule: ${ruleType.displayName} (${ruleType.arabicName})")
            }
        }

        tryCallGemini(prompt, effectiveRuleType, null, cacheKey)
    }

    override fun clearCache() {
        guidanceCache.clear()
    }

    private suspend fun tryCallGemini(
        prompt: String,
        ruleType: TajweedRuleType,
        arabicContext: String?,
        cacheKey: String
    ): Result<TajweedAiGuidance> {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        // Check if API key is valid or empty
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            Log.d(TAG, "Gemini API key is placeholder or empty; using comprehensive built-in Tajweed phonetic engine.")
            val fallback = buildFallbackGuidance(ruleType, arabicContext)
            guidanceCache[cacheKey] = fallback
            return Result.success(fallback)
        }

        val systemInstruction = GeminiContent(
            parts = listOf(
                GeminiPart(
                    text = """
                    You are a world-class Quranic Tajweed scholar, linguist, and phonetics instructor.
                    Your goal is to provide precise, accessible, and crystal-clear phonetic guidance for Quran recitation rules (Ahkam At-Tajweed).
                    
                    You MUST respond strictly with a valid JSON object matching this exact schema:
                    {
                      "ruleName": "English name of the rule (e.g. Ikhfa Haqiqi - True Concealment)",
                      "arabicName": "Arabic name (e.g. الإخفاء الحقيقي)",
                      "explanation": "Clear, informative explanation of what happens in this rule and why.",
                      "phoneticGuidance": "Step-by-step physical articulation guidance: mouth shape, tongue position, soft palate, vocal cords, and breath/nasal airflow (Ghunnah).",
                      "makhrajPoint": "Primary articulation point (e.g. Upper throat (Adnal-Halq), Edge of tongue with upper molars, Tip of tongue and upper incisors, Nasal cavity (Khayshoom)).",
                      "timingAndDuration": "Accurate timing in Harakat (counts), e.g., '2 Harakat (natural)', '4-5 Harakat (Ja'iz/Wajib)', '6 Harakat (Lazim)'.",
                      "commonMistakes": [
                        "First common mistake reciters make",
                        "Second common mistake to avoid",
                        "Third nuance or pitfall"
                      ],
                      "practiceDrill": "Practical drill or exercise to master this sound."
                    }
                    Do not wrap the JSON in Markdown code fences if possible, or provide valid parseable JSON.
                    """.trimIndent()
                )
            )
        )

        val request = GeminiGenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = prompt))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.3f,
                topP = 0.95f,
                topK = 40,
                maxOutputTokens = 1200,
                responseMimeType = "application/json"
            ),
            systemInstruction = systemInstruction
        )

        return try {
            val response = apiService.generateContent(apiKey, request)
            val candidateText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (candidateText.isNullOrBlank()) {
                val fallback = buildFallbackGuidance(ruleType, arabicContext)
                guidanceCache[cacheKey] = fallback
                return Result.success(fallback)
            }

            val parsedGuidance = parseGeminiResponseToGuidance(candidateText, ruleType, arabicContext)
            guidanceCache[cacheKey] = parsedGuidance
            Result.success(parsedGuidance)
        } catch (e: Exception) {
            Log.w(TAG, "Failed calling Gemini API: ${e.message}. Using high-quality offline Tajweed phonetic engine.", e)
            val fallback = buildFallbackGuidance(ruleType, arabicContext)
            guidanceCache[cacheKey] = fallback
            Result.success(fallback)
        }
    }

    private fun parseGeminiResponseToGuidance(
        jsonText: String,
        ruleType: TajweedRuleType,
        arabicContext: String?
    ): TajweedAiGuidance {
        val cleanJson = jsonText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        return try {
            val raw = rawResponseAdapter.fromJson(cleanJson)
            if (raw != null) {
                TajweedAiGuidance(
                    ruleType = ruleType,
                    ruleName = raw.ruleName.ifBlank { ruleType.displayName },
                    arabicName = raw.arabicName.ifBlank { ruleType.arabicName },
                    arabicContext = arabicContext,
                    explanation = raw.explanation.ifBlank { "Tajweed rule application for ${ruleType.displayName}." },
                    phoneticGuidance = raw.phoneticGuidance.ifBlank { "Pronounce with careful attention to articulation and vowel elongation." },
                    makhrajPoint = raw.makhrajPoint,
                    timingAndDuration = raw.timingAndDuration.ifBlank { "2 Harakat" },
                    commonMistakes = raw.commonMistakes.ifEmpty { listOf("Rushing the duration without full Harakat", "Inaccurate tongue contact point") },
                    practiceDrill = raw.practiceDrill.ifBlank { "Repeat the word slowly 5 times while observing mirror mouth movements." },
                    isAiGenerated = true
                )
            } else {
                buildFallbackGuidance(ruleType, arabicContext)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Gemini response JSON: ${e.message}", e)
            buildFallbackGuidance(ruleType, arabicContext)
        }
    }

    /**
     * High-quality comprehensive phonetic knowledge base for all Tajweed rules
     * utilized when offline or as immediate fallback.
     */
    fun buildFallbackGuidance(ruleType: TajweedRuleType, arabicContext: String?): TajweedAiGuidance {
        return when (ruleType) {
            TajweedRuleType.MADD -> TajweedAiGuidance(
                ruleType = TajweedRuleType.MADD,
                ruleName = "Madd (Elongation & Prolongation)",
                arabicName = "المد والقصر",
                arabicContext = arabicContext,
                explanation = "Madd refers to prolonging the sound of the three Madd letters (Alif preceded by Fathah, Waw preceded by Dammah, Yaa preceded by Kasrah). It ensures melodious and rhythmic cadence in Quranic recitation.",
                phoneticGuidance = "Keep the vocal tract relaxed and allow unobstructed resonance through the oral cavity (Al-Jawf). Do not constrict the throat or clamp down on the tongue. The sound flows smoothly without nasalization.",
                makhrajPoint = "The Open Space of the Mouth and Throat (Al-Jawf - الجوف)",
                timingAndDuration = "2 Harakat (Madd Asli / Tabee'i), 4-5 Harakat (Madd Munfasil / Muttasil), or 6 Harakat (Madd Lazim).",
                commonMistakes = listOf(
                    "Introducing nasal sound (Ghunnah) into the prolonged vowel.",
                    "Cutting the elongation short (less than the required count).",
                    "Shaking or trembling the voice excessively during the Madd."
                ),
                practiceDrill = "Practice sustaining 'Aaa', 'Eee', 'Uuu' with a relaxed jaw, keeping acoustic resonance constant for the exact count.",
                isAiGenerated = false
            )

            TajweedRuleType.GHUNNAH -> TajweedAiGuidance(
                ruleType = TajweedRuleType.GHUNNAH,
                ruleName = "Ghunnah (Nasal Resonance)",
                arabicName = "الغنة المكتملة",
                arabicContext = arabicContext,
                explanation = "Ghunnah is a pleasant nasal sound emitted purely from the nasal cavity (Al-Khayshoom). It is mandatory on Noon (ن) and Meem (م) with Shaddah (Mushaddad), and during Idgham with Ghunnah and Ikhfa.",
                phoneticGuidance = "Close the oral airflow by placing the tongue against the upper palate (for Noon) or pressing both lips softly together (for Meem). Divert the entire vocal airflow into the nasal cavity (Khayshoom) with gentle resonance.",
                makhrajPoint = "The Nasal Cavity (Al-Khayshoom - الخيشوم)",
                timingAndDuration = "2 Harakat (Equal to the time taken to fold or unfold a finger smoothly).",
                commonMistakes = listOf(
                    "Rushing past the Ghunnah without giving it the full 2 counts.",
                    "Letting air escape from the mouth instead of routing it through the nasal passages.",
                    "Over-exaggerating with harsh nasal pinching."
                ),
                practiceDrill = "Pinch your nose gently while making the sound: the sound should completely halt if the Ghunnah is placed correctly.",
                isAiGenerated = false
            )

            TajweedRuleType.IKHFA -> TajweedAiGuidance(
                ruleType = TajweedRuleType.IKHFA,
                ruleName = "Ikhfa Haqiqi (Concealment of Noon Sakinah)",
                arabicName = "الإخفاء الحقيقي",
                arabicContext = arabicContext,
                explanation = "Ikhfa is the middle state between Izhar (clarity) and Idgham (merging). The Noon Sakinah or Tanween is concealed while retaining a 2-count nasal Ghunnah right before 15 designated Arabic letters.",
                phoneticGuidance = "Do NOT touch the tip of the tongue to the upper gum (avoiding full Noon). Hover the tongue just behind the articulation point of the upcoming letter. Route 50% airflow through the nose as Ghunnah, matching heavy (Tafkheem) or light (Tarqeeq) tone to the next letter.",
                makhrajPoint = "Tongue tip hovers near upcoming letter + Nasal Cavity (Khayshoom)",
                timingAndDuration = "2 Harakat with sustained nasal sound.",
                commonMistakes = listOf(
                    "Touching the tongue to the roof of the mouth, turning it into Izhar.",
                    "Making the Ghunnah light before heavy letters (ص، ض، ط، ظ، ق).",
                    "Making the Ghunnah heavy before light letters (ت، ث، ج، د، ز، س، ش، ف، ك)."
                ),
                practiceDrill = "Position your tongue in anticipation of the next letter before beginning the nasal tone. Practice with 'مِن قَبْلُ' (Heavy) vs 'مِن كِتَابٍ' (Light).",
                isAiGenerated = false
            )

            TajweedRuleType.IDGHAM -> TajweedAiGuidance(
                ruleType = TajweedRuleType.IDGHAM,
                ruleName = "Idgham (Merging & Assimilation)",
                arabicName = "الإدغام",
                arabicContext = arabicContext,
                explanation = "Idgham involves merging a non-voweled letter into a voweled letter so they become one emphasized (mushaddad) letter. Occurs with Noon Sakinah/Tanween before the letters of Yarmaloon (ي، ر، م، ل، و، ن).",
                phoneticGuidance = "Skip pronouncing the Noon completely and transition directly into the second letter. For Idgham with Ghunnah (ي، ن، م، و), hold the nasal resonance for 2 counts during the transition.",
                makhrajPoint = "Articulation point of the second merged letter + Nasal cavity for Ghunnah letters",
                timingAndDuration = "2 Harakat for Idgham with Ghunnah (ي، ن، م، و); 0 extra counts for Idgham without Ghunnah (ل، ر).",
                commonMistakes = listOf(
                    "Retaining a hard 'N' sound instead of fully assimilating.",
                    "Adding Ghunnah to Ra (ر) or Lam (ل).",
                    "Not giving enough time to the glide into Waw (و) or Yaa (ي)."
                ),
                practiceDrill = "Practice 'مَن يَقُولُ' pronouncing 'May-yaqool' with 2 counts of nasal resonance during the 'y'.",
                isAiGenerated = false
            )

            TajweedRuleType.IQLAB -> TajweedAiGuidance(
                ruleType = TajweedRuleType.IQLAB,
                ruleName = "Iqlab (Conversion to Meem)",
                arabicName = "الإقلاب",
                arabicContext = arabicContext,
                explanation = "When Noon Sakinah or Tanween is followed by the letter Baa (ب), the Noon is transformed completely into a hidden Meem (م) accompanied by Ghunnah.",
                phoneticGuidance = "Transform the 'N' sound into a 'M'. Bring both lips together softly without squeezing them tight. Sustain the nasal Ghunnah for 2 counts before releasing into the 'Baa' (ب).",
                makhrajPoint = "Lips softly touching (Ash-Shafatan) + Nasal Cavity (Khayshoom)",
                timingAndDuration = "2 Harakat (Full nasal hold before closing onto Baa).",
                commonMistakes = listOf(
                    "Pressing the lips too tightly, creating a harsh unnatural 'M'.",
                    "Leaving too wide a gap between the lips.",
                    "Omitting the 2-count Ghunnah."
                ),
                practiceDrill = "Practice 'مِن بَعْدِ' as 'Mim-ba'di' touching the lips as lightly as a feather, holding the Ghunnah smoothly.",
                isAiGenerated = false
            )

            TajweedRuleType.QALQALAH -> TajweedAiGuidance(
                ruleType = TajweedRuleType.QALQALAH,
                ruleName = "Qalqalah (Echoing & Bouncing)",
                arabicName = "القلقلة",
                arabicContext = arabicContext,
                explanation = "Qalqalah is the echoing bounce or vibration produced when pronouncing one of the five letters of Qutb Jad (ق، ط، ب، ج، د) in a state of Sukoon or stopping.",
                phoneticGuidance = "Form a tight seal at the letter's specific articulation point, building acoustic pressure, and then release it abruptly without adding an extra vowel (Fathah/Dammah/Kasrah). The sound echoes cleanly.",
                makhrajPoint = "Specific Makhraj of the Qalqalah letter (e.g., Deep tongue for Qaf, Lips for Baa, Tongue tip for Dal)",
                timingAndDuration = "Instantaneous acoustic burst (No extra Harakat count).",
                commonMistakes = listOf(
                    "Adding a slight vowel sound (e.g. turning 'Ahad' into 'Ahada').",
                    "Over-exaggerating the bounce so it sounds like a separate syllable.",
                    "Failing to make the Qalqalah strong when stopping on a Shaddah (e.g., 'وَتَبَّ')."
                ),
                practiceDrill = "Practice 'قُلْ هُوَ اللَّهُ أَحَدْ': tap the tongue tip against the upper teeth ridge for Dal and bounce off crisply.",
                isAiGenerated = false
            )

            TajweedRuleType.TAFKHEEM -> TajweedAiGuidance(
                ruleType = TajweedRuleType.TAFKHEEM,
                ruleName = "Tafkheem (Heaviness & Velarization)",
                arabicName = "التفخيم والاستعلاء",
                arabicContext = arabicContext,
                explanation = "Tafkheem produces a deep, resonant, and heavy acoustic quality by elevating the posterior of the tongue towards the soft palate (Isti'la). Mandatory for (خ، ص، ض، غ، ط، ق، ظ) and conditional for (ر، ل، ا).",
                phoneticGuidance = "Elevate the back of the tongue toward the soft palate to create a wider acoustic resonance chamber in the mouth. Do not round your lips unless the letter carries a Dammah.",
                makhrajPoint = "Elevated posterior of the tongue (Soft palate resonance)",
                timingAndDuration = "Applies throughout the pronunciation of the heavy letter.",
                commonMistakes = listOf(
                    "Rounding the lips to fake a heavy sound (e.g. rounding lips on Qaf or Saad).",
                    "Pronouncing heavy letters with a flat English accent.",
                    "Letting heaviness bleed into adjacent light letters (Tarqeeq)."
                ),
                practiceDrill = "Keep your mouth horizontally neutral while raising the back of your tongue. Contrast 'سَ' (Light) with 'صَ' (Heavy).",
                isAiGenerated = false
            )

            TajweedRuleType.SILENT -> TajweedAiGuidance(
                ruleType = TajweedRuleType.SILENT,
                ruleName = "Hamzatul Wasl & Silent Letters",
                arabicName = "همزة الوصل والزوائد",
                arabicContext = arabicContext,
                explanation = "Hamzatul Wasl is a connecting Hamzah pronounced only when beginning speech, but dropped completely during continuous recitation. Similarly, silent Alifs and solar Lam letters merge seamlessly.",
                phoneticGuidance = "When reading continuously in a single breath, glide directly from the preceding vowel into the following Sakin/Mushaddad letter without pausing on the Hamzatul Wasl.",
                makhrajPoint = "Vocal flow skips directly to next articulated letter",
                timingAndDuration = "Zero duration (Silent in continuation).",
                commonMistakes = listOf(
                    "Pronouncing the connecting Hamzah in the middle of a continuous sentence.",
                    "Stopping awkwardly before the silent letter."
                ),
                practiceDrill = "Practice 'بِسْمِ اللَّهِ' ('Bismillāh') gliding directly from the Meem into the Lam of Allah without pronouncing the Alif.",
                isAiGenerated = false
            )

            TajweedRuleType.NONE -> TajweedAiGuidance(
                ruleType = TajweedRuleType.NONE,
                ruleName = "Standard Quranic Pronunciation",
                arabicName = "النطق الطبيعي",
                arabicContext = arabicContext,
                explanation = "Standard recitation with clear individual letter articulation (Tahqeeq), natural vowel lengths (1 Harakah for short vowels), and accurate Makharij.",
                phoneticGuidance = "Ensure each Arabic letter is pronounced from its authentic point of articulation with appropriate softness or firmness.",
                makhrajPoint = "Individual letter Makharij",
                timingAndDuration = "1 Harakah for short vowels (Fathah, Kasrah, Dammah).",
                commonMistakes = listOf(
                    "Stretching short vowels into long vowels.",
                    "Slurring consonants together without clear separation."
                ),
                practiceDrill = "Read steadily word by word observing the precise diacritics (Harakat).",
                isAiGenerated = false
            )
        }
    }
}
