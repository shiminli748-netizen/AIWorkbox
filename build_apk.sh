#!/bin/bash
# Manual APK build script for AI Workbox
set -e

PROJECT_DIR=/home/z/my-project/AIWorkbox
APP_DIR=$PROJECT_DIR/app
SRC_DIR=$APP_DIR/src/main
LIB_DIR=$APP_DIR/libs
BUILD_DIR=$APP_DIR/build-manual

ANDROID_HOME=/tmp/android-sdk
BUILD_TOOLS=$ANDROID_HOME/build-tools/34.0.0
PLATFORM=$ANDROID_HOME/platforms/android-34
ANDROID_JAR=$PLATFORM/android.jar
JAVAC=/tmp/jdk-17.0.19+10/bin/javac

# Clean
rm -rf $BUILD_DIR
mkdir -p $BUILD_DIR/{gen,bin,classes}

echo "=== Step 1: Compile resources with aapt2 ==="
$BUILD_TOOLS/aapt2 compile --dir $SRC_DIR/res -o $BUILD_DIR/resources.zip 2>&1
echo "Resources compiled"

echo "=== Step 2: Link resources ==="
$BUILD_TOOLS/aapt2 link \
    -o $BUILD_DIR/bin/base.apk \
    --manifest $SRC_DIR/AndroidManifest.xml \
    -I $ANDROID_JAR \
    --java $BUILD_DIR/gen \
    --auto-add-overlay \
    $BUILD_DIR/resources.zip 2>&1
echo "Resources linked"

echo "=== Step 3: Compile Java sources ==="
FULL_CLASSPATH="$ANDROID_JAR"
for jar in $LIB_DIR/gson-2.10.1.jar $LIB_DIR/okhttp-4.12.0.jar $LIB_DIR/okio-jvm-3.6.0.jar $LIB_DIR/kotlin-stdlib-1.9.22.jar; do
    if [ -f "$jar" ]; then
        FULL_CLASSPATH="$FULL_CLASSPATH:$jar"
    fi
done

JAVA_FILES=$(find $SRC_DIR/java $BUILD_DIR/gen -name "*.java" -type f)
echo "Compiling $(echo "$JAVA_FILES" | wc -w) Java files..."

$JAVAC \
    -source 11 -target 11 \
    -classpath "$FULL_CLASSPATH" \
    -d $BUILD_DIR/classes \
    -sourcepath "$SRC_DIR/java:$BUILD_DIR/gen" \
    $JAVA_FILES 2>&1

echo "Java compiled"

echo "=== Step 4: Convert to DEX ==="
DEX_INPUTS=""
CLASS_FILES=$(find $BUILD_DIR/classes -name "*.class" -type f)
DEX_INPUTS="$CLASS_FILES"
for jar in $LIB_DIR/gson-2.10.1.jar $LIB_DIR/okhttp-4.12.0.jar $LIB_DIR/okio-jvm-3.6.0.jar $LIB_DIR/kotlin-stdlib-1.9.22.jar; do
    if [ -f "$jar" ]; then
        DEX_INPUTS="$DEX_INPUTS $jar"
    fi
done

$BUILD_TOOLS/d8 \
    --lib $ANDROID_JAR \
    --min-api 28 \
    --output $BUILD_DIR/bin \
    $DEX_INPUTS 2>&1

echo "DEX created"

echo "=== Step 5: Package APK ==="
cd $BUILD_DIR/bin
cp base.apk app-unsigned.apk
for dex in classes*.dex; do
    if [ -f "$dex" ]; then
        zip -u app-unsigned.apk "$dex" 2>/dev/null
    fi
done
echo "APK packaged"

echo "=== Step 6: Zipalign ==="
$BUILD_TOOLS/zipalign -f 4 app-unsigned.apk app-aligned.apk 2>&1
echo "APK aligned"

echo "=== Step 7: Sign APK ==="
KEYSTORE=$PROJECT_DIR/debug.keystore
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias aiworkbox \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass aiworkbox \
        -keypass aiworkbox \
        -dname "CN=AIWorkbox,O=AIWorkbox,L=Unknown,ST=Unknown,C=US" 2>&1
fi

$BUILD_TOOLS/apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias aiworkbox \
    --ks-pass pass:aiworkbox \
    --key-pass pass:aiworkbox \
    --out $BUILD_DIR/bin/app-release.apk \
    app-aligned.apk 2>&1
echo "APK signed"

OUTPUT_DIR=/home/z/my-project/download
mkdir -p $OUTPUT_DIR
cp $BUILD_DIR/bin/app-release.apk $OUTPUT_DIR/AIWorkbox-v1.0.0.apk

echo ""
echo "========================================="
echo "  BUILD COMPLETE!"
echo "========================================="
echo "APK: $OUTPUT_DIR/AIWorkbox-v1.0.0.apk"
ls -la $OUTPUT_DIR/AIWorkbox-v1.0.0.apk
