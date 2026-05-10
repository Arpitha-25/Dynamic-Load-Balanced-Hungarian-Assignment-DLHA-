#!/bin/bash
# DLHA - Dynamic Load-Balanced Hungarian Assignment
# Build & Run Script for Linux/macOS
# Requires: JDK 11+ (javac must be in PATH)

set -e

echo "=========================================="
echo "  DLHA Food Delivery Optimization"
echo "  Build & Run Script"
echo "=========================================="

# Check for javac
if ! command -v javac &> /dev/null; then
    echo ""
    echo "ERROR: javac not found. Please install JDK 11 or higher."
    echo ""
    echo "  Ubuntu/Debian:  sudo apt install default-jdk"
    echo "  macOS:          brew install openjdk"
    echo "  Fedora:         sudo dnf install java-latest-openjdk-devel"
    echo "  Windows:        Use run.bat instead, or install from https://adoptium.net"
    echo ""
    exit 1
fi

JAVAC_VERSION=$(javac -version 2>&1 | awk '{print $2}' | cut -d. -f1)
echo "Found javac version: $(javac -version 2>&1)"

# Create output directories
mkdir -p out/classes
mkdir -p out

# Find all source files
SOURCES=$(find src -name "*.java" | sort)
echo ""
echo "Compiling sources..."
echo "$SOURCES" | while read f; do echo "  $f"; done

javac -d out/classes -source 11 -target 11 $SOURCES

if [ $? -ne 0 ]; then
    echo "Compilation failed!"
    exit 1
fi

echo ""
echo "Compilation successful!"

# Create manifest
cat > out/MANIFEST.MF << EOF
Manifest-Version: 1.0
Main-Class: dlha.ui.MainWindow
EOF

# Package JAR
echo "Packaging JAR..."
jar cfm out/DLHA.jar out/MANIFEST.MF -C out/classes .

echo ""
echo "Build complete! Launching application..."
echo "=========================================="
echo ""

java -jar out/DLHA.jar
