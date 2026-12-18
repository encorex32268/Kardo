# Keep zero-argument constructors of Jetpack Glance ActionCallback implementations
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
