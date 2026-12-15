package com.example.domain.bst

enum class LessonDemoAction {
    BUILD_TREE,
    INSERT_DEMO,
    SEARCH_DEMO,
    INORDER_DEMO,
    PREORDER_DEMO,
    POSTORDER_DEMO
}

data class LessonStepItem(
    val stageLabel: String,
    val title: String,
    val explanation: String
)

data class LessonStage(
    val id: String,
    val stageBadge: String,
    val title: String,
    val subtitle: String,
    val formulaTag: String,
    val sampleValues: List<Int>,
    val demoTargetValue: Int? = null,
    val demoAction: LessonDemoAction,
    val steps: List<LessonStepItem>,
    val takeaway: String
)

object BstLessonsCatalog {
    val stages: List<LessonStage> = listOf(
        LessonStage(
            id = "stage_1_basics",
            stageBadge = "1-bosqich",
            title = "Binar Qidiruv Daraxti (BST) Nima?",
            subtitle = "Asosiy qonun: Chap < Ota < O‘ng",
            formulaTag = "Chap < Ildiz < O‘ng",
            sampleValues = listOf(50, 28, 72, 16, 42, 64, 90),
            demoAction = LessonDemoAction.BUILD_TREE,
            steps = listOf(
                LessonStepItem(
                    stageLabel = "1-qadam",
                    title = "Ildiz (Root) — Boshlang‘ich orol",
                    explanation = "Birinchi kiritilgan son (masalan, 50) eng yuqori asosiy orol — Ildiz bo‘ladi. Qolgan barcha sonlar shu 50 ga nisbatan taqqoslanadi."
                ),
                LessonStepItem(
                    stageLabel = "2-qadam",
                    title = "Chap qanot — Faqat kichik qiymatlar",
                    explanation = "28 va 16 sonlari 50 dan kichik bo‘lgani uchun har doim ildizning chap tomoniga joylashadi. Chap shoxdagi istalgan son otasidan kichikdir."
                ),
                LessonStepItem(
                    stageLabel = "3-qadam",
                    title = "O‘ng qanot — Faqat katta qiymatlar",
                    explanation = "72, 64 va 90 sonlari 50 dan katta bo‘lgani uchun o‘ng tomonga tushadi. Takroriy (bir xil) qiymat kiritilmaydi."
                )
            ),
            takeaway = "Har bir orolda faqat bitta taqqoslash orqali qidirilayotgan yo‘lning yarmini darhol qisqartirish mumkin."
        ),
        LessonStage(
            id = "stage_2_insert",
            stageBadge = "2-bosqich",
            title = "Element Qo‘shish (Insert) Bosqichlari",
            subtitle = "Misol: [50, 28, 72, 16, 42, 64, 90] daraxtiga 35 ni qo‘shish",
            formulaTag = "O(h) · Muvozanatda O(log n)",
            sampleValues = listOf(50, 28, 72, 16, 42, 64, 90),
            demoTargetValue = 35,
            demoAction = LessonDemoAction.INSERT_DEMO,
            steps = listOf(
                LessonStepItem(
                    stageLabel = "1-bosqich",
                    title = "Ildiz (50) bilan solishtirish",
                    explanation = "35 < 50 bo‘lgani uchun o‘ng shox umuman ko‘rilmaydi — biz darhol chapga, 28-orol tomon yuramiz."
                ),
                LessonStepItem(
                    stageLabel = "2-bosqich",
                    title = "28-orol bilan solishtirish",
                    explanation = "35 > 28 bo‘lgani uchun endi 28 ning o‘ng ko‘prigi orqali 42-orolga o‘tamiz."
                ),
                LessonStepItem(
                    stageLabel = "3-bosqich",
                    title = "42-orolning chap bo‘sh o‘rni",
                    explanation = "35 < 42 va 42 ning chap tomoni bo‘sh! Demak, 35-orol aynan 42 ning chap farzandi sifatida quriladi."
                )
            ),
            takeaway = "Yangi tugun har doim daraxtning pastki bo‘sh barg (leaf) qismiga qo‘shiladi; mavjud orollarning joyi buzilmaydi."
        ),
        LessonStage(
            id = "stage_3_search",
            stageBadge = "3-bosqich",
            title = "Tezkor Xazina Qidirish (Search)",
            subtitle = "Misol: Yuqoridagi daraxtda 64 sonini topish",
            formulaTag = "O(log₂ n) — Binar qidiruv kuchi",
            sampleValues = listOf(50, 28, 72, 16, 42, 64, 90),
            demoTargetValue = 64,
            demoAction = LessonDemoAction.SEARCH_DEMO,
            steps = listOf(
                LessonStepItem(
                    stageLabel = "1-bosqich",
                    title = "50 bilan solishtirish",
                    explanation = "64 > 50 → chap tarafdagi barcha orollar (16, 28, 42) bir zumda bekor qilinadi, o‘ngga 72 ga boramiz."
                ),
                LessonStepItem(
                    stageLabel = "2-bosqich",
                    title = "72 bilan solishtirish",
                    explanation = "64 < 72 → o‘ngdagi 90 tashlab ketilib, chap ko‘prik orqali 64 ga o‘tamiz."
                ),
                LessonStepItem(
                    stageLabel = "3-bosqich",
                    title = "64 == 64 (Topildi!)",
                    explanation = "7 ta oroldan faqat 3 tasiga qarab xazinani topdik! 1 000 000 ta tugunda ham muvozanatli BST atigi ~20 qadamda topadi."
                )
            ),
            takeaway = "Oddiy ro‘yxatda (Linear Search) 1000 element uchun 1000 qadam kerak bo‘lsa, muvozanatli BST da bor-yo‘g‘i 10 qadam yetarli!"
        ),
        LessonStage(
            id = "stage_4_inorder",
            stageBadge = "4-bosqich",
            title = "Inorder Aylanish — Saralash Sirlari",
            subtitle = "Qoida: Chap → Ildiz → O‘ng",
            formulaTag = "Chap → Ildiz → O‘ng = O‘sish tartibi",
            sampleValues = listOf(50, 28, 72, 16, 42, 64, 90),
            demoAction = LessonDemoAction.INORDER_DEMO,
            steps = listOf(
                LessonStepItem(
                    stageLabel = "1-bosqich",
                    title = "Eng chapdagi orolga tushish",
                    explanation = "Avval chapga borilaveradi: 50 → 28 → 16. 16 ning chapi yo‘q, shuning uchun birinchi bo‘lib 16 o‘qiladi."
                ),
                LessonStepItem(
                    stageLabel = "2-bosqich",
                    title = "Ota orol va o‘ng farzand",
                    explanation = "So‘ng 28 o‘qiladi, keyin uning o‘ngidagi 42. Keyin ildiz 50 ga qaytiladi: hozircha 16 → 28 → 42 → 50."
                ),
                LessonStepItem(
                    stageLabel = "3-bosqich",
                    title = "O‘ng qanotni tugatish",
                    explanation = "Xuddi shu usulda o‘ng qanotdan 64 → 72 → 90 chiqadi. Yakuniy natija: 16, 28, 42, 50, 64, 72, 90 — to‘liq saralangan!"
                )
            ),
            takeaway = "BST ni Inorder usulida aylanib chiqsangiz, sonlar har doim qat'iy o‘sish tartibida (sorted) chiqadi."
        ),
        LessonStage(
            id = "stage_5_pre_post",
            stageBadge = "5-bosqich",
            title = "Preorder va Postorder Farqi",
            subtitle = "Nusxa olish (Preorder) vs Xavfsiz yopish (Postorder)",
            formulaTag = "Pre: I-Ch-O‘  |  Post: Ch-O‘-I",
            sampleValues = listOf(50, 28, 72, 16, 42, 64, 90),
            demoAction = LessonDemoAction.PREORDER_DEMO,
            steps = listOf(
                LessonStepItem(
                    stageLabel = "1-bosqich (Preorder)",
                    title = "Ildiz → Chap → O‘ng: 50, 28, 16, 42, 72, 64, 90",
                    explanation = "Avval ildiz (50) olinadi. Bu tartibni faylga saqlab qayta BST qursangiz, daraxtning tuzilishi aynan o‘sha holida tiklanadi!"
                ),
                LessonStepItem(
                    stageLabel = "2-bosqich (Postorder)",
                    title = "Chap → O‘ng → Ildiz: 16, 42, 28, 64, 90, 72, 50",
                    explanation = "Avval pastdagi barcha farzand orollar yopiladi, ildiz 50 esa eng oxirida yopiladi. Xotirani tozalash va ifoda hisoblashda ishlatiladi."
                )
            ),
            takeaway = "Preorder daraxtni saqlash va klonlash uchun, Postorder esa daraxtni xavfsiz o‘chirish va hisoblash uchun eng qulay usuldir."
        ),
        LessonStage(
            id = "stage_6_dense",
            stageBadge = "6-bosqich",
            title = "Katta Daraxt va Muvozanat Ahamiyati",
            subtitle = "15 ta orolli katta arxipelag misoli",
            formulaTag = "Muvozanatli H ≈ log₂(N) | Zanjir H = N",
            sampleValues = listOf(50, 25, 75, 12, 37, 62, 88, 6, 18, 31, 44, 56, 68, 81, 95),
            demoAction = LessonDemoAction.BUILD_TREE,
            steps = listOf(
                LessonStepItem(
                    stageLabel = "1-bosqich",
                    title = "Kengaytirilgan 15 tugunli daraxt",
                    explanation = "Qiymatlarni o‘rtadan boshlab taqsimlasak (50, 25, 75...), 15 ta tugun atigi 4 qavat (H = 4) balandlikka joylashadi."
                ),
                LessonStepItem(
                    stageLabel = "2-bosqich",
                    title = "Tartiblangan sonlar xavfi (10, 20, 30...)",
                    explanation = "Agar sonlarni ketma-ket o‘sish tartibida kiritsangiz, hamma tugun faqat o‘ngga ketib uzun zanjirga aylanadi va qidiruv O(n) ga sekinlashadi!"
                )
            ),
            takeaway = "Ko‘p tugunli daraxtda qidiruv tez bo‘lishi uchun ildiz qiymati o‘rtada bo‘lishi va shoxlar muvozanatli o‘sishi juda muhim."
        )
    )
}
