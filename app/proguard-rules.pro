# Keep OpenVPN3 SWIG JNI & Tim06 VPNProtocols reflection/IPC contracts
-keep class net.openvpn.** { *; }
-keep class com.tim.openvpn.** { *; }
-keep class com.tim.basevpn.** { *; }
-keep class com.tencent.mmkv.** { *; }

# Keep WireGuard GoBackend JNI callbacks
-keep class com.wireguard.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep OkHttp / Parcelables
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature,InnerClasses,EnclosingMethod
