package com.example.reading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// 3. لعبة "توصيل الكلمة بالرسم" (Line Matching)
// ─────────────────────────────────────────────────────────────────────────────

private data class WordMatchPair(
    val id: String,
    val word: String,
    val spokenWord: String,
    val vocabArtId: String,
    val accentColor: Color,
    val shadowColor: Color
)

private data class WrongMatchLine(
    val start: Offset,
    val end: Offset
)

private val lineMatchingWordBank: List<WordMatchPair> = listOf(
    WordMatchPair("lion", "أَسَد", "أَسَد", "lion", ReadingColors.CoralOrange, ReadingColors.CoralShadow),
    WordMatchPair("duck", "بَطَّة", "بَطَّة", "duck", ReadingColors.SunYellow, ReadingColors.SunShadow),
    WordMatchPair("apple", "تُفَّاحَة", "تُفَّاحَة", "apple", ReadingColors.CandyPink, ReadingColors.CandyShadow),
    WordMatchPair("carrot", "جَزَر", "جَزَر", "carrot", ReadingColors.CoralOrange, ReadingColors.CoralShadow),
    WordMatchPair("rooster", "دِيك", "دِيك", "rooster", ReadingColors.BerryPurple, ReadingColors.BerryShadow),
    WordMatchPair("giraffe", "زَرَافَة", "زَرَافَة", "giraffe", ReadingColors.SunYellow, ReadingColors.SunShadow),
    WordMatchPair("car", "سَيَّارَة", "سَيَّارَة", "car", ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
    WordMatchPair("ship", "سَفِينَة", "سَفِينَة", "ship", ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
    WordMatchPair("plane", "طَائِرَة", "طَائِرَة", "plane", ReadingColors.BerryPurple, ReadingColors.BerryShadow),
    WordMatchPair("bird", "عُصْفُور", "عُصْفُور", "bird", ReadingColors.SkyBlue, ReadingColors.SkyBlueShadow),
    WordMatchPair("elephant", "فِيل", "فِيل", "elephant", ReadingColors.BerryPurple, ReadingColors.BerryShadow),
    WordMatchPair("cat", "قِطَّة", "قِطَّة", "cat", ReadingColors.CoralOrange, ReadingColors.CoralShadow),
    WordMatchPair("train", "قِطَار", "قِطَار", "train", ReadingColors.MeadowGreen, ReadingColors.MeadowShadow),
    WordMatchPair("banana", "مَوْز", "مَوْز", "banana", ReadingColors.SunYellow, ReadingColors.SunShadow),
    WordMatchPair("owl", "بُومَة", "بُومَة", "owl", ReadingColors.BerryPurple, ReadingColors.BerryShadow),
    WordMatchPair("orange", "بُرْتُقَال", "بُرْتُقَال", "orange", ReadingColors.CoralOrange, ReadingColors.CoralShadow),
    WordMatchPair("rabbit", "أَرْنَب", "أَرْنَب", "rabbit", ReadingColors.CandyPink, ReadingColors.CandyShadow),
    WordMatchPair("tomato", "طَمَاطِم", "طَمَاطِم", "tomato", ReadingColors.CandyPink, ReadingColors.CandyShadow),
    WordMatchPair("bicycle", "دَرَّاجَة", "دَرَّاجَة", "bicycle", ReadingColors.MeadowGreen, ReadingColors.MeadowShadow),
    WordMatchPair("parrot", "بَبَّغَاء", "بَبَّغَاء", "parrot", ReadingColors.MeadowGreen, ReadingColors.MeadowShadow)
)

private fun buildMatchingPairsForLesson(lesson: ReadingLesson, roundIndex: Int): List<WordMatchPair> {
    val primaryLetter = extractPrimaryArabicLetter(lesson.letter)
    val matchingLetter = lineMatchingWordBank.filter { pair ->
        pair.word.contains(primaryLetter) || extractPrimaryArabicLetter(pair.word) == primaryLetter
    }
    val others = lineMatchingWordBank.filter { it !in matchingLetter }
    val orderedPool = (matchingLetter + others)
    val offset = (roundIndex * 4) % orderedPool.size
    val picked = mutableListOf<WordMatchPair>()
    for (i in 0 until 4) {
        picked.add(orderedPool[(offset + i) % orderedPool.size])
    }
    return picked
}

@Composable
fun WordPictureLineMatchingTab(
    lesson: ReadingLesson,
    isSpeaking: Boolean,
    engine: ReadingAudioAndProgressEngine,
    onMatchingWon: (String) -> Unit
) {
    var roundIndex by remember(lesson.id) { mutableIntStateOf(0) }
    val pairs = remember(lesson.id, roundIndex) { buildMatchingPairsForLesson(lesson, roundIndex) }
    val shuffledArtOrder = remember(lesson.id, roundIndex) {
        val list = pairs.toMutableList()
        if (list.size >= 4) {
            // خلط مضمون بحيث لا يتقابل أي عنصر مع نفسه على نفس السطر
            listOf(list[2], list[0], list[3], list[1])
        } else {
            list.reversed()
        }
    }

    val matchedIds = remember(lesson.id, roundIndex) { mutableStateMapOf<String, Boolean>() }
    var selectedWordId by remember(lesson.id, roundIndex) { mutableStateOf<String?>(null) }

    // إحداثيات مراكز النقاط نسبةً إلى حاوية التوصيل
    var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val wordAnchors = remember(lesson.id, roundIndex) { mutableStateMapOf<String, Offset>() }
    val artAnchors = remember(lesson.id, roundIndex) { mutableStateMapOf<String, Offset>() }
    val wordRects = remember(lesson.id, roundIndex) { mutableStateMapOf<String, Pair<Offset, Offset>>() }
    val artRects = remember(lesson.id, roundIndex) { mutableStateMapOf<String, Pair<Offset, Offset>>() }

    var draggingFromWordId by remember(lesson.id, roundIndex) { mutableStateOf<String?>(null) }
    var draggingFromArtId by remember(lesson.id, roundIndex) { mutableStateOf<String?>(null) }
    var activeDragEnd by remember(lesson.id, roundIndex) { mutableStateOf<Offset?>(null) }

    var wrongLine by remember(lesson.id, roundIndex) { mutableStateOf<WrongMatchLine?>(null) }
    val wrongShake = remember { Animatable(0f) }
    val wrongAlpha = remember { Animatable(0f) }

    var successBurstCenter by remember(lesson.id, roundIndex) { mutableStateOf<Offset?>(null) }
    val successBurstAnim = remember { Animatable(0f) }

    var statusBanner by remember(lesson.id, roundIndex) {
        mutableStateOf("اسحب خطاً ملوناً من الكلمة إلى رسمتها الصحيحة!")
    }

    val scope = rememberCoroutineScope()
    val infinite = rememberInfiniteTransition(label = "line_match_glow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "match_glow_pulse"
    )

    fun evaluateAttempt(wordId: String, artId: String) {
        if (matchedIds[wordId] == true) return
        val wordPair = pairs.firstOrNull { it.id == wordId } ?: return
        val startPt = wordAnchors[wordId]
        val endPt = artAnchors[artId]

        if (wordId == artId) {
            matchedIds[wordId] = true
            selectedWordId = null
            statusBanner = "رائع! وصلت كلمة (${wordPair.word}) بالرسم الصحيح"
            engine.playSuccessChime()
            engine.speak(wordPair.spokenWord)
            if (startPt != null && endPt != null) {
                successBurstCenter = Offset((startPt.x + endPt.x) / 2f, (startPt.y + endPt.y) / 2f)
                scope.launch {
                    successBurstAnim.snapTo(0f)
                    successBurstAnim.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
                }
            }
            if (matchedIds.size >= pairs.size) {
                scope.launch {
                    delay(750L)
                    onMatchingWon(pairs.first().word)
                }
            }
        } else {
            selectedWordId = null
            statusBanner = "حاول مجدداً! انظر جيداً إلى الكلمة والرسم"
            engine.playGentleTryAgain()
            if (startPt != null && endPt != null) {
                wrongLine = WrongMatchLine(startPt, endPt)
                scope.launch {
                    wrongAlpha.snapTo(1f)
                    wrongShake.snapTo(0f)
                    repeat(3) {
                        wrongShake.animateTo(14f, tween(55))
                        wrongShake.animateTo(-14f, tween(55))
                    }
                    wrongShake.animateTo(0f, tween(60))
                    wrongAlpha.animateTo(0f, tween(340))
                    wrongLine = null
                }
            }
        }
    }

    fun findWordAt(point: Offset): String? {
        return wordRects.entries.firstOrNull { (_, bounds) ->
            point.x in (bounds.first.x - 18f)..(bounds.second.x + 28f) &&
                point.y in (bounds.first.y - 14f)..(bounds.second.y + 14f)
        }?.key
    }

    fun findArtAt(point: Offset): String? {
        return artRects.entries.firstOrNull { (_, bounds) ->
            point.x in (bounds.first.x - 28f)..(bounds.second.x + 18f) &&
                point.y in (bounds.first.y - 14f)..(bounds.second.y + 14f)
        }?.key
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // بطاقة توجيه فصيح
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, Color(0xFFBAE6FD)),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReadingMascotCanvas(
                    modifier = Modifier.size(56.dp),
                    isSpeaking = isSpeaking,
                    isCelebrating = matchedIds.size >= pairs.size,
                    onTap = {
                        engine.playTapPop()
                        engine.speak("وصل الكلمة بالرسم الصحيح")
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "لعبة توصيل الكلمة بالرسم",
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        color = ReadingColors.InkDark
                    )
                    Text(
                        text = statusBanner,
                        fontFamily = ReadingTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = ReadingColors.InkSoft
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (matchedIds.size >= pairs.size) ReadingColors.MeadowGreen else Color(0xFFEFF6FF),
                    border = BorderStroke(
                        1.5.dp,
                        if (matchedIds.size >= pairs.size) ReadingColors.MeadowShadow else ReadingColors.SkyBlue
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayfulStarIcon(filled = matchedIds.size >= pairs.size, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${matchedIds.size}/${pairs.size}",
                            fontFamily = ReadingTajawalFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = if (matchedIds.size >= pairs.size) Color.White else ReadingColors.SkyBlueShadow
                        )
                    }
                }
            }
        }

        // لوحة التوصيل التفاعلية (عمودان متقابلان + سحب خط ملون ناعم)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(2.5.dp, Color(0xFFE0F2FE)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("word_line_matching_board")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords: LayoutCoordinates ->
                        val bounds = coords.boundsInRoot()
                        boardOriginInRoot = Offset(bounds.left, bounds.top)
                    }
                    .pointerInput(lesson.id, roundIndex, pairs) {
                        detectDragGestures(
                            onDragStart = { startPos ->
                                val wId = findWordAt(startPos)
                                val aId = findArtAt(startPos)
                                if (wId != null && matchedIds[wId] != true) {
                                    draggingFromWordId = wId
                                    draggingFromArtId = null
                                    activeDragEnd = startPos
                                    engine.playTapPop()
                                } else if (aId != null && matchedIds[aId] != true) {
                                    draggingFromArtId = aId
                                    draggingFromWordId = null
                                    activeDragEnd = startPos
                                    engine.playTapPop()
                                }
                            },
                            onDrag = { change, _ ->
                                if (draggingFromWordId != null || draggingFromArtId != null) {
                                    change.consume()
                                    activeDragEnd = change.position
                                }
                            },
                            onDragEnd = {
                                val dropPos = activeDragEnd
                                val wId = draggingFromWordId
                                val aId = draggingFromArtId
                                draggingFromWordId = null
                                draggingFromArtId = null
                                activeDragEnd = null

                                if (dropPos != null) {
                                    if (wId != null) {
                                        val targetArt = findArtAt(dropPos)
                                        if (targetArt != null) {
                                            evaluateAttempt(wId, targetArt)
                                        }
                                    } else if (aId != null) {
                                        val targetWord = findWordAt(dropPos)
                                        if (targetWord != null) {
                                            evaluateAttempt(targetWord, aId)
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                draggingFromWordId = null
                                draggingFromArtId = null
                                activeDragEnd = null
                            }
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                // العمودان المتقابلان (الكلمات العربية في اليمين والرسومات في اليسار في RTL)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // عمود الكلمات المشكّلة
                    Column(
                        modifier = Modifier.weight(0.42f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pairs.forEach { pair ->
                            val isMatched = matchedIds[pair.id] == true
                            val isSelected = selectedWordId == pair.id || draggingFromWordId == pair.id
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = when {
                                    isMatched -> Color(0xFFDCFCE7)
                                    isSelected -> pair.accentColor.copy(alpha = 0.22f)
                                    else -> Color(0xFFF8FAFC)
                                },
                                border = BorderStroke(
                                    width = if (isSelected || isMatched) 2.5.dp else 1.8.dp,
                                    color = when {
                                        isMatched -> ReadingColors.MeadowGreen
                                        isSelected -> pair.accentColor
                                        else -> Color(0xFFCBD5E1)
                                    }
                                ),
                                shadowElevation = if (isSelected) 5.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .testTag("match_word_${pair.id}")
                                    .onGloballyPositioned { coords ->
                                        val b = coords.boundsInRoot()
                                        val topLeft = Offset(b.left - boardOriginInRoot.x, b.top - boardOriginInRoot.y)
                                        val bottomRight = Offset(b.right - boardOriginInRoot.x, b.bottom - boardOriginInRoot.y)
                                        wordRects[pair.id] = topLeft to bottomRight
                                        // نقطة التوصيل على الحافة الداخلية (اليسرى للبطاقة في RTL)
                                        wordAnchors[pair.id] = Offset(
                                            x = topLeft.x + 8f,
                                            y = (topLeft.y + bottomRight.y) / 2f
                                        )
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        engine.playTapPop()
                                        engine.speak(pair.spokenWord)
                                        if (!isMatched) {
                                            selectedWordId = pair.id
                                            statusBanner = "الآن اسحب أو المس الرسم المطابق لكلمة (${pair.word})"
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = pair.word,
                                        fontFamily = ReadingTajawalFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                        color = if (isMatched) ReadingColors.MeadowShadow else ReadingColors.InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center
                                    )
                                    // نقطة الربط المتوهجة
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(
                                                color = when {
                                                    isMatched -> ReadingColors.MeadowGreen
                                                    isSelected -> pair.accentColor
                                                    else -> ReadingColors.SkyBlue
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // مساحة الوسط للخطوط الملونة
                    Spacer(modifier = Modifier.weight(0.16f))

                    // عمود الرسومات الفيكتورية الزاهية
                    Column(
                        modifier = Modifier.weight(0.42f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        shuffledArtOrder.forEach { pair ->
                            val isMatched = matchedIds[pair.id] == true
                            val isSelected = draggingFromArtId == pair.id
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = when {
                                    isMatched -> Color(0xFFDCFCE7)
                                    isSelected -> pair.accentColor.copy(alpha = 0.22f)
                                    else -> Color(0xFFFFFBEB)
                                },
                                border = BorderStroke(
                                    width = if (isMatched || isSelected) 2.5.dp else 1.8.dp,
                                    color = when {
                                        isMatched -> ReadingColors.MeadowGreen
                                        isSelected -> pair.accentColor
                                        else -> Color(0xFFFDE68A)
                                    }
                                ),
                                shadowElevation = if (isSelected) 5.dp else 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .testTag("match_art_${pair.id}")
                                    .onGloballyPositioned { coords ->
                                        val b = coords.boundsInRoot()
                                        val topLeft = Offset(b.left - boardOriginInRoot.x, b.top - boardOriginInRoot.y)
                                        val bottomRight = Offset(b.right - boardOriginInRoot.x, b.bottom - boardOriginInRoot.y)
                                        artRects[pair.id] = topLeft to bottomRight
                                        // نقطة التوصيل على الحافة الداخلية (اليمنى للبطاقة في RTL)
                                        artAnchors[pair.id] = Offset(
                                            x = bottomRight.x - 8f,
                                            y = (topLeft.y + bottomRight.y) / 2f
                                        )
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button
                                    ) {
                                        val chosenWord = selectedWordId
                                        if (chosenWord != null && !isMatched) {
                                            evaluateAttempt(chosenWord, pair.id)
                                        } else {
                                            engine.playTapPop()
                                            engine.speak(pair.spokenWord)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // نقطة الربط المتوهجة
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .background(
                                                color = when {
                                                    isMatched -> ReadingColors.MeadowGreen
                                                    isSelected -> pair.accentColor
                                                    else -> ReadingColors.CoralOrange
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(62.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        VocabVectorArtCanvas(
                                            itemId = pair.vocabArtId,
                                            isSilhouette = false,
                                            modifier = Modifier.size(58.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // طبقة Canvas فوق الأعمدة لرسم الخطوط الملونة والنجوم الاحتفالية والاهتزاز
                Canvas(modifier = Modifier.matchParentSize()) {
                    // 1. الخطوط المتصلة بنجاح (تثبيت أخضر مضيء)
                    matchedIds.keys.forEach { id ->
                        val start = wordAnchors[id] ?: return@forEach
                        val end = artAnchors[id] ?: return@forEach
                        drawSmoothMatchLine(
                            start = start,
                            end = end,
                            primaryColor = ReadingColors.MeadowGreen,
                            glowColor = Color(0xFF86EFAC),
                            strokeWidth = 10f
                        )
                        // نجمة صغيرة متلألئة في منتصف الخط الأخضر
                        val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
                        drawGlowingGoldenGuideStar(center = mid, outerRadius = 9f + glowPulse * 2f)
                    }

                    // 2. الخط النشط أثناء سحب إصبع الطفل
                    val dragEnd = activeDragEnd
                    val dragStart = draggingFromWordId?.let { wordAnchors[it] }
                        ?: draggingFromArtId?.let { artAnchors[it] }
                    if (dragStart != null && dragEnd != null) {
                        drawSmoothMatchLine(
                            start = dragStart,
                            end = dragEnd,
                            primaryColor = ReadingColors.SkyBlue,
                            glowColor = ReadingColors.SunYellow,
                            strokeWidth = 11f
                        )
                        drawCircle(
                            color = ReadingColors.SunYellow,
                            radius = 12f,
                            center = dragEnd
                        )
                    }

                    // 3. خط الخطأ المهتز بلطف والمتلاشي
                    val wLine = wrongLine
                    if (wLine != null && wrongAlpha.value > 0.02f) {
                        val shakeX = wrongShake.value
                        val a = wrongAlpha.value
                        drawSmoothMatchLine(
                            start = Offset(wLine.start.x + shakeX, wLine.start.y),
                            end = Offset(wLine.end.x + shakeX, wLine.end.y),
                            primaryColor = Color(0xFFEF4444).copy(alpha = a),
                            glowColor = Color(0xFFFCA5A5).copy(alpha = a),
                            strokeWidth = 10f
                        )
                    }

                    // 4. تطاير نجوم احتفالية عند كل توصيل صحيح
                    val burstCenter = successBurstCenter
                    val burst = successBurstAnim.value
                    if (burstCenter != null && burst in 0.02f..0.98f) {
                        val pAlpha = 1f - burst
                        for (i in 0 until 8) {
                            val angle = (i * 45.0) * PI / 180.0
                            val dist = 16f + burst * 64f
                            val px = burstCenter.x + (cos(angle) * dist).toFloat()
                            val py = burstCenter.y + (sin(angle) * dist).toFloat()
                            drawCircle(
                                color = if (i % 2 == 0) ReadingColors.SunYellow.copy(alpha = pAlpha)
                                else ReadingColors.MeadowGreen.copy(alpha = pAlpha),
                                radius = (7f - burst * 4f).coerceAtLeast(2f),
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
        }

        // زر جولة جديدة بكلمات ورسومات متجددة
        PlayfulBouncyButton(
            onClick = {
                engine.playTapPop()
                roundIndex++
                statusBanner = "جولة جديدة! اسحب خطاً من الكلمة إلى رسمتها الصحيحة"
            },
            backgroundColor = if (matchedIds.size >= pairs.size) ReadingColors.MeadowGreen else ReadingColors.BerryPurple,
            shadowColor = if (matchedIds.size >= pairs.size) ReadingColors.MeadowShadow else ReadingColors.BerryShadow,
            cornerRadius = 22.dp,
            lipDepth = 5.dp,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth(),
            testTagValue = "word_matching_new_round_btn"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayfulStarIcon(filled = true, modifier = Modifier.size(20.dp))
                Text(
                    text = if (matchedIds.size >= pairs.size) "جولة جديدة وممتعة" else "تبديل الكلمات والرسومات",
                    fontFamily = ReadingTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothMatchLine(
    start: Offset,
    end: Offset,
    primaryColor: Color,
    glowColor: Color,
    strokeWidth: Float
) {
    val midX = (start.x + end.x) / 2f
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(
            midX, start.y,
            midX, end.y,
            end.x, end.y
        )
    }
    drawPath(
        path = path,
        color = glowColor.copy(alpha = 0.42f),
        style = Stroke(width = strokeWidth + 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(primaryColor, glowColor, primaryColor),
            start = start,
            end = end
        ),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
