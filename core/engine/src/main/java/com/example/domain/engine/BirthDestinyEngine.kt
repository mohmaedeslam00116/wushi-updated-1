package com.example.domain.engine

import com.example.data.model.ActivePhysiqueState
import com.example.data.model.AppLanguage
import com.example.data.model.BirthAndPhysiqueCatalog
import com.example.data.model.BirthDestinyBundle
import com.example.data.model.BirthOmenCatalog
import com.example.data.model.BirthOmenSpec
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.ElementMatrix
import com.example.data.model.ElementRelation
import com.example.data.model.FateStarId
import com.example.data.model.InnateTalentId
import com.example.data.model.LifeLogEntry
import com.example.data.model.MeridianProfile
import com.example.data.model.MeridianStage
import com.example.data.model.PhysiqueRarity
import com.example.data.model.RootCategory
import com.example.data.model.RootElement
import com.example.data.model.RootQualityGrade
import com.example.data.model.SpecialPhysiqueSpec
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.TalentRarity
import com.example.data.model.TechniqueInfo
import com.example.data.model.Trait
data class TalentModifierTotals(
    val cultivationSpeedMod: Double = 0.0,
    val combatPowerMod: Double = 0.0,
    val breakthroughBonus: Double = 0.0,
    val alchemyBonus: Double = 0.0,
    val dodgeBonus: Double = 0.0,
    val eventSuccessBonus: Double = 0.0,
    val smartsTrainingBonus: Int = 0,
    val healthTrainingBonus: Int = 0,
    val deviationReduction: Double = 0.0
)
data class MeridianAdvanceResult(
    val succeeded: Boolean,
    val character: Character,
    val awakenedPhysique: SpecialPhysiqueSpec? = null,
    val messageAr: String,
    val messageEn: String
)
data class SpecialRootCraftResult(
    val succeeded: Boolean,
    val character: Character,
    val messageAr: String,
    val messageEn: String
)

class BirthDestinyEngine {

    /**
     * Rolls the 5 fated birth destiny components atomically:
     * 1) Spiritual Root (including NONE option)
     * 2) Meridians (CLOSED or OPEN at birth; never CELESTIAL at birth)
     * 3) Innate Talents (weighted across all 7 rarities, Mortal to Apex)
     * 4) Fate Star
     * 5) Birth Omen (no manual selection; strictly part of Destiny)
     * Never rolls a Special Physique at birth.
     */
    fun rollBirthBundle(
        background: CharacterBackground,
        selectedTraits: List<Trait>,
        seed: Long,
        rollIndex: Int = 0,
        luckTierBonus: Int = 0
    ): BirthDestinyBundle {
        val rng = SeededRNG(seed xor (rollIndex * 2654435761L) xor background.ordinal.toLong())

        val rootProfile = rollRandomSpiritualRoot(rng, luckTierBonus)

        val initialMeridianStage = if (rng.nextBoolean((0.24 + luckTierBonus * 0.05).coerceAtMost(0.60))) MeridianStage.OPEN else MeridianStage.CLOSED
        val meridianProfile = MeridianProfile(
            stage = initialMeridianStage,
            controlStability = if (initialMeridianStage == MeridianStage.OPEN) 55 else 40
        )

        val coreTalents = selectedTraits.map { InnateTalentId.fromTrait(it) }.distinct().take(3)
        val slotsRemaining = (3 - coreTalents.size).coerceAtLeast(0)
        val rolledBonus = mutableListOf<InnateTalentId>()
        repeat(slotsRemaining) {
            val candidate = rollWeightedTalent(rng, exclude = (coreTalents + rolledBonus).toSet(), luckTierBonus = luckTierBonus)
            if (candidate != null) rolledBonus.add(candidate)
        }
        val innateTalents = (coreTalents + rolledBonus).distinct().take(3)

        val stars = FateStarId.entries
        val fateStar = stars[rng.nextInt(0 until stars.size)]

        val omens = BirthOmenCatalog.all
        val birthOmenId = omens[rng.nextInt(0 until omens.size)].id

        return BirthDestinyBundle(
            rootProfile = rootProfile,
            meridianProfile = meridianProfile,
            innateTalentIds = innateTalents,
            fateStar = fateStar,
            birthOmenId = birthOmenId,
            rollIndex = rollIndex
        )
    }

    fun rollWeightedTalent(
        rng: SeededRNG,
        exclude: Set<InnateTalentId> = emptySet(),
        luckTierBonus: Int = 0
    ): InnateTalentId? {
        val rarities = TalentRarity.entries
        val weights = rarities.map { rarity ->
            val boost = if (luckTierBonus > 0 && rarity.tierOrder >= 3) {
                1.0 + luckTierBonus * 0.35 * (rarity.tierOrder - 2)
            } else 1.0
            rarity.rollWeight * boost
        }
        val pickedRarity = rng.pickWeighted(rarities, weights) ?: TalentRarity.MORTAL
        val tierPool = BirthAndPhysiqueCatalog.talentsByRarity(pickedRarity)
            .map { it.id }
            .filter { it !in exclude }
        if (tierPool.isNotEmpty()) {
            return tierPool[rng.nextInt(0 until tierPool.size)]
        }
        val fallback = BirthAndPhysiqueCatalog.allTalents.map { it.id }.filter { it !in exclude }
        return if (fallback.isNotEmpty()) fallback[rng.nextInt(0 until fallback.size)] else null
    }

    fun talentModifiers(character: Character): TalentModifierTotals {
        val allIds = (
            character.expansion.innateTalentIds +
                character.traits.map { InnateTalentId.fromTrait(it) }
            ).distinct()
        var cult = 0.0
        var combat = 0.0
        var breakBonus = 0.0
        var alch = 0.0
        var dodge = 0.0
        var evt = 0.0
        var smarts = 0
        var health = 0
        var devRed = 0.0
        for (id in allIds) {
            val spec = BirthAndPhysiqueCatalog.talentsById[id] ?: continue
            cult += spec.cultivationSpeedMod
            combat += spec.combatPowerMod
            breakBonus += spec.breakthroughBonus
            alch += spec.alchemyBonus
            dodge += spec.dodgeBonus
            evt += spec.eventSuccessBonus
            smarts += spec.smartsTrainingBonus
            health += spec.healthTrainingBonus
            devRed += spec.deviationReduction
        }
        return TalentModifierTotals(
            cultivationSpeedMod = cult.coerceAtLeast(-0.35),
            combatPowerMod = combat.coerceAtLeast(-0.20),
            breakthroughBonus = breakBonus.coerceIn(-0.15, 0.45),
            alchemyBonus = alch.coerceIn(-0.10, 0.50),
            dodgeBonus = dodge.coerceIn(0.0, 0.35),
            eventSuccessBonus = evt.coerceIn(-0.10, 0.35),
            smartsTrainingBonus = smarts.coerceIn(0, 10),
            healthTrainingBonus = health.coerceIn(0, 10),
            deviationReduction = devRed.coerceIn(0.0, 0.25)
        )
    }

    fun rollRandomSpiritualRoot(rng: SeededRNG, luckTierBonus: Int = 0): SpiritualRootProfile {
        val roll = (rng.nextDouble() + luckTierBonus * 0.04).coerceAtMost(0.999)
        val quality = rollQualityGrade(rng, luckTierBonus)
        val noneThreshold = (0.22 - luckTierBonus * 0.04).coerceAtLeast(0.06)
        return when {
            roll < noneThreshold -> SpiritualRootProfile() // NONE (~22% base)
            roll < 0.56 -> {
                val traditional = RootElement.entries.filter { it.isTraditional }
                val el = traditional[rng.nextInt(0 until traditional.size)]
                SpiritualRootProfile.single(el, quality)
            }
            roll < 0.78 -> {
                val traditional = RootElement.entries.filter { it.isTraditional }
                val first = traditional[rng.nextInt(0 until traditional.size)]
                val second = (traditional - first).let { it[rng.nextInt(0 until it.size)] }
                SpiritualRootProfile.dual(first, second, quality)
            }
            roll < 0.90 -> {
                val traditional = RootElement.entries.filter { it.isTraditional }
                val count = if (rng.nextBoolean(0.65)) 3 else 4
                val els = rng.shuffle(traditional).take(count)
                val q = if (quality.order > RootQualityGrade.HIGH.order) RootQualityGrade.HIGH else quality
                SpiritualRootProfile(
                    category = RootCategory.MULTI,
                    elements = els,
                    quality = q,
                    purity = 35 + q.order * 5,
                    nameEn = "Multi-Element Root (${els.joinToString("/") { it.labelEn }})",
                    nameAr = "جذر متعدد العناصر (${els.joinToString(" / ") { it.labelAr }})",
                    nameZh = "${els.size}灵根",
                    descEn = "Resonates across ${els.size} elements, offering broad versatility at the cost of slower refinement per element.",
                    descAr = "يتجاوب مع ${els.size} عناصر، يمنح خيارات واسعة لكنه يتطلب توازناً وصقلاً أبطأ.",
                    effectsSummaryEn = "Can learn arts from ${els.joinToString(", ") { it.labelEn }} (${q.labelEn}).",
                    effectsSummaryAr = "يدعم تقنيات ${els.joinToString("، ") { it.labelAr }} (${q.labelAr}).",
                    weaknessesEn = "Slower single-element condensation speed than a pure single root.",
                    weaknessesAr = "وتيرة الصقل المفرد أبطأ من الجذر المفرد النقي."
                )
            }
            roll < 0.97 -> {
                val mutatedEls = listOf(RootElement.LIGHTNING, RootElement.ICE, RootElement.WIND, RootElement.LIGHT, RootElement.DARK, RootElement.POISON, RootElement.SOUND)
                val el = mutatedEls[rng.nextInt(0 until mutatedEls.size)]
                SpiritualRootProfile(
                    category = RootCategory.MUTATED,
                    elements = listOf(el),
                    quality = if (quality.order < RootQualityGrade.MEDIUM.order) RootQualityGrade.MEDIUM else quality,
                    purity = 52 + quality.order * 5,
                    isMutated = true,
                    nameEn = "Mutated ${el.labelEn} Root",
                    nameAr = "جذر ${el.labelAr} متحوّر",
                    nameZh = "变异${el.labelZh}灵根",
                    descEn = "A rare spiritual mutation attuned to ${el.labelEn}, sharp in specialized arts yet demanding strict stability.",
                    descAr = "تحوّر روحي نادر يتجاوب مع عنصر ${el.labelAr}، قوي في مساره لكنه يحتاج إلى تحكم واستقرار واعٍ.",
                    effectsSummaryEn = "High affinity with ${el.labelEn} techniques (${quality.labelEn}).",
                    effectsSummaryAr = "توافق مرتفع مع تقنيات ${el.labelAr} (${quality.labelAr}).",
                    weaknessesEn = "Higher control difficulty when meridian stability dips.",
                    weaknessesAr = "يرتفع خطر هدر الطاقة عند ضعف استقرار خطوط الطول."
                )
            }
            else -> {
                val aberrantEls = listOf(RootElement.VOID, RootElement.TIME, RootElement.STARS, RootElement.LIFE)
                val el = aberrantEls[rng.nextInt(0 until aberrantEls.size)]
                SpiritualRootProfile(
                    category = RootCategory.ABERRANT,
                    elements = listOf(el),
                    quality = if (quality.order < RootQualityGrade.HIGH.order) RootQualityGrade.HIGH else quality,
                    purity = 58 + quality.order * 5,
                    isMutated = true,
                    nameEn = "Aberrant ${el.labelEn} Root",
                    nameAr = "جذر ${el.labelAr} شاذ",
                    nameZh = "异种${el.labelZh}灵根",
                    descEn = "An uncommon aberrant root outside conventional five-element classifications.",
                    descAr = "جذر شاذ نادر خارج التصنيف العنصري المعتاد، يتطلب شروط تعلم واضحة وتوازناً دقيقاً.",
                    effectsSummaryEn = "Unlocks specialized ${el.labelEn} interactions and rare relic resonance.",
                    effectsSummaryAr = "يفتح تفاعلات متخصصة مع تقنيات وموروثات ${el.labelAr}.",
                    weaknessesEn = "Strict learning prerequisites; incompatible elements cause sharp instability.",
                    weaknessesAr = "شروط تعلم صارمة؛ العناصر المتنافرة تسبب اضطراباً واضحاً."
                )
            }
        }
    }

    private fun rollQualityGrade(rng: SeededRNG, luckTierBonus: Int = 0): RootQualityGrade {
        val r = (rng.nextDouble() + luckTierBonus * 0.055).coerceAtMost(0.999)
        return when {
            r < 0.14 -> RootQualityGrade.POOR
            r < 0.34 -> RootQualityGrade.LOW
            r < 0.62 -> RootQualityGrade.MEDIUM
            r < 0.80 -> RootQualityGrade.HIGH
            r < 0.91 -> RootQualityGrade.PURE
            r < 0.96 -> RootQualityGrade.SUPREME_PURE
            r < 0.99 -> RootQualityGrade.CELESTIAL
            else -> RootQualityGrade.IMMORTAL
        }
    }

    /**
     * Generates a chronological, consistent, spoiler-free birth narrative (Section 11).
     */
    fun buildBirthNarratives(
        name: String,
        background: CharacterBackground,
        root: SpiritualRootProfile,
        meridian: MeridianProfile,
        talentIds: List<InnateTalentId>,
        fateStar: FateStarId,
        baseHealth: Int,
        baseSmarts: Int
    ): Pair<String, String> {
        val mainTalentSpec = talentIds.lastOrNull()?.let { BirthAndPhysiqueCatalog.specFor(it) }
            ?: talentIds.firstOrNull()?.let { BirthAndPhysiqueCatalog.specFor(it) }

        val (bgIntroAr, bgIntroEn) = when (background) {
            CharacterBackground.ORPHAN ->
                "وُلدتَ باسم $name دون عائلة تحميك في أزقة المدينة المزدحمة، فتعلمت مبكراً قراءة الوجوه والاعتماد على نفسك للنجاة في المواسم القاسية." to
                    "Born as $name with no household to shelter you, you grew up navigating busy lanes alone and relying on quick wit to survive harsh seasons."
            CharacterBackground.PEASANT ->
                "وُلدتَ باسم $name في أسرة فلاحية فقيرة تعمل في الحقول عند أطراف المقاطعة. لم تكن عائلتك تملك أرضاً واسعة، وكانت المواسم الجيدة بالكاد تكفي لسداد الديون." to
                    "Born as $name to a poor peasant household working small fields at the county's edge, every good harvest barely covered household debts."
            CharacterBackground.MIDDLE_CLASS ->
                "وُلدتَ باسم $name في أسرة متوسطة مستقرة وفرت لك قدراً من التعليم والغذاء الجيد، مع بقاء العائلة بعيدة عن حصانة الطوائف الكبرى." to
                    "Born as $name into a steady middle-class home with modest books and stable meals, though still exposed to the storms of rival sects."
            CharacterBackground.MARTIAL_FAMILY ->
                "وُلدتَ باسم $name في دارٍ عُرفت بالانضباط القتالي وتوارث الأسلحة، حيث استيقظت منذ طفولتك على وقع التدريب في الفناء." to
                    "Born as $name into a martial household of sparring yards and ancestral weapons, discipline shaped your days before your elders."
            CharacterBackground.MERCHANT_FAMILY ->
                "وُلدتَ باسم $name وسط دفاتر القوافل ومخازن الحرير في أسرة تجارية، حيث تقاس الخطوات بالحساب والوعود المكتوبة." to
                    "Born as $name among trade ledgers and silk storehouses, you learned early how silver and alliances move across provinces."
            CharacterBackground.FALLEN_FAMILY ->
                "وُلدتَ باسم $name حاملاً اسماً عريقاً فقد نفوذه القديم ولم يبقَ منه إلا أثر ناقص وذكريات يختلف الناس حولها." to
                    "Born as $name into a fallen house holding a once-renowned name, an incomplete heirloom, and divided whispers across Jianghu."
            CharacterBackground.NOBLE_SERVANT ->
                "وُلدتَ باسم $name في كنف أسرة من خدم قصر كبير، تتعلم الصمت والملاحظة الدقيقة وسط شؤون الأسياد المتشابكة." to
                    "Born as $name among retainers of a great estate, sharp observation inside court corridors became second nature."
            CharacterBackground.SMALL_SCHOOL_STUDENT ->
                "وُلدتَ باسم $name ثم التحقتَ باكراً بمدرسة قتالية متواضعة تتقاسم فيها ساحات التدريب مع معلم حريص وتلاميذ بسطاء." to
                    "Born as $name and placed early in a humble martial school, you trained beside fellow disciples under a watchful teacher."
            CharacterBackground.HERBAL_FAMILY ->
                "وُلدتَ باسم $name في أسرة تجمع الأعشاب الجبلية وتجففها بعناية، فامتلأت طفولتك بروائح الجذور والهاون." to
                    "Born as $name to an herbalist family sorting mountain roots and drying leaves, medicinal scents marked your earliest memories."
            CharacterBackground.BORDER_VILLAGE ->
                "وُلدتَ باسم $name في قرية حدودية تراقب البراري والمسالك الوعرة، حيث يتعلم الأبناء التحمل وقراءة آثار الوحوش باكراً." to
                    "Born as $name in a frontier village watching wild trails, hardship taught endurance and cautious vigilance."
            CharacterBackground.WANDERING_SWORDSMAN ->
                "وُلدتَ باسم $name ثم رافقتَ مبارزاً متجولاً قليل الكلام علّمك الانضباط والمبدأ الأول للسيف دون إتمام مخطوطته." to
                    "Born as $name and apprenticed young to a quiet wandering swordsman, you learned stance and blade discipline on dusty roads."
            CharacterBackground.FAILED_ALCHEMY_HEIR ->
                "وُلدتَ باسم $name لأسرة أورثتك ورشة كيمياء متصدعة وفرناً مشروخاً وديوناً قديمة مع وصفة ناقصة تنتظر من يفكها." to
                    "Born as $name to a declining workshop leaving behind a cracked cauldron, old debts, and an incomplete formula."
        }

        val talentSentenceAr = if (mainTalentSpec != null) {
            "منذ سنواتك الأولى برزت فيك سمة «${mainTalentSpec.nameAr}» (${mainTalentSpec.visibleDescAr})؛ ولم يرَ فيها المحيطون بك معجزة فورية بقدر ما كانت استعداداً شخصياً يرافق يومك (الجسد $baseHealth، الفهم $baseSmarts)."
        } else {
            "نشأتَ بقدرات متوازنة (الجسد $baseHealth، الفهم $baseSmarts) دون ادعاء تفوق مبكر."
        }
        val talentSentenceEn = if (mainTalentSpec != null) {
            "Early on, '${mainTalentSpec.nameEn}' stood out (${mainTalentSpec.visibleDescEn})—seen not as a miracle, but as a practical inclination alongside Body $baseHealth and Mind $baseSmarts."
        } else {
            "You grew with steady mortal faculties (Body $baseHealth, Mind $baseSmarts)."
        }

        val rootAndMeridianAr = if (!root.hasRoot()) {
            val meridNote = if (meridian.stage == MeridianStage.OPEN) {
                "ورغم أن فحصاً مبكراً كشف انفتاحاً أولياً في خطوط طولك، تبيّن أنك لا تملك جذراً روحياً يلتقط تشي السماء والأرض، فبقي طريقك مفتوحاً نحو الجيانغهو والفنون الجسدية حتى يشاء القدر أو تُفتح نادراً فرصة لإيقاظ جذر."
            } else {
                "أظهر الفحص الأولي أنك بلا جذر روحي وأن خطوط طولك ما زالت مغلقة، ما يعني أن زراعة التشي مغلقة أمامك الآن، لكن مسارات الجيانغهو وصقل الجسد والبحث عن الموروثات تبقى مفتوحة تماماً."
            }
            meridNote
        } else {
            val meridNote = if (meridian.stage == MeridianStage.OPEN) {
                "ولم تقف المسارات عائقاً طويلاً؛ فقد بدت خطوط طولك مفتوحة بصورة أولية تسمح ببدء التمرير التدريجي للتشي بعد التدريب."
            } else {
                "غير أن الفاحص حذّر من أن خطوط طولك ما زالت «مغلقة»، فبقيت الطاقة كامنة لا تدور بانتظام حتى تجد طريقاً لفتحها وصقلها."
            }
            "عند بلوغك سن الملاحظة لاحظ عارفٌ بالطاقة وجود «${root.nameAr}» بدرجة (${root.quality.labelAr}). $meridNote"
        }

        val rootAndMeridianEn = if (!root.hasRoot()) {
            if (meridian.stage == MeridianStage.OPEN) {
                "Though your meridians showed early openness, no Spiritual Root was found—closing true Qi cultivation for now while leaving Jianghu arts, body conditioning, and rare awakening paths open."
            } else {
                "Examination showed neither a Spiritual Root nor open meridians; true Qi cultivation remains sealed, yet mortal crafts, Jianghu combat, and rare awakening leads remain wide open."
            }
        } else {
            val meridNote = if (meridian.stage == MeridianStage.OPEN) {
                "Your meridians also showed early Stage 2 openness, ready for foundational circulation once training begins."
            } else {
                "However, your meridians remained Closed—leaving ambient Qi dormant until you train, treat, or unlock them."
            }
            "When checked for spiritual affinity, an elder noted '${root.nameEn}' of ${root.quality.labelEn} quality. $meridNote"
        }

        val starAr = "ومع انطلاق خطواتك الأولى أشار طالع «${fateStar.nameAr}» إلى نوع التحديات التي قد تعترض طريقك: ${fateStar.omenHintAr} لم يكن النجم وعداً بالانتصار المجاني، بل علامة على طبيعة الأبواب والاختبارات التي ستتقاطع مع حياتك."
        val starEn = "At your journey's threshold, '${fateStar.nameEn}' cast its quiet omen: ${fateStar.omenHintEn} It promised no free victories—only the pattern of crossroads ahead."

        val ar = "$bgIntroAr\n\n$talentSentenceAr $rootAndMeridianAr\n\n$starAr"
        val en = "$bgIntroEn\n\n$talentSentenceEn $rootAndMeridianEn\n\n$starEn"
        return ar to en
    }

    /**
     * Advances meridians to the next stage using existing stats (Body/health, comprehension/smarts, Qi, silver)
     * and executes the ONE-TIME Special Physique roll upon reaching CELESTIAL (Stage 4).
     */
    fun advanceMeridians(character: Character, rng: SeededRNG): MeridianAdvanceResult {
        val currentStage = character.expansion.meridianProfile.stage
        val health = character.stats.health
        val smarts = character.stats.smarts
        val comp = character.cultivation.comprehension
        val qi = character.stats.qi
        val silver = character.stats.wealth

        return when (currentStage) {
            MeridianStage.CLOSED -> {
                if (health < 60 || smarts < 45 || silver < 80L) {
                    return MeridianAdvanceResult(
                        succeeded = false,
                        character = character,
                        messageAr = "فتح خطوط الطول يتطلب: الجسد 60+ (الحالي $health)، الفهم/الذكاء 45+ (الحالي $smarts)، و80 فضة.",
                        messageEn = "Opening Meridians requires Body >= 60 ($health), Smarts >= 45 ($smarts), and 80 Silver."
                    )
                }
                val nextChar = character.copy(
                    stats = character.stats.copy(wealth = silver - 80L).clamped(),
                    cultivation = character.cultivation.copy(meridians = maxOf(character.cultivation.meridians, 45)),
                    expansion = character.expansion.copy(
                        meridianProfile = character.expansion.meridianProfile.copy(
                            stage = MeridianStage.OPEN,
                            controlStability = 62
                        )
                    ),
                    lifeLog = (listOf(
                        LifeLogEntry(
                            age = character.currentAge,
                            textEn = "Opened Meridians (Stage 2: Open Meridians).",
                            textAr = "انفتحت مساراتك الداخلية إلى «خطوط الطول المفتوحة» (المرحلة ٢).",
                            textZh = "打通经脉，步入经脉初通境。",
                            isMilestone = true
                        )
                    ) + character.lifeLog).take(120)
                )
                MeridianAdvanceResult(
                    succeeded = true,
                    character = nextChar,
                    messageAr = "ارتقت خطوط طولك إلى المرحلة الثانية: خطوط الطول المفتوحة!",
                    messageEn = "Advanced to Stage 2: Open Meridians!"
                )
            }

            MeridianStage.OPEN -> {
                if (health < 72 || comp < 28 || qi < 35 || silver < 160L) {
                    return MeridianAdvanceResult(
                        succeeded = false,
                        character = character,
                        messageAr = "بلوغ خطوط الطول المتناغمة يتطلب: الجسد 72+ ($health)، الاستيعاب 28+ ($comp)، التشي 35+ ($qi)، و160 فضة.",
                        messageEn = "Harmonious Meridians require Body >= 72 ($health), Comprehension >= 28 ($comp), Qi >= 35 ($qi), and 160 Silver."
                    )
                }
                val nextChar = character.copy(
                    stats = character.stats.copy(wealth = silver - 160L).clamped(),
                    cultivation = character.cultivation.copy(meridians = maxOf(character.cultivation.meridians, 72)),
                    expansion = character.expansion.copy(
                        meridianProfile = character.expansion.meridianProfile.copy(
                            stage = MeridianStage.HARMONIOUS,
                            controlStability = 82
                        )
                    ),
                    lifeLog = (listOf(
                        LifeLogEntry(
                            age = character.currentAge,
                            textEn = "Synchronized Meridians into Stage 3: Harmonious Meridians.",
                            textAr = "انتظمت مساراتك في المرحلة الثالثة: «خطوط الطول المتناغمة»!",
                            textZh = "经脉圆融贯通，步入经脉调和境。",
                            isMilestone = true
                        )
                    ) + character.lifeLog).take(120)
                )
                MeridianAdvanceResult(
                    succeeded = true,
                    character = nextChar,
                    messageAr = "بلغت المرحلة الثالثة: خطوط الطول المتناغمة!",
                    messageEn = "Reached Stage 3: Harmonious Meridians!"
                )
            }

            MeridianStage.HARMONIOUS -> {
                val dantianStable = character.expansion.dantian.stability >= 75 || character.cultivation.rank >= 4
                if (health < 84 || comp < 45 || qi < 55 || !dantianStable || silver < 300L) {
                    return MeridianAdvanceResult(
                        succeeded = false,
                        character = character,
                        messageAr = "بلوغ الخطوط السماوية يتطلب: الجسد 84+ ($health)، الاستيعاب 45+ ($comp)، التشي 55+ ($qi)، استقرار دانتيان 75+ أو رتبة 4+، و300 فضة.",
                        messageEn = "Celestial Meridians require Body >= 84 ($health), Comprehension >= 45 ($comp), Qi >= 55 ($qi), Dantian stability >= 75 or Rank >= 4, and 300 Silver."
                    )
                }
                val baseAdvanced = character.copy(
                    stats = character.stats.copy(wealth = silver - 300L).clamped(),
                    cultivation = character.cultivation.copy(meridians = 100),
                    expansion = character.expansion.copy(
                        meridianProfile = character.expansion.meridianProfile.copy(
                            stage = MeridianStage.CELESTIAL,
                            controlStability = 96
                        )
                    )
                )
                val (afterRoll, rolledSpec) = triggerCelestialPhysiqueRoll(baseAdvanced, rng)
                val msgAr = if (rolledSpec != null) {
                    "بلغت الخطوط السماوية واستيقظت في جسدك بنية: ${rolledSpec.nameAr} (${rolledSpec.rarity.labelAr})!"
                } else {
                    "بلغت الخطوط السماوية وتطورت بنيتك الجسدية الحالية دون تكديس بنية ثانية!"
                }
                val msgEn = if (rolledSpec != null) {
                    "Reached Celestial Meridians and awakened: ${rolledSpec.nameEn} (${rolledSpec.rarity.labelEn})!"
                } else {
                    "Reached Celestial Meridians and evolved your existing Special Physique!"
                }
                MeridianAdvanceResult(
                    succeeded = true,
                    character = afterRoll,
                    awakenedPhysique = rolledSpec,
                    messageAr = msgAr,
                    messageEn = msgEn
                )
            }

            MeridianStage.CELESTIAL -> MeridianAdvanceResult(
                succeeded = false,
                character = character,
                messageAr = "لقد بلغت بالفعل أقصى مرحلة لخطوط الطول: الخطوط السماوية.",
                messageEn = "You have already attained Stage 4: Celestial Meridians."
            )
        }
    }

    /**
     * Executed ONCE when reaching CELESTIAL Meridians (Section 5.5 & Section 6.3).
     * Never grants a Spiritual Root if root is NONE.
     * If player already earned a Special Physique from a secret arc, evolves/stabilizes it instead of stacking 2.
     */
    fun triggerCelestialPhysiqueRoll(
        character: Character,
        rng: SeededRNG
    ): Pair<Character, SpecialPhysiqueSpec?> {
        val m = character.expansion.meridianProfile
        if (m.celestialRollExecuted) return character to null

        val existing = character.expansion.specialPhysique
        if (existing != null) {
            val existingSpec = BirthAndPhysiqueCatalog.physiquesById[existing.physiqueId]
            val logAr = "عند بلوغ الخطوط السماوية (المرحلة ٤)، تعززت بنيتك الحالية «${existingSpec?.nameAr ?: existing.physiqueId}» واستقرت دون منح بنية ثانية."
            val logEn = "Upon reaching Celestial Meridians (Stage 4), your existing '${existingSpec?.nameEn ?: existing.physiqueId}' evolved & stabilized (no dual physique stacking)."
            val updatedPhys = existing.copy(
                evolvedStage = existing.evolvedStage + 1,
                evolutionHistory = existing.evolutionHistory + logAr
            )
            val updatedChar = character.copy(
                expansion = character.expansion.copy(
                    specialPhysique = updatedPhys,
                    meridianProfile = m.copy(
                        stage = MeridianStage.CELESTIAL,
                        celestialRollExecuted = true,
                        celestialRollLogAr = logAr,
                        celestialRollLogEn = logEn
                    )
                ),
                lifeLog = (listOf(
                    LifeLogEntry(character.currentAge, logEn, logAr, "天脉通玄：巩固既有灵体。", isMilestone = true)
                ) + character.lifeLog).take(120)
            )
            return updatedChar to null
        }

        val picked = rollWeightedPhysique(rng)
        val logAr = "سحب الخطوط السماوية (المرحلة ٤): استيقظت «${picked.nameAr}» [${picked.rarity.labelAr}] — السبب: بلوغ الخطوط السماوية."
        val logEn = "Celestial Meridians Roll (Stage 4): Awakened '${picked.nameEn}' [${picked.rarity.labelEn}] — Reason: Attained Celestial Meridians."
        val active = ActivePhysiqueState(
            physiqueId = picked.id,
            evolvedStage = 1,
            acquiredAge = character.currentAge,
            acquiredStageLabel = MeridianStage.CELESTIAL.labelAr,
            sourceAr = "بلوغ المرحلة الرابعة: الخطوط السماوية",
            sourceEn = "Attained Stage 4: Celestial Meridians"
        )
        val updatedChar = character.copy(
            expansion = character.expansion.copy(
                specialPhysique = active,
                meridianProfile = m.copy(
                    stage = MeridianStage.CELESTIAL,
                    celestialRollExecuted = true,
                    celestialRollLogAr = logAr,
                    celestialRollLogEn = logEn
                )
            ),
            lifeLog = (listOf(
                LifeLogEntry(character.currentAge, logEn, logAr, "天脉觉醒：${picked.nameZh}。", isMilestone = true)
            ) + character.lifeLog).take(120)
        )
        return updatedChar to picked
    }

    fun rollWeightedPhysique(rng: SeededRNG): SpecialPhysiqueSpec {
        val r = rng.nextDouble()
        val rarity = when {
            r < 0.35 -> PhysiqueRarity.COMMON
            r < 0.65 -> PhysiqueRarity.RARE
            r < 0.87 -> PhysiqueRarity.VERY_RARE
            else -> PhysiqueRarity.LEGENDARY
        }
        val pool = BirthAndPhysiqueCatalog.physiquesByRarity(rarity)
        return pool[rng.nextInt(0 until pool.size)]
    }

    /**
     * Grants or replaces (story evolution) the single active Special Physique slot.
     * Strictly enforces max 1 active Special Physique and NEVER grants Qi cultivation / Spiritual Root.
     */
    fun grantOrReplacePhysique(
        character: Character,
        physiqueId: String,
        sourceAr: String,
        sourceEn: String,
        hasSubmissionChain: Boolean = false
    ): Character {
        val spec = BirthAndPhysiqueCatalog.physiquesById[physiqueId] ?: return character
        val prev = character.expansion.specialPhysique
        val history = prev?.evolutionHistory?.toMutableList() ?: mutableListOf()
        val logAr: String
        val logEn: String
        val nextPhys = if (prev != null && prev.physiqueId != physiqueId) {
            val prevNameAr = BirthAndPhysiqueCatalog.physiquesById[prev.physiqueId]?.nameAr ?: prev.physiqueId
            val prevNameEn = BirthAndPhysiqueCatalog.physiquesById[prev.physiqueId]?.nameEn ?: prev.physiqueId
            logAr = "تحوّل جسدي نادر: استُبدلت «$prevNameAr» وتطورت إلى «${spec.nameAr}» عبر $sourceAr (لا تُجمع بنيتان معاً)."
            logEn = "Body Evolution: '$prevNameEn' transformed into '${spec.nameEn}' via $sourceEn (max 1 active physique)."
            history.add(logAr)
            ActivePhysiqueState(
                physiqueId = physiqueId,
                evolvedStage = prev.evolvedStage + 1,
                hasSubmissionChain = hasSubmissionChain,
                acquiredAge = character.currentAge,
                acquiredStageLabel = character.expansion.meridianProfile.stage.labelAr,
                sourceAr = sourceAr,
                sourceEn = sourceEn,
                evolutionHistory = history
            )
        } else if (prev != null && prev.physiqueId == physiqueId) {
            logAr = "تعمّقت «${spec.nameAr}» عبر $sourceAr."
            logEn = "'${spec.nameEn}' deepened via $sourceEn."
            history.add(logAr)
            prev.copy(
                evolvedStage = prev.evolvedStage + 1,
                hasSubmissionChain = prev.hasSubmissionChain || hasSubmissionChain,
                evolutionHistory = history
            )
        } else {
            logAr = "اكتسب الجسد «${spec.nameAr}» (${spec.rarity.labelAr}) عبر $sourceAr."
            logEn = "Body awakened '${spec.nameEn}' (${spec.rarity.labelEn}) via $sourceEn."
            ActivePhysiqueState(
                physiqueId = physiqueId,
                evolvedStage = 1,
                hasSubmissionChain = hasSubmissionChain,
                acquiredAge = character.currentAge,
                acquiredStageLabel = character.expansion.meridianProfile.stage.labelAr,
                sourceAr = sourceAr,
                sourceEn = sourceEn
            )
        }
        return character.copy(
            expansion = character.expansion.copy(specialPhysique = nextPhys),
            lifeLog = (listOf(LifeLogEntry(character.currentAge, logEn, logAr, spec.nameZh, isMilestone = true)) + character.lifeLog).take(120)
        )
    }

    fun awakenRootFromStory(
        character: Character,
        category: RootCategory,
        element: RootElement,
        quality: RootQualityGrade,
        sourceAr: String,
        sourceEn: String,
        eventId: String
    ): Character {
        val base = SpiritualRootProfile.single(element, quality).copy(
            category = category,
            isMutated = category == RootCategory.MUTATED || category == RootCategory.ABERRANT,
            acquiredSourceAr = sourceAr,
            acquiredSourceEn = sourceEn,
            acquiredEventId = eventId
        )
        val logAr = "استيقاظ جذر روحي: ${base.nameAr} (${quality.labelAr}) — المصدر: $sourceAr [$eventId]."
        val logEn = "Spiritual Root Awakened: ${base.nameEn} (${quality.labelEn}) — Source: $sourceEn [$eventId]."
        return character.copy(
            expansion = character.expansion.copy(
                rootProfile = base,
                dantian = character.expansion.dantian.copy(
                    rootType = base.toLegacyRootType(),
                    rootGrowthProgress = maxOf(character.expansion.dantian.rootGrowthProgress, 20)
                )
            ),
            lifeLog = (listOf(LifeLogEntry(character.currentAge, logEn, logAr, base.nameZh, isMilestone = true)) + character.lifeLog).take(120)
        )
    }

    /**
     * Attempts crafting one of the 9 Special Roots once its named primary + supporting resources
     * and Body/Comprehension thresholds are met. Never deletes existing root on failure.
     */
    fun craftSpecialRoot(
        character: Character,
        specialRootId: String,
        rng: SeededRNG,
        sourceEventId: String = specialRootId
    ): SpecialRootCraftResult {
        val recipe = BirthAndPhysiqueCatalog.specialRootsById[specialRootId]
            ?: return SpecialRootCraftResult(false, character, "وصفة الجذر غير موجودة.", "Special root recipe not found.")

        if (character.cultivation.realm.order <= 3) {
            return SpecialRootCraftResult(
                succeeded = false,
                character = character,
                messageAr = "تشكيل ${recipe.nameAr} يتطلب بلوغ عالم أعلى من الثالث (عالم الروح الوليدة ٤+).",
                messageEn = "Crafting ${recipe.nameEn} requires Realm above 3 (Nascent Soul Realm 4+)."
            )
        }
        val st = character.stats
        if (st.qi < 150 || st.smarts < 150 || st.looks < 150 || st.reputation < 150 || st.charisma < 150) {
            return SpecialRootCraftResult(
                succeeded = false,
                character = character,
                messageAr = "تشكيل ${recipe.nameAr} يتطلب بلوغ ١٥٠ نقطة في جميع الإحصائيات الخمسة (التشي، الذكاء، المظهر، السمعة، الكاريزما).",
                messageEn = "Crafting ${recipe.nameEn} requires 150 in all 5 stats (Qi, Smarts, Looks, Reputation, Charisma)."
            )
        }
        if (!character.expansion.dantian.dantianOpened ||
            character.expansion.meridianProfile.stage.order < MeridianStage.HARMONIOUS.order
        ) {
            return SpecialRootCraftResult(
                succeeded = false,
                character = character,
                messageAr = "تشكيل ${recipe.nameAr} يتطلب فتح بحر الدانتيان وبلوغ خطوط الطول المتناغمة (المرحلة ٣) على الأقل.",
                messageEn = "Crafting ${recipe.nameEn} requires an opened Dantian and Harmonious+ Meridians (Stage 3+)."
            )
        }
        val owned = character.expansion.specialResources
        val required = listOf(recipe.primaryResourceId) + recipe.supportingResourceIds
        val missing = required.filter { (owned[it] ?: 0) <= 0 }
        if (missing.isNotEmpty()) {
            val missingNames = missing.mapNotNull { BirthAndPhysiqueCatalog.resourcesById[it]?.nameAr }.joinToString("، ")
            return SpecialRootCraftResult(
                succeeded = false,
                character = character,
                messageAr = "تشكيل ${recipe.nameAr} يتطلب الموارد النادرة التالية: $missingNames.",
                messageEn = "Crafting ${recipe.nameEn} requires: ${missing.joinToString(", ")}."
            )
        }
        if (character.stats.health < recipe.minBodyHealth || character.cultivation.comprehension < recipe.minComprehension) {
            return SpecialRootCraftResult(
                succeeded = false,
                character = character,
                messageAr = "تشكيل ${recipe.nameAr} يتطلب: الجسد ${recipe.minBodyHealth}+ والاستيعاب ${recipe.minComprehension}+.",
                messageEn = "Requires Body >= ${recipe.minBodyHealth} and Comprehension >= ${recipe.minComprehension}."
            )
        }

        val stabilityBonus = (character.expansion.dantian.stability / 200.0)
        val meridianBonus = when (character.expansion.meridianProfile.stage) {
            MeridianStage.CELESTIAL -> 0.16
            MeridianStage.HARMONIOUS -> 0.10
            MeridianStage.OPEN -> 0.04
            MeridianStage.CLOSED -> -0.08
        }
        val successOdds = (0.72 + stabilityBonus + meridianBonus).coerceIn(0.45, 0.96)
        val remainingResources = owned.toMutableMap()
        // Consume 1 supporting resource even on failure; consume all required on success
        if (!rng.nextBoolean(successOdds)) {
            val lostSupport = recipe.supportingResourceIds.first()
            val cur = (remainingResources[lostSupport] ?: 1) - 1
            if (cur <= 0) remainingResources.remove(lostSupport) else remainingResources[lostSupport] = cur
            val failedChar = character.copy(
                expansion = character.expansion.copy(
                    specialResources = remainingResources,
                    dantian = character.expansion.dantian.copy(
                        stability = (character.expansion.dantian.stability - 8).coerceAtLeast(15)
                    )
                )
            )
            return SpecialRootCraftResult(
                succeeded = false,
                character = failedChar,
                messageAr = "تشتت طقس تشكيل ${recipe.nameAr} في اللحظة الأخيرة (نقص الاستقرار)؛ فُقد مورد مساعد وبقي جذرك الحالي سليماً.",
                messageEn = "The ${recipe.nameEn} ritual dispersed due to instability; one supporting reagent was lost while your current root stayed intact."
            )
        }

        required.forEach { resId ->
            val left = (remainingResources[resId] ?: 1) - 1
            if (left <= 0) remainingResources.remove(resId) else remainingResources[resId] = left
        }

        val profile = SpiritualRootProfile(
            category = recipe.category,
            elements = recipe.elements,
            quality = recipe.quality,
            purity = 75 + recipe.quality.order * 3,
            specialRootId = recipe.id,
            nameEn = recipe.nameEn,
            nameAr = recipe.nameAr,
            nameZh = recipe.nameZh,
            descEn = recipe.descEn,
            descAr = recipe.descAr,
            effectsSummaryEn = recipe.effectsEn,
            effectsSummaryAr = recipe.effectsAr,
            weaknessesEn = recipe.weaknessEn,
            weaknessesAr = recipe.weaknessAr,
            acquiredSourceEn = "Special Root Ritual (${recipe.arcId})",
            acquiredSourceAr = "طقس تشكيل الجذر المميز (${recipe.arcId})",
            acquiredEventId = sourceEventId,
            isMutated = recipe.category == RootCategory.MUTATED || recipe.category == RootCategory.ABERRANT
        )

        val logAr = "تشكّل الجذر المميز: ${profile.nameAr} (${profile.quality.labelAr}) عبر ${recipe.arcId}!"
        val logEn = "Special Root Forged: ${profile.nameEn} (${profile.quality.labelEn}) via ${recipe.arcId}!"

        val nextChar = character.copy(
            expansion = character.expansion.copy(
                rootProfile = profile,
                specialResources = remainingResources,
                dantian = character.expansion.dantian.copy(
                    rootType = profile.toLegacyRootType(),
                    rootGrowthProgress = maxOf(character.expansion.dantian.rootGrowthProgress, 45),
                    purity = maxOf(character.expansion.dantian.purity, profile.purity)
                )
            ),
            lifeLog = (listOf(LifeLogEntry(character.currentAge, logEn, logAr, profile.nameZh, isMilestone = true)) + character.lifeLog).take(120)
        )
        return SpecialRootCraftResult(true, nextChar, logAr, logEn)
    }

    /**
     * Maps existing and expanded techniques to elemental affinities for ElementMatrix evaluation.
     */
    fun elementsForTechnique(tech: TechniqueInfo): List<RootElement> = when {
        tech.id.contains("nine_yang") || tech.id.contains("sun") || tech.id.contains("flame") -> listOf(RootElement.FIRE, RootElement.YANG)
        tech.id.contains("lunar") || tech.id.contains("frost") || tech.id.contains("ice") -> listOf(RootElement.ICE, RootElement.YIN)
        tech.id.contains("lotus") || tech.id.contains("cloud") || tech.id.contains("lingbo") -> listOf(RootElement.WATER, RootElement.WIND)
        tech.id.contains("wudang_internal") || tech.id.contains("tai_chi") -> listOf(RootElement.YIN, RootElement.YANG)
        tech.id.contains("wudang_sword") || tech.id.contains("damo") || tech.id.contains("sword") -> listOf(RootElement.METAL)
        tech.id.contains("northern_darkness") || tech.id.contains("shadow") -> listOf(RootElement.DARK, RootElement.YIN)
        tech.id.contains("thunder") || tech.id.contains("lightning") -> listOf(RootElement.LIGHTNING)
        tech.id.contains("blood") || tech.id.contains("crimson") -> listOf(RootElement.BLOOD)
        tech.id.contains("poison") || tech.id.contains("tang") -> listOf(RootElement.POISON)
        tech.id.contains("vajra") || tech.id.contains("yijin") -> listOf(RootElement.EARTH, RootElement.METAL)
        else -> emptyList()
    }

    fun evaluatePhysiqueRootCompatibility(character: Character): ElementRelation {
        val root = character.expansion.rootProfile
        val physId = character.expansion.specialPhysique?.physiqueId ?: return ElementRelation.NEUTRAL
        val phys = BirthAndPhysiqueCatalog.physiquesById[physId] ?: return ElementRelation.NEUTRAL
        if (!root.hasRoot()) return ElementRelation.NEUTRAL
        if (phys.compatibleElements.any { it in root.elements }) return ElementRelation.SYNERGY
        if (phys.conflictElements.any { it in root.elements }) {
            return if (character.expansion.meridianProfile.stage.order >= MeridianStage.HARMONIOUS.order) {
                ElementRelation.CONFLICT_MODERATE
            } else ElementRelation.CONFLICT_SEVERE
        }
        return ElementRelation.NEUTRAL
    }

    /**
     * Checks if an existing `Character` has a Spiritual Root (supporting both `rootProfile` and legacy `dantian.rootType`).
     */
    fun hasSpiritualRoot(character: Character): Boolean =
        character.expansion.rootProfile.hasRoot() ||
            character.expansion.dantian.rootType != com.example.data.model.SpiritualRootType.NONE

    /**
     * Resolves effective SpiritualRootProfile cleanly even on legacy saves created before `rootProfile` existed.
     */
    fun effectiveRootProfile(character: Character): SpiritualRootProfile =
        if (character.expansion.rootProfile.hasRoot()) {
            character.expansion.rootProfile
        } else {
            SpiritualRootProfile.fromLegacy(character.expansion.dantian.rootType)
        }
}
