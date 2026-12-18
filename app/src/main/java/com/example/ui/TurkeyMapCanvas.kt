package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.ActiveRide
import com.example.data.MapDistrict
import com.example.data.NearbyDriver
import com.example.data.RidePhase
import com.example.data.TurkeyCatalog
import com.example.data.TurkeyGeo
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AsphaltInk
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MapBridge
import com.example.ui.theme.MapLand
import com.example.ui.theme.MapRoadBorder
import com.example.ui.theme.MapRoadHighway
import com.example.ui.theme.MapWater
import com.example.ui.theme.MapWaterDeep
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RouteBlue
import com.example.ui.theme.SignalAmber

private val MAJOR_CITY_IDS = setOf(
    "istanbul", "ankara", "izmir", "bursa", "antalya", "adana",
    "konya", "gaziantep", "mersin", "samsun", "trabzon", "diyarbakir",
    "erzurum", "van", "kayseri", "eskisehir", "canakkale", "mugla", "sanliurfa",
)

@Composable
fun TurkeyMapCanvas(
    pickup: MapDistrict,
    dropoff: MapDistrict,
    nearbyDrivers: List<NearbyDriver>,
    activeRide: ActiveRide?,
    userGpsLatLng: Pair<Double, Double>?,
    showRoutePreview: Boolean,
    onMapTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoom by remember { mutableFloatStateOf(1.05f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "turkey_map_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_value",
    )
    val dashOffset by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dash_offset",
    )

    val cityLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#374151")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val selectedLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#121418")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val seaLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#4F7D9A")
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = "Tüm Türkiye etkileşimli motosiklet haritası" }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val nextZoom = (zoom * gestureZoom).coerceIn(1.0f, 4.2f)
                    zoom = nextZoom
                    val maxPanX = size.width * (zoom - 1f) * 0.55f
                    val maxPanY = size.height * (zoom - 1f) * 0.55f
                    panX = (panX + pan.x).coerceIn(-maxPanX, maxPanX)
                    panY = (panY + pan.y).coerceIn(-maxPanY, maxPanY)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val worldX = ((offset.x - panX - cx) / zoom + cx) / size.width.coerceAtLeast(1)
                    val worldY = ((offset.y - panY - cy) / zoom + cy) / size.height.coerceAtLeast(1)
                    onMapTap(worldX.coerceIn(0f, 1f), worldY.coerceIn(0f, 1f))
                }
            },
    ) {
        val w = size.width
        val h = size.height

        // Sea gradient background (Karadeniz / Ege / Akdeniz)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(MapWaterDeep, MapWater, MapWaterDeep),
            ),
        )

        translate(left = panX, top = panY) {
            scale(scale = zoom, pivot = Offset(w / 2f, h / 2f)) {
                drawTurkeyGeography(w, h)
                drawTurkeyHighways(w, h)

                // Sea labels
                drawContext.canvas.nativeCanvas.drawText("KARADENİZ", w * 0.50f, h * 0.14f, seaLabelPaint)
                drawContext.canvas.nativeCanvas.drawText("AKDENİZ", w * 0.42f, h * 0.69f, seaLabelPaint)
                drawContext.canvas.nativeCanvas.drawText("EGE", w * 0.06f, h * 0.48f, seaLabelPaint)

                // Cities (show all labels when zoomed in, major cities when zoomed out)
                TurkeyCatalog.districts.forEach { d ->
                    val px = d.x * w
                    val py = d.y * h
                    val isPickup = d.id == pickup.id
                    val isDropoff = d.id == dropoff.id
                    val showLabel = isPickup || isDropoff || d.id in MAJOR_CITY_IDS || zoom > 1.55f

                    if (!isPickup && !isDropoff) {
                        val dotR = if (d.id in MAJOR_CITY_IDS) 5.5f else 3.8f
                        drawCircle(color = PureWhite, radius = dotR + 2f, center = Offset(px, py))
                        drawCircle(
                            color = if (d.id in MAJOR_CITY_IDS) AsphaltInk.copy(alpha = 0.72f) else MapBridge,
                            radius = dotR,
                            center = Offset(px, py),
                        )
                    }
                    if (showLabel) {
                        val labelOffsetY = if (isPickup || isDropoff) -26f else 22f
                        drawContext.canvas.nativeCanvas.drawText(
                            d.name,
                            px,
                            py + labelOffsetY,
                            if (isPickup || isDropoff) selectedLabelPaint else cityLabelPaint,
                        )
                    }
                }

                // Real GPS user location beacon (when location permission granted)
                if (userGpsLatLng != null) {
                    val (lat, lng) = userGpsLatLng
                    val gx = TurkeyGeo.lngToX(lng) * w
                    val gy = TurkeyGeo.latToY(lat) * h
                    drawCircle(
                        color = RouteBlue.copy(alpha = 0.18f + (1f - pulse) * 0.18f),
                        radius = 20f + pulse * 14f,
                        center = Offset(gx, gy),
                    )
                    drawCircle(color = PureWhite, radius = 9f, center = Offset(gx, gy))
                    drawCircle(color = RouteBlue, radius = 6f, center = Offset(gx, gy))
                }

                // Nearby patrolling motorcycles around current/pickup city
                if (activeRide == null || activeRide.phase == RidePhase.IDLE || activeRide.phase == RidePhase.SEARCHING) {
                    nearbyDrivers.forEach { d ->
                        drawMotoMarker(
                            pos = Offset(d.x * w, d.y * h),
                            headingDeg = d.headingDeg,
                            bodyColor = EmeraldPrimary,
                            isHighlighted = false,
                        )
                    }
                }

                // Active / Preview route polyline
                val routePickup = activeRide?.pickup ?: pickup
                val routeDropoff = activeRide?.dropoff ?: dropoff
                if (showRoutePreview || activeRide != null) {
                    drawRouteCurve(
                        from = Offset(routePickup.x * w, routePickup.y * h),
                        to = Offset(routeDropoff.x * w, routeDropoff.y * h),
                        dashOffset = dashOffset,
                        isActive = activeRide != null,
                    )
                }

                // Searching radar wave
                if (activeRide?.phase == RidePhase.SEARCHING) {
                    val center = Offset(activeRide.pickup.x * w, activeRide.pickup.y * h)
                    val maxR = w * 0.18f
                    val r1 = 16f + pulse * maxR
                    val r2 = 16f + ((pulse + 0.5f) % 1f) * maxR
                    drawCircle(color = EmeraldPrimary.copy(alpha = (1f - pulse) * 0.30f), radius = r1, center = center)
                    drawCircle(
                        color = EmeraldPrimary.copy(alpha = (1f - pulse) * 0.72f),
                        radius = r1,
                        center = center,
                        style = Stroke(width = 3f),
                    )
                    drawCircle(
                        color = EmeraldGlow.copy(alpha = (1f - ((pulse + 0.5f) % 1f)) * 0.25f),
                        radius = r2,
                        center = center,
                    )
                }

                // Pickup pin (Racing Orange glowing dot)
                val pPos = Offset(routePickup.x * w, routePickup.y * h)
                drawCircle(
                    color = EmeraldPrimary.copy(alpha = 0.22f + (1f - pulse) * 0.15f),
                    radius = 20f + pulse * 10f,
                    center = pPos,
                )
                drawCircle(color = PureWhite, radius = 13f, center = pPos)
                drawCircle(color = EmeraldPrimary, radius = 9f, center = pPos)
                drawCircle(color = PureWhite, radius = 3.2f, center = pPos)

                // Dropoff pin (Carbon Graphite flag pin)
                drawDropoffPin(Offset(routeDropoff.x * w, routeDropoff.y * h))

                // Assigned rider moving live along route
                if (activeRide != null && (activeRide.phase == RidePhase.ARRIVING || activeRide.phase == RidePhase.IN_PROGRESS)) {
                    val motoPos = Offset(activeRide.riderX * w, activeRide.riderY * h)
                    drawCircle(
                        color = AsphaltInk.copy(alpha = 0.16f),
                        radius = 26f + pulse * 7f,
                        center = motoPos,
                    )
                    drawMotoMarker(
                        pos = motoPos,
                        headingDeg = activeRide.riderHeadingDeg,
                        bodyColor = AsphaltInk,
                        isHighlighted = true,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTurkeyGeography(w: Float, h: Float) {
    fun pt(lat: Double, lng: Double) = Offset(TurkeyGeo.lngToX(lng) * w, TurkeyGeo.latToY(lat) * h)

    // Thrace (Avrupa yakası)
    val thrace = Path().apply {
        val pts = listOf(
            41.95 to 26.25, 42.10 to 27.05, 41.96 to 28.00, 41.32 to 28.98,
            41.00 to 28.95, 40.95 to 27.45, 40.42 to 26.68, 40.15 to 26.18,
            40.68 to 26.05, 41.25 to 26.32,
        )
        moveTo(pt(pts[0].first, pts[0].second).x, pt(pts[0].first, pts[0].second).y)
        pts.drop(1).forEach { (la, lo) -> val o = pt(la, lo); lineTo(o.x, o.y) }
        close()
    }
    drawPath(thrace, color = MapLand)
    drawPath(thrace, color = MapRoadBorder, style = Stroke(width = 3f, join = StrokeJoin.Round))

    // Anatolia mainland silhouette (accurate coastline polygon from Marmara -> Black Sea -> East -> Med -> Aegean)
    val anatolia = Path().apply {
        val pts = listOf(
            41.02 to 29.02, 41.22 to 29.65, 41.15 to 30.85, 41.60 to 31.85,
            42.02 to 33.45, 42.05 to 35.15, 41.28 to 36.35, 41.00 to 37.88,
            41.05 to 39.72, 41.52 to 41.55, 41.15 to 42.85, 40.75 to 43.72,
            40.08 to 44.62, 39.38 to 44.80, 38.45 to 44.32, 37.28 to 44.78,
            37.05 to 42.35, 37.08 to 40.65, 36.70 to 38.80, 36.68 to 37.15,
            35.88 to 36.15, 36.76 to 36.18, 36.55 to 35.35, 36.75 to 34.48,
            36.12 to 33.30, 36.10 to 32.35, 36.82 to 31.20, 36.76 to 30.60,
            36.20 to 29.65, 36.68 to 28.15, 37.03 to 27.25, 37.72 to 27.22,
            38.30 to 26.25, 38.98 to 26.80, 39.55 to 26.15, 40.15 to 26.40,
            40.42 to 27.32, 40.46 to 28.88, 40.75 to 29.40,
        )
        val first = pt(pts[0].first, pts[0].second)
        moveTo(first.x, first.y)
        pts.drop(1).forEach { (la, lo) ->
            val o = pt(la, lo)
            lineTo(o.x, o.y)
        }
        close()
    }
    drawPath(anatolia, color = MapLand)
    drawPath(anatolia, color = MapRoadBorder, style = Stroke(width = 3.5f, join = StrokeJoin.Round))

    // Tuz Gölü (Central Anatolia)
    val tuz = pt(38.75, 33.42)
    drawOval(color = MapWater, topLeft = Offset(tuz.x - w * 0.022f, tuz.y - h * 0.024f), size = Size(w * 0.044f, h * 0.048f))

    // Van Gölü (Eastern Anatolia)
    val van = pt(38.62, 42.95)
    drawOval(color = MapWater, topLeft = Offset(van.x - w * 0.045f, van.y - h * 0.026f), size = Size(w * 0.090f, h * 0.052f))
}

private fun DrawScope.drawTurkeyHighways(w: Float, h: Float) {
    fun o(id: String): Offset {
        val d = TurkeyCatalog.districtById(id)
        return Offset(d.x * w, d.y * h)
    }

    val corridors = listOf(
        listOf("edirne", "tekirdag", "istanbul", "kocaeli", "sakarya", "bolu", "ankara"),
        listOf("istanbul", "bursa", "balikesir", "manisa", "izmir", "aydin", "mugla", "antalya"),
        listOf("ankara", "eskisehir", "afyon", "izmir"),
        listOf("ankara", "konya", "mersin", "adana", "hatay"),
        listOf("antalya", "isparta", "konya", "kayseri", "malatya", "elazig", "diyarbakir", "van"),
        listOf("ankara", "sivas", "erzurum", "kars"),
        listOf("adana", "gaziantep", "sanliurfa", "mardin", "diyarbakir"),
        listOf("samsun", "ordu", "trabzon", "rize"),
    )

    corridors.forEach { chain ->
        val path = Path().apply {
            val start = o(chain.first())
            moveTo(start.x, start.y)
            chain.drop(1).forEach { id ->
                val p = o(id)
                lineTo(p.x, p.y)
            }
        }
        drawPath(path, color = MapRoadBorder.copy(alpha = 0.7f), style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, color = MapRoadHighway, style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawRouteCurve(
    from: Offset,
    to: Offset,
    dashOffset: Float,
    isActive: Boolean,
) {
    val cx = (from.x + to.x) * 0.5f + (from.y - to.y) * 0.14f
    val cy = (from.y + to.y) * 0.5f - (to.x - from.x) * 0.08f
    val path = Path().apply {
        moveTo(from.x, from.y)
        quadraticTo(cx, cy, to.x, to.y)
    }
    drawPath(
        path = path,
        color = PureWhite,
        style = Stroke(width = if (isActive) 13f else 10f, cap = StrokeCap.Round),
    )
    drawPath(
        path = path,
        color = if (isActive) AsphaltInk else EmeraldDark,
        style = Stroke(width = if (isActive) 7.5f else 6f, cap = StrokeCap.Round),
    )
    drawPath(
        path = path,
        color = if (isActive) EmeraldPrimary else EmeraldGlow,
        style = Stroke(
            width = 3.8f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 20f), -dashOffset),
        ),
    )
}

private fun DrawScope.drawDropoffPin(pos: Offset) {
    drawOval(
        color = AsphaltInk.copy(alpha = 0.22f),
        topLeft = Offset(pos.x - 10f, pos.y - 2f),
        size = Size(20f, 8f),
    )
    drawLine(
        color = AsphaltInk,
        start = Offset(pos.x, pos.y),
        end = Offset(pos.x, pos.y - 20f),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
    )
    drawRoundRect(
        color = PureWhite,
        topLeft = Offset(pos.x - 13f, pos.y - 34f),
        size = Size(26f, 22f),
        cornerRadius = CornerRadius(8f, 8f),
    )
    drawRoundRect(
        color = AsphaltInk,
        topLeft = Offset(pos.x - 11f, pos.y - 32f),
        size = Size(22f, 18f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    drawCircle(color = SignalAmber, radius = 4f, center = Offset(pos.x, pos.y - 23f))
}

private fun DrawScope.drawMotoMarker(
    pos: Offset,
    headingDeg: Float,
    bodyColor: Color,
    isHighlighted: Boolean,
) {
    val s = if (isHighlighted) 1.28f else 0.88f
    rotate(degrees = headingDeg, pivot = pos) {
        drawCircle(color = AsphaltInk.copy(alpha = 0.16f), radius = 17f * s, center = Offset(pos.x, pos.y + 2f))
        drawCircle(color = if (isHighlighted) AmberSoft else PureWhite, radius = 15.5f * s, center = pos)
        drawCircle(color = bodyColor, radius = 13f * s, center = pos)
        drawRoundRect(
            color = PureWhite,
            topLeft = Offset(pos.x - 2.8f * s, pos.y - 9f * s),
            size = Size(5.6f * s, 18f * s),
            cornerRadius = CornerRadius(2.8f * s, 2.8f * s),
        )
        drawLine(
            color = if (isHighlighted) SignalAmber else AsphaltInk,
            start = Offset(pos.x - 6.5f * s, pos.y - 3.8f * s),
            end = Offset(pos.x + 6.5f * s, pos.y - 3.8f * s),
            strokeWidth = 2.4f * s,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = if (isHighlighted) SignalAmber else AsphaltInk,
            radius = 3.8f * s,
            center = Offset(pos.x, pos.y + 0.5f * s),
        )
    }
}
