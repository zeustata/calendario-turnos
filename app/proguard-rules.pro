# Reglas mínimas de R8/ProGuard para CalendarioDeTurno Gijón
-keepattributes *Annotation*
-keepclassmembers class * extends android.app.Activity {
    public void *(android.view.View);
}
-keepclassmembers class * extends android.content.BroadcastReceiver {
    public <init>();
}
# Mantener nombres de campos JSON/enums usados internamente
-keep enum com.zeustata.calendarioturnos.** { *; }
-keep enum com.zeustata.calendarioturnos.engine.** { *; }
