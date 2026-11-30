package com.example.mathoasis

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * شاشة خريطة عالم "واحة الرياضيات الذكية":
 * - عالم طفولي حيّ بملء الشاشة على Compose Canvas بتمرير عمودي سلس (بدون قوائم بطاقات مستطيلة).
 * - سماء باستيل سماوية-فيروزية دافئة، شمس لطيفة بأشعة دوّارة، غيوم هادئة، تلال خضراء، وبحيرة فيروزية بتموّج ماء خفيف.
 * - طريق حجري/رملي متعرّج بـ cubicTo يربط بين 4 جزر ثابتة بارزة ثلاثية الأبعاد ذات معالم طفولية فريدة.
 * - شريط علوي مطابق لروح واحة القراءة: زر رجوع برتقالي ثلاثي الأبعاد على اليمين، العنوان + مبدّل المستوى ("سهل" | "متوسط" | "متقدم")،
 *   وشارة النجوم + زر الإعدادات على اليسار.
 */
@Composable
fun MathOasisWorldMapScreen(
    studentName: String,
    activeLevel: MathDifficultyLevel,
    progress: MathProgressState,
    onSelectLevel: (MathDifficultyLevel) -> Unit,
    onSelectIsland: (MathOasisIslandId) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()
    val infinite = rememberInfiniteTransition(label = "math_world_sky_water")

    val sunRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "math_sun_spin"
    )
    val cloudDriftSlow by infinite.animateFloat(
        initialValue = -20f,
        targetValue = 20f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "math_cloud_drift_slow"
    )
    val cloudDriftGentle by infinite.animateFloat(
        initialValue = 16f,
        targetValue = -16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "math_cloud_drift_gentle"
    )
    val waterWaveShift by infinite.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "math_water_wave_shift"
    )
    val starGlint by infinite.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "math_star_glint"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MathWorldPalette.SkyTop,
                        MathWorldPalette.SkyMid,
                        MathWorldPalette.LagoonLight,
                        MathWorldPalette.LagoonMid
                    )
                )
            )
    ) {
        // Safe status bar shield matching top sky
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .background(MathWorldPalette.SkyTop)
        )

        // Sticky Top Bar matching Reading Oasis spirit
        MathWorldTopBar(
            activeLevel = activeLevel,
            totalStars = progress.totalStars,
            onSelectLevel = onSelectLevel,
            onOpenSettings = onOpenSettings,
            onBack = onBack
        )

        // Full-screen scrollable illustrated Canvas world
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
        ) {
            MathWorldScrollableCanvasStage(
                studentName = studentName,
                activeLevel = activeLevel,
                progress = progress,
                sunRotation = sunRotation,
                cloudDriftSlow = cloudDriftSlow,
                cloudDriftGentle = cloudDriftGentle,
                waterWaveShift = waterWaveShift,
                starGlint = starGlint,
                onSelectIsland = onSelectIsland
            )
        }
    }
}

@Composable
private fun MathWorldTopBar(
    activeLevel: MathDifficultyLevel,
    totalStars: Int,
    onSelectLevel: (MathDifficultyLevel) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MathWorldPalette.SkyTop,
                        MathWorldPalette.SkyTop.copy(alpha = 0.92f),
                        MathWorldPalette.SkyMid.copy(alpha = 0.0f)
                    )
                )
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: 3D Orange Back Button (Right/Start in RTL) + Title (Center) + Stars Badge & Settings Button (Left/End in RTL)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 3D Orange Back Button on the Right
            MathPlayfulBouncyButton(
                onClick = onBack,
                backgroundColor = MathWorldPalette.CoralOrange,
                shadowColor = MathWorldPalette.CoralOrangeShadow,
                cornerRadius = 18.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                testTagValue = "math_map_back_btn"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "رجوع",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Center Title
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "واحة الرياضيات الذكية",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Left: Stars Badge + Settings Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Golden Stars Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MathWorldPalette.SunYellow,
                    shadowElevation = 4.dp,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier.testTag("math_map_stars_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MathCurvedStarIcon(filled = true, modifier = Modifier.size(17.dp))
                        Text(
                            text = "$totalStars",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = MathWorldPalette.InkDark,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 3D Settings Button with rotating 3D gear
                var settingsGearSpins by remember { mutableIntStateOf(0) }
                MathPlayfulBouncyButton(
                    onClick = {
                        settingsGearSpins += 1
                        onOpenSettings()
                    },
                    backgroundColor = Color.White,
                    shadowColor = Color(0xFF94D7DC),
                    cornerRadius = 16.dp,
                    lipDepth = 4.dp,
                    contentPadding = PaddingValues(8.dp),
                    modifier = Modifier.size(48.dp),
                    testTagValue = "math_map_settings_btn"
                ) {
                    Math3DSettingsGearIcon(
                        spinTrigger = settingsGearSpins,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Row 2: Compact Integrated Level Switcher Bar ("سهل" | "متوسط" | "متقدم")
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.88f),
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MathDifficultyLevel.entries.forEach { level ->
                    val selected = activeLevel == level
                    val activeFill = when (level) {
                        MathDifficultyLevel.EASY -> Color(0xFF10B981)
                        MathDifficultyLevel.MEDIUM -> Color(0xFF0EA5E9)
                        MathDifficultyLevel.ADVANCED -> Color(0xFFF59E0B)
                    }
                    Surface(
                        onClick = { onSelectLevel(level) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) activeFill else Color.Transparent,
                        shadowElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .testTag("math_level_${level.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = level.title,
                                fontFamily = MathTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = if (selected) Color.White else MathWorldPalette.InkDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MathWorldScrollableCanvasStage(
    studentName: String,
    activeLevel: MathDifficultyLevel,
    progress: MathProgressState,
    sunRotation: Float,
    cloudDriftSlow: Float,
    cloudDriftGentle: Float,
    waterWaveShift: Float,
    starGlint: Float,
    onSelectIsland: (MathOasisIslandId) -> Unit
) {
    val islands = MathOasisIslandId.entries
    // Alternating left & right layout along the curved lagoon path (visual x-fraction from left edge)
    val xFractions = listOf(0.68f, 0.30f, 0.68f, 0.32f)
    val skyHeaderHeightDp = 200.dp
    val islandRowSpacingDp = 248.dp
    val islandCanvasWidthDp = 204.dp
    val islandCanvasHeightDp = 164.dp
    val totalHeightDp = skyHeaderHeightDp + islandRowSpacingDp * islands.size + 64.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeightDp)
    ) {
        val mapWidth = maxWidth
        val halfSlotDp = islandCanvasWidthDp / 2f
        val islandCenterXDps = islands.indices.map { idx ->
            val rawCenter = mapWidth * xFractions[idx]
            val minCenter = halfSlotDp + 6.dp
            val maxCenter = (mapWidth - halfSlotDp - 6.dp).coerceAtLeast(minCenter)
            rawCenter.coerceIn(minCenter, maxCenter)
        }

        // Continuous full-screen illustrated Canvas world (Sky + Sun + Clouds + Hills + Lagoon + Ripples + Curved Path)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val skyBottomY = skyHeaderHeightDp.toPx()

            // 1. Continuous Sky-to-Lagoon pastel background
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to MathWorldPalette.SkyTop,
                    0.16f to MathWorldPalette.SkyMid,
                    0.26f to MathWorldPalette.SkyHorizon,
                    0.34f to MathWorldPalette.LagoonLight,
                    0.72f to MathWorldPalette.LagoonMid,
                    1.0f to MathWorldPalette.LagoonDeep
                )
            )

            // 2. Twinkling individual sky glints
            val skyGlints = listOf(
                Triple(0.32f, 0.038f, 7f),
                Triple(0.54f, 0.025f, 6f),
                Triple(0.84f, 0.042f, 7.5f),
                Triple(0.68f, 0.088f, 5.5f)
            )
            skyGlints.forEachIndexed { idx, (fx, fy, r) ->
                val a = if (idx % 2 == 0) starGlint else (1.2f - starGlint).coerceIn(0.25f, 0.95f)
                drawTinyFourPointGlint(
                    center = Offset(w * fx, h * fy),
                    radius = r,
                    color = Color(0xFFFFFBEB).copy(alpha = a)
                )
            }

            // 3. Cheerful warm golden sun with slowly rotating rays (clean smile, no mustache/beard)
            val sunCenter = Offset(w * 0.16f, skyBottomY * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF7B2).copy(alpha = 0.72f), Color.Transparent),
                    center = sunCenter,
                    radius = 74f
                ),
                radius = 74f,
                center = sunCenter
            )
            rotate(degrees = sunRotation, pivot = sunCenter) {
                for (i in 0 until 10) {
                    val angle = i * (2.0 * PI / 10.0)
                    val start = Offset(
                        sunCenter.x + (32f * cos(angle)).toFloat(),
                        sunCenter.y + (32f * sin(angle)).toFloat()
                    )
                    val end = Offset(
                        sunCenter.x + ((46f + (i % 2) * 5f) * cos(angle)).toFloat(),
                        sunCenter.y + ((46f + (i % 2) * 5f) * sin(angle)).toFloat()
                    )
                    drawLine(
                        color = MathWorldPalette.SunYellow,
                        start = start,
                        end = end,
                        strokeWidth = 5.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF9C4), MathWorldPalette.SunYellow, Color(0xFFF59E0B)),
                    center = sunCenter,
                    radius = 29f
                ),
                radius = 26f,
                center = sunCenter
            )
            // Cute clean sun eyes & warm smile
            drawCircle(MathWorldPalette.InkDark, 2.5f, Offset(sunCenter.x - 7.5f, sunCenter.y - 3.5f))
            drawCircle(MathWorldPalette.InkDark, 2.5f, Offset(sunCenter.x + 7.5f, sunCenter.y - 3.5f))
            val smilePath = Path().apply {
                moveTo(sunCenter.x - 7.5f, sunCenter.y + 4.5f)
                quadraticTo(sunCenter.x, sunCenter.y + 12f, sunCenter.x + 7.5f, sunCenter.y + 4.5f)
            }
            drawPath(smilePath, color = MathWorldPalette.CoralOrange, style = Stroke(width = 2.8f, cap = StrokeCap.Round))

            // 4. Soft puffy clouds drifting very calmly across the upper sky
            drawSoftCloud(Offset(w * 0.50f + cloudDriftSlow, skyBottomY * 0.24f), scale = 1.05f, alpha = 0.90f)
            drawSoftCloud(Offset(w * 0.80f + cloudDriftGentle, skyBottomY * 0.44f), scale = 0.85f, alpha = 0.82f)
            drawSoftCloud(Offset(w * 0.28f - cloudDriftSlow * 0.6f, skyBottomY * 0.50f), scale = 0.72f, alpha = 0.70f)

            // 5. Rolling soft green hills framing the top shoreline of the turquoise lagoon
            val backHill = Path().apply {
                moveTo(0f, skyBottomY * 0.82f)
                cubicTo(w * 0.26f, skyBottomY * 0.54f, w * 0.64f, skyBottomY * 0.62f, w, skyBottomY * 0.76f)
                lineTo(w, skyBottomY * 1.15f)
                lineTo(0f, skyBottomY * 1.15f)
                close()
            }
            drawPath(backHill, color = MathWorldPalette.HillBack)

            val frontHill = Path().apply {
                moveTo(0f, skyBottomY * 0.96f)
                cubicTo(w * 0.30f, skyBottomY * 0.76f, w * 0.72f, skyBottomY * 1.04f, w, skyBottomY * 0.84f)
                lineTo(w, skyBottomY * 1.18f)
                cubicTo(w * 0.65f, skyBottomY * 1.24f, w * 0.32f, skyBottomY * 1.12f, 0f, skyBottomY * 1.20f)
                close()
            }
            drawPath(
                frontHill,
                brush = Brush.verticalGradient(
                    colors = listOf(MathWorldPalette.HillFront, Color(0xFF34D399)),
                    startY = skyBottomY * 0.76f,
                    endY = skyBottomY * 1.22f
                )
            )

            // Cozy decorative hill bushes on shoreline
            drawHillTree(Offset(w * 0.11f, skyBottomY * 0.83f), scale = 0.95f)
            drawHillTree(Offset(w * 0.88f, skyBottomY * 0.79f), scale = 1.05f)
            drawHillTree(Offset(w * 0.77f, skyBottomY * 0.86f), scale = 0.72f)

            // 6. Gentle turquoise lagoon water wave ripples scattered across the lake
            val waveRows = listOf(0.32f, 0.44f, 0.56f, 0.68f, 0.80f, 0.91f)
            waveRows.forEachIndexed { idx, fy ->
                val direction = if (idx % 2 == 0) 1f else -1f
                val baseX = w * (if (idx % 2 == 0) 0.14f else 0.56f) + waterWaveShift * direction
                val wy = h * fy
                drawGentleWaterWave(Offset(baseX, wy), width = w * 0.24f, alpha = 0.34f)
                drawGentleWaterWave(Offset(w - baseX - w * 0.18f, wy + 28f), width = w * 0.16f, alpha = 0.24f)
            }

            // 7. Curved Stone / Sand Winding Path (Path.cubicTo) connecting the 4 raised islands
            val islandCenters = islands.indices.map { idx ->
                val cx = islandCenterXDps[idx].toPx()
                val cy = skyHeaderHeightDp.toPx() +
                    idx * islandRowSpacingDp.toPx() +
                    islandCanvasHeightDp.toPx() * 0.68f
                Offset(cx, cy)
            }

            if (islandCenters.size >= 2) {
                val windingPath = Path().apply {
                    moveTo(islandCenters.first().x, islandCenters.first().y)
                    for (i in 0 until islandCenters.lastIndex) {
                        val p0 = islandCenters[i]
                        val p1 = islandCenters[i + 1]
                        val midY = (p0.y + p1.y) * 0.5f
                        cubicTo(p0.x, midY, p1.x, midY, p1.x, p1.y)
                    }
                }

                // Soft lagoon shadow beneath the curved stone causeway
                drawPath(
                    path = windingPath,
                    color = Color(0xFF0E7490).copy(alpha = 0.20f),
                    style = Stroke(width = 40f, cap = StrokeCap.Round)
                )
                // Warm sandstone outer border of the path
                drawPath(
                    path = windingPath,
                    color = Color(0xFFD99B52),
                    style = Stroke(width = 30f, cap = StrokeCap.Round)
                )
                // Creamy sand causeway inner body
                drawPath(
                    path = windingPath,
                    color = Color(0xFFFEF0C7),
                    style = Stroke(width = 21f, cap = StrokeCap.Round)
                )
                // Warm cobblestone stepping stones dashed cleanly along the curved path
                drawPath(
                    path = windingPath,
                    color = Color(0xFFE7BA7A),
                    style = Stroke(
                        width = 11f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 22f), 0f)
                    )
                )
            }
        }

        // Playful welcoming banner with cute Labeeb mascot floating softly in the meadow sky area
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 116.dp)
                .padding(horizontal = 14.dp)
        ) {
            LabeebMascot(
                modifier = Modifier
                    .size(54.dp)
                    .testTag("math_map_labeeb_mascot"),
                enableBreathing = true
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                border = BorderStroke(1.8.dp, Color(0xFFFDE68A)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = "مرحباً يا $studentName • اختر جزيرة لتبدأ المغامرة (${activeLevel.title})",
                    fontFamily = MathTajawalFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    color = MathWorldPalette.InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        // 4 Raised 3D Interactive Islands positioned steadily along the curved stone path
        islands.forEachIndexed { idx, island ->
            val xOffset = islandCenterXDps[idx] - halfSlotDp
            val yOffset = skyHeaderHeightDp + islandRowSpacingDp * idx
            val starsEarned = island.starsEarnedFrom(progress)

            MathInteractiveWorldIslandNode(
                island = island,
                starsEarned = starsEarned,
                islandWidth = islandCanvasWidthDp,
                islandHeight = islandCanvasHeightDp,
                onClick = { onSelectIsland(island) },
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .width(islandCanvasWidthDp)
                    .absoluteOffset(x = xOffset, y = yOffset)
            )
        }
    }
}

@Composable
private fun MathInteractiveWorldIslandNode(
    island: MathOasisIslandId,
    starsEarned: Int,
    islandWidth: androidx.compose.ui.unit.Dp,
    islandHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "math_island_press_${island.name}"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("math_world_island_${island.name.lowercase()}")
    ) {
        // Static 3D raised island with unique handcrafted landmark on top
        MathWorldIslandCanvas(
            islandId = island,
            modifier = Modifier
                .width(islandWidth)
                .height(islandHeight)
        )

        // Warm playful wooden/cream signboard directly below the island
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MathWorldPalette.WoodLight,
            shadowElevation = 6.dp,
            border = BorderStroke(2.2.dp, MathWorldPalette.WoodBorder),
            modifier = Modifier
                .offset(y = (-12).dp)
                .widthIn(min = 148.dp, max = 198.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = island.accentColor,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = island.numberArabic,
                                fontFamily = MathTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp,
                                color = Color.White
                            )
                        }
                    }
                    Text(
                        text = island.title,
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = MathWorldPalette.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 3 Progress Stars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (starIdx in 1..3) {
                        MathCurvedStarIcon(
                            filled = starIdx <= starsEarned,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSoftCloud(
    origin: Offset,
    scale: Float,
    alpha: Float
) {
    val c = Color.White.copy(alpha = alpha)
    drawCircle(c, 18f * scale, Offset(origin.x, origin.y))
    drawCircle(c, 24f * scale, Offset(origin.x + 19f * scale, origin.y - 6f * scale))
    drawCircle(c, 19f * scale, Offset(origin.x + 40f * scale, origin.y - 1f * scale))
    drawCircle(c, 15f * scale, Offset(origin.x - 16f * scale, origin.y + 3f * scale))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHillTree(
    base: Offset,
    scale: Float
) {
    drawLine(
        color = Color(0xFF9A5B2C),
        start = base,
        end = Offset(base.x, base.y - 20f * scale),
        strokeWidth = 6f * scale,
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFF16A34A), 14f * scale, Offset(base.x, base.y - 26f * scale))
    drawCircle(Color(0xFF4ADE80), 10f * scale, Offset(base.x - 5f * scale, base.y - 31f * scale))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGentleWaterWave(
    start: Offset,
    width: Float,
    alpha: Float
) {
    val wavePath = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(start.x + width * 0.25f, start.y - 6f, start.x + width * 0.50f, start.y)
        quadraticTo(start.x + width * 0.75f, start.y + 6f, start.x + width, start.y)
    }
    drawPath(
        path = wavePath,
        color = Color.White.copy(alpha = alpha),
        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
    )
}

/**
 * شاشة مؤقتة نظيفة تُعرض عند فتح أي جزيرة من الجزر الأربع ("قريباً في المرحلة القادمة").
 */
@Composable
fun MathIslandComingSoonScreen(
    island: MathOasisIslandId,
    activeLevel: MathDifficultyLevel,
    onBackToMap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MathWorldPalette.SkyTop,
                        MathWorldPalette.SkyHorizon,
                        Color(0xFFF3FCF9)
                    )
                )
            )
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .background(MathWorldPalette.SkyTop)
        )

        // Top Bar with 3D Orange Back Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MathPlayfulBouncyButton(
                onClick = onBackToMap,
                backgroundColor = MathWorldPalette.CoralOrange,
                shadowColor = MathWorldPalette.CoralOrangeShadow,
                cornerRadius = 18.dp,
                lipDepth = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                testTagValue = "math_island_coming_soon_back_btn"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "العودة للخريطة",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "الخريطة",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = island.title,
                fontFamily = MathTajawalFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Clean centered Coming Soon preview card with large 3D island illustration
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                border = BorderStroke(2.dp, MathWorldPalette.WoodBorder.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MathWorldIslandCanvas(
                        islandId = island,
                        modifier = Modifier
                            .width(230.dp)
                            .height(184.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.2.dp, MathWorldPalette.SunYellow)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Construction,
                                contentDescription = null,
                                tint = MathWorldPalette.SunYellowShadow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "قريباً في المرحلة القادمة",
                                fontFamily = MathTajawalFont,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = MathWorldPalette.WoodDark
                            )
                        }
                    }

                    Text(
                        text = island.title,
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        color = MathWorldPalette.InkDark,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = island.comingSoonMessage,
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = MathWorldPalette.InkSoft,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFECFDF5)
                    ) {
                        Text(
                            text = "المستوى المختار: ${activeLevel.title} (${activeLevel.gradesLabel})",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = Color(0xFF065F46),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    MathPlayfulBouncyButton(
                        onClick = onBackToMap,
                        backgroundColor = island.accentColor,
                        shadowColor = island.accentShadow,
                        cornerRadius = 18.dp,
                        lipDepth = 4.dp,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                        testTagValue = "math_island_coming_soon_return_btn"
                    ) {
                        Text(
                            text = "العودة إلى خريطة الواحة",
                            fontFamily = MathTajawalFont,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * نافذة إعدادات خفيفة ونظيفة لواحة الرياضيات الذكية (الصوت والمستوى النشط).
 */
@Composable
fun MathOasisSettingsDialog(
    soundEnabled: Boolean,
    activeLevel: MathDifficultyLevel,
    onToggleSound: (Boolean) -> Unit,
    onSelectLevel: (MathDifficultyLevel) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            border = BorderStroke(1.5.dp, Color(0xFFCFFAFE)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "إعدادات واحة الرياضيات",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MathWorldPalette.InkDark
                    )
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("math_settings_close_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = MathWorldPalette.InkDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Sound toggle row
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0FDFA),
                    border = BorderStroke(1.dp, Color(0xFFCCFBF1))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "الأصوات التوجيهية",
                            tint = Color(0xFF0D9488),
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الأصوات والتوجيه الصوتي",
                                fontFamily = MathTajawalFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MathWorldPalette.InkDark
                            )
                            Text(
                                text = if (soundEnabled) "مفعّل أثناء المغامرة" else "صامت حالياً",
                                fontFamily = MathTajawalFont,
                                fontSize = 11.5.sp,
                                color = MathWorldPalette.InkSoft
                            )
                        }
                        Switch(
                            checked = soundEnabled,
                            onCheckedChange = onToggleSound,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF0D9488)
                            ),
                            modifier = Modifier.testTag("math_settings_sound_switch")
                        )
                    }
                }

                // Difficulty selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "مستوى التحدي:",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MathWorldPalette.InkDark
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MathDifficultyLevel.entries.forEach { level ->
                            val selected = activeLevel == level
                            Surface(
                                onClick = { onSelectLevel(level) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Color(0xFF0D9488) else Color(0xFFF1F5F9),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = level.title,
                                        fontFamily = MathTajawalFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = if (selected) Color.White else MathWorldPalette.InkDark
                                    )
                                }
                            }
                        }
                    }
                }

                MathPlayfulBouncyButton(
                    onClick = onDismiss,
                    backgroundColor = Color(0xFF0D9488),
                    shadowColor = Color(0xFF0F766E),
                    cornerRadius = 16.dp,
                    lipDepth = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTagValue = "math_settings_done_btn"
                ) {
                    Text(
                        text = "حسناً",
                        fontFamily = MathTajawalFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
