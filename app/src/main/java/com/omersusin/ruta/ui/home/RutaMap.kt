package com.omersusin.ruta.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val LIBERTY_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val NOW_SOURCE = "ruta-now"
private const val NOW_HALO_LAYER = "ruta-now-halo"
private const val NOW_LAYER = "ruta-now-dot"
private const val ROUTE_SOURCE = "ruta-today-route"
private const val ROUTE_CASING_LAYER = "ruta-today-route-casing"
private const val ROUTE_LAYER = "ruta-today-route-line"

// Fallback camera until the first GPS fix (roughly Türkiye center, zoomed out).
private val FALLBACK_CENTER = LatLng(39.0, 35.0)

/**
 * Full-bleed MapLibre map (OpenFreeMap liberty style, no API key).
 *
 * Shows a coral "now" dot (with halo) at [nowPoint] and centers on the
 * first fix only — later fixes move the dot, never yank the camera.
 * The today-route layers exist but stay empty until workout recording
 * feeds real GPS points into them (TODO(workout-route)).
 * Attribution is shown by the SDK itself, as OpenFreeMap/OSM require.
 */
@Composable
fun RutaMap(nowPoint: LatLng?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).also { it.onCreate(null) }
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

    var libreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var nowSource by remember { mutableStateOf<GeoJsonSource?>(null) }
    var centeredOnce by remember { mutableStateOf(false) }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            libreMap = map
            map.uiSettings.apply {
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isCompassEnabled = false
            }
            map.setStyle(LIBERTY_STYLE_URL) { style ->
                val now = GeoJsonSource(
                    NOW_SOURCE,
                    FeatureCollection.fromFeatures(emptyList<Feature>()),
                )
                style.addSource(now)
                nowSource = now
                style.addLayer(
                    CircleLayer(NOW_HALO_LAYER, NOW_SOURCE).withProperties(
                        PropertyFactory.circleRadius(14f),
                        PropertyFactory.circleColor("#E8502F"),
                        PropertyFactory.circleOpacity(0.22f),
                    ),
                )
                style.addLayer(
                    CircleLayer(NOW_LAYER, NOW_SOURCE).withProperties(
                        PropertyFactory.circleRadius(8f),
                        PropertyFactory.circleColor("#E8502F"),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(3f),
                    ),
                )
                style.addSource(
                    GeoJsonSource(
                        ROUTE_SOURCE,
                        FeatureCollection.fromFeatures(emptyList<Feature>()),
                    ),
                )
                style.addLayer(
                    LineLayer(ROUTE_CASING_LAYER, ROUTE_SOURCE).withProperties(
                        PropertyFactory.lineColor("#FFFFFF"),
                        PropertyFactory.lineWidth(7f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                style.addLayer(
                    LineLayer(ROUTE_LAYER, ROUTE_SOURCE).withProperties(
                        PropertyFactory.lineColor("#E8502F"),
                        PropertyFactory.lineWidth(4.5f),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                    ),
                )
                map.cameraPosition = CameraPosition.Builder()
                    .target(FALLBACK_CENTER)
                    .zoom(10.0)
                    .build()
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = {
            val point = nowPoint
            if (point != null) {
                nowSource?.setGeoJson(
                    FeatureCollection.fromFeatures(
                        listOf(
                            Feature.fromGeometry(
                                Point.fromLngLat(point.longitude, point.latitude),
                            ),
                        ),
                    ),
                )
                val map = libreMap
                if (map != null && !centeredOnce) {
                    centeredOnce = true
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 15.0))
                }
            }
        },
    )
}
