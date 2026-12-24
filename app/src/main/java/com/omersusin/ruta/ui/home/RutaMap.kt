package com.omersusin.ruta.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.omersusin.ruta.R
import com.omersusin.ruta.ui.components.LocalRutaGlassBackdrop
import com.omersusin.ruta.ui.components.RutaButton
import com.omersusin.ruta.ui.components.RutaButtonVariant
import com.omersusin.ruta.ui.components.RutaCard
import com.omersusin.ruta.ui.components.RutaGlassBackdropState
import com.omersusin.ruta.ui.theme.RutaThemeTokens
import com.omersusin.ruta.ui.theme.RutaType
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMap.OnCameraIdleListener
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

// Positron (muted Carto light) instead of Liberty: pale roads, quiet labels,
// so the coral route is the only saturated thing on screen (design D rule).
// All three styles are bundled so the Bengali font faces (font-faces) apply in
// light and dark; dark styles are re-colored with design/tokens.json map.dark.
private const val LIGHT_STYLE_ASSET = "map_style_light.json"
private const val DARK_STYLE_ASSET = "map_style_dark.json"
private const val AMOLED_STYLE_ASSET = "map_style_amoled.json"
private const val NOW_SOURCE = "ruta-now"
private const val NOW_HALO_LAYER = "ruta-now-halo"
private const val NOW_LAYER = "ruta-now-dot"
private const val ROUTE_SOURCE = "ruta-today-route"
private const val ROUTE_CASING_LAYER = "ruta-today-route-casing"
private const val ROUTE_LAYER = "ruta-today-route-line"
private const val BREAK_SOURCE = "ruta-breaks"
private const val BREAK_LAYER = "ruta-breaks-layer"
private const val MARKER_SOURCE = "ruta-markers"
private const val MARKER_LAYER = "ruta-markers-layer"

// Fallback camera until the first GPS fix (Bangladesh center, whole-country view).
private val FALLBACK_CENTER = LatLng(23.6850, 90.3563)
private const val FALLBACK_ZOOM = 5.5

/**
 * MapView that returns a blank overlay bitmap for MapLibre snapshots and
 * keeps parent scroll views from stealing pan/zoom gestures on the map.
 */
private class RutaMapView(context: Context) : MapView(context) {
    override fun getViewContent(): Bitmap? =
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                parent?.requestDisallowInterceptTouchEvent(false)
        }
        return super.dispatchTouchEvent(ev)
    }
}

/**
 * Captures the map viewport for the frosted glass controls. MapLibre's
 * snapshot readback is expensive, so requests are serialized and at most
 * one is in flight; camera idle and the live follow loop drive refreshes.
 */
private class GlassSnapshotRequester(
    private val mapView: MapView,
    private val map: MapLibreMap,
    private val backdrop: RutaGlassBackdropState,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var inFlight = false
    private var released = false
    private val timeout = Runnable { inFlight = false }
    private val idleListener = OnCameraIdleListener { request() }

    fun attach() {
        map.addOnCameraIdleListener(idleListener)
    }

    fun detach() {
        released = true
        map.removeOnCameraIdleListener(idleListener)
        handler.removeCallbacks(timeout)
    }

    fun request() {
        if (inFlight || released || mapView.isDestroyed) return
        inFlight = true
        handler.postDelayed(timeout, 2500L)
        map.snapshot { bitmap ->
            handler.post {
                handler.removeCallbacks(timeout)
                inFlight = false
                if (!released && !mapView.isDestroyed) {
                    backdrop.updateSnapshot(bitmap)
                }
            }
        }
    }
}

/**
 * Full-bleed MapLibre map (OpenFreeMap Positron in light, bundled dark
 * Positron re-colored from design tokens; no API key).
 *
 * Shows a coral "now" dot (with halo) at [nowPoint] and draws [routePoints]
 * as a coral line with a paper casing. With [followLocation] the camera
 * follows every fix (live workout); otherwise it centers on the first fix
 * only and then leaves the camera alone. [recenterSignal] bumps the camera
 * back onto [nowPoint] with the 320ms route timing; the app draws its own
 * square OSM credit above the panel. [viewportBottomPadding] keeps the camera
 * center in the map area above a bottom sheet. [onScaleChanged] reports the
 * current meters per pixel at the camera target so the scale chip can follow
 * zooming and panning.
 */
@Composable
fun RutaMap(
    nowPoint: LatLng?,
    routePoints: List<LatLng> = emptyList(),
    routeSegments: List<List<LatLng>> = emptyList(),
    breakPoints: List<LatLng> = emptyList(),
    markerPoints: List<LatLng> = emptyList(),
    fitBoundsPoints: List<LatLng> = emptyList(),
    followLocation: Boolean = false,
    autoCenterOnNow: Boolean = true,
    recenterSignal: Int = 0,
    viewportBottomPadding: Dp = 0.dp,
    onScaleChanged: (Double) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val tokens = RutaThemeTokens.extended
    val glassBackdrop = LocalRutaGlassBackdrop.current
    val darkStyle = tokens.isDark
    val amoledStyle = tokens.isAmoled
    val routeColor = tokens.coral.toArgb()
    val routeUnder = tokens.mapRouteUnder.toArgb()
    val breakColor = tokens.amber.toArgb()
    val markerColor = tokens.markerViolet.toArgb()
    val context = LocalContext.current
    var retryKey by remember { mutableIntStateOf(0) }
    // A theme switch recreates the MapView so the whole style, overlays and
    // caches rebuild in the new palette; toggling theme is rare.
    val mapView = remember(retryKey, darkStyle, amoledStyle) {
        MapLibre.getInstance(context.applicationContext)
        RutaMapView(context).also { it.onCreate(null) }
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(mapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    var libreMap by remember(mapView) { mutableStateOf<MapLibreMap?>(null) }
    var nowSource by remember(mapView) { mutableStateOf<GeoJsonSource?>(null) }
    var routeSource by remember(mapView) { mutableStateOf<GeoJsonSource?>(null) }
    var breakSource by remember(mapView) { mutableStateOf<GeoJsonSource?>(null) }
    var markerSource by remember(mapView) { mutableStateOf<GeoJsonSource?>(null) }
    var centeredOnce by remember(mapView) { mutableStateOf(false) }
    var lastDrawnNowPoint by remember(mapView) { mutableStateOf<LatLng?>(null) }
    var nowCleared by remember(mapView) { mutableStateOf(false) }
    var lastFollowedPoint by remember(mapView) { mutableStateOf<LatLng?>(null) }
    var lastDrawnSegments by remember(mapView) { mutableStateOf<List<List<LatLng>>?>(null) }
    var lastFittedPoints by remember(mapView) { mutableStateOf<List<LatLng>?>(null) }
    var lastDrawnBreaks by remember(mapView) { mutableStateOf<List<LatLng>?>(null) }
    var lastDrawnMarkers by remember(mapView) { mutableStateOf<List<LatLng>?>(null) }
    val currentNowPoint by rememberUpdatedState(nowPoint)
    val currentAutoCenterOnNow by rememberUpdatedState(autoCenterOnNow)
    val currentOnScaleChanged by rememberUpdatedState(onScaleChanged)
    var styleLoaded by remember(mapView) { mutableStateOf(false) }
    var showLoadError by remember(mapView) { mutableStateOf(false) }
    val density = LocalDensity.current
    val bottomPaddingPx = with(density) { viewportBottomPadding.roundToPx() }
    val fitPaddingPx = with(density) { 36.dp.roundToPx() }
    var lastBottomPaddingPx by remember(mapView) { mutableIntStateOf(-1) }
    var mapSizeTick by remember(mapView) { mutableIntStateOf(0) }

    val snapshotRequester = remember(mapView, libreMap, styleLoaded, glassBackdrop) {
        val map = libreMap
        val backdrop = glassBackdrop
        if (map != null && styleLoaded && backdrop != null) {
            GlassSnapshotRequester(mapView, map, backdrop)
        } else {
            null
        }
    }

    DisposableEffect(snapshotRequester) {
        val requester = snapshotRequester
        if (requester == null) {
            onDispose { }
        } else {
            requester.attach()
            onDispose { requester.detach() }
        }
    }

    DisposableEffect(libreMap, mapView) {
        val map = libreMap
        if (map == null) {
            onDispose { }
        } else {
            val listener = OnCameraIdleListener {
                val target = map.cameraPosition.target
                if (target != null) {
                    currentOnScaleChanged(
                        map.projection.getMetersPerPixelAtLatitude(target.latitude),
                    )
                }
            }
            map.addOnCameraIdleListener(listener)
            onDispose { map.removeOnCameraIdleListener(listener) }
        }
    }

    LaunchedEffect(snapshotRequester, followLocation) {
        val requester = snapshotRequester ?: return@LaunchedEffect
        delay(600)
        requester.request()
        if (followLocation) {
            while (isActive) {
                delay(1000)
                requester.request()
            }
        } else {
            // Tiles can still be streaming in when the first snapshot lands.
            delay(1200)
            requester.request()
        }
    }

    LaunchedEffect(
        snapshotRequester,
        routePoints.size,
        routeSegments.sumOf { it.size },
        breakPoints.size,
        markerPoints.size,
        nowPoint != null,
    ) {
        val requester = snapshotRequester ?: return@LaunchedEffect
        if (followLocation) return@LaunchedEffect
        delay(600)
        requester.request()
    }

    LaunchedEffect(recenterSignal) {
        if (recenterSignal == 0) return@LaunchedEffect
        val point = currentNowPoint ?: return@LaunchedEffect
        libreMap?.animateCamera(
            CameraUpdateFactory.newLatLngZoom(point, 15.0),
            320,
        )
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            libreMap = map
            map.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isCompassEnabled = false
                // The app draws its own square OpenStreetMap credit above
                // the panel, so the SDK logo row cannot collide with the
                // map scale chip. The credit opens the copyright page.
                isLogoEnabled = false
                isAttributionEnabled = false
            }
            val asset = when {
                !darkStyle -> LIGHT_STYLE_ASSET
                amoledStyle -> AMOLED_STYLE_ASSET
                else -> DARK_STYLE_ASSET
            }
            val json = context.assets.open(asset)
                .bufferedReader()
                .use { it.readText() }
            val styleBuilder = Style.Builder().fromJson(json)
            map.setStyle(styleBuilder) { style ->
                val now = GeoJsonSource(
                    NOW_SOURCE,
                    FeatureCollection.fromFeatures(emptyList<Feature>()),
                )
                style.addSource(now)
                nowSource = now
                style.addLayer(
                    CircleLayer(NOW_HALO_LAYER, NOW_SOURCE).withProperties(
                        PropertyFactory.circleRadius(14f),
                        PropertyFactory.circleColor(routeColor),
                        PropertyFactory.circleOpacity(0.20f),
                    ),
                )
                style.addLayer(
                    CircleLayer(NOW_LAYER, NOW_SOURCE).withProperties(
                        PropertyFactory.circleRadius(7f),
                        PropertyFactory.circleColor(routeColor),
                        PropertyFactory.circleStrokeColor(routeUnder),
                        PropertyFactory.circleStrokeWidth(3f),
                    ),
                )
                val route = GeoJsonSource(
                    ROUTE_SOURCE,
                    FeatureCollection.fromFeatures(emptyList<Feature>()),
                )
                style.addSource(route)
                routeSource = route
                style.addLayer(
                    LineLayer(ROUTE_CASING_LAYER, ROUTE_SOURCE).withProperties(
                        PropertyFactory.lineColor(routeUnder),
                        PropertyFactory.lineWidth(10f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                style.addLayer(
                    LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
                        PropertyFactory.lineColor(routeColor),
                        PropertyFactory.lineWidth(4f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                val breaks = GeoJsonSource(
                    BREAK_SOURCE,
                    FeatureCollection.fromFeatures(emptyList<Feature>()),
                )
                style.addSource(breaks)
                breakSource = breaks
                style.addLayer(
                    CircleLayer(BREAK_LAYER, BREAK_SOURCE).withProperties(
                        PropertyFactory.circleRadius(9f),
                        PropertyFactory.circleColor(breakColor),
                        PropertyFactory.circleStrokeColor(routeUnder),
                        PropertyFactory.circleStrokeWidth(2.5f),
                    ),
                )
                val markers = GeoJsonSource(
                    MARKER_SOURCE,
                    FeatureCollection.fromFeatures(emptyList<Feature>()),
                )
                style.addSource(markers)
                markerSource = markers
                style.addLayer(
                    CircleLayer(MARKER_LAYER, MARKER_SOURCE).withProperties(
                        PropertyFactory.circleRadius(9f),
                        PropertyFactory.circleColor(markerColor),
                        PropertyFactory.circleStrokeColor(routeUnder),
                        PropertyFactory.circleStrokeWidth(2.5f),
                    ),
                )
                map.cameraPosition = CameraPosition.Builder()
                    .target(FALLBACK_CENTER)
                    .zoom(FALLBACK_ZOOM)
                    .build()
                currentOnScaleChanged(
                    map.projection.getMetersPerPixelAtLatitude(FALLBACK_CENTER.latitude),
                )
                styleLoaded = true
                // A fix may have arrived before the style finished loading;
                // center on it now that the camera actually sticks.
                val point = currentNowPoint
                if (point != null && !centeredOnce && currentAutoCenterOnNow) {
                    centeredOnce = true
                    lastFollowedPoint = point
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 15.0))
                }
            }
        }
    }

    // If the style never loads (offline, tile server unreachable), say so
    // instead of showing a silent blank map; retry recreates the MapView.
    LaunchedEffect(mapView) {
        delay(12_000L)
        if (!styleLoaded) showLoadError = true
    }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) mapSizeTick += 1
            }
            .onGloballyPositioned { coordinates ->
                glassBackdrop?.updateMapBounds(coordinates.boundsInRoot())
            },
    ) {
    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize(),
        update = {
            val map = libreMap
            val sizeTick = mapSizeTick
            if (map != null && styleLoaded) {
                val targetPadding = bottomPaddingPx.coerceIn(
                    0,
                    (mapView.height - 1).coerceAtLeast(0),
                )
                if (targetPadding != lastBottomPaddingPx) {
                    lastBottomPaddingPx = targetPadding
                    map.setPadding(0, 0, 0, targetPadding)
                }
            }
            if (fitBoundsPoints.isNotEmpty() && fitBoundsPoints != lastFittedPoints) {
                if (map != null && styleLoaded && mapView.width > 0 && mapView.height > 0 && sizeTick >= 0) {
                    val first = fitBoundsPoints.first()
                    val singleLocation = fitBoundsPoints.all {
                        it.latitude == first.latitude && it.longitude == first.longitude
                    }
                    val fitted = runCatching {
                        if (singleLocation) {
                            map.moveCamera(CameraUpdateFactory.newLatLngZoom(first, 15.0))
                        } else {
                            val boundsBuilder = LatLngBounds.Builder()
                            fitBoundsPoints.forEach { boundsBuilder.include(it) }
                            val maxPad = (minOf(mapView.width, mapView.height) / 4).coerceAtLeast(0)
                            val pad = fitPaddingPx.coerceAtMost(maxPad)
                            map.moveCamera(
                                CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), pad),
                            )
                        }
                    }.isSuccess
                    if (fitted) {
                        lastFittedPoints = fitBoundsPoints
                    }
                }
            }
            if (markerPoints != lastDrawnMarkers) {
                val source = markerSource
                if (source != null) {
                    lastDrawnMarkers = markerPoints
                    source.setGeoJson(
                        FeatureCollection.fromFeatures(
                            markerPoints.map {
                                Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude))
                            },
                        ),
                    )
                }
            }
            if (breakPoints != lastDrawnBreaks) {
                val source = breakSource
                if (source != null) {
                    lastDrawnBreaks = breakPoints
                    source.setGeoJson(
                        FeatureCollection.fromFeatures(
                            breakPoints.map {
                                Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude))
                            },
                        ),
                    )
                }
            }
            // Multi-segment mode (cumulative map) draws each walk as its
            // own line; single-route mode wraps [routePoints] as one segment.
            val effectiveSegments = if (routeSegments.isNotEmpty()) {
                routeSegments
            } else {
                listOf(routePoints)
            }
            if (effectiveSegments != lastDrawnSegments) {
                val source = routeSource
                if (source != null) {
                    lastDrawnSegments = effectiveSegments
                    val features = effectiveSegments
                        .filter { it.size >= 2 }
                        .map { segment ->
                            Feature.fromGeometry(
                                LineString.fromLngLats(
                                    segment.map {
                                        Point.fromLngLat(it.longitude, it.latitude)
                                    },
                                ),
                            )
                        }
                    source.setGeoJson(FeatureCollection.fromFeatures(features))
                }
            }
            val point = nowPoint
            if (point == null) {
                val source = nowSource
                if (source != null && !nowCleared) {
                    source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
                    lastDrawnNowPoint = null
                    nowCleared = true
                }
            } else {
                val source = nowSource
                if (source != null && (point != lastDrawnNowPoint || nowCleared)) {
                    source.setGeoJson(
                        FeatureCollection.fromFeatures(
                            listOf(
                                Feature.fromGeometry(
                                    Point.fromLngLat(point.longitude, point.latitude),
                                ),
                            ),
                        ),
                    )
                    lastDrawnNowPoint = point
                    nowCleared = false
                }
                if (map != null && styleLoaded && autoCenterOnNow) {
                    if (!centeredOnce) {
                        centeredOnce = true
                        lastFollowedPoint = point
                        map.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 15.0))
                    } else if (followLocation && point != lastFollowedPoint) {
                        lastFollowedPoint = point
                        map.animateCamera(CameraUpdateFactory.newLatLng(point), 250)
                    }
                }
            }
        },
    )

        if (showLoadError && !styleLoaded) {
            val tokens = RutaThemeTokens.extended
            RutaCard(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.map_load_error_title),
                        style = RutaType.heading,
                        color = tokens.ink,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.map_load_error_body),
                        style = RutaType.small,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    RutaButton(
                        text = stringResource(R.string.map_retry),
                        onClick = { retryKey++ },
                        variant = RutaButtonVariant.Ink,
                        fillWidth = false,
                    )
                }
            }
        }
    }
}
