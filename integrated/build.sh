#!/bin/bash
set -eu
umask 077
test -f input.apk
echo "1440dacb5f574e5fa2a4d0010914e056543e2667395cad8978a662e0db8cf890  input.apk" | sha256sum -c -
convert assets/launcher.webp logo.png
mkdir -p kc
get(){
 curl -fsSL --retry 2 --max-time 220 -o "$1" "$2" && echo "$1 $(stat -c%s "$1")" || echo "FAILED $1"
}
get build.zip https://dl.google.com/android/repository/build-tools_r35_linux.zip &
get platform.zip https://dl.google.com/android/repository/platform-35_r02.zip &
get ecj.jar https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.40.0/ecj-3.40.0.jar &
get guava.jar https://repo.maven.apache.org/maven2/com/google/guava/guava/33.3.1-jre/guava-33.3.1-jre.jar &
get dex.jar https://dl.google.com/dl/android/maven2/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar &
for item in kotlin-compiler-embeddable kotlin-stdlib kotlin-script-runtime kotlin-reflect kotlin-daemon-embeddable; do get kc/$item.jar https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/$item/2.1.21/$item-2.1.21.jar & done
get kc/ann.jar https://repo.maven.apache.org/maven2/org/jetbrains/annotations/13.0/annotations-13.0.jar &
get kc/trove.jar https://repo.maven.apache.org/maven2/org/jetbrains/intellij/deps/trove4j/1.0.20200330/trove4j-1.0.20200330.jar &
get kc/cor.jar https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.8.0/kotlinx-coroutines-core-jvm-1.8.0.jar &
wait
sha256sum -c tools.sha256
unzip -oq build.zip; unzip -oq platform.zip '*/android.jar'; ln -sf android-35/android.jar android.jar; ln -sfn android-15 bt
bash merge
bash compile
bash makeapk
python3 verify.py
