# Keep Room, Hilt, Retrofit, and Kotlinx Serialization models
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepattributes *Annotation*, InnerClasses
-dontwarn org.opencv.**

