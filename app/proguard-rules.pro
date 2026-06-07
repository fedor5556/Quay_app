# Quay ProGuard/R8 rules.
# sshj uses reflection to load crypto factories; keep its key/cipher classes and
# the BouncyCastle provider so release builds can still negotiate algorithms.
-keep class com.hierynomus.** { *; }
-keep class net.schmizz.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn org.slf4j.**

# sshj references some optional deps (e.g. ed25519 i2p, zlib) reflectively.
-dontwarn net.i2p.crypto.**
-dontwarn com.jcraft.**
