# LandscapeIN — aturan ProGuard/R8 rilis (minify ON).
# Prinsip: keep selektif per pustaka refleksi; sisanya dioptimalkan.

# Jejak crash terbaca (nama berkas disamarkan).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room: entities + DAO + database (nama tabel/kolom via anotasi).
-keep class com.snsnursery.landscapein.data.local.** { *; }
-keep class androidx.room.** { *; }
-keepattributes RuntimeVisibleAnnotations

# Moshi codegen: model @JsonClass + adapter hasil generate.
-keep @com.squareup.moshi.JsonClass class *
-keep class **JsonAdapter { *; }
-keepclasseswithmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Retrofit/OkHttp: antarmuka API + anotasi HTTP.
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep class retrofit2.** { *; }

# ARCore + SceneView/Filament: pemuatan native + anotasi runtime.
-keep class com.google.ar.core.** { *; }
-keep class io.github.sceneview.** { *; }
-keep class com.google.android.filament.** { *; }

# CameraX: hindari strip provider/future (defensif; lib sudah bawa rules).
-keep class androidx.camera.** { *; }

# Data class UiState/snapshot: dibaca lintas modul + persistensi JSON/org.json.
-keep class com.snsnursery.landscapein.ui.LandscapeUiState { *; }
-keep class com.snsnursery.landscapein.ui.GantiAiUiState { *; }
-keep class com.snsnursery.landscapein.ui.StatusTahapZona* { *; }
-keep class com.snsnursery.landscapein.ui.TahapZonaUiState { *; }
-keep class com.snsnursery.landscapein.ui.chat.ChatStudioState { *; }
-keep class com.snsnursery.landscapein.ui.session.** { *; }
-keep class com.snsnursery.landscapein.data.model.** { *; }
-keep class com.snsnursery.landscapein.ai.render.RenderTurn { *; }

# Parcelable/Serializable proyek (current + masa depan).
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
