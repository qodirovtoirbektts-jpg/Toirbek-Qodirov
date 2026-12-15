package com.example.domain.quest

import com.example.domain.bst.BstEngine

enum class QuestMode(val labelUz: String) {
    SEARCH("Xazina Qidirish"),
    INSERT("Orol Qurish"),
    INORDER("Inorder Marshrut"),
    PREORDER("Preorder Marshrut"),
    POSTORDER("Postorder Marshrut");

    companion object {
        fun fromRaw(raw: String): QuestMode =
            entries.firstOrNull { it.name == raw.uppercase() } ?: SEARCH
    }
}

data class QuestDefinition(
    val id: String,
    val title: String,
    val story: String,
    val difficultyLabel: String,
    val mode: QuestMode,
    val initialValues: List<Int>,
    val targetValue: Int,
    val hint: String,
    val xpReward: Int,
    val isAiGenerated: Boolean = false
)

object QuestCatalog {
    val builtInQuests: List<QuestDefinition> = listOf(
        QuestDefinition(
            id = "quest_stage1_root",
            title = "1-bosqich: 64-Oltin Sandiqni Top",
            story = "Ilk qadam! Ildiz (50) dan boshlab 64-orolga eng qisqa ko‘priklar orqali yetib boring.",
            difficultyLabel = "1-bosqich · Oson",
            mode = QuestMode.SEARCH,
            initialValues = listOf(50, 28, 72, 16, 42, 64, 90),
            targetValue = 64,
            hint = "50 dan katta → o‘ng (72), 72 dan kichik → chap (64)!",
            xpReward = 120
        ),
        QuestDefinition(
            id = "quest_stage2_insert",
            title = "2-bosqich: 35-Orolni Joylashtir",
            story = "Xaritaga yangi 35-orol qo‘shish kerak. Solishtirish qoidasi bo‘yicha to‘g‘ri bo‘sh (+) nuqtani tanlang.",
            difficultyLabel = "2-bosqich · Oson",
            mode = QuestMode.INSERT,
            initialValues = listOf(50, 28, 72, 16, 42, 64, 90),
            targetValue = 35,
            hint = "35 < 50 (chap), 35 > 28 (o‘ng), 35 < 42 (42 ning chap katagi!).",
            xpReward = 140
        ),
        QuestDefinition(
            id = "quest_stage3_inorder",
            title = "3-bosqich: Inorder — Kichikdan Kattaga",
            story = "Chap → Ildiz → O‘ng qoidasi bo‘yicha barcha orollarni o‘sish tartibida bosing.",
            difficultyLabel = "3-bosqich · O‘rta",
            mode = QuestMode.INORDER,
            initialValues = listOf(45, 22, 68, 12, 33, 55, 84),
            targetValue = 45,
            hint = "Inorder har doim eng chap chekkadagi eng kichik orol (12) dan boshlanadi!",
            xpReward = 180
        ),
        QuestDefinition(
            id = "quest_stage4_preorder",
            title = "4-bosqich: Preorder — Xarita Chizish",
            story = "Ildiz → Chap → O‘ng tartibida avval bosh orolni, keyin chap qanotni, so‘ng o‘ng qanotni belgilang.",
            difficultyLabel = "4-bosqich · O‘rta",
            mode = QuestMode.PREORDER,
            initialValues = listOf(60, 30, 80, 15, 45, 70, 95),
            targetValue = 60,
            hint = "Har bir bo‘limda avval ota tugun (60 → 30 → 15...), keyin chap va o‘ng olinadi.",
            xpReward = 190
        ),
        QuestDefinition(
            id = "quest_stage5_postorder",
            title = "5-bosqich: Postorder — Orollarni Yopish",
            story = "Bo‘ron oldidan avval chekka farzand orollarni, eng oxirida esa bosh ildizni yoping (Chap → O‘ng → Ildiz).",
            difficultyLabel = "5-bosqich · O‘rta",
            mode = QuestMode.POSTORDER,
            initialValues = listOf(52, 26, 78, 14, 38, 65, 92),
            targetValue = 52,
            hint = "Ildiz 52 eng oxirida bosiladi; avval 14, 38, 26 tartibida chap shox yopiladi!",
            xpReward = 220
        ),
        QuestDefinition(
            id = "quest_stage6_deep_search",
            title = "6-bosqich: Chuqur G‘or Labirinti",
            story = "10 ta oroldan iborat keng xaritaning ichidan 47-orolni birorta xatosiz toping.",
            difficultyLabel = "6-bosqich · Qiyin",
            mode = QuestMode.SEARCH,
            initialValues = listOf(55, 25, 80, 10, 40, 70, 95, 32, 47, 62),
            targetValue = 47,
            hint = "55 → 25 → 40 → 47: har safar qaysi tomonga burilishni solishtiring!",
            xpReward = 240
        ),
        QuestDefinition(
            id = "quest_stage7_insert_edge",
            title = "7-bosqich: 66-Orolni Chuqur Shoxga Joyla",
            story = "11 tugunli labirintda 66 qiymati aynan qaysi otaning qaysi tomoniga tushishini aniqlang.",
            difficultyLabel = "7-bosqich · Qiyin",
            mode = QuestMode.INSERT,
            initialValues = listOf(55, 25, 80, 10, 40, 70, 95, 32, 47, 62, 74),
            targetValue = 66,
            hint = "55 → 80 → 70 → 62: 66 soni 62 dan katta, demak 62 ning o‘ng (+) tomoni!",
            xpReward = 260
        ),
        QuestDefinition(
            id = "quest_stage8_large_inorder",
            title = "8-bosqich: Katta Arxipelag (11 orol)",
            story = "11 ta oroldan iborat katta xaritani Inorder usulida xatosiz tartiblab chiqing.",
            difficultyLabel = "8-bosqich · Usta",
            mode = QuestMode.INORDER,
            initialValues = listOf(50, 24, 76, 12, 36, 63, 89, 8, 18, 42, 95),
            targetValue = 50,
            hint = "Eng chapdagi 8 dan boshlab sonlarni kichikdan kattaga qarab bosing.",
            xpReward = 300
        ),
        QuestDefinition(
            id = "quest_stage9_mega_search",
            title = "9-bosqich: 15 Orolli Ulkan Labirint",
            story = "To‘liq 4 qavatli 15 tugunli arxipelagdan 31-maxfiy xazinani atigi 4 ta qadamda toping!",
            difficultyLabel = "9-bosqich · Usta",
            mode = QuestMode.SEARCH,
            initialValues = listOf(50, 25, 75, 12, 37, 62, 88, 6, 18, 31, 44, 56, 68, 81, 95),
            targetValue = 31,
            hint = "50 → 25 → 37 → 31: 15 ta tugun ichidan bor-yo‘g‘i 4 qadamda!",
            xpReward = 340
        ),
        QuestDefinition(
            id = "quest_stage10_skewed",
            title = "10-bosqich: Qiyshaygan Zanjir Sinovi",
            story = "Tartib bilan qo‘shilgan zanjirsimon daraxtni Postorder usulida pastdan yuqoriga yoping.",
            difficultyLabel = "10-bosqich · Ekspert",
            mode = QuestMode.POSTORDER,
            initialValues = listOf(80, 65, 50, 35, 20, 10),
            targetValue = 80,
            hint = "Chapga tushuvchi zanjirda avval eng pastki 10-orol, keyin yuqoriga qarab 20, 35... yopiladi!",
            xpReward = 360
        )
    )

    fun expectedSearchPath(values: List<Int>, target: Int): List<Int> {
        val root = BstEngine.buildFromValues(values)
        return BstEngine.search(root, target).visitedOrder
    }
}
