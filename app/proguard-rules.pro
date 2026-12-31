# Regole predefinite di AGP + quelle incluse nelle librerie (Compose, Coil, Media3) sono sufficienti.

# ML Kit (ricerca intelligente): i componenti vengono creati per riflessione e il modello
# chiama codice Java dal nativo. Senza queste regole R8 li rimuove e il riconoscimento non parte.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_** { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-dontwarn com.google.mlkit.**
