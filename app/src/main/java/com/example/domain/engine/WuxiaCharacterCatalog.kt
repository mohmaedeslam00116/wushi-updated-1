package com.example.domain.engine

import com.example.data.model.AppLanguage
import com.example.data.model.Gender
import com.example.data.model.NpcGoal
import com.example.data.model.NpcRelationship
import com.example.data.model.Realm
import com.example.data.model.RegionId
import com.example.data.model.RelationshipType
import com.example.data.model.Trait

data class HeroPreset(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val nameZh: String,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val backstoryEn: String,
    val backstoryAr: String,
    val backstoryZh: String,
    val gender: Gender,
    val regionId: RegionId,
    val traits: List<Trait>,
    val bonusSilver: Long
) {
    fun name(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.CHINESE -> nameZh
    }

    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.ENGLISH -> titleEn
        AppLanguage.CHINESE -> titleZh
    }

    fun backstory(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> backstoryAr
        AppLanguage.ENGLISH -> backstoryEn
        AppLanguage.CHINESE -> backstoryZh
    }
}

data class DesignedNpcTemplate(
    val id: String,
    val name: String,
    val gender: Gender,
    val titleEn: String,
    val titleAr: String,
    val titleZh: String,
    val bioEn: String,
    val bioAr: String,
    val bioZh: String,
    val sectId: String?,
    val realm: Realm,
    val traits: List<Trait>,
    val goal: NpcGoal,
    val preferredTypes: Set<RelationshipType>
)

data class TournamentFighter(
    val nameEn: String,
    val nameAr: String,
    val nameZh: String
)

object WuxiaCharacterCatalog {

    val heroPresets: List<HeroPreset> = listOf(
        HeroPreset(
            id = "preset_wudang_disciple",
            nameEn = "Shen Qingxiao",
            nameAr = "شين تشينغشياو",
            nameZh = "沈清霄",
            titleEn = "Quiet Mountain Disciple",
            titleAr = "تلميذ الجبل الصامت",
            titleZh = "云山静修弟子",
            backstoryEn = "Raised near misty pine peaks with a keen mind for internal breathing and sword forms.",
            backstoryAr = "نشأ قرب قمم الصنوبر الضبابية بذهن متقد لفنون التنفس الداخلي والسيف.",
            backstoryZh = "自幼长于苍松云海之间，精于吐纳剑理。",
            gender = Gender.MALE,
            regionId = RegionId.MOUNTAINS,
            traits = listOf(Trait.GENIUS, Trait.AMBITIOUS),
            bonusSilver = 60L
        ),
        HeroPreset(
            id = "preset_silk_heiress",
            nameEn = "Su Wanqing",
            nameAr = "سو وان تشينغ",
            nameZh = "苏婉清",
            titleEn = "Silk Caravan Heiress",
            titleAr = "وريثة قوافل الحرير",
            titleZh = "锦绣商行千金",
            backstoryEn = "Grew up among Luoyang ledger houses, reading people as sharply as market prices.",
            backstoryAr = "ترعرعت بين بيوت التجارة في لويانغ، تقرأ نوايا الناس بدقة قراءتها للأسعار.",
            backstoryZh = "长于洛阳商贾世家，洞悉人心亦通商道。",
            gender = Gender.FEMALE,
            regionId = RegionId.CENTRAL_PLAINS,
            traits = listOf(Trait.BEAUTIFUL, Trait.CUNNING),
            bonusSilver = 220L
        ),
        HeroPreset(
            id = "preset_alley_orphan",
            nameEn = "Gu Chen",
            nameAr = "غو تشين",
            nameZh = "顾尘",
            titleEn = "Harbor Alley Brawler",
            titleAr = "مقاتل أزقة الميناء",
            titleZh = "长风港布衣少年",
            backstoryEn = "Forged by dockside hardship, unyielding in spirit and quick to defend the weak.",
            backstoryAr = "صقلته قسوة أزقة الموانئ، لا ينكسر عزمه ويسارع لنصرة الضعفاء.",
            backstoryZh = "出身码头市井，性情刚毅，最重江湖义气。",
            gender = Gender.MALE,
            regionId = RegionId.COASTS,
            traits = listOf(Trait.BRAVE, Trait.AMBITIOUS),
            bonusSilver = 0L
        ),
        HeroPreset(
            id = "preset_crimson_sword",
            nameEn = "Lin Yuehan",
            nameAr = "لين يوهان",
            nameZh = "林月寒",
            titleEn = "Bamboo Grove Swordmistress",
            titleAr = "سيدة سيف غابة الخيزران",
            titleZh = "翠竹冷剑",
            backstoryEn = "Trained beneath emerald bamboo canopies, blending swift footwork with icy precision.",
            backstoryAr = "تدرّبت تحت ظلال الخيزران، تجمع بين خفة الحركة ودقة السيف الجليدية.",
            backstoryZh = "习剑于幽篁深处，身法飘逸而剑意冷峻。",
            gender = Gender.FEMALE,
            regionId = RegionId.FORESTS,
            traits = listOf(Trait.BRAVE, Trait.GENIUS),
            bonusSilver = 80L
        ),
        HeroPreset(
            id = "preset_apothecary",
            nameEn = "Bai Moxuan",
            nameAr = "باي موشوان",
            nameZh = "白墨轩",
            titleEn = "Wandering Apothecary",
            titleAr = "العشّاب الحكيم",
            titleZh = "悬壶游医",
            backstoryEn = "Apprenticed to herb gatherers, seeking longevity secrets in ancient medical scrolls.",
            backstoryAr = "تتلمذ على أيدي جامعي الأعشاب، يبحث عن أسرار طول العمر في المخطوطات الطبية.",
            backstoryZh = "幼随采药名宿学艺，遍览医典寻长生之道。",
            gender = Gender.MALE,
            regionId = RegionId.CENTRAL_PLAINS,
            traits = listOf(Trait.GENIUS, Trait.COMPASSIONATE),
            bonusSilver = 100L
        ),
        HeroPreset(
            id = "preset_desert_tracker",
            nameEn = "Tie Lang",
            nameAr = "تيه لانغ",
            nameZh = "铁狼",
            titleEn = "Dune Horizon Tracker",
            titleAr = "قصّاص أثر الكثبان",
            titleZh = "大漠追风客",
            backstoryEn = "Hardened by sandstorms and frontier skirmishes, trusting only steel and instinct.",
            backstoryAr = "صلّبته عواصف الصحراء ومناوشات الحدود، لا يثق إلا بنصله وبصيرته.",
            backstoryZh = "久历黄沙朔风，独凭手中刀与直觉行走大漠。",
            gender = Gender.MALE,
            regionId = RegionId.DESERTS,
            traits = listOf(Trait.BRAVE, Trait.CUNNING),
            bonusSilver = 50L
        )
    )

    val designedNpcs: List<DesignedNpcTemplate> = listOf(
        DesignedNpcTemplate(
            id = "npc_tpl_shen_wuji",
            name = "Shen Wuji",
            gender = Gender.MALE,
            titleEn = "Cloud-Peak Sword Elder",
            titleAr = "شيخ سيف قمة السحاب",
            titleZh = "云巅剑老",
            bioEn = "A composed Wudang veteran who values inner stillness over loud boasts.",
            bioAr = "محارب مخضرم من وودانغ يفضّل السكون الداخلي على التفاخر الأجوف.",
            bioZh = "武当宿老，重内息静修而轻虚名。",
            sectId = "sect_wudang",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.GENIUS, Trait.COMPASSIONATE),
            goal = NpcGoal.CULTIVATION,
            preferredTypes = setOf(RelationshipType.MASTER, RelationshipType.FRIEND)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_su_yuerong",
            name = "Su Yuerong",
            gender = Gender.FEMALE,
            titleEn = "Mistress of Jade Pavilions",
            titleAr = "سيدة أجنحة اليشم",
            titleZh = "翡翠楼楼主",
            bioEn = "Sharp-tongued yet fiercely loyal, she knows every rumor flowing through Luoyang.",
            bioAr = "حادة اللسان لكنها وفية بشدة، تعرف كل شائعة تدور في أسواق لويانغ.",
            bioZh = "言语犀利却重情重义，通晓洛阳大小风闻。",
            sectId = null,
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.BEAUTIFUL, Trait.CUNNING),
            goal = NpcGoal.WEALTH,
            preferredTypes = setOf(RelationshipType.LOVER, RelationshipType.FRIEND, RelationshipType.ACQUAINTANCE)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_master_kong",
            name = "Master Xuanming",
            gender = Gender.MALE,
            titleEn = "Bronze-Bell Abbot",
            titleAr = "راهب الجرس البرونزي",
            titleZh = "铜钟禅师",
            bioEn = "An ascetic Shaolin elder whose palm strikes carry the weight of temple bells.",
            bioAr = "راهب زاهد من شاولين تحمل ضربات كفه ثقل أجراس المعبد.",
            bioZh = "少林高僧，掌力浑厚如古刹洪钟。",
            sectId = "sect_shaolin",
            realm = Realm.INNER_FURNACE,
            traits = listOf(Trait.COMPASSIONATE, Trait.AMBITIOUS),
            goal = NpcGoal.CULTIVATION,
            preferredTypes = setOf(RelationshipType.MASTER, RelationshipType.FRIEND)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_ye_lingxi",
            name = "Ye Lingxi",
            gender = Gender.FEMALE,
            titleEn = "Moonlit Emei Duelist",
            titleAr = "مبارزة إيمي تحت القمر",
            titleZh = "峨眉月影剑",
            bioEn = "Graceful in form and relentless in sparring, she seeks an equal on the sword path.",
            bioAr = "رشيقة في حركتها ولا ترحم في النزال، تبحث عن ندّ حقيقي في طريق السيف.",
            bioZh = "剑姿清绝而战意凌厉，唯求江湖一敌手。",
            sectId = "sect_emei",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.BEAUTIFUL, Trait.BRAVE),
            goal = NpcGoal.CULTIVATION,
            preferredTypes = setOf(RelationshipType.LOVER, RelationshipType.RIVAL, RelationshipType.FRIEND)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_tang_moyu",
            name = "Tang Moyu",
            gender = Gender.MALE,
            titleEn = "Shadow-Needle Artisan",
            titleAr = "صانع إبر الظل",
            titleZh = "暗影千机",
            bioEn = "A secretive Tang Clan craftsman who speaks softly while testing poisoned mechanisms.",
            bioAr = "حرفي كتوم من عشيرة تانغ يتحدث بهدوء بينما يختبر آلياته السرية.",
            bioZh = "唐门机关奇才，言辞温和而暗器无双。",
            sectId = "sect_tang",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.CUNNING, Trait.GENIUS),
            goal = NpcGoal.POWER,
            preferredTypes = setOf(RelationshipType.RIVAL, RelationshipType.FRIEND, RelationshipType.ENEMY)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_lu_tiequan",
            name = "Lu Tiequan",
            gender = Gender.MALE,
            titleEn = "Iron-Gourd Wanderer",
            titleAr = "جوال القرع الحديدي",
            titleZh = "铁葫芦散人",
            bioEn = "A boisterous Beggar's Sect brother who trades tavern stories for honest camaraderie.",
            bioAr = "أخ صاخب من طائفة المتسولين يبادل حكايات الحانات بالرفقة الصادقة.",
            bioZh = "丐帮豪侠，嗜酒重义，笑傲市井江湖。",
            sectId = "sect_beggar",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.BRAVE, Trait.COMPASSIONATE),
            goal = NpcGoal.POWER,
            preferredTypes = setOf(RelationshipType.FRIEND, RelationshipType.ACQUAINTANCE)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_bai_yutang",
            name = "Bai Yutang",
            gender = Gender.MALE,
            titleEn = "Silver-Fan Strategist",
            titleAr = "استراتيجي المروحة الفضية",
            titleZh = "银扇策士",
            bioEn = "Carries an iron-ribbed folding fan and treats every Jianghu feud like a chess match.",
            bioAr = "يحمل مروحة حديدية مطوية ويعامل كل خصومة في الجيانغهو كرقعة شطرنج.",
            bioZh = "常摇铁骨银扇，视江湖纷争如棋局。",
            sectId = null,
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.CUNNING, Trait.AMBITIOUS),
            goal = NpcGoal.POWER,
            preferredTypes = setOf(RelationshipType.RIVAL, RelationshipType.ENEMY, RelationshipType.ACQUAINTANCE)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_lin_qingfeng",
            name = "Lin Qingfeng",
            gender = Gender.FEMALE,
            titleEn = "Emerald Flute Healer",
            titleAr = "معالجة الناي الزمردي",
            titleZh = "翠笛医仙",
            bioEn = "Tends wounded wanderers in forest shrines and calms turbulent Qi with bamboo melodies.",
            bioAr = "تداوي الجرحى في مزارات الغابة وتهدّئ اضطراب التشي بألحان الخيزران.",
            bioZh = "隐居林间施药救人，以竹笛清音抚平躁动真气。",
            sectId = "sect_emei",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.COMPASSIONATE, Trait.BEAUTIFUL),
            goal = NpcGoal.CULTIVATION,
            preferredTypes = setOf(RelationshipType.LOVER, RelationshipType.FRIEND, RelationshipType.MASTER)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_zhao_zhanying",
            name = "Zhao Zhanying",
            gender = Gender.MALE,
            titleEn = "Crimson-Spear Captain",
            titleAr = "قائد الرمح القرمزي",
            titleZh = "赤枪都尉",
            bioEn = "A proud caravan commander whose ruthless discipline keeps bandits off mountain roads.",
            bioAr = "قائد قوافل فخور يفرض انضباطًا صارمًا يردع قطاع الطرق عن الممرات الجبلية.",
            bioZh = "威名远播的镖局总镖头，治下极严，匪盗闻风退避。",
            sectId = null,
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.BRAVE, Trait.AMBITIOUS),
            goal = NpcGoal.WEALTH,
            preferredTypes = setOf(RelationshipType.FRIEND, RelationshipType.RIVAL)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_mu_lian",
            name = "Mu Lian",
            gender = Gender.FEMALE,
            titleEn = "Lotus-Ink Calligrapher",
            titleAr = "خطاطة حبر اللوتس",
            titleZh = "青莲墨客",
            bioEn = "Writes secret martial treatises disguised as landscape poetry.",
            bioAr = "تكتب أطروحات قتالية سرية متخفية في هيئة قصائد عن الطبيعة.",
            bioZh = "工于诗画，实则将高深剑诀藏于山水题跋之中。",
            sectId = "sect_wudang",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.GENIUS, Trait.BEAUTIFUL),
            goal = NpcGoal.CULTIVATION,
            preferredTypes = setOf(RelationshipType.LOVER, RelationshipType.FRIEND)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_han_xueyan",
            name = "Han Xueyan",
            gender = Gender.FEMALE,
            titleEn = "Frost-Veil Assassin",
            titleAr = "قاتلة حجاب الصقيع",
            titleZh = "寒纱刺客",
            bioEn = "Cold and calculating, she never forgets a debt of blood or a broken oath.",
            bioAr = "باردة وحاسمة، لا تنسى دين دم أو عهدًا منقوضًا أبدًا.",
            bioZh = "性如寒冰，恩怨分明，誓言既出必践。",
            sectId = "sect_tang",
            realm = Realm.QI_ACCUMULATION,
            traits = listOf(Trait.CUNNING, Trait.BRAVE),
            goal = NpcGoal.REVENGE,
            preferredTypes = setOf(RelationshipType.ENEMY, RelationshipType.RIVAL, RelationshipType.LOVER)
        ),
        DesignedNpcTemplate(
            id = "npc_tpl_wen_bo",
            name = "Wen Shizhong",
            gender = Gender.MALE,
            titleEn = "Old Pavilion Archivist",
            titleAr = "أمين أرشيف الجناح القديم",
            titleZh = "藏经阁老儒",
            bioEn = "Knows the lineage of every famous blade and forgotten sect scroll.",
            bioAr = "يعرف نسب كل نصل شهير وكل مخطوطة طائفة منسية.",
            bioZh = "饱览群书，江湖名刃与失传秘籍皆如数家珍。",
            sectId = null,
            realm = Realm.BLOOD_CIRCULATION,
            traits = listOf(Trait.GENIUS, Trait.COMPASSIONATE),
            goal = NpcGoal.CULTIVATION,
            preferredTypes = setOf(RelationshipType.MASTER, RelationshipType.ACQUAINTANCE)
        )
    )

    val tournamentChampions: List<TournamentFighter> = listOf(
        TournamentFighter("Iron Fist Lu", "القبضة الحديدية لو", "铁拳陆"),
        TournamentFighter("Jade Swallow Lin", "السنونو اليشمي لين", "玉燕林"),
        TournamentFighter("Crimson Blade Gao", "النصل القرمزي غاو", "赤刃高"),
        TournamentFighter("Shadow Step Xu", "خطوة الظل شو", "影步徐"),
        TournamentFighter("Golden Spear Han", "الرمح الذهبي هان", "金枪韩"),
        TournamentFighter("Silent Monk Hui", "الراهب الصامت هوي", "静慧大师"),
        TournamentFighter("Desert Wolf Tu", "ذئب الصحراء تو", "大漠孤狼屠")
    )

    fun createParentsForHero(heroName: String, regionId: RegionId, rng: SeededRNG): List<NpcRelationship> {
        val surname = heroName.trim().substringBefore(" ").ifBlank { "Lin" }
        val fatherTitles = when (regionId) {
            RegionId.MOUNTAINS -> Triple("Mountain Guard", "حارس الجبل", "山门护卫")
            RegionId.DESERTS -> Triple("Caravan Veteran", "محارب القوافل", "大漠老镖师")
            RegionId.COASTS -> Triple("Harbor Master", "ربّان الميناء", "海港舵手")
            else -> Triple("Retired Martial Instructor", "مدرب فنون قتالية متقاعد", "退隐武师")
        }
        val motherTitles = Triple("Herbalist & Storyteller", "معالجة بالأعشاب وراوية حكايات", "采药女医")

        val father = NpcRelationship(
            npcId = "npc_father_${rng.nextInt(100..999)}",
            name = "$surname Bo",
            gender = Gender.MALE,
            age = rng.nextInt(25..36),
            type = RelationshipType.PARENT,
            meter = rng.nextInt(65..92),
            lastInteractionAge = 0,
            goal = NpcGoal.CULTIVATION.name,
            traits = listOf(Trait.AMBITIOUS, Trait.BRAVE),
            cultivationRealm = Realm.BLOOD_CIRCULATION,
            titleEn = fatherTitles.first,
            titleAr = fatherTitles.second,
            titleZh = fatherTitles.third,
            bioEn = "Your steadfast father who taught you endurance and pride in your family name.",
            bioAr = "والدك الصامد الذي علّمك التحمل والاعتزاز باسم عائلتك.",
            bioZh = "沉稳坚毅的父亲，自幼教你立身处世之道。"
        )
        val mother = NpcRelationship(
            npcId = "npc_mother_${rng.nextInt(100..999)}",
            name = "Lady Shen",
            gender = Gender.FEMALE,
            age = rng.nextInt(22..32),
            type = RelationshipType.PARENT,
            meter = rng.nextInt(70..95),
            lastInteractionAge = 0,
            goal = NpcGoal.CULTIVATION.name,
            traits = listOf(Trait.COMPASSIONATE, Trait.GENIUS),
            cultivationRealm = Realm.BLOOD_CIRCULATION,
            titleEn = motherTitles.first,
            titleAr = motherTitles.second,
            titleZh = motherTitles.third,
            bioEn = "Your gentle mother whose herbal remedies and Jianghu tales shaped your early dreams.",
            bioAr = "والدتك الحنون التي شكّلت وصفاتها العشبية وحكاياتها عن الجيانغهو أحلامك الأولى.",
            bioZh = "温婉聪慧的母亲，以药香与江湖故事伴你成长。"
        )
        return listOf(father, mother)
    }

    fun pickDesignedNpc(
        type: RelationshipType,
        initialMeter: Int,
        playerAge: Int,
        existingRelationships: List<NpcRelationship>,
        rng: SeededRNG
    ): NpcRelationship {
        val usedNames = existingRelationships.map { it.name }.toSet()
        val matching = designedNpcs.filter { type in it.preferredTypes && it.name !in usedNames }
        val pool = matching.ifEmpty { designedNpcs.filter { it.name !in usedNames } }.ifEmpty { designedNpcs }
        val tpl = pool[rng.nextInt(0 until pool.size)]

        val npcAge = when (type) {
            RelationshipType.MASTER -> (playerAge + rng.nextInt(18..35)).coerceAtLeast(36)
            else -> (playerAge + rng.nextInt(-3..5)).coerceAtLeast(12)
        }
        return NpcRelationship(
            npcId = "${tpl.id}_${rng.nextInt(1000..99999)}",
            name = tpl.name,
            gender = tpl.gender,
            age = npcAge,
            type = type,
            meter = initialMeter.coerceIn(-100, 100),
            courtshipProgress = if (type == RelationshipType.LOVER) 40 else 0,
            lastInteractionAge = playerAge,
            goal = tpl.goal.name,
            traits = tpl.traits,
            cultivationRealm = tpl.realm,
            sectId = tpl.sectId,
            titleEn = tpl.titleEn,
            titleAr = tpl.titleAr,
            titleZh = tpl.titleZh,
            bioEn = tpl.bioEn,
            bioAr = tpl.bioAr,
            bioZh = tpl.bioZh
        )
    }
}
