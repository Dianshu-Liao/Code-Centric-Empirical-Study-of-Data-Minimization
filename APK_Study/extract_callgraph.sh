#!/bin/bash

# Extract a call graph from an APK.
# Usage: ./extract_callgraph.sh <APK path> [output file path]

if [ $# -lt 1 ]; then
    echo "Usage: $0 <APK path> [output path]"
    echo "Example: $0 data/downloaded_apks/nz.eloque.foss_wallet_84.apk callgraph.txt"
    exit 1
fi

APK_PATH="$1"
OUTPUT_PATH="${2:-callgraph.txt}"

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$REPO_ROOT" || exit 1

if [ ! -f "$APK_PATH" ]; then
    echo "Error: APK not found: $APK_PATH"
    exit 1
fi

# Android SDK: use ANDROID_SDK, else ./platforms next to this script
if [ -z "$ANDROID_SDK" ]; then
    SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
    PLATFORMS_DIR="$SCRIPT_DIR/platforms"

    if [ -d "$PLATFORMS_DIR" ]; then
        ANDROID_SDK="$PLATFORMS_DIR"
    else
        echo "Error: platforms directory not found: $PLATFORMS_DIR"
        echo "Place a platforms folder next to this script, or set ANDROID_SDK."
        exit 1
    fi
fi

echo "APK: $APK_PATH"
echo "Android SDK: $ANDROID_SDK"
echo "Output: $OUTPUT_PATH"
echo ""

cd FlowDroid-2.14 || {
    echo "Error: cannot cd to FlowDroid directory"
    exit 1
}

if [ ! -f "soot-infoflow-android/target/soot-infoflow-android-classes.jar" ]; then
    echo "Building FlowDroid (first run may take a few minutes)..."
    mvn clean install -DskipTests -U || {
        echo "Warning: FlowDroid build failed; trying existing build..."
        if [ ! -f "soot-infoflow-android/target/soot-infoflow-android-classes.jar" ]; then
            echo "Error: FlowDroid jar not found. Build manually or fix dependencies."
            echo "Hint: build Soot first, or use a prebuilt FlowDroid."
        exit 1
        fi
    }
    echo "FlowDroid build done; subsequent runs use the jar."
else
    echo "Using existing FlowDroid jar (skip build)."
fi

cd ..
if [ ! -f "ExtractCallGraph.class" ]; then
    echo "Compiling ExtractCallGraph (first run)..."
    javac -cp "FlowDroid-2.14/soot-infoflow-android/target/soot-infoflow-android-classes.jar:FlowDroid-2.14/soot-infoflow/target/soot-infoflow-classes.jar:$(find FlowDroid-2.14 -name '*.jar' | tr '\n' ':')" ExtractCallGraph.java || {
        echo "Error: javac failed"
        exit 1
    }
    echo "ExtractCallGraph compiled; later runs use the .class file."
else
    echo "Using existing ExtractCallGraph.class (skip compile)."
fi

echo "Running call graph extraction..."
JAVA_OPTS="${JAVA_OPTS:--Xms2g -Xmx8g -XX:+UseG1GC -XX:MaxGCPauseMillis=500 -XX:TieredStopAtLevel=1}"
java $JAVA_OPTS -cp ".:FlowDroid-2.14/soot-infoflow-android/target/soot-infoflow-android-classes.jar:FlowDroid-2.14/soot-infoflow/target/soot-infoflow-classes.jar:$(find FlowDroid-2.14 -name '*.jar' | tr '\n' ':')" ExtractCallGraph "$APK_PATH" "$ANDROID_SDK" "$OUTPUT_PATH"

echo ""
echo "Done."
