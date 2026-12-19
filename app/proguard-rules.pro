# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# jaudiotagger (reflexão / formatos de tag)
-keep class org.jaudiotagger.** { *; }
-dontwarn org.jaudiotagger.**
-dontwarn java.awt.**
-dontwarn javax.swing.**

# Preserva metadados de assinatura/anotações usados por APIs e bibliotecas durante reflexão.
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Workaround para o VerifyError do R8 no composable extenso da tela Configurações.
# Impede que o método seja removido, renomeado ou otimizado.
-keep class com.tolete.player.ui.SettingsScreenKt {
    public static void SettingsScreen(...);
}

# Pontes JNI: nomes de classe e métodos nativos devem continuar idênticos aos símbolos nativos.
-keep class com.tolete.player.visualizer.ProjectMNative { native <methods>; }
-keep class androidx.media3.decoder.ffmpeg.FfmpegLibrary { native <methods>; }
-keep class androidx.media3.decoder.ffmpeg.FfmpegAudioDecoder { native <methods>; }
-keep class androidx.media3.decoder.ffmpeg.DsdFfmpegBridge { native <methods>; }

# O código nativo do FFmpeg procura este callback pelo nome e pela assinatura Java.
-keepclassmembers class androidx.media3.decoder.ffmpeg.FfmpegAudioDecoder {
    private java.nio.ByteBuffer growOutputBuffer(androidx.media3.decoder.SimpleDecoderOutputBuffer, int);
}
