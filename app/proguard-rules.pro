# ML Kit Barcode Scanning (modèle embarqué)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_**

# Room
-keep class com.wolnerman.courses.data.** { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**
