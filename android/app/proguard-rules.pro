# Uyanik V2 — Version 4.1 R8 / ProGuard Keep Rules
# Preserves JNI reflection and native entry points for ONNX Runtime 1.22.0 and Sherpa-ONNX 2.0.3.

# Keep all native methods and their declaring classes
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# ONNX Runtime Mobile (1.22.0) JNI & runtime classes
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# Sherpa-ONNX (2.0.3 static-link AAR) JNI & Kotlin config classes accessed from C++
-keep class com.k2fsa.sherpa.onnx.** { *; }
-dontwarn com.k2fsa.sherpa.onnx.**

# Keep Kotlin metadata / coroutines reflection where needed
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keep class kotlin.Metadata { *; }

# Preserve Android manifest entry points
-keep public class com.uyanik.app.UyanikApplication
-keep public class com.uyanik.app.MainActivity
-keep public class com.uyanik.app.ui.QuestionActivity
-keep public class com.uyanik.app.call.UyanikScreeningService
-keep public class com.uyanik.app.call.CallStateReceiver
-keep public class com.uyanik.app.call.OngoingCallGuardReceiver
