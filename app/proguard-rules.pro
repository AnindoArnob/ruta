# Ruta R8 keep rules.
# MapLibre ships consumer rules in its AAR; these cover known gaps
# (LocalGlyphRasterizer looked up reflectively, MapRenderer native fields).
# TODO(release): run the r8-analyzer skill and shrink these to the minimum.
-keep class org.maplibre.android.text.LocalGlyphRasterizer { *; }
-keepclassmembers class org.maplibre.android.maps.renderer.MapRenderer {
    <fields>;
}
-dontwarn org.maplibre.android.jni.**

# Room: database subclasses are instantiated by generated code.
-keep class * extends androidx.room.RoomDatabase {
    <init>(...);
}

# Coroutines: keep annotations/signatures the runtime inspects.
-keepattributes Signature,InnerClasses,EnclosingMethod
-dontwarn kotlinx.coroutines.**

# Kotlin metadata that serialization/reflection-adjacent code may read.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
