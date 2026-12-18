package com.kept.civic.ui.components

import android.content.Context
import android.graphics.RectF
import android.view.Gravity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.kept.civic.ui.theme.KeptColors
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdate
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.expressions.Expression.all
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.gt
import org.maplibre.android.style.expressions.Expression.has
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.match
import org.maplibre.android.style.expressions.Expression.not
import org.maplibre.android.style.expressions.Expression.step
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.switchCase
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleBlur
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textAnchor
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/** How a place's pin is drawn. */
enum class PinState(val key: String) { SELECTED("selected"), ACTIVE("active"), DIM("dim") }

data class MapPin(
    val id: String,
    val label: String,
    val lat: Double,
    val lng: Double,
    val count: Int,
    val state: PinState,
)

/** Where the map should look: fit a set of places, or center on one at a zoom level. */
sealed interface MapCamera {
    data class Fit(val points: List<Pair<Double, Double>>, val maxZoom: Double = 6.0) : MapCamera
    data class Center(val lat: Double, val lng: Double, val zoom: Double) : MapCamera
}

private const val STYLE_ASSET = "map/kept_dark.json"
private const val SOURCE_ID = "kept-places"
private const val LAYER_CLUSTER = "kept-cluster-dot"
private const val LAYER_PIN = "kept-place-dot"
private const val PIN_FONT = "Noto Sans Bold"

/**
 * A real street map (OpenStreetMap data, dark style) with a pin for each tracked place.
 * Nearby pins merge into a bubble when zoomed out; tapping a bubble zooms in, tapping a pin calls [onPinTap].
 * [topInset] and [bottomInset] are the parts of the map covered by the search bar and the bottom panel,
 * so places are framed in the part you can see.
 */
@Composable
fun KeptMap(
    pins: List<MapPin>,
    camera: MapCamera,
    onPinTap: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
) {
    if (LocalInspectionMode.current) {
        // Previews and screenshot tests can't run the map engine.
        Box(modifier.background(KeptColors.Canvas))
        return
    }
    val context = LocalContext.current
    val density = LocalDensity.current
    val mapView = rememberMapViewWithLifecycle()
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var cameraPlaced by remember { mutableStateOf(false) }
    val tapHandler by rememberUpdatedState(onPinTap)
    val topPx = with(density) { topInset.roundToPx() }
    val bottomPx = with(density) { bottomInset.roundToPx() }
    val sidePx = with(density) { 40.dp.roundToPx() }
    val slopPx = with(density) { 24.dp.toPx() }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { m ->
            m.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = true
                attributionGravity = Gravity.TOP or Gravity.END
            }
            m.setStyle(Style.Builder().fromJson(loadStyleJson(context))) { s ->
                addPlaceLayers(s)
                style = s
            }
            m.addOnMapClickListener { latLng -> handleTap(m, latLng, slopPx) { tapHandler(it) } }
            map = m
        }
    }

    // The attribution ("i") button sits just under the search bar.
    LaunchedEffect(map, topPx) {
        map?.uiSettings?.setAttributionMargins(0, topPx + with(density) { 8.dp.roundToPx() }, with(density) { 12.dp.roundToPx() }, 0)
    }

    LaunchedEffect(style, pins) {
        style?.getSourceAs<GeoJsonSource>(SOURCE_ID)?.setGeoJson(pinsToFeatures(pins))
    }

    LaunchedEffect(map, camera, topPx, bottomPx) {
        val m = map ?: return@LaunchedEffect
        val update = cameraUpdateFor(camera, sidePx, topPx + sidePx / 2, bottomPx + sidePx / 2) ?: return@LaunchedEffect
        if (cameraPlaced) m.animateCamera(update, 700) else m.moveCamera(update)
        cameraPlaced = true
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        MapLibre.getInstance(context)
        val options = MapLibreMapOptions.createFromAttributes(context)
            // TextureView keeps the map in step with page animations and the panel drawn over it.
            .textureMode(true)
            .logoEnabled(false)
            .compassEnabled(false)
        MapView(context, options)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        var created = false
        var started = false
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> { mapView.onCreate(null); created = true }
                Lifecycle.Event.ON_START -> { mapView.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> { mapView.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> { mapView.onStop(); started = false }
                Lifecycle.Event.ON_DESTROY -> { mapView.onDestroy(); created = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            // The page closed while the app is still open: shut the map down in order.
            if (resumed) mapView.onPause()
            if (started) mapView.onStop()
            if (created) mapView.onDestroy()
        }
    }
    return mapView
}

private fun loadStyleJson(context: Context): String =
    context.assets.open(STYLE_ASSET).bufferedReader().use { it.readText() }

private fun handleTap(map: MapLibreMap, latLng: LatLng, slopPx: Float, onPin: (String) -> Unit): Boolean {
    val p = map.projection.toScreenLocation(latLng)
    val r = RectF(p.x - slopPx, p.y - slopPx, p.x + slopPx, p.y + slopPx)
    val feature = map.queryRenderedFeatures(r, LAYER_CLUSTER, LAYER_PIN).firstOrNull() ?: return false
    val point = feature.geometry() as? Point ?: return false
    val target = LatLng(point.latitude(), point.longitude())
    if (feature.hasProperty("point_count")) {
        val source = map.style?.getSourceAs<GeoJsonSource>(SOURCE_ID) ?: return false
        val zoom = runCatching { source.getClusterExpansionZoom(feature).toDouble() }
            .getOrDefault(map.cameraPosition.zoom + 2)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, zoom + 0.5), 600)
    } else {
        val id = feature.getStringProperty("id") ?: return false
        onPin(id)
    }
    return true
}

private fun pinsToFeatures(pins: List<MapPin>): FeatureCollection =
    FeatureCollection.fromFeatures(
        pins.map { pin ->
            Feature.fromGeometry(Point.fromLngLat(pin.lng, pin.lat)).apply {
                addStringProperty("id", pin.id)
                addStringProperty("name", pin.label)
                addNumberProperty("count", pin.count)
                addStringProperty("state", pin.state.key)
            }
        },
    )

private fun cameraUpdateFor(camera: MapCamera, side: Int, top: Int, bottom: Int): CameraUpdate? = when (camera) {
    is MapCamera.Center -> CameraUpdateFactory.newCameraPosition(
        CameraPosition.Builder()
            .target(LatLng(camera.lat, camera.lng))
            .zoom(camera.zoom)
            .padding(side.toDouble(), top.toDouble(), side.toDouble(), bottom.toDouble())
            .build(),
    )
    is MapCamera.Fit -> when {
        camera.points.isEmpty() -> null
        camera.points.size == 1 -> cameraUpdateFor(
            MapCamera.Center(camera.points[0].first, camera.points[0].second, camera.maxZoom),
            side, top, bottom,
        )
        else -> {
            val bounds = LatLngBounds.Builder().apply {
                camera.points.forEach { include(LatLng(it.first, it.second)) }
            }.build()
            CameraUpdateFactory.newLatLngBounds(bounds, side, top, side, bottom)
        }
    }
}

private fun addPlaceLayers(style: Style) {
    style.addSource(
        GeoJsonSource(
            SOURCE_ID,
            FeatureCollection.fromFeatures(emptyList()),
            GeoJsonOptions()
                .withCluster(true)
                .withClusterRadius(44)
                .withClusterMaxZoom(7)
                .withClusterProperty("sum", literal("+"), get("count")),
        ),
    )
    val isCluster = has("point_count")
    val isPin = not(has("point_count"))
    val state = get("state")
    val ink = KeptColors.Canvas.hex()
    val white = KeptColors.InkPrimary.hex()

    // Soft glow under the chosen place.
    style.addLayer(
        CircleLayer("kept-place-glow", SOURCE_ID)
            .withFilter(all(isPin, eq(state, PinState.SELECTED.key)))
            .withProperties(
                circleRadius(28f),
                circleColor(KeptColors.Accent.hex()),
                circleOpacity(0.22f),
                circleBlur(0.5f),
            ),
    )
    // Merged pins when zoomed out, showing the total number of promises.
    style.addLayer(
        CircleLayer(LAYER_CLUSTER, SOURCE_ID)
            .withFilter(isCluster)
            .withProperties(
                circleRadius(
                    switchCase(
                        eq(get("sum"), literal(0)), literal(9f),
                        step(get("sum"), literal(17f), stop(5, 20f), stop(10, 23f)),
                    ),
                ),
                circleColor(white),
                circleStrokeWidth(3f),
                circleStrokeColor(ink),
            ),
    )
    style.addLayer(
        SymbolLayer("kept-cluster-count", SOURCE_ID)
            .withFilter(all(isCluster, gt(get("sum"), literal(0))))
            .withProperties(
                textField(Expression.toString(get("sum"))),
                textFont(arrayOf(PIN_FONT)),
                textSize(13f),
                textColor(ink),
                textAllowOverlap(true),
                textIgnorePlacement(true),
            ),
    )
    // One pin per place: green when chosen, white when it matches, grey otherwise. Empty places get a small dot.
    style.addLayer(
        CircleLayer(LAYER_PIN, SOURCE_ID)
            .withFilter(isPin)
            .withProperties(
                circleRadius(
                    switchCase(
                        eq(get("count"), literal(0)), literal(7f),
                        match(state, literal(12f), stop(PinState.SELECTED.key, 17f), stop(PinState.ACTIVE.key, 14f)),
                    ),
                ),
                circleColor(
                    match(
                        state, literal(KeptColors.SurfaceElevated.hex()),
                        stop(PinState.SELECTED.key, KeptColors.Accent.hex()),
                        stop(PinState.ACTIVE.key, white),
                    ),
                ),
                circleStrokeWidth(3f),
                circleStrokeColor(ink),
            ),
    )
    style.addLayer(
        SymbolLayer("kept-place-count", SOURCE_ID)
            .withFilter(all(isPin, gt(get("count"), literal(0))))
            .withProperties(
                textField(Expression.toString(get("count"))),
                textFont(arrayOf(PIN_FONT)),
                textSize(12f),
                textColor(match(state, literal(ink), stop(PinState.DIM.key, KeptColors.InkSecondary.hex()))),
                textAllowOverlap(true),
                textIgnorePlacement(true),
            ),
    )
    style.addLayer(
        SymbolLayer("kept-place-label", SOURCE_ID)
            .withFilter(isPin)
            .withProperties(
                textField(get("name")),
                textFont(arrayOf(PIN_FONT)),
                textSize(12f),
                textAnchor(Property.TEXT_ANCHOR_TOP),
                textOffset(arrayOf(0f, 1.45f)),
                textColor(
                    match(
                        state, literal(white),
                        stop(PinState.DIM.key, KeptColors.InkSecondary.hex()),
                    ),
                ),
                textHaloColor(ink),
                textHaloWidth(1.6f),
            ),
    )
}

private fun androidx.compose.ui.graphics.Color.hex(): String {
    val argb = android.graphics.Color.argb(
        (alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt(),
    )
    return String.format("#%06X", argb and 0xFFFFFF)
}
