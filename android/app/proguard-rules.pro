# Peraturan R8 untuk MariSolat. Komponen manifes (receiver, service, activity) dikekalkan
# secara automatik oleh AAPT. Model Firestore dipetakan secara manual (dariPeta/kePeta),
# jadi tiada peraturan untuk refleksi Firestore diperlukan.

# kotlinx.serialization: serializer dijana oleh pemalam, tetapi dicari melalui
# Companion.serializer() semasa jalan; kekalkan supaya JSON API waktu solat tidak rosak.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class app.marisolat.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class app.marisolat.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class app.marisolat.**
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Glance: PenerimaWidgetWaktu dibuat oleh sistem melalui nama kelas dalam manifes (sudah
# dikekalkan); GlanceAppWidget dibuat oleh receiver melalui refleksi pembina lalai.
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { <init>(); }
