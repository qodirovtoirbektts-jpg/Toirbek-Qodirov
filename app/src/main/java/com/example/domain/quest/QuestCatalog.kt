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
            id = "quest_search_64",
            title = "64-Oltin Sandiqni Top",
            story = "Kapitan! Xazinaga olib boradigan eng qisqa ko‘priklarni bosib o‘tib, 64-orolga yetib boring.",
            difficultyLabel = "Oson",
            mode = QuestMode.SEARCH,
            initialValues = listOf(50, 28, 72, 16, 42, 64, 90),
            targetValue = 64,
            hint = "Har bir orolda solishtiring: kichik bo‘lsa chapga, katta bo‘lsa o‘ngga!",
            xpReward = 120
        ),
        QuestDefinition(
            id = "quest_insert_35",
            title = "35-Yangi Orolni Joyla",
            story = "Xaritaga yangi 35-orol qo‘shilishi kerak. BST qoidasini buzmasdan to‘g‘ri bo‘sh ko‘prikni tanlang!",
            difficultyLabel = "Oson",
            mode = QuestMode.INSERT,
            initialValues = listOf(50, 28, 72, 16, 42, 64, 90),
            targetValue = 35,
            hint = "35 < 50 (chap), 35 > 28 (o‘ng), 35 < 42 (chap)!",
            xpReward = 140
        ),
        QuestDefinition(
            id = "quest_inorder_1",
            title = "Inorder: Xazinalarni Tartibla",
            story = "Barcha orollardagi oltinlarni eng kichik qiymatdan eng kattasigacha ketma-ket bosing (Chap → Ildiz → O‘ng).",
            difficultyLabel = "O‘rta",
            mode = QuestMode.INORDER,
            initialValues = listOf(45, 22, 68, 12, 33, 55, 84),
            targetValue = 45,
            hint = "Inorder doim eng chapdagi eng kichik oroldan boshlanadi!",
            xpReward = 180
        ),
        QuestDefinition(
            id = "quest_preorder_1",
            title = "Preorder: Qasr Xaritasini Chiz",
            story = "Avval bosh orolni, so‘ng chap qanotni, keyin o‘ng qanotni ketma-ket belgilab chiqing (Ildiz → Chap → O‘ng).",
            difficultyLabel = "O‘rta",
            mode = QuestMode.PREORDER,
            initialValues = listOf(60, 30, 80, 15, 45, 70, 95),
            targetValue = 60,
            hint = "Preorder har doim eng tepa ildizdan (60) boshlanadi!",
            xpReward = 190
        ),
        QuestDefinition(
            id = "quest_postorder_1",
            title = "Postorder: Orollarni Yopish",
            story = "Bo‘ron kelmoqda! Avval chekka farzand orollarni, eng oxirida esa bosh ildiz orolni yoping (Chap → O‘ng → Ildiz).",
            difficultyLabel = "Qiyin",
            mode = QuestMode.POSTORDER,
            initialValues = listOf(52, 26, 78, 14, 38, 65, 92),
            targetValue = 52,
            hint = "Ildiz orol (52) eng oxirida bosiladi; avval chap shox tugallanadi!",
            xpReward = 220
        ),
        QuestDefinition(
            id = "quest_search_deep",
            title = "Chuqur G‘or Sirini Och",
            story = "Labirint kengaydi! 47-orolga adashmasdan bir urinishda yetib boring.",
            difficultyLabel = "Qiyin",
            mode = QuestMode.SEARCH,
            initialValues = listOf(55, 25, 80, 10, 40, 70, 95, 32, 47, 62),
            targetValue = 47,
            hint = "55 → 25 → 40 → ... davomini o‘zingiz toping!",
            xpReward = 240
        )
    )

    fun expectedSearchPath(values: List<Int>, target: Int): List<Int> {
        val root = BstEngine.buildFromValues(values)
        return BstEngine.search(root, target).visitedOrder
    }
}
