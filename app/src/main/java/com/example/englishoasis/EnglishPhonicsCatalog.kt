package com.example.englishoasis

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * المجموعات الخمس لتنظيم الحروف الإنكليزية الـ 26 بأسلوب مريح للأطفال.
 */
enum class AlphabetGroup(
    val id: String,
    val label: String,
    val range: CharRange
) {
    A_E("ae", "A–E", 'A'..'E'),
    F_J("fj", "F–J", 'F'..'J'),
    K_O("ko", "K–O", 'K'..'O'),
    P_T("pt", "P–T", 'P'..'T'),
    U_Z("uz", "U–Z", 'U'..'Z')
}

/**
 * نموذج بيانات حرف إنكليزي متكامل (الكبير والصغير، النطق الصوتي، الكلمة المصوّرة والجملة).
 */
data class EnglishPhonicsLetter(
    val uppercase: Char,
    val lowercase: Char,
    val group: AlphabetGroup,
    val phonicsLabel: String,
    val phonicsSpeechText: String,
    val arabicSoundHint: String,
    val word: String,
    val arabicWord: String,
    val sentence: String,
    val arabicSentence: String,
    val cubeColor: Color,
    val cubeTextColor: Color = Color.White
) {
    val id: String get() = uppercase.toString()
}

/**
 * قاعدة بيانات الحروف الإنكليزية الـ 26 كاملة (A–Z) مع الأمثلة المصوّرة والجمل والنطق الصوتي.
 */
object EnglishPhonicsCatalog {
    private val coral = Color(0xFFFF6B6B)
    private val mint = Color(0xFF20C5B7)
    private val indigo = Color(0xFF5A40CC)
    private val gold = Color(0xFFFFD166)
    private val sky = Color(0xFF38BDF8)
    private val plum = Color(0xFF9333EA)
    private val goldInk = Color(0xFF422006)

    val allLetters: List<EnglishPhonicsLetter> = listOf(
        // Group 1: A–E
        EnglishPhonicsLetter(
            uppercase = 'A', lowercase = 'a', group = AlphabetGroup.A_E,
            phonicsLabel = "ah", phonicsSpeechText = "A. ah. Apple.",
            arabicSoundHint = "صوته «آه» قصيرة مثل Apple",
            word = "Apple", arabicWord = "تفاحة",
            sentence = "A red apple!", arabicSentence = "تفاحة حمراء!",
            cubeColor = coral
        ),
        EnglishPhonicsLetter(
            uppercase = 'B', lowercase = 'b', group = AlphabetGroup.A_E,
            phonicsLabel = "buh", phonicsSpeechText = "B. buh. Ball.",
            arabicSoundHint = "صوته «ب» واضحة مثل Ball",
            word = "Ball", arabicWord = "كرة",
            sentence = "A bouncy ball!", arabicSentence = "كرة مرحة!",
            cubeColor = mint
        ),
        EnglishPhonicsLetter(
            uppercase = 'C', lowercase = 'c', group = AlphabetGroup.A_E,
            phonicsLabel = "kuh", phonicsSpeechText = "C. kuh. Cat.",
            arabicSoundHint = "صوته «ك» خفيفة مثل Cat",
            word = "Cat", arabicWord = "قطة",
            sentence = "A cute cat!", arabicSentence = "قطة لطيفة!",
            cubeColor = gold, cubeTextColor = goldInk
        ),
        EnglishPhonicsLetter(
            uppercase = 'D', lowercase = 'd', group = AlphabetGroup.A_E,
            phonicsLabel = "duh", phonicsSpeechText = "D. duh. Dog.",
            arabicSoundHint = "صوته «د» واضحة مثل Dog",
            word = "Dog", arabicWord = "كلب",
            sentence = "A happy dog!", arabicSentence = "كلب سعيد!",
            cubeColor = indigo
        ),
        EnglishPhonicsLetter(
            uppercase = 'E', lowercase = 'e', group = AlphabetGroup.A_E,
            phonicsLabel = "eh", phonicsSpeechText = "E. eh. Elephant.",
            arabicSoundHint = "صوته «إيه» خفيفة مثل Elephant",
            word = "Elephant", arabicWord = "فيل",
            sentence = "A big elephant!", arabicSentence = "فيل كبير!",
            cubeColor = sky
        ),

        // Group 2: F–J
        EnglishPhonicsLetter(
            uppercase = 'F', lowercase = 'f', group = AlphabetGroup.F_J,
            phonicsLabel = "fff", phonicsSpeechText = "F. fuh. Fish.",
            arabicSoundHint = "صوته «ف» ناعمة مثل Fish",
            word = "Fish", arabicWord = "سمكة",
            sentence = "A little fish!", arabicSentence = "سمكة صغيرة!",
            cubeColor = mint
        ),
        EnglishPhonicsLetter(
            uppercase = 'G', lowercase = 'g', group = AlphabetGroup.F_J,
            phonicsLabel = "guh", phonicsSpeechText = "G. guh. Grapes.",
            arabicSoundHint = "صوته «گ» واضحة مثل Grapes",
            word = "Grapes", arabicWord = "عنب",
            sentence = "Sweet purple grapes!", arabicSentence = "عنب بنفسجي حلو!",
            cubeColor = plum
        ),
        EnglishPhonicsLetter(
            uppercase = 'H', lowercase = 'h', group = AlphabetGroup.F_J,
            phonicsLabel = "huh", phonicsSpeechText = "H. huh. Hat.",
            arabicSoundHint = "صوته «هـ» لطيفة مثل Hat",
            word = "Hat", arabicWord = "قبعة",
            sentence = "A sunny hat!", arabicSentence = "قبعة جميلة!",
            cubeColor = gold, cubeTextColor = goldInk
        ),
        EnglishPhonicsLetter(
            uppercase = 'I', lowercase = 'i', group = AlphabetGroup.F_J,
            phonicsLabel = "eye", phonicsSpeechText = "I. eye. Ice cream.",
            arabicSoundHint = "صوته «آي» مثل Ice cream",
            word = "Ice cream", arabicWord = "مثلجات",
            sentence = "Yummy ice cream!", arabicSentence = "مثلجات لذيذة!",
            cubeColor = coral
        ),
        EnglishPhonicsLetter(
            uppercase = 'J', lowercase = 'j', group = AlphabetGroup.F_J,
            phonicsLabel = "juh", phonicsSpeechText = "J. juh. Juice.",
            arabicSoundHint = "صوته «ج» واضحة مثل Juice",
            word = "Juice", arabicWord = "عصير",
            sentence = "Fresh orange juice!", arabicSentence = "عصير برتقال طازج!",
            cubeColor = indigo
        ),

        // Group 3: K–O
        EnglishPhonicsLetter(
            uppercase = 'K', lowercase = 'k', group = AlphabetGroup.K_O,
            phonicsLabel = "kuh", phonicsSpeechText = "K. kuh. Kite.",
            arabicSoundHint = "صوته «ك» قوية مثل Kite",
            word = "Kite", arabicWord = "طائرة ورقية",
            sentence = "A flying kite!", arabicSentence = "طائرة ورقية تطير!",
            cubeColor = sky
        ),
        EnglishPhonicsLetter(
            uppercase = 'L', lowercase = 'l', group = AlphabetGroup.K_O,
            phonicsLabel = "lll", phonicsSpeechText = "L. luh. Lion.",
            arabicSoundHint = "صوته «ل» ناعمة مثل Lion",
            word = "Lion", arabicWord = "أسد",
            sentence = "A brave lion!", arabicSentence = "أسد شجاع!",
            cubeColor = gold, cubeTextColor = goldInk
        ),
        EnglishPhonicsLetter(
            uppercase = 'M', lowercase = 'm', group = AlphabetGroup.K_O,
            phonicsLabel = "mmm", phonicsSpeechText = "M. muh. Moon.",
            arabicSoundHint = "صوته «م» دافئة مثل Moon",
            word = "Moon", arabicWord = "قمر",
            sentence = "A bright moon!", arabicSentence = "قمر مضيء!",
            cubeColor = indigo
        ),
        EnglishPhonicsLetter(
            uppercase = 'N', lowercase = 'n', group = AlphabetGroup.K_O,
            phonicsLabel = "nnn", phonicsSpeechText = "N. nuh. Nest.",
            arabicSoundHint = "صوته «ن» واضحة مثل Nest",
            word = "Nest", arabicWord = "عش",
            sentence = "A cozy nest!", arabicSentence = "عش دافئ!",
            cubeColor = mint
        ),
        EnglishPhonicsLetter(
            uppercase = 'O', lowercase = 'o', group = AlphabetGroup.K_O,
            phonicsLabel = "oh", phonicsSpeechText = "O. oh. Orange.",
            arabicSoundHint = "صوته «أو» مستديرة مثل Orange",
            word = "Orange", arabicWord = "برتقالة",
            sentence = "A juicy orange!", arabicSentence = "برتقالة لذيذة!",
            cubeColor = coral
        ),

        // Group 4: P–T
        EnglishPhonicsLetter(
            uppercase = 'P', lowercase = 'p', group = AlphabetGroup.P_T,
            phonicsLabel = "puh", phonicsSpeechText = "P. puh. Pen.",
            arabicSoundHint = "صوته «پ» بهواء لطيف مثل Pen",
            word = "Pen", arabicWord = "قلم",
            sentence = "A blue pen!", arabicSentence = "قلم أزرق!",
            cubeColor = indigo
        ),
        EnglishPhonicsLetter(
            uppercase = 'Q', lowercase = 'q', group = AlphabetGroup.P_T,
            phonicsLabel = "kwuh", phonicsSpeechText = "Q. kwuh. Queen.",
            arabicSoundHint = "صوته «كْو» مثل Queen",
            word = "Queen", arabicWord = "تاج الملكة",
            sentence = "A golden queen crown!", arabicSentence = "تاج ذهبي للملكة!",
            cubeColor = plum
        ),
        EnglishPhonicsLetter(
            uppercase = 'R', lowercase = 'r', group = AlphabetGroup.P_T,
            phonicsLabel = "rrr", phonicsSpeechText = "R. ruh. Rabbit.",
            arabicSoundHint = "صوته «ر» إنكليزية ناعمة مثل Rabbit",
            word = "Rabbit", arabicWord = "أرنب",
            sentence = "A fluffy rabbit!", arabicSentence = "أرنب لطيف!",
            cubeColor = coral
        ),
        EnglishPhonicsLetter(
            uppercase = 'S', lowercase = 's', group = AlphabetGroup.P_T,
            phonicsLabel = "sss", phonicsSpeechText = "S. suh. Sun.",
            arabicSoundHint = "صوته «س» صافية مثل Sun",
            word = "Sun", arabicWord = "شمس",
            sentence = "A warm sun!", arabicSentence = "شمس دافئة!",
            cubeColor = gold, cubeTextColor = goldInk
        ),
        EnglishPhonicsLetter(
            uppercase = 'T', lowercase = 't', group = AlphabetGroup.P_T,
            phonicsLabel = "tuh", phonicsSpeechText = "T. tuh. Tree.",
            arabicSoundHint = "صوته «ت» واضحة مثل Tree",
            word = "Tree", arabicWord = "شجرة",
            sentence = "A green tree!", arabicSentence = "شجرة خضراء!",
            cubeColor = mint
        ),

        // Group 5: U–Z
        EnglishPhonicsLetter(
            uppercase = 'U', lowercase = 'u', group = AlphabetGroup.U_Z,
            phonicsLabel = "uh", phonicsSpeechText = "U. uh. Umbrella.",
            arabicSoundHint = "صوته «أ» قصيرة مثل Umbrella",
            word = "Umbrella", arabicWord = "مظلة",
            sentence = "A colorful umbrella!", arabicSentence = "مظلة ملونة!",
            cubeColor = sky
        ),
        EnglishPhonicsLetter(
            uppercase = 'V', lowercase = 'v', group = AlphabetGroup.U_Z,
            phonicsLabel = "vvv", phonicsSpeechText = "V. vuh. Van.",
            arabicSoundHint = "صوته «ڤ» مهتزة مثل Van",
            word = "Van", arabicWord = "شاحنة",
            sentence = "A little van!", arabicSentence = "شاحنة صغيرة!",
            cubeColor = coral
        ),
        EnglishPhonicsLetter(
            uppercase = 'W', lowercase = 'w', group = AlphabetGroup.U_Z,
            phonicsLabel = "wuh", phonicsSpeechText = "W. wuh. Whale.",
            arabicSoundHint = "صوته «و» دائرية مثل Whale",
            word = "Whale", arabicWord = "حوت",
            sentence = "A friendly whale!", arabicSentence = "حوت لطيف!",
            cubeColor = indigo
        ),
        EnglishPhonicsLetter(
            uppercase = 'X', lowercase = 'x', group = AlphabetGroup.U_Z,
            phonicsLabel = "zzz", phonicsSpeechText = "X. zzz. Xylophone.",
            arabicSoundHint = "يُنطق «ز» في بداية Xylophone و«كس» وسط الكلمة",
            word = "Xylophone", arabicWord = "إكسيليفون",
            sentence = "A musical xylophone!", arabicSentence = "إكسيليفون موسيقي!",
            cubeColor = plum
        ),
        EnglishPhonicsLetter(
            uppercase = 'Y', lowercase = 'y', group = AlphabetGroup.U_Z,
            phonicsLabel = "yuh", phonicsSpeechText = "Y. yuh. Yo-yo.",
            arabicSoundHint = "صوته «ي» واضحة مثل Yo-yo",
            word = "Yo-yo", arabicWord = "يويو",
            sentence = "A spinning yo-yo!", arabicSentence = "يويو دوّار!",
            cubeColor = gold, cubeTextColor = goldInk
        ),
        EnglishPhonicsLetter(
            uppercase = 'Z', lowercase = 'z', group = AlphabetGroup.U_Z,
            phonicsLabel = "zzz", phonicsSpeechText = "Z. zuh. Zebra.",
            arabicSoundHint = "صوته «ز» قوية مثل Zebra",
            word = "Zebra", arabicWord = "حمار وحشي",
            sentence = "A fast zebra!", arabicSentence = "حمار وحشي سريع!",
            cubeColor = mint
        )
    )

    fun lettersInGroup(group: AlphabetGroup): List<EnglishPhonicsLetter> =
        allLetters.filter { it.group == group }

    fun findById(id: String): EnglishPhonicsLetter =
        allLetters.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: allLetters.first()
}

/**
 * رسومات فيكتور ملونة ومميزة بـ Jetpack Compose Canvas لكل كلمة من الـ 26 كلمة (A–Z) بدون أي إيموجي.
 */
@Composable
fun EnglishWordVectorIllustration(
    letterId: String,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp
) {
    val key = letterId.uppercase()
    val entry = EnglishPhonicsCatalog.findById(key)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "رسم توضيحي لكلمة ${entry.word} (${entry.arabicWord})" }
    ) {
        val w = this.size.width
        val h = this.size.height

        // ظل أرضي ناعم يمنح الرسم عمقاً لطيفاً
        drawOval(
            color = Color(0xFF1C144A).copy(alpha = 0.14f),
            topLeft = Offset(w * 0.20f, h * 0.84f),
            size = Size(w * 0.60f, h * 0.10f)
        )

        when (key) {
            "A" -> drawAppleArt(w, h)
            "B" -> drawBallArt(w, h)
            "C" -> drawCatArt(w, h)
            "D" -> drawDogArt(w, h)
            "E" -> drawElephantArt(w, h)
            "F" -> drawFishArt(w, h)
            "G" -> drawGrapesArt(w, h)
            "H" -> drawHatArt(w, h)
            "I" -> drawIceCreamArt(w, h)
            "J" -> drawJuiceArt(w, h)
            "K" -> drawKiteArt(w, h)
            "L" -> drawLionArt(w, h)
            "M" -> drawMoonArt(w, h)
            "N" -> drawNestArt(w, h)
            "O" -> drawOrangeArt(w, h)
            "P" -> drawPenArt(w, h)
            "Q" -> drawQueenCrownArt(w, h)
            "R" -> drawRabbitArt(w, h)
            "S" -> drawSunArt(w, h)
            "T" -> drawTreeArt(w, h)
            "U" -> drawUmbrellaArt(w, h)
            "V" -> drawVanArt(w, h)
            "W" -> drawWhaleArt(w, h)
            "X" -> drawXylophoneArt(w, h)
            "Y" -> drawYoyoArt(w, h)
            "Z" -> drawZebraArt(w, h)
            else -> drawAppleArt(w, h)
        }
    }
}

private fun DrawScope.drawAppleArt(w: Float, h: Float) {
    // ساق بني
    drawLine(
        color = Color(0xFF78350F),
        start = Offset(w * 0.50f, h * 0.29f),
        end = Offset(w * 0.54f, h * 0.14f),
        strokeWidth = w * 0.055f,
        cap = StrokeCap.Round
    )
    // ورقة خضراء لامعة
    val leaf = Path().apply {
        moveTo(w * 0.53f, h * 0.22f)
        cubicTo(w * 0.66f, h * 0.10f, w * 0.78f, h * 0.18f, w * 0.68f, h * 0.29f)
        cubicTo(w * 0.61f, h * 0.30f, w * 0.55f, h * 0.26f, w * 0.53f, h * 0.22f)
        close()
    }
    drawPath(leaf, brush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669))))

    // جسم التفاحة الحمراء الممتلئ
    val apple = Path().apply {
        moveTo(w * 0.50f, h * 0.32f)
        cubicTo(w * 0.32f, h * 0.22f, w * 0.15f, h * 0.38f, w * 0.20f, h * 0.62f)
        cubicTo(w * 0.24f, h * 0.80f, w * 0.40f, h * 0.86f, w * 0.50f, h * 0.81f)
        cubicTo(w * 0.60f, h * 0.86f, w * 0.76f, h * 0.80f, w * 0.80f, h * 0.62f)
        cubicTo(w * 0.85f, h * 0.38f, w * 0.68f, h * 0.22f, w * 0.50f, h * 0.32f)
        close()
    }
    drawPath(
        apple,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFF8585), Color(0xFFEF4444), Color(0xFFB91C1C)),
            center = Offset(w * 0.40f, h * 0.44f),
            radius = w * 0.45f
        )
    )
    // لمعة زجاجية
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(w * 0.28f, h * 0.38f),
        size = Size(w * 0.12f, h * 0.18f)
    )
}

private fun DrawScope.drawBallArt(w: Float, h: Float) {
    val c = Offset(w * 0.50f, h * 0.50f)
    val r = w * 0.34f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFF38BDF8), Color(0xFF1D4ED8)),
            center = Offset(w * 0.38f, h * 0.36f),
            radius = r * 1.4f
        ),
        radius = r,
        center = c
    )
    // شرائح ملونة على الكرة
    drawArc(
        color = Color(0xFFFFD166),
        startAngle = -55f,
        sweepAngle = 70f,
        useCenter = true,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f)
    )
    drawArc(
        color = Color(0xFFFF6B6B),
        startAngle = 120f,
        sweepAngle = 72f,
        useCenter = true,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f)
    )
    drawCircle(color = Color.White, radius = r * 0.28f, center = c)
    drawCircle(color = Color(0xFF20C5B7), radius = r * 0.16f, center = c)
    drawCircle(
        color = Color.White.copy(alpha = 0.6f),
        radius = r * 0.12f,
        center = Offset(w * 0.36f, h * 0.34f)
    )
    drawCircle(color = Color(0xFF1E3A8A).copy(alpha = 0.35f), radius = r, center = c, style = Stroke(w * 0.025f))
}

private fun DrawScope.drawCatArt(w: Float, h: Float) {
    // أذنان مثلثتان
    val leftEar = Path().apply {
        moveTo(w * 0.24f, h * 0.44f); lineTo(w * 0.22f, h * 0.16f); lineTo(w * 0.44f, h * 0.30f); close()
    }
    val rightEar = Path().apply {
        moveTo(w * 0.76f, h * 0.44f); lineTo(w * 0.78f, h * 0.16f); lineTo(w * 0.56f, h * 0.30f); close()
    }
    drawPath(leftEar, color = Color(0xFFF59E0B))
    drawPath(rightEar, color = Color(0xFFF59E0B))
    val leftInner = Path().apply {
        moveTo(w * 0.27f, h * 0.39f); lineTo(w * 0.26f, h * 0.22f); lineTo(w * 0.39f, h * 0.31f); close()
    }
    val rightInner = Path().apply {
        moveTo(w * 0.73f, h * 0.39f); lineTo(w * 0.74f, h * 0.22f); lineTo(w * 0.61f, h * 0.31f); close()
    }
    drawPath(leftInner, color = Color(0xFFFDA4AF))
    drawPath(rightInner, color = Color(0xFFFDA4AF))

    // وجه القطة
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFD97706)),
            center = Offset(w * 0.46f, h * 0.44f),
            radius = w * 0.38f
        ),
        topLeft = Offset(w * 0.18f, h * 0.26f),
        size = Size(w * 0.64f, h * 0.56f)
    )
    // عيون لامعة
    drawCircle(Color(0xFF1E1B4B), w * 0.055f, Offset(w * 0.38f, h * 0.50f))
    drawCircle(Color(0xFF1E1B4B), w * 0.055f, Offset(w * 0.62f, h * 0.50f))
    drawCircle(Color.White, w * 0.02f, Offset(w * 0.365f, h * 0.48f))
    drawCircle(Color.White, w * 0.02f, Offset(w * 0.605f, h * 0.48f))
    // أنف وردي وابتسامة
    drawOval(Color(0xFFF43F5E), Offset(w * 0.46f, h * 0.57f), Size(w * 0.08f, h * 0.055f))
    val smile = Path().apply {
        moveTo(w * 0.42f, h * 0.65f)
        quadraticTo(w * 0.46f, h * 0.70f, w * 0.50f, h * 0.65f)
        quadraticTo(w * 0.54f, h * 0.70f, w * 0.58f, h * 0.65f)
    }
    drawPath(smile, color = Color(0xFF78350F), style = Stroke(w * 0.024f, cap = StrokeCap.Round))
    // شوارب لطيفة
    drawLine(Color(0xFF92400E), Offset(w * 0.14f, h * 0.55f), Offset(w * 0.30f, h * 0.58f), w * 0.02f, StrokeCap.Round)
    drawLine(Color(0xFF92400E), Offset(w * 0.14f, h * 0.64f), Offset(w * 0.30f, h * 0.63f), w * 0.02f, StrokeCap.Round)
    drawLine(Color(0xFF92400E), Offset(w * 0.86f, h * 0.55f), Offset(w * 0.70f, h * 0.58f), w * 0.02f, StrokeCap.Round)
    drawLine(Color(0xFF92400E), Offset(w * 0.86f, h * 0.64f), Offset(w * 0.70f, h * 0.63f), w * 0.02f, StrokeCap.Round)
}

private fun DrawScope.drawDogArt(w: Float, h: Float) {
    // أذنان متدليتان بنيتان
    drawOval(Color(0xFF78350F), Offset(w * 0.11f, h * 0.28f), Size(w * 0.22f, h * 0.40f))
    drawOval(Color(0xFF78350F), Offset(w * 0.67f, h * 0.28f), Size(w * 0.22f, h * 0.40f))
    // رأس الكلب
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFFB45309)),
            center = Offset(w * 0.48f, h * 0.42f),
            radius = w * 0.36f
        ),
        topLeft = Offset(w * 0.22f, h * 0.22f),
        size = Size(w * 0.56f, h * 0.58f)
    )
    // خطم كريمي
    drawOval(Color(0xFFFFFBEB), Offset(w * 0.34f, h * 0.50f), Size(w * 0.32f, h * 0.24f))
    // عيون
    drawCircle(Color(0xFF1E1B4B), w * 0.052f, Offset(w * 0.39f, h * 0.43f))
    drawCircle(Color(0xFF1E1B4B), w * 0.052f, Offset(w * 0.61f, h * 0.43f))
    drawCircle(Color.White, w * 0.018f, Offset(w * 0.375f, h * 0.415f))
    drawCircle(Color.White, w * 0.018f, Offset(w * 0.595f, h * 0.415f))
    // أنف ولسان سعيد
    drawOval(Color(0xFF1E1B4B), Offset(w * 0.44f, h * 0.53f), Size(w * 0.12f, h * 0.08f))
    drawOval(Color(0xFFFF6B6B), Offset(w * 0.46f, h * 0.66f), Size(w * 0.08f, h * 0.10f))
}

private fun DrawScope.drawElephantArt(w: Float, h: Float) {
    // أذنان كبيرتان
    drawOval(Color(0xFF93C5FD), Offset(w * 0.09f, h * 0.24f), Size(w * 0.30f, h * 0.44f))
    drawOval(Color(0xFF93C5FD), Offset(w * 0.61f, h * 0.24f), Size(w * 0.30f, h * 0.44f))
    drawOval(Color(0xFFFBCFE8), Offset(w * 0.15f, h * 0.32f), Size(w * 0.18f, h * 0.28f))
    drawOval(Color(0xFFFBCFE8), Offset(w * 0.67f, h * 0.32f), Size(w * 0.18f, h * 0.28f))
    // الرأس
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFDBEAFE), Color(0xFF60A5FA), Color(0xFF3B82F6)),
            center = Offset(w * 0.46f, h * 0.38f),
            radius = w * 0.32f
        ),
        radius = w * 0.26f,
        center = Offset(w * 0.50f, h * 0.46f)
    )
    // الخرطوم المنحني
    val trunk = Path().apply {
        moveTo(w * 0.50f, h * 0.54f)
        cubicTo(w * 0.50f, h * 0.74f, w * 0.64f, h * 0.82f, w * 0.70f, h * 0.71f)
    }
    drawPath(trunk, color = Color(0xFF60A5FA), style = Stroke(w * 0.11f, cap = StrokeCap.Round))
    // عيون لامعة
    drawCircle(Color(0xFF1E1B4B), w * 0.042f, Offset(w * 0.41f, h * 0.44f))
    drawCircle(Color(0xFF1E1B4B), w * 0.042f, Offset(w * 0.59f, h * 0.44f))
    drawCircle(Color.White, w * 0.016f, Offset(w * 0.398f, h * 0.425f))
    drawCircle(Color.White, w * 0.016f, Offset(w * 0.578f, h * 0.425f))
}

private fun DrawScope.drawFishArt(w: Float, h: Float) {
    // ذيل السمكة
    val tail = Path().apply {
        moveTo(w * 0.66f, h * 0.52f)
        lineTo(w * 0.88f, h * 0.32f)
        lineTo(w * 0.84f, h * 0.52f)
        lineTo(w * 0.88f, h * 0.72f)
        close()
    }
    drawPath(tail, brush = Brush.linearGradient(listOf(Color(0xFFFFD166), Color(0xFFF97316))))
    // زعنفة علوية
    val topFin = Path().apply {
        moveTo(w * 0.40f, h * 0.32f)
        quadraticTo(w * 0.52f, h * 0.14f, w * 0.62f, h * 0.34f)
        close()
    }
    drawPath(topFin, color = Color(0xFFFFD166))
    // جسم السمكة
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF5CEEE1), Color(0xFF20C5B7), Color(0xFF0E7490)),
            center = Offset(w * 0.40f, h * 0.44f),
            radius = w * 0.36f
        ),
        topLeft = Offset(w * 0.16f, h * 0.30f),
        size = Size(w * 0.56f, h * 0.44f)
    )
    // خطان برتقاليان
    drawLine(Color(0xFFFFD166), Offset(w * 0.46f, h * 0.32f), Offset(w * 0.46f, h * 0.72f), w * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFFFF6B6B), Offset(w * 0.57f, h * 0.35f), Offset(w * 0.57f, h * 0.69f), w * 0.04f, StrokeCap.Round)
    // عين وفقاعات ماء
    drawCircle(Color.White, w * 0.065f, Offset(w * 0.31f, h * 0.48f))
    drawCircle(Color(0xFF0F172A), w * 0.036f, Offset(w * 0.30f, h * 0.48f))
    drawCircle(Color(0xFF93C5FD), w * 0.035f, Offset(w * 0.13f, h * 0.32f))
    drawCircle(Color(0xFFBAE6FD), w * 0.024f, Offset(w * 0.18f, h * 0.22f))
}

private fun DrawScope.drawGrapesArt(w: Float, h: Float) {
    // غصن وورقة
    drawLine(Color(0xFF78350F), Offset(w * 0.50f, h * 0.26f), Offset(w * 0.50f, h * 0.12f), w * 0.045f, StrokeCap.Round)
    drawOval(Color(0xFF10B981), Offset(w * 0.52f, h * 0.12f), Size(w * 0.20f, h * 0.12f))
    // حبات العنب البنفسجي
    val berries = listOf(
        Offset(0.36f, 0.34f), Offset(0.50f, 0.33f), Offset(0.64f, 0.34f),
        Offset(0.32f, 0.48f), Offset(0.45f, 0.48f), Offset(0.58f, 0.48f), Offset(0.68f, 0.48f),
        Offset(0.39f, 0.62f), Offset(0.51f, 0.62f), Offset(0.62f, 0.62f),
        Offset(0.45f, 0.74f), Offset(0.56f, 0.74f),
        Offset(0.50f, 0.83f)
    )
    berries.forEach { p ->
        val center = Offset(w * p.x, h * p.y)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFC084FC), Color(0xFF7E22CE), Color(0xFF4C1D95)),
                center = Offset(center.x - w * 0.025f, center.y - h * 0.025f),
                radius = w * 0.12f
            ),
            radius = w * 0.088f,
            center = center
        )
        drawCircle(Color.White.copy(alpha = 0.45f), w * 0.022f, Offset(center.x - w * 0.03f, center.y - h * 0.03f))
    }
}

private fun DrawScope.drawHatArt(w: Float, h: Float) {
    // حافة القبعة العريضة
    drawOval(
        brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFFD166), Color(0xFFD97706))),
        topLeft = Offset(w * 0.08f, h * 0.56f),
        size = Size(w * 0.84f, h * 0.24f)
    )
    // قبة القبعة
    drawArc(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFEE99), Color(0xFFF59E0B))),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.24f, h * 0.24f),
        size = Size(w * 0.52f, h * 0.72f)
    )
    // شريط مرجاني أنيق حول القبعة
    drawRoundRect(
        color = Color(0xFFFF6B6B),
        topLeft = Offset(w * 0.24f, h * 0.53f),
        size = Size(w * 0.52f, h * 0.09f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    drawCircle(Color(0xFF20C5B7), w * 0.055f, Offset(w * 0.68f, h * 0.575f))
}

private fun DrawScope.drawIceCreamArt(w: Float, h: Float) {
    // البسكويت المخروطي
    val cone = Path().apply {
        moveTo(w * 0.34f, h * 0.50f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.88f)
        close()
    }
    drawPath(cone, brush = Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))))
    drawLine(Color(0xFF92400E).copy(alpha = 0.45f), Offset(w * 0.40f, h * 0.56f), Offset(w * 0.56f, h * 0.66f), w * 0.018f)
    drawLine(Color(0xFF92400E).copy(alpha = 0.45f), Offset(w * 0.60f, h * 0.56f), Offset(w * 0.44f, h * 0.66f), w * 0.018f)
    // كرات المثلجات
    drawCircle(Color(0xFF5CEEE1), w * 0.16f, Offset(w * 0.40f, h * 0.43f))
    drawCircle(Color(0xFFFFD166), w * 0.16f, Offset(w * 0.60f, h * 0.43f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFBCFE8), Color(0xFFFF6B6B)),
            center = Offset(w * 0.46f, h * 0.24f),
            radius = w * 0.22f
        ),
        radius = w * 0.17f,
        center = Offset(w * 0.50f, h * 0.29f)
    )
    // حبة كرز في القمة
    drawCircle(Color(0xFFDC2626), w * 0.055f, Offset(w * 0.50f, h * 0.13f))
}

private fun DrawScope.drawJuiceArt(w: Float, h: Float) {
    // مصاصة مخططة
    drawLine(Color(0xFFFF6B6B), Offset(w * 0.60f, h * 0.34f), Offset(w * 0.72f, h * 0.14f), w * 0.048f, StrokeCap.Round)
    drawLine(Color(0xFFFF6B6B), Offset(w * 0.72f, h * 0.14f), Offset(w * 0.82f, h * 0.16f), w * 0.048f, StrokeCap.Round)
    // شريحة برتقالة على حافة الكأس
    drawCircle(Color(0xFFF97316), w * 0.13f, Offset(w * 0.30f, h * 0.31f))
    drawCircle(Color(0xFFFFEDD5), w * 0.095f, Offset(w * 0.30f, h * 0.31f))
    // الكأس الزجاجي
    val glass = Path().apply {
        moveTo(w * 0.30f, h * 0.32f)
        lineTo(w * 0.70f, h * 0.32f)
        lineTo(w * 0.64f, h * 0.84f)
        lineTo(w * 0.36f, h * 0.84f)
        close()
    }
    drawPath(glass, color = Color(0xFFE0F2FE).copy(alpha = 0.88f))
    // العصير البرتقالي
    val liquid = Path().apply {
        moveTo(w * 0.32f, h * 0.42f)
        lineTo(w * 0.68f, h * 0.42f)
        lineTo(w * 0.63f, h * 0.81f)
        lineTo(w * 0.37f, h * 0.81f)
        close()
    }
    drawPath(liquid, brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFF97316))))
    drawPath(glass, color = Color(0xFF38BDF8), style = Stroke(w * 0.028f, join = StrokeJoin.Round))
}

private fun DrawScope.drawKiteArt(w: Float, h: Float) {
    // خيط الطائرة المتموّج
    val tail = Path().apply {
        moveTo(w * 0.50f, h * 0.68f)
        cubicTo(w * 0.40f, h * 0.78f, w * 0.64f, h * 0.80f, w * 0.56f, h * 0.90f)
    }
    drawPath(tail, color = Color(0xFF5A40CC), style = Stroke(w * 0.028f, cap = StrokeCap.Round))
    drawCircle(Color(0xFFFF6B6B), w * 0.045f, Offset(w * 0.48f, h * 0.77f))
    drawCircle(Color(0xFFFFD166), w * 0.045f, Offset(w * 0.57f, h * 0.84f))

    // أرباع المعين الملونة
    val topLeft = Path().apply { moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.24f, h * 0.40f); lineTo(w * 0.50f, h * 0.40f); close() }
    val topRight = Path().apply { moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.76f, h * 0.40f); lineTo(w * 0.50f, h * 0.40f); close() }
    val botLeft = Path().apply { moveTo(w * 0.24f, h * 0.40f); lineTo(w * 0.50f, h * 0.68f); lineTo(w * 0.50f, h * 0.40f); close() }
    val botRight = Path().apply { moveTo(w * 0.76f, h * 0.40f); lineTo(w * 0.50f, h * 0.68f); lineTo(w * 0.50f, h * 0.40f); close() }
    drawPath(topLeft, Color(0xFFFF6B6B))
    drawPath(topRight, Color(0xFFFFD166))
    drawPath(botLeft, Color(0xFF20C5B7))
    drawPath(botRight, Color(0xFF5A40CC))
    drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.68f), w * 0.022f)
    drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.24f, h * 0.40f), Offset(w * 0.76f, h * 0.40f), w * 0.022f)
}

private fun DrawScope.drawLionArt(w: Float, h: Float) {
    val c = Offset(w * 0.50f, h * 0.49f)
    // لبدة الأسد الكثيفة (دوائر محيطية دافئة)
    for (i in 0 until 12) {
        val angle = (i * 30.0) * (PI / 180.0)
        val px = c.x + cos(angle).toFloat() * w * 0.28f
        val py = c.y + sin(angle).toFloat() * h * 0.28f
        drawCircle(Color(0xFFD97706), w * 0.105f, Offset(px, py))
    }
    // أذنان
    drawCircle(Color(0xFFFBBF24), w * 0.08f, Offset(w * 0.30f, h * 0.28f))
    drawCircle(Color(0xFFFBBF24), w * 0.08f, Offset(w * 0.70f, h * 0.28f))
    // الوجه
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)), center = Offset(w * 0.46f, h * 0.42f), radius = w * 0.30f),
        radius = w * 0.24f,
        center = c
    )
    drawCircle(Color(0xFF1E1B4B), w * 0.042f, Offset(w * 0.41f, h * 0.46f))
    drawCircle(Color(0xFF1E1B4B), w * 0.042f, Offset(w * 0.59f, h * 0.46f))
    drawOval(Color(0xFF92400E), Offset(w * 0.45f, h * 0.53f), Size(w * 0.10f, h * 0.07f))
}

private fun DrawScope.drawMoonArt(w: Float, h: Float) {
    val c = Offset(w * 0.48f, h * 0.48f)
    // سماء ليلية دائرية خلف الهلال
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF3F2A9E), Color(0xFF21175B))),
        radius = w * 0.38f,
        center = c
    )
    // هلال ذهبي لامع
    val crescent = Path().apply {
        moveTo(w * 0.54f, h * 0.20f)
        cubicTo(w * 0.22f, h * 0.24f, w * 0.22f, h * 0.74f, w * 0.56f, h * 0.76f)
        cubicTo(w * 0.38f, h * 0.64f, w * 0.38f, h * 0.34f, w * 0.54f, h * 0.20f)
        close()
    }
    drawPath(crescent, brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFFD166), Color(0xFFF59E0B))))
    // نجمتان متلألئتان
    drawEnglishFivePointStar(Offset(w * 0.67f, h * 0.36f), w * 0.07f, Color(0xFFFFEE99))
    drawEnglishFivePointStar(Offset(w * 0.63f, h * 0.58f), w * 0.045f, Color(0xFF99F6E4))
}

private fun DrawScope.drawNestArt(w: Float, h: Float) {
    // 3 بيضات باستيل جميلة داخل العش
    drawOval(Color(0xFFBAE6FD), Offset(w * 0.29f, h * 0.36f), Size(w * 0.18f, h * 0.24f))
    drawOval(Color(0xFFFDE68A), Offset(w * 0.42f, h * 0.31f), Size(w * 0.18f, h * 0.25f))
    drawOval(Color(0xFFFBCFE8), Offset(w * 0.55f, h * 0.36f), Size(w * 0.18f, h * 0.24f))
    // العش المنسوج
    drawArc(
        brush = Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F))),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.16f, h * 0.34f),
        size = Size(w * 0.68f, h * 0.50f)
    )
    // خيوط القش المتقاطعة
    drawLine(Color(0xFFD97706), Offset(w * 0.22f, h * 0.60f), Offset(w * 0.78f, h * 0.66f), w * 0.025f, StrokeCap.Round)
    drawLine(Color(0xFFF59E0B), Offset(w * 0.78f, h * 0.58f), Offset(w * 0.24f, h * 0.70f), w * 0.022f, StrokeCap.Round)
    drawLine(Color(0xFFD97706), Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.74f), w * 0.022f, StrokeCap.Round)
}

private fun DrawScope.drawOrangeArt(w: Float, h: Float) {
    drawLine(Color(0xFF15803D), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.12f), w * 0.045f, StrokeCap.Round)
    val leaf = Path().apply {
        moveTo(w * 0.50f, h * 0.20f)
        cubicTo(w * 0.66f, h * 0.08f, w * 0.78f, h * 0.18f, w * 0.64f, h * 0.27f)
        close()
    }
    drawPath(leaf, color = Color(0xFF10B981))
    val c = Offset(w * 0.50f, h * 0.54f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFEA580C)),
            center = Offset(w * 0.38f, h * 0.42f),
            radius = w * 0.42f
        ),
        radius = w * 0.31f,
        center = c
    )
    // نقاط ملمس البرتقالة ولمعة
    drawOval(Color.White.copy(alpha = 0.48f), Offset(w * 0.30f, h * 0.36f), Size(w * 0.12f, h * 0.16f))
    drawCircle(Color(0xFFC2410C).copy(alpha = 0.35f), w * 0.015f, Offset(w * 0.62f, h * 0.60f))
    drawCircle(Color(0xFFC2410C).copy(alpha = 0.35f), w * 0.015f, Offset(w * 0.55f, h * 0.68f))
    drawCircle(Color(0xFFC2410C).copy(alpha = 0.35f), w * 0.015f, Offset(w * 0.66f, h * 0.52f))
}

private fun DrawScope.drawPenArt(w: Float, h: Float) {
    rotate(degrees = -38f, pivot = Offset(w * 0.50f, h * 0.50f)) {
        // جسم القلم الأزرق النيلي
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF60A5FA), Color(0xFF1D4ED8))),
            topLeft = Offset(w * 0.40f, h * 0.16f),
            size = Size(w * 0.20f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        // حلقة ذهبية ومشبك
        drawRect(Color(0xFFFFD166), Offset(w * 0.40f, h * 0.34f), Size(w * 0.20f, h * 0.055f))
        drawLine(Color(0xFFFFD166), Offset(w * 0.61f, h * 0.20f), Offset(w * 0.61f, h * 0.42f), w * 0.032f, StrokeCap.Round)
        // رأس القلم الذهبي
        val nib = Path().apply {
            moveTo(w * 0.40f, h * 0.70f)
            lineTo(w * 0.60f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.88f)
            close()
        }
        drawPath(nib, brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFF59E0B))))
        drawCircle(Color(0xFF1E3A8A), w * 0.025f, Offset(w * 0.50f, h * 0.86f))
    }
}

private fun DrawScope.drawQueenCrownArt(w: Float, h: Float) {
    val crown = Path().apply {
        moveTo(w * 0.16f, h * 0.74f)
        lineTo(w * 0.12f, h * 0.34f)
        lineTo(w * 0.33f, h * 0.52f)
        lineTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.67f, h * 0.52f)
        lineTo(w * 0.88f, h * 0.34f)
        lineTo(w * 0.84f, h * 0.74f)
        close()
    }
    drawPath(crown, brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFFD166), Color(0xFFD97706))))
    drawPath(crown, color = Color(0xFF92400E), style = Stroke(w * 0.025f, join = StrokeJoin.Round))
    // لآلئ وجواهر ملونة
    drawCircle(Color(0xFFFF6B6B), w * 0.055f, Offset(w * 0.50f, h * 0.20f))
    drawCircle(Color(0xFF20C5B7), w * 0.045f, Offset(w * 0.12f, h * 0.32f))
    drawCircle(Color(0xFF20C5B7), w * 0.045f, Offset(w * 0.88f, h * 0.32f))
    drawCircle(Color(0xFF5A40CC), w * 0.055f, Offset(w * 0.50f, h * 0.61f))
    drawCircle(Color(0xFFFF6B6B), w * 0.04f, Offset(w * 0.31f, h * 0.63f))
    drawCircle(Color(0xFFFF6B6B), w * 0.04f, Offset(w * 0.69f, h * 0.63f))
}

private fun DrawScope.drawRabbitArt(w: Float, h: Float) {
    // أذنان طويلتان
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.28f, h * 0.10f), Size(w * 0.16f, h * 0.42f))
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.56f, h * 0.10f), Size(w * 0.16f, h * 0.42f))
    drawOval(Color(0xFFFDA4AF), Offset(w * 0.32f, h * 0.16f), Size(w * 0.08f, h * 0.30f))
    drawOval(Color(0xFFFDA4AF), Offset(w * 0.60f, h * 0.16f), Size(w * 0.08f, h * 0.30f))
    // رأس الأرنب
    drawOval(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFFE2E8F0)), center = Offset(w * 0.46f, h * 0.52f), radius = w * 0.32f),
        topLeft = Offset(w * 0.22f, h * 0.38f),
        size = Size(w * 0.56f, h * 0.46f)
    )
    drawOval(Color(0xFFCBD5E1), Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, h * 0.46f), style = Stroke(w * 0.02f))
    drawCircle(Color(0xFF1E1B4B), w * 0.045f, Offset(w * 0.40f, h * 0.56f))
    drawCircle(Color(0xFF1E1B4B), w * 0.045f, Offset(w * 0.60f, h * 0.56f))
    drawOval(Color(0xFFF43F5E), Offset(w * 0.46f, h * 0.64f), Size(w * 0.08f, h * 0.055f))
    drawCircle(Color(0xFFFDA4AF).copy(alpha = 0.65f), w * 0.05f, Offset(w * 0.31f, h * 0.65f))
    drawCircle(Color(0xFFFDA4AF).copy(alpha = 0.65f), w * 0.05f, Offset(w * 0.69f, h * 0.65f))
}

private fun DrawScope.drawSunArt(w: Float, h: Float) {
    val c = Offset(w * 0.50f, h * 0.48f)
    for (i in 0 until 12) {
        val a = (i * 30.0) * (PI / 180.0)
        val p1 = Offset(c.x + cos(a).toFloat() * w * 0.27f, c.y + sin(a).toFloat() * h * 0.27f)
        val p2 = Offset(c.x + cos(a).toFloat() * w * 0.40f, c.y + sin(a).toFloat() * h * 0.40f)
        drawLine(Color(0xFFF59E0B), p1, p2, w * 0.05f, StrokeCap.Round)
    }
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFACC15), Color(0xFFF59E0B)), center = Offset(w * 0.44f, h * 0.42f), radius = w * 0.28f),
        radius = w * 0.23f,
        center = c
    )
    // وجه الشمس المبتسم
    drawCircle(Color(0xFF78350F), w * 0.03f, Offset(w * 0.43f, h * 0.46f))
    drawCircle(Color(0xFF78350F), w * 0.03f, Offset(w * 0.57f, h * 0.46f))
    val smile = Path().apply {
        moveTo(w * 0.42f, h * 0.54f)
        quadraticTo(w * 0.50f, h * 0.62f, w * 0.58f, h * 0.54f)
    }
    drawPath(smile, Color(0xFF92400E), style = Stroke(w * 0.025f, cap = StrokeCap.Round))
}

private fun DrawScope.drawTreeArt(w: Float, h: Float) {
    // جذع الشجرة
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFF78350F))),
        topLeft = Offset(w * 0.42f, h * 0.54f),
        size = Size(w * 0.16f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    // تاج الأوراق الخضراء
    drawCircle(Color(0xFF059669), w * 0.20f, Offset(w * 0.34f, h * 0.44f))
    drawCircle(Color(0xFF059669), w * 0.20f, Offset(w * 0.66f, h * 0.44f))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF6EE7B7), Color(0xFF10B981), Color(0xFF047857))),
        radius = w * 0.23f,
        center = Offset(w * 0.50f, h * 0.34f)
    )
    // ثمرات صغيرة
    drawCircle(Color(0xFFFF6B6B), w * 0.04f, Offset(w * 0.36f, h * 0.44f))
    drawCircle(Color(0xFFFFD166), w * 0.04f, Offset(w * 0.58f, h * 0.36f))
    drawCircle(Color(0xFFFF6B6B), w * 0.04f, Offset(w * 0.64f, h * 0.49f))
}

private fun DrawScope.drawUmbrellaArt(w: Float, h: Float) {
    // عصا ومقبض المظلة
    drawLine(Color(0xFF475569), Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.76f), w * 0.042f, StrokeCap.Round)
    val handle = Path().apply {
        moveTo(w * 0.50f, h * 0.75f)
        cubicTo(w * 0.50f, h * 0.88f, w * 0.35f, h * 0.88f, w * 0.35f, h * 0.78f)
    }
    drawPath(handle, Color(0xFF5A40CC), style = Stroke(w * 0.048f, cap = StrokeCap.Round))
    // قبة المظلة الملونة
    drawArc(
        color = Color(0xFFFF6B6B),
        startAngle = 180f,
        sweepAngle = 60f,
        useCenter = true,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.72f, h * 0.62f)
    )
    drawArc(
        color = Color(0xFFFFD166),
        startAngle = 240f,
        sweepAngle = 60f,
        useCenter = true,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.72f, h * 0.62f)
    )
    drawArc(
        color = Color(0xFF20C5B7),
        startAngle = 300f,
        sweepAngle = 60f,
        useCenter = true,
        topLeft = Offset(w * 0.14f, h * 0.20f),
        size = Size(w * 0.72f, h * 0.62f)
    )
    drawCircle(Color(0xFFFFD166), w * 0.036f, Offset(w * 0.50f, h * 0.16f))
}

private fun DrawScope.drawVanArt(w: Float, h: Float) {
    // هيكل الشاحنة اللطيفة
    val body = Path().apply {
        moveTo(w * 0.14f, h * 0.68f)
        lineTo(w * 0.14f, h * 0.38f)
        quadraticTo(w * 0.14f, h * 0.30f, w * 0.24f, h * 0.30f)
        lineTo(w * 0.62f, h * 0.30f)
        lineTo(w * 0.76f, h * 0.46f)
        lineTo(w * 0.86f, h * 0.50f)
        lineTo(w * 0.86f, h * 0.68f)
        close()
    }
    drawPath(body, brush = Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
    // نافذة أمامية وجانبية
    drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.22f, h * 0.36f), Size(w * 0.22f, h * 0.16f), CornerRadius(w * 0.04f))
    drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.48f, h * 0.36f), Size(w * 0.18f, h * 0.16f), CornerRadius(w * 0.04f))
    // مصباح أمامي
    drawCircle(Color(0xFFFFD166), w * 0.042f, Offset(w * 0.83f, h * 0.58f))
    // عجلتان
    drawCircle(Color(0xFF1E293B), w * 0.095f, Offset(w * 0.30f, h * 0.71f))
    drawCircle(Color(0xFFE2E8F0), w * 0.045f, Offset(w * 0.30f, h * 0.71f))
    drawCircle(Color(0xFF1E293B), w * 0.095f, Offset(w * 0.70f, h * 0.71f))
    drawCircle(Color(0xFFE2E8F0), w * 0.045f, Offset(w * 0.70f, h * 0.71f))
}

private fun DrawScope.drawWhaleArt(w: Float, h: Float) {
    // نافورة الماء فوق الحوت
    val spoutL = Path().apply { moveTo(w * 0.44f, h * 0.34f); quadraticTo(w * 0.38f, h * 0.14f, w * 0.28f, h * 0.20f) }
    val spoutR = Path().apply { moveTo(w * 0.44f, h * 0.34f); quadraticTo(w * 0.50f, h * 0.14f, w * 0.60f, h * 0.20f) }
    drawPath(spoutL, Color(0xFF7DD3FC), style = Stroke(w * 0.036f, cap = StrokeCap.Round))
    drawPath(spoutR, Color(0xFF7DD3FC), style = Stroke(w * 0.036f, cap = StrokeCap.Round))
    // ذيل الحوت
    val tail = Path().apply {
        moveTo(w * 0.72f, h * 0.56f)
        lineTo(w * 0.88f, h * 0.40f)
        lineTo(w * 0.84f, h * 0.56f)
        lineTo(w * 0.90f, h * 0.68f)
        close()
    }
    drawPath(tail, color = Color(0xFF2563EB))
    // جسم الحوت
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF1D4ED8))),
        topLeft = Offset(w * 0.14f, h * 0.34f),
        size = Size(w * 0.62f, h * 0.42f)
    )
    // بطن أبيض ناعم وعين
    drawArc(Color(0xFFE0F2FE), 15f, 130f, true, Offset(w * 0.18f, h * 0.54f), Size(w * 0.42f, h * 0.22f))
    drawCircle(Color(0xFF0F172A), w * 0.042f, Offset(w * 0.30f, h * 0.50f))
    drawCircle(Color.White, w * 0.015f, Offset(w * 0.29f, h * 0.49f))
}

private fun DrawScope.drawXylophoneArt(w: Float, h: Float) {
    // الإطار الخشبي
    drawLine(Color(0xFF78350F), Offset(w * 0.16f, h * 0.36f), Offset(w * 0.84f, h * 0.42f), w * 0.045f, StrokeCap.Round)
    drawLine(Color(0xFF78350F), Offset(w * 0.16f, h * 0.68f), Offset(w * 0.84f, h * 0.62f), w * 0.045f, StrokeCap.Round)
    // 6 مفاتيح موسيقية ملونة متدرّجة الطول
    val colors = listOf(Color(0xFFFF6B6B), Color(0xFFFB923C), Color(0xFFFFD166), Color(0xFF20C5B7), Color(0xFF38BDF8), Color(0xFF8B5CF6))
    colors.forEachIndexed { idx, col ->
        val x = w * (0.17f + idx * 0.115f)
        val barH = h * (0.50f - idx * 0.042f)
        val top = h * 0.52f - barH * 0.5f
        drawRoundRect(col, Offset(x, top), Size(w * 0.095f, barH), CornerRadius(w * 0.03f))
        drawCircle(Color.White.copy(alpha = 0.85f), w * 0.015f, Offset(x + w * 0.047f, top + barH * 0.20f))
        drawCircle(Color.White.copy(alpha = 0.85f), w * 0.015f, Offset(x + w * 0.047f, top + barH * 0.80f))
    }
    // عصا العزف
    drawLine(Color(0xFF92400E), Offset(w * 0.32f, h * 0.22f), Offset(w * 0.74f, h * 0.16f), w * 0.03f, StrokeCap.Round)
    drawCircle(Color(0xFFFF6B6B), w * 0.055f, Offset(w * 0.30f, h * 0.22f))
}

private fun DrawScope.drawYoyoArt(w: Float, h: Float) {
    // الخيط الحلزوني
    val stringPath = Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        cubicTo(w * 0.62f, h * 0.20f, w * 0.38f, h * 0.28f, w * 0.50f, h * 0.40f)
    }
    drawPath(stringPath, Color(0xFF5A40CC), style = Stroke(w * 0.03f, cap = StrokeCap.Round))
    // قرص اليويو المتدرّج
    val c = Offset(w * 0.50f, h * 0.58f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFF8585), Color(0xFFFF6B6B), Color(0xFFDC2626)), center = Offset(w * 0.42f, h * 0.50f), radius = w * 0.30f),
        radius = w * 0.26f,
        center = c
    )
    drawCircle(Color(0xFFFFD166), w * 0.16f, c, style = Stroke(w * 0.05f))
    drawEnglishFivePointStar(c, w * 0.10f, Color(0xFFFFFBEB))
}

private fun DrawScope.drawZebraArt(w: Float, h: Float) {
    // أذنان
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.24f, h * 0.16f), Size(w * 0.14f, h * 0.24f))
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.62f, h * 0.16f), Size(w * 0.14f, h * 0.24f))
    // عرف أسود وأبيض
    drawRoundRect(Color(0xFF1E293B), Offset(w * 0.44f, h * 0.14f), Size(w * 0.12f, h * 0.14f), CornerRadius(w * 0.05f))
    // رأس الحمار الوحشي
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.58f))
    drawOval(Color(0xFFCBD5E1), Offset(w * 0.24f, h * 0.24f), Size(w * 0.52f, h * 0.58f), style = Stroke(w * 0.02f))
    // الخطوط السوداء المميزة
    drawLine(Color(0xFF1E293B), Offset(w * 0.27f, h * 0.38f), Offset(w * 0.40f, h * 0.40f), w * 0.04f, StrokeCap.Round)
    drawLine(Color(0xFF1E293B), Offset(w * 0.26f, h * 0.50f), Offset(w * 0.38f, h * 0.50f), w * 0.04f, StrokeCap.Round)
    drawLine(Color(0xFF1E293B), Offset(w * 0.73f, h * 0.38f), Offset(w * 0.60f, h * 0.40f), w * 0.04f, StrokeCap.Round)
    drawLine(Color(0xFF1E293B), Offset(w * 0.74f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), w * 0.04f, StrokeCap.Round)
    // خطم رمادي داكن وعينان
    drawOval(Color(0xFF334155), Offset(w * 0.34f, h * 0.60f), Size(w * 0.32f, h * 0.22f))
    drawCircle(Color(0xFF0F172A), w * 0.042f, Offset(w * 0.40f, h * 0.46f))
    drawCircle(Color(0xFF0F172A), w * 0.042f, Offset(w * 0.60f, h * 0.46f))
    drawCircle(Color.White, w * 0.016f, Offset(w * 0.39f, h * 0.45f))
    drawCircle(Color.White, w * 0.016f, Offset(w * 0.59f, h * 0.45f))
    drawCircle(Color(0xFF94A3B8), w * 0.024f, Offset(w * 0.44f, h * 0.69f))
    drawCircle(Color(0xFF94A3B8), w * 0.024f, Offset(w * 0.56f, h * 0.69f))
}
