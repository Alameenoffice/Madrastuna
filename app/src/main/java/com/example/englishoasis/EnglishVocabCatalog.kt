package com.example.englishoasis

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * العوالم اليومية الأربعة لمحطة «عوالم الكلمات المصوّرة» (32 كلمة أساسية).
 */
enum class VocabWorld(
    val id: String,
    val arabicTitle: String,
    val englishTitle: String,
    val accentColor: Color,
    val secondaryColor: Color
) {
    COLORS(
        id = "colors",
        arabicTitle = "الألوان",
        englishTitle = "Colors",
        accentColor = Color(0xFFFF6B6B),
        secondaryColor = Color(0xFFFFD166)
    ),
    NUMBERS(
        id = "numbers",
        arabicTitle = "الأرقام",
        englishTitle = "Numbers",
        accentColor = Color(0xFF5A40CC),
        secondaryColor = Color(0xFF38BDF8)
    ),
    ANIMALS(
        id = "animals",
        arabicTitle = "الحيوانات",
        englishTitle = "Animals",
        accentColor = Color(0xFF20C5B7),
        secondaryColor = Color(0xFF10B981)
    ),
    HOME_SCHOOL(
        id = "home_school",
        arabicTitle = "البيت والمدرسة",
        englishTitle = "Home & School",
        accentColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFF9333EA)
    )
}

/**
 * نموذج كلمة أساسية مصوّرة داخل «عوالم الكلمات المصوّرة».
 */
data class EnglishVocabWord(
    val id: String,
    val world: VocabWorld,
    val englishWord: String,
    val arabicWord: String,
    val pronunciationHint: String,
    val exampleSentence: String,
    val arabicSentence: String,
    val accentColor: Color,
    val numericValue: Int? = null
)

/**
 * قاعدة بيانات الكلمات الـ 32 الأساسية موزّعة على 4 عوالم (6 ألوان + 10 أرقام + 8 حيوانات + 8 بيت ومدرسة).
 */
object EnglishVocabCatalog {
    val allWords: List<EnglishVocabWord> = listOf(
        // 1) الألوان — Colors (6 كلمات)
        EnglishVocabWord(
            id = "color_red",
            world = VocabWorld.COLORS,
            englishWord = "Red",
            arabicWord = "أحمر",
            pronunciationHint = "رِيد",
            exampleSentence = "I see a red apple!",
            arabicSentence = "أرى تفاحةً حمراء!",
            accentColor = Color(0xFFEF4444)
        ),
        EnglishVocabWord(
            id = "color_blue",
            world = VocabWorld.COLORS,
            englishWord = "Blue",
            arabicWord = "أزرق",
            pronunciationHint = "بْلُو",
            exampleSentence = "The sky is blue!",
            arabicSentence = "السماءُ زرقاء صافية!",
            accentColor = Color(0xFF2563EB)
        ),
        EnglishVocabWord(
            id = "color_green",
            world = VocabWorld.COLORS,
            englishWord = "Green",
            arabicWord = "أخضر",
            pronunciationHint = "گْرِين",
            exampleSentence = "A fresh green leaf!",
            arabicSentence = "ورقةٌ خضراء نضرة!",
            accentColor = Color(0xFF10B981)
        ),
        EnglishVocabWord(
            id = "color_yellow",
            world = VocabWorld.COLORS,
            englishWord = "Yellow",
            arabicWord = "أصفر",
            pronunciationHint = "يِيلُو",
            exampleSentence = "A bright yellow sun!",
            arabicSentence = "شمسٌ صفراء مشرقة!",
            accentColor = Color(0xFFEAB308)
        ),
        EnglishVocabWord(
            id = "color_orange",
            world = VocabWorld.COLORS,
            englishWord = "Orange",
            arabicWord = "برتقالي",
            pronunciationHint = "أُورِنْج",
            exampleSentence = "A juicy orange!",
            arabicSentence = "برتقالةٌ شهيّة!",
            accentColor = Color(0xFFF97316)
        ),
        EnglishVocabWord(
            id = "color_purple",
            world = VocabWorld.COLORS,
            englishWord = "Purple",
            arabicWord = "بنفسجي",
            pronunciationHint = "پِيرْپِل",
            exampleSentence = "Sweet purple grapes!",
            arabicSentence = "عنبٌ بنفسجي حلو!",
            accentColor = Color(0xFF8B5CF6)
        ),

        // 2) الأرقام — Numbers (10 كلمات: 1..10)
        EnglishVocabWord(
            id = "num_1",
            world = VocabWorld.NUMBERS,
            englishWord = "One",
            arabicWord = "واحد - 1",
            pronunciationHint = "وَن",
            exampleSentence = "I have one golden star!",
            arabicSentence = "لديَّ نجمةٌ ذهبية واحدة!",
            accentColor = Color(0xFFFF6B6B),
            numericValue = 1
        ),
        EnglishVocabWord(
            id = "num_2",
            world = VocabWorld.NUMBERS,
            englishWord = "Two",
            arabicWord = "اثنان - 2",
            pronunciationHint = "تُو",
            exampleSentence = "I see two little birds!",
            arabicSentence = "أرى طائرَين صغيرَين!",
            accentColor = Color(0xFF20C5B7),
            numericValue = 2
        ),
        EnglishVocabWord(
            id = "num_3",
            world = VocabWorld.NUMBERS,
            englishWord = "Three",
            arabicWord = "ثلاثة - 3",
            pronunciationHint = "ثْرِي",
            exampleSentence = "Three happy cats!",
            arabicSentence = "ثلاثُ قططٍ سعيدة!",
            accentColor = Color(0xFF5A40CC),
            numericValue = 3
        ),
        EnglishVocabWord(
            id = "num_4",
            world = VocabWorld.NUMBERS,
            englishWord = "Four",
            arabicWord = "أربعة - 4",
            pronunciationHint = "فُور",
            exampleSentence = "Four bright balls!",
            arabicSentence = "أربعُ كراتٍ لامعة!",
            accentColor = Color(0xFFF59E0B),
            numericValue = 4
        ),
        EnglishVocabWord(
            id = "num_5",
            world = VocabWorld.NUMBERS,
            englishWord = "Five",
            arabicWord = "خمسة - 5",
            pronunciationHint = "فَايْف",
            exampleSentence = "Give me a high five!",
            arabicSentence = "خمسُ نجومٍ رائعة!",
            accentColor = Color(0xFF38BDF8),
            numericValue = 5
        ),
        EnglishVocabWord(
            id = "num_6",
            world = VocabWorld.NUMBERS,
            englishWord = "Six",
            arabicWord = "ستة - 6",
            pronunciationHint = "سِيكْس",
            exampleSentence = "Six red apples!",
            arabicSentence = "ستُّ تفاحاتٍ حمراء!",
            accentColor = Color(0xFFEC4899),
            numericValue = 6
        ),
        EnglishVocabWord(
            id = "num_7",
            world = VocabWorld.NUMBERS,
            englishWord = "Seven",
            arabicWord = "سبعة - 7",
            pronunciationHint = "سِيفِن",
            exampleSentence = "Seven colors in the rainbow!",
            arabicSentence = "سبعةُ ألوانٍ في قوس قزح!",
            accentColor = Color(0xFF10B981),
            numericValue = 7
        ),
        EnglishVocabWord(
            id = "num_8",
            world = VocabWorld.NUMBERS,
            englishWord = "Eight",
            arabicWord = "ثمانية - 8",
            pronunciationHint = "إِيت",
            exampleSentence = "Eight busy bees!",
            arabicSentence = "ثماني نحلاتٍ نشيطة!",
            accentColor = Color(0xFF8B5CF6),
            numericValue = 8
        ),
        EnglishVocabWord(
            id = "num_9",
            world = VocabWorld.NUMBERS,
            englishWord = "Nine",
            arabicWord = "تسعة - 9",
            pronunciationHint = "نَايْن",
            exampleSentence = "Nine blue fish swim!",
            arabicSentence = "تسعُ سمكاتٍ زرقاء تسبح!",
            accentColor = Color(0xFFF97316),
            numericValue = 9
        ),
        EnglishVocabWord(
            id = "num_10",
            world = VocabWorld.NUMBERS,
            englishWord = "Ten",
            arabicWord = "عشرة - 10",
            pronunciationHint = "تِن",
            exampleSentence = "I can count to ten!",
            arabicSentence = "أستطيعُ العدَّ حتى العشرة!",
            accentColor = Color(0xFF2563EB),
            numericValue = 10
        ),

        // 3) الحيوانات — Animals (8 كلمات)
        EnglishVocabWord(
            id = "animal_cat",
            world = VocabWorld.ANIMALS,
            englishWord = "Cat",
            arabicWord = "قطة",
            pronunciationHint = "كَات",
            exampleSentence = "The cute cat sleeps!",
            arabicSentence = "القطةُ اللطيفة تنام!",
            accentColor = Color(0xFFF59E0B)
        ),
        EnglishVocabWord(
            id = "animal_dog",
            world = VocabWorld.ANIMALS,
            englishWord = "Dog",
            arabicWord = "كلب",
            pronunciationHint = "دُوگ",
            exampleSentence = "My happy dog runs!",
            arabicSentence = "كلبي السعيد يركض!",
            accentColor = Color(0xFFD97706)
        ),
        EnglishVocabWord(
            id = "animal_lion",
            world = VocabWorld.ANIMALS,
            englishWord = "Lion",
            arabicWord = "أسد",
            pronunciationHint = "لَايُون",
            exampleSentence = "A strong brave lion!",
            arabicSentence = "أسدٌ قوي وشجاع!",
            accentColor = Color(0xFFEA580C)
        ),
        EnglishVocabWord(
            id = "animal_bird",
            world = VocabWorld.ANIMALS,
            englishWord = "Bird",
            arabicWord = "طائر",
            pronunciationHint = "بِيرْد",
            exampleSentence = "The blue bird sings!",
            arabicSentence = "الطائرُ الأزرق يغرّد!",
            accentColor = Color(0xFF38BDF8)
        ),
        EnglishVocabWord(
            id = "animal_fish",
            world = VocabWorld.ANIMALS,
            englishWord = "Fish",
            arabicWord = "سمكة",
            pronunciationHint = "فِيش",
            exampleSentence = "A fast little fish!",
            arabicSentence = "سمكةٌ صغيرة سريعة!",
            accentColor = Color(0xFF20C5B7)
        ),
        EnglishVocabWord(
            id = "animal_duck",
            world = VocabWorld.ANIMALS,
            englishWord = "Duck",
            arabicWord = "بطة",
            pronunciationHint = "دَك",
            exampleSentence = "A yellow duck swims!",
            arabicSentence = "بطةٌ صفراء تسبح!",
            accentColor = Color(0xFFEAB308)
        ),
        EnglishVocabWord(
            id = "animal_rabbit",
            world = VocabWorld.ANIMALS,
            englishWord = "Rabbit",
            arabicWord = "أرنب",
            pronunciationHint = "رَابِت",
            exampleSentence = "The white rabbit jumps!",
            arabicSentence = "الأرنبُ الأبيض يقفز!",
            accentColor = Color(0xFFFF6B6B)
        ),
        EnglishVocabWord(
            id = "animal_bee",
            world = VocabWorld.ANIMALS,
            englishWord = "Bee",
            arabicWord = "نحلة",
            pronunciationHint = "بِي",
            exampleSentence = "A little yellow bee!",
            arabicSentence = "نحلةٌ صفراء صغيرة!",
            accentColor = Color(0xFFFACC15)
        ),

        // 4) البيت والمدرسة — Home & School (8 كلمات)
        EnglishVocabWord(
            id = "hs_book",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Book",
            arabicWord = "كتاب",
            pronunciationHint = "بُوك",
            exampleSentence = "It is a blue book!",
            arabicSentence = "إنّه كتابٌ أزرق!",
            accentColor = Color(0xFF3B82F6)
        ),
        EnglishVocabWord(
            id = "hs_pen",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Pen",
            arabicWord = "قلم",
            pronunciationHint = "پِن",
            exampleSentence = "I write with my pen!",
            arabicSentence = "أكتبُ بقلمي الجميل!",
            accentColor = Color(0xFF5A40CC)
        ),
        EnglishVocabWord(
            id = "hs_bag",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Bag",
            arabicWord = "حقيبة",
            pronunciationHint = "بَاگ",
            exampleSentence = "My school bag is ready!",
            arabicSentence = "حقيبتي المدرسية جاهزة!",
            accentColor = Color(0xFFFF6B6B)
        ),
        EnglishVocabWord(
            id = "hs_desk",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Desk",
            arabicWord = "مقعد دراسي",
            pronunciationHint = "دِيسْك",
            exampleSentence = "My clean school desk!",
            arabicSentence = "مقعدي الدراسي نظيف!",
            accentColor = Color(0xFFD97706)
        ),
        EnglishVocabWord(
            id = "hs_house",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "House",
            arabicWord = "بيت",
            pronunciationHint = "هَاوْس",
            exampleSentence = "A warm cozy house!",
            arabicSentence = "بيتٌ دافئ وجميل!",
            accentColor = Color(0xFF20C5B7)
        ),
        EnglishVocabWord(
            id = "hs_bed",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Bed",
            arabicWord = "سرير",
            pronunciationHint = "بِيد",
            exampleSentence = "My soft blue bed!",
            arabicSentence = "سريري الأزرق المريح!",
            accentColor = Color(0xFF8B5CF6)
        ),
        EnglishVocabWord(
            id = "hs_door",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Door",
            arabicWord = "باب",
            pronunciationHint = "دُور",
            exampleSentence = "Open the wooden door!",
            arabicSentence = "افتح الباب الخشبي!",
            accentColor = Color(0xFFB45309)
        ),
        EnglishVocabWord(
            id = "hs_cup",
            world = VocabWorld.HOME_SCHOOL,
            englishWord = "Cup",
            arabicWord = "كوب",
            pronunciationHint = "كَب",
            exampleSentence = "A warm cup of milk!",
            arabicSentence = "كوبٌ من الحليب الدافئ!",
            accentColor = Color(0xFF0EA5E9)
        )
    )

    fun wordsInWorld(world: VocabWorld): List<EnglishVocabWord> =
        allWords.filter { it.world == world }
}

/**
 * أيقونة فيكتور مرسومة بـ Canvas لكل عالم من العوالم الأربعة على شريط التبويبات.
 */
@Composable
fun VocabWorldTabIcon(
    world: VocabWorld,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (world) {
            VocabWorld.COLORS -> {
                // لوحة ألوان مصغّرة مع بقع ملوّنة
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFFD166))),
                    radius = w * 0.44f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                drawCircle(Color(0xFFEF4444), w * 0.11f, Offset(w * 0.36f, h * 0.38f))
                drawCircle(Color(0xFF2563EB), w * 0.11f, Offset(w * 0.62f, h * 0.36f))
                drawCircle(Color(0xFF10B981), w * 0.11f, Offset(w * 0.38f, h * 0.64f))
                drawCircle(Color(0xFF8B5CF6), w * 0.10f, Offset(w * 0.63f, h * 0.63f))
            }
            VocabWorld.NUMBERS -> {
                // مكعبان رقميان ملونان
                drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.10f, h * 0.24f), Size(w * 0.46f, h * 0.54f), CornerRadius(w * 0.14f))
                drawRoundRect(Color(0xFFFFD166), Offset(w * 0.44f, h * 0.16f), Size(w * 0.46f, h * 0.54f), CornerRadius(w * 0.14f))
                drawCircle(Color(0xFF21175B), w * 0.08f, Offset(w * 0.67f, h * 0.43f))
                drawCircle(Color.White, w * 0.07f, Offset(w * 0.32f, h * 0.52f))
            }
            VocabWorld.ANIMALS -> {
                // بصمة كفّ لطيفة للحيوانات
                drawOval(Color(0xFF20C5B7), Offset(w * 0.25f, h * 0.46f), Size(w * 0.50f, h * 0.38f))
                drawCircle(Color(0xFF5CEEE1), w * 0.11f, Offset(w * 0.25f, h * 0.34f))
                drawCircle(Color(0xFF5CEEE1), w * 0.11f, Offset(w * 0.50f, h * 0.24f))
                drawCircle(Color(0xFF5CEEE1), w * 0.11f, Offset(w * 0.75f, h * 0.34f))
            }
            VocabWorld.HOME_SCHOOL -> {
                // بيت صغير دافئ بسقف مثلث
                val roof = Path().apply {
                    moveTo(w * 0.12f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.48f)
                    close()
                }
                drawPath(roof, Color(0xFFFF6B6B))
                drawRoundRect(Color(0xFFFFD166), Offset(w * 0.22f, h * 0.46f), Size(w * 0.56f, h * 0.40f), CornerRadius(w * 0.08f))
                drawRoundRect(Color(0xFF3F2A9E), Offset(w * 0.41f, h * 0.60f), Size(w * 0.18f, h * 0.26f), CornerRadius(w * 0.05f))
            }
        }
    }
}

/**
 * رسومات فيكتور ملونة ومميزة بـ Jetpack Compose Canvas لكل كلمة من الـ 32 كلمة بدون أي إيموجي.
 */
@Composable
fun VocabWordCanvasIllustration(
    word: EnglishVocabWord,
    modifier: Modifier = Modifier,
    size: Dp = 90.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "رسم توضيحي لكلمة ${word.englishWord} (${word.arabicWord})" }
    ) {
        val w = this.size.width
        val h = this.size.height

        drawOval(
            color = Color(0xFF1C144A).copy(alpha = 0.12f),
            topLeft = Offset(w * 0.18f, h * 0.84f),
            size = Size(w * 0.64f, h * 0.10f)
        )

        when (word.world) {
            VocabWorld.COLORS -> drawColorSplashAndGem(w, h, word.accentColor)
            VocabWorld.NUMBERS -> drawNumberWithCountableItems(w, h, word.numericValue ?: 1, word.accentColor)
            VocabWorld.ANIMALS -> when (word.id) {
                "animal_cat" -> drawVocabCat(w, h)
                "animal_dog" -> drawVocabDog(w, h)
                "animal_lion" -> drawVocabLion(w, h)
                "animal_bird" -> drawVocabBird(w, h)
                "animal_fish" -> drawVocabFish(w, h)
                "animal_duck" -> drawVocabDuck(w, h)
                "animal_rabbit" -> drawVocabRabbit(w, h)
                "animal_bee" -> drawVocabBee(w, h)
                else -> drawVocabCat(w, h)
            }
            VocabWorld.HOME_SCHOOL -> when (word.id) {
                "hs_book" -> drawVocabBook(w, h)
                "hs_pen" -> drawVocabPen(w, h)
                "hs_bag" -> drawVocabBag(w, h)
                "hs_desk" -> drawVocabDesk(w, h)
                "hs_house" -> drawVocabHouse(w, h)
                "hs_bed" -> drawVocabBed(w, h)
                "hs_door" -> drawVocabDoor(w, h)
                "hs_cup" -> drawVocabCup(w, h)
                else -> drawVocabBook(w, h)
            }
        }
    }
}

private fun lightenColor(c: Color, amount: Float): Color = Color(
    red = (c.red + (1f - c.red) * amount).coerceIn(0f, 1f),
    green = (c.green + (1f - c.green) * amount).coerceIn(0f, 1f),
    blue = (c.blue + (1f - c.blue) * amount).coerceIn(0f, 1f),
    alpha = 1f
)

private fun darkenColor(c: Color, factor: Float): Color = Color(
    red = (c.red * factor).coerceIn(0f, 1f),
    green = (c.green * factor).coerceIn(0f, 1f),
    blue = (c.blue * factor).coerceIn(0f, 1f),
    alpha = 1f
)

private fun DrawScope.drawColorSplashAndGem(w: Float, h: Float, baseColor: Color) {
    val light = lightenColor(baseColor, 0.42f)
    val dark = darkenColor(baseColor, 0.72f)
    val c = Offset(w * 0.44f, h * 0.54f)

    // بقعة طلاء لامعة بقطرات محيطة
    drawCircle(
        brush = Brush.radialGradient(listOf(light, baseColor, dark), center = Offset(w * 0.36f, h * 0.46f), radius = w * 0.36f),
        radius = w * 0.27f,
        center = c
    )
    drawCircle(baseColor, w * 0.085f, Offset(w * 0.21f, h * 0.36f))
    drawCircle(light, w * 0.06f, Offset(w * 0.19f, h * 0.67f))
    drawCircle(baseColor, w * 0.07f, Offset(w * 0.64f, h * 0.72f))
    drawOval(Color.White.copy(alpha = 0.48f), Offset(w * 0.28f, h * 0.38f), Size(w * 0.14f, h * 0.10f))

    // جوهرة ملوّنة لامعة في الزاوية السفلية
    val gem = Path().apply {
        moveTo(w * 0.74f, h * 0.56f)
        lineTo(w * 0.87f, h * 0.66f)
        lineTo(w * 0.74f, h * 0.82f)
        lineTo(w * 0.61f, h * 0.66f)
        close()
    }
    drawPath(gem, brush = Brush.verticalGradient(listOf(light, baseColor, dark)))
    drawPath(gem, color = Color.White.copy(alpha = 0.8f), style = Stroke(w * 0.02f, join = StrokeJoin.Round))

    // فرشاة تلوين مائلة مغموسة بنفس اللون
    rotate(degrees = 35f, pivot = Offset(w * 0.66f, h * 0.34f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))),
            topLeft = Offset(w * 0.61f, h * 0.08f),
            size = Size(w * 0.10f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
        drawRect(Color(0xFFCBD5E1), Offset(w * 0.60f, h * 0.37f), Size(w * 0.12f, h * 0.065f))
        val tip = Path().apply {
            moveTo(w * 0.60f, h * 0.43f)
            lineTo(w * 0.72f, h * 0.43f)
            cubicTo(w * 0.74f, h * 0.56f, w * 0.67f, h * 0.62f, w * 0.65f, h * 0.64f)
            cubicTo(w * 0.60f, h * 0.58f, w * 0.58f, h * 0.52f, w * 0.60f, h * 0.43f)
            close()
        }
        drawPath(tip, color = baseColor)
    }
}

private fun DrawScope.drawNumberWithCountableItems(
    w: Float,
    h: Float,
    number: Int,
    accent: Color
) {
    // شارة الرقم الكبير الملوّن على اليسار
    val badgeCenter = Offset(w * 0.30f, h * 0.48f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(lightenColor(accent, 0.32f), accent, darkenColor(accent, 0.72f)),
            center = Offset(badgeCenter.x - w * 0.06f, badgeCenter.y - h * 0.06f),
            radius = w * 0.32f
        ),
        radius = w * 0.24f,
        center = badgeCenter
    )
    drawCircle(Color.White.copy(alpha = 0.72f), w * 0.24f, badgeCenter, style = Stroke(w * 0.025f))

    val paint = Paint().apply {
        isAntiAlias = true
        color = Color.White.toArgb()
        textSize = if (number >= 10) w * 0.24f else w * 0.29f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText(
        number.toString(),
        badgeCenter.x,
        badgeCenter.y - (paint.descent() + paint.ascent()) * 0.5f,
        paint
    )

    // رسم عدد مطابق تماماً (1..10) من النجوم/الكرات الملوّنة على اليمين ليعدّها الطفل بصرياً
    val itemColors = listOf(Color(0xFFFFD166), Color(0xFF20C5B7), Color(0xFFFF6B6B), Color(0xFF38BDF8), Color(0xFFA78BFA))
    val cols = when {
        number <= 2 -> 1
        number <= 6 -> 2
        else -> 2
    }
    val rows = (number + cols - 1) / cols
    val areaLeft = w * 0.59f
    val areaRight = w * 0.93f
    val areaTop = h * 0.16f
    val areaBottom = h * 0.82f
    val cellW = (areaRight - areaLeft) / cols.coerceAtLeast(1)
    val cellH = (areaBottom - areaTop) / rows.coerceAtLeast(1)
    val itemR = (minOf(cellW, cellH) * 0.36f).coerceIn(w * 0.052f, w * 0.105f)

    for (i in 0 until number) {
        val r = i / cols
        val c = i % cols
        val cx = areaLeft + cellW * (c + 0.5f)
        val cy = areaTop + cellH * (r + 0.5f)
        val col = itemColors[i % itemColors.size]
        if (number % 2 == 1) {
            drawEnglishFivePointStar(Offset(cx, cy), itemR * 1.15f, col)
        } else {
            drawCircle(
                brush = Brush.radialGradient(listOf(lightenColor(col, 0.45f), col), center = Offset(cx - itemR * 0.3f, cy - itemR * 0.3f), radius = itemR * 1.3f),
                radius = itemR,
                center = Offset(cx, cy)
            )
            drawCircle(Color.White.copy(alpha = 0.65f), itemR * 0.28f, Offset(cx - itemR * 0.3f, cy - itemR * 0.3f))
        }
    }
}

private fun DrawScope.drawVocabCat(w: Float, h: Float) {
    val lEar = Path().apply { moveTo(w * 0.24f, h * 0.44f); lineTo(w * 0.22f, h * 0.16f); lineTo(w * 0.44f, h * 0.30f); close() }
    val rEar = Path().apply { moveTo(w * 0.76f, h * 0.44f); lineTo(w * 0.78f, h * 0.16f); lineTo(w * 0.56f, h * 0.30f); close() }
    drawPath(lEar, Color(0xFFF59E0B)); drawPath(rEar, Color(0xFFF59E0B))
    drawOval(Brush.radialGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))), Offset(w * 0.18f, h * 0.26f), Size(w * 0.64f, h * 0.56f))
    drawCircle(Color(0xFF1E1B4B), w * 0.052f, Offset(w * 0.38f, h * 0.50f))
    drawCircle(Color(0xFF1E1B4B), w * 0.052f, Offset(w * 0.62f, h * 0.50f))
    drawCircle(Color.White, w * 0.018f, Offset(w * 0.365f, h * 0.485f))
    drawCircle(Color.White, w * 0.018f, Offset(w * 0.605f, h * 0.485f))
    drawOval(Color(0xFFF43F5E), Offset(w * 0.46f, h * 0.58f), Size(w * 0.08f, h * 0.055f))
    drawLine(Color(0xFF92400E), Offset(w * 0.14f, h * 0.56f), Offset(w * 0.30f, h * 0.59f), w * 0.02f, StrokeCap.Round)
    drawLine(Color(0xFF92400E), Offset(w * 0.86f, h * 0.56f), Offset(w * 0.70f, h * 0.59f), w * 0.02f, StrokeCap.Round)
}

private fun DrawScope.drawVocabDog(w: Float, h: Float) {
    drawOval(Color(0xFF78350F), Offset(w * 0.11f, h * 0.28f), Size(w * 0.22f, h * 0.40f))
    drawOval(Color(0xFF78350F), Offset(w * 0.67f, h * 0.28f), Size(w * 0.22f, h * 0.40f))
    drawOval(Brush.radialGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706))), Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.58f))
    drawOval(Color(0xFFFFFBEB), Offset(w * 0.34f, h * 0.50f), Size(w * 0.32f, h * 0.24f))
    drawCircle(Color(0xFF1E1B4B), w * 0.05f, Offset(w * 0.39f, h * 0.43f))
    drawCircle(Color(0xFF1E1B4B), w * 0.05f, Offset(w * 0.61f, h * 0.43f))
    drawOval(Color(0xFF1E1B4B), Offset(w * 0.44f, h * 0.53f), Size(w * 0.12f, h * 0.08f))
    drawOval(Color(0xFFFF6B6B), Offset(w * 0.46f, h * 0.66f), Size(w * 0.08f, h * 0.10f))
}

private fun DrawScope.drawVocabLion(w: Float, h: Float) {
    val c = Offset(w * 0.50f, h * 0.49f)
    for (i in 0 until 12) {
        val a = (i * 30.0) * (PI / 180.0)
        drawCircle(Color(0xFFD97706), w * 0.10f, Offset(c.x + cos(a).toFloat() * w * 0.27f, c.y + sin(a).toFloat() * h * 0.27f))
    }
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))), w * 0.24f, c)
    drawCircle(Color(0xFF1E1B4B), w * 0.042f, Offset(w * 0.41f, h * 0.46f))
    drawCircle(Color(0xFF1E1B4B), w * 0.042f, Offset(w * 0.59f, h * 0.46f))
    drawOval(Color(0xFF92400E), Offset(w * 0.45f, h * 0.53f), Size(w * 0.10f, h * 0.07f))
}

private fun DrawScope.drawVocabBird(w: Float, h: Float) {
    // ذيل وجناح طائر أزرق سعيد
    val tail = Path().apply { moveTo(w * 0.26f, h * 0.56f); lineTo(w * 0.10f, h * 0.44f); lineTo(w * 0.14f, h * 0.64f); close() }
    drawPath(tail, Color(0xFF0284C7))
    drawOval(Brush.radialGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9), Color(0xFF0369A1))), Offset(w * 0.22f, h * 0.34f), Size(w * 0.54f, h * 0.44f))
    // بطن كريمي وجناح
    drawOval(Color(0xFFE0F2FE), Offset(w * 0.36f, h * 0.54f), Size(w * 0.32f, h * 0.22f))
    drawOval(Color(0xFF0284C7), Offset(w * 0.30f, h * 0.46f), Size(w * 0.26f, h * 0.16f))
    // منقار أصفر وعين
    val beak = Path().apply { moveTo(w * 0.73f, h * 0.44f); lineTo(w * 0.89f, h * 0.50f); lineTo(w * 0.73f, h * 0.56f); close() }
    drawPath(beak, Color(0xFFF59E0B))
    drawCircle(Color.White, w * 0.06f, Offset(w * 0.62f, h * 0.46f))
    drawCircle(Color(0xFF0F172A), w * 0.032f, Offset(w * 0.63f, h * 0.46f))
}

private fun DrawScope.drawVocabFish(w: Float, h: Float) {
    val tail = Path().apply { moveTo(w * 0.66f, h * 0.52f); lineTo(w * 0.88f, h * 0.32f); lineTo(w * 0.84f, h * 0.52f); lineTo(w * 0.88f, h * 0.72f); close() }
    drawPath(tail, Color(0xFFFFD166))
    drawOval(Brush.radialGradient(listOf(Color(0xFF5CEEE1), Color(0xFF20C5B7), Color(0xFF0E7490))), Offset(w * 0.16f, h * 0.30f), Size(w * 0.56f, h * 0.44f))
    drawLine(Color(0xFFFF6B6B), Offset(w * 0.48f, h * 0.33f), Offset(w * 0.48f, h * 0.71f), w * 0.045f, StrokeCap.Round)
    drawCircle(Color.White, w * 0.062f, Offset(w * 0.31f, h * 0.48f))
    drawCircle(Color(0xFF0F172A), w * 0.034f, Offset(w * 0.30f, h * 0.48f))
}

private fun DrawScope.drawVocabDuck(w: Float, h: Float) {
    // جسم البطة الصفراء
    drawOval(Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFEAB308))), Offset(w * 0.18f, h * 0.46f), Size(w * 0.60f, h * 0.36f))
    // رأس البطة
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFACC15))), w * 0.19f, Offset(w * 0.60f, h * 0.35f))
    // منقار برتقالي
    drawOval(Color(0xFFF97316), Offset(w * 0.72f, h * 0.33f), Size(w * 0.17f, h * 0.10f))
    // جناح وعين
    drawOval(Color(0xFFEAB308), Offset(w * 0.32f, h * 0.55f), Size(w * 0.26f, h * 0.15f))
    drawCircle(Color(0xFF0F172A), w * 0.036f, Offset(w * 0.63f, h * 0.32f))
    drawCircle(Color.White, w * 0.014f, Offset(w * 0.62f, h * 0.31f))
}

private fun DrawScope.drawVocabRabbit(w: Float, h: Float) {
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.28f, h * 0.10f), Size(w * 0.16f, h * 0.42f))
    drawOval(Color(0xFFF8FAFC), Offset(w * 0.56f, h * 0.10f), Size(w * 0.16f, h * 0.42f))
    drawOval(Color(0xFFFDA4AF), Offset(w * 0.32f, h * 0.16f), Size(w * 0.08f, h * 0.30f))
    drawOval(Color(0xFFFDA4AF), Offset(w * 0.60f, h * 0.16f), Size(w * 0.08f, h * 0.30f))
    drawOval(Brush.radialGradient(listOf(Color.White, Color(0xFFE2E8F0))), Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, h * 0.46f))
    drawOval(Color(0xFFCBD5E1), Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, h * 0.46f), style = Stroke(w * 0.02f))
    drawCircle(Color(0xFF1E1B4B), w * 0.044f, Offset(w * 0.40f, h * 0.56f))
    drawCircle(Color(0xFF1E1B4B), w * 0.044f, Offset(w * 0.60f, h * 0.56f))
    drawOval(Color(0xFFF43F5E), Offset(w * 0.46f, h * 0.64f), Size(w * 0.08f, h * 0.055f))
}

private fun DrawScope.drawVocabBee(w: Float, h: Float) {
    // جناحان شفافان لامعان
    drawOval(Color(0xFFE0F2FE).copy(alpha = 0.90f), Offset(w * 0.30f, h * 0.18f), Size(w * 0.24f, h * 0.30f))
    drawOval(Color(0xFFBAE6FD).copy(alpha = 0.85f), Offset(w * 0.48f, h * 0.20f), Size(w * 0.24f, h * 0.28f))
    // جسم النحلة الأصفر المخطّط بالأسود
    drawOval(Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFFACC15))), Offset(w * 0.20f, h * 0.38f), Size(w * 0.60f, h * 0.40f))
    drawLine(Color(0xFF1E293B), Offset(w * 0.40f, h * 0.40f), Offset(w * 0.40f, h * 0.76f), w * 0.065f, StrokeCap.Round)
    drawLine(Color(0xFF1E293B), Offset(w * 0.56f, h * 0.40f), Offset(w * 0.56f, h * 0.76f), w * 0.065f, StrokeCap.Round)
    // عين وقرن استشعار
    drawCircle(Color(0xFF0F172A), w * 0.036f, Offset(w * 0.69f, h * 0.52f))
    drawLine(Color(0xFF1E293B), Offset(w * 0.72f, h * 0.42f), Offset(w * 0.80f, h * 0.30f), w * 0.025f, StrokeCap.Round)
    drawCircle(Color(0xFFFF6B6B), w * 0.03f, Offset(w * 0.81f, h * 0.29f))
}

private fun DrawScope.drawVocabBook(w: Float, h: Float) {
    // كتاب مفتوح أو بغلاف أزرق أنيق مع شريط ذهبي
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
        topLeft = Offset(w * 0.20f, h * 0.16f),
        size = Size(w * 0.58f, h * 0.66f),
        cornerRadius = CornerRadius(w * 0.08f)
    )
    drawRect(Color(0xFF1E3A8A), Offset(w * 0.20f, h * 0.16f), Size(w * 0.11f, h * 0.66f))
    // صفحات بيضاء على الحافة
    drawRoundRect(Color(0xFFFFFBEB), Offset(w * 0.24f, h * 0.74f), Size(w * 0.54f, h * 0.08f), CornerRadius(w * 0.03f))
    // شارة نجمة ذهبية على الغلاف
    drawEnglishFivePointStar(Offset(w * 0.54f, h * 0.44f), w * 0.12f, Color(0xFFFFD166))
}

private fun DrawScope.drawVocabPen(w: Float, h: Float) {
    rotate(degrees = -36f, pivot = Offset(w * 0.50f, h * 0.50f)) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF3F2A9E), Color(0xFF8B7CF6), Color(0xFF3F2A9E))),
            topLeft = Offset(w * 0.40f, h * 0.16f),
            size = Size(w * 0.20f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawRect(Color(0xFFFFD166), Offset(w * 0.40f, h * 0.34f), Size(w * 0.20f, h * 0.055f))
        val nib = Path().apply { moveTo(w * 0.40f, h * 0.70f); lineTo(w * 0.60f, h * 0.70f); lineTo(w * 0.50f, h * 0.88f); close() }
        drawPath(nib, brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFF59E0B))))
    }
}

private fun DrawScope.drawVocabBag(w: Float, h: Float) {
    // مقبض الحقيبة المدرسية
    drawArc(
        color = Color(0xFF3F2A9E),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.36f, h * 0.12f),
        size = Size(w * 0.28f, h * 0.22f),
        style = Stroke(w * 0.055f, cap = StrokeCap.Round)
    )
    // جسم الحقيبة
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFF8585), Color(0xFFFF6B6B), Color(0xFFE11D48))),
        topLeft = Offset(w * 0.20f, h * 0.22f),
        size = Size(w * 0.60f, h * 0.60f),
        cornerRadius = CornerRadius(w * 0.14f)
    )
    // الجيب الأمامي
    drawRoundRect(
        color = Color(0xFFFFD166),
        topLeft = Offset(w * 0.30f, h * 0.52f),
        size = Size(w * 0.40f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.08f)
    )
    drawLine(Color(0xFF78350F), Offset(w * 0.34f, h * 0.57f), Offset(w * 0.66f, h * 0.57f), w * 0.025f, StrokeCap.Round)
}

private fun DrawScope.drawVocabDesk(w: Float, h: Float) {
    // أرجل المقعد الدراسي
    drawLine(Color(0xFF475569), Offset(w * 0.22f, h * 0.42f), Offset(w * 0.22f, h * 0.82f), w * 0.055f, StrokeCap.Round)
    drawLine(Color(0xFF475569), Offset(w * 0.78f, h * 0.42f), Offset(w * 0.78f, h * 0.82f), w * 0.055f, StrokeCap.Round)
    // سطح المكتب الخشبي
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
        topLeft = Offset(w * 0.12f, h * 0.34f),
        size = Size(w * 0.76f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.04f)
    )
    // درج أسفل السطح
    drawRoundRect(Color(0xFFB45309), Offset(w * 0.24f, h * 0.47f), Size(w * 0.52f, h * 0.14f), CornerRadius(w * 0.03f))
    drawCircle(Color(0xFFFFFBEB), w * 0.028f, Offset(w * 0.50f, h * 0.54f))
    // كتاب صغير فوق المقعد
    drawRoundRect(Color(0xFF20C5B7), Offset(w * 0.32f, h * 0.26f), Size(w * 0.26f, h * 0.08f), CornerRadius(w * 0.02f))
}

private fun DrawScope.drawVocabHouse(w: Float, h: Float) {
    // مدخنة
    drawRoundRect(Color(0xFFB45309), Offset(w * 0.64f, h * 0.16f), Size(w * 0.12f, h * 0.22f), CornerRadius(w * 0.02f))
    // جدران البيت
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFDE68A))),
        topLeft = Offset(w * 0.20f, h * 0.42f),
        size = Size(w * 0.60f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.05f)
    )
    // سقف مثلث دافئ
    val roof = Path().apply { moveTo(w * 0.12f, h * 0.46f); lineTo(w * 0.50f, h * 0.14f); lineTo(w * 0.88f, h * 0.46f); close() }
    drawPath(roof, brush = Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFE11D48))))
    // باب ونافذة
    drawRoundRect(Color(0xFF92400E), Offset(w * 0.30f, h * 0.58f), Size(w * 0.18f, h * 0.26f), CornerRadius(w * 0.04f))
    drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.54f, h * 0.54f), Size(w * 0.18f, h * 0.16f), CornerRadius(w * 0.03f))
}

private fun DrawScope.drawVocabBed(w: Float, h: Float) {
    // لوح الرأس والقدمين
    drawRoundRect(Color(0xFF92400E), Offset(w * 0.14f, h * 0.34f), Size(w * 0.09f, h * 0.48f), CornerRadius(w * 0.03f))
    drawRoundRect(Color(0xFF92400E), Offset(w * 0.77f, h * 0.50f), Size(w * 0.09f, h * 0.32f), CornerRadius(w * 0.03f))
    // وسادة ناعمة
    drawRoundRect(Color.White, Offset(w * 0.23f, h * 0.44f), Size(w * 0.19f, h * 0.14f), CornerRadius(w * 0.06f))
    // لحاف بنفسجي-فيروزي
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF8B5CF6), Color(0xFF5A40CC))),
        topLeft = Offset(w * 0.23f, h * 0.54f),
        size = Size(w * 0.56f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.06f)
    )
    drawRect(Color(0xFFB45309), Offset(w * 0.14f, h * 0.70f), Size(w * 0.72f, h * 0.08f))
}

private fun DrawScope.drawVocabDoor(w: Float, h: Float) {
    // إطار الباب
    drawRoundRect(Color(0xFF78350F), Offset(w * 0.26f, h * 0.14f), Size(w * 0.48f, h * 0.70f), CornerRadius(w * 0.05f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFFB45309))),
        topLeft = Offset(w * 0.30f, h * 0.18f),
        size = Size(w * 0.40f, h * 0.64f),
        cornerRadius = CornerRadius(w * 0.03f)
    )
    // لوحتان مزخرفتان ومقبض ذهبي
    drawRoundRect(Color(0xFF92400E).copy(alpha = 0.45f), Offset(w * 0.36f, h * 0.25f), Size(w * 0.28f, h * 0.20f), CornerRadius(w * 0.02f), style = Stroke(w * 0.02f))
    drawRoundRect(Color(0xFF92400E).copy(alpha = 0.45f), Offset(w * 0.36f, h * 0.52f), Size(w * 0.28f, h * 0.22f), CornerRadius(w * 0.02f), style = Stroke(w * 0.02f))
    drawCircle(Color(0xFFFFD166), w * 0.042f, Offset(w * 0.62f, h * 0.50f))
}

private fun DrawScope.drawVocabCup(w: Float, h: Float) {
    // بخار دافئ لطيف فوق الكوب
    val steam1 = Path().apply { moveTo(w * 0.40f, h * 0.32f); quadraticTo(w * 0.36f, h * 0.24f, w * 0.42f, h * 0.17f) }
    val steam2 = Path().apply { moveTo(w * 0.54f, h * 0.32f); quadraticTo(w * 0.50f, h * 0.24f, w * 0.56f, h * 0.17f) }
    drawPath(steam1, Color(0xFF93C5FD), style = Stroke(w * 0.026f, cap = StrokeCap.Round))
    drawPath(steam2, Color(0xFF93C5FD), style = Stroke(w * 0.026f, cap = StrokeCap.Round))
    // مقبض الكوب
    drawArc(
        color = Color(0xFF0284C7),
        startAngle = -75f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.60f, h * 0.44f),
        size = Size(w * 0.22f, h * 0.24f),
        style = Stroke(w * 0.06f, cap = StrokeCap.Round)
    )
    // جسم الكوب السماوي
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
        topLeft = Offset(w * 0.24f, h * 0.38f),
        size = Size(w * 0.46f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.10f)
    )
    drawEnglishFivePointStar(Offset(w * 0.47f, h * 0.59f), w * 0.095f, Color(0xFFFFD166))
}
