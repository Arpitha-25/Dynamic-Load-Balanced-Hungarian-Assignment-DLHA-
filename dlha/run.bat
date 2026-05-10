@echo off
echo ==========================================
echo   DLHA Food Delivery Optimization
echo   Build & Run Script (Windows)
echo ==========================================

where javac >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo.
    echo ERROR: javac not found. Please install JDK 11 or higher.
    echo.
    echo   Download from: https://adoptium.net
    echo   Or:            https://www.oracle.com/java/technologies/downloads/
    echo.
    echo   After installing, restart this terminal and try again.
    echo.
    pause
    exit /b 1
)

echo Found: 
javac -version

if not exist "out\classes" mkdir out\classes

echo.
echo Compiling sources...

set SOURCES=
for /r src %%f in (*.java) do set SOURCES=!SOURCES! "%%f"

setlocal enabledelayedexpansion
set SOURCES=
for /r src %%f in (*.java) do (
    set SOURCES=!SOURCES! "%%f"
    echo   %%f
)

javac -d out\classes -source 11 -target 11 !SOURCES!

if %ERRORLEVEL% neq 0 (
    echo Compilation failed!
    pause
    exit /b 1
)

echo.
echo Compilation successful!

echo Manifest-Version: 1.0 > out\MANIFEST.MF
echo Main-Class: dlha.ui.MainWindow >> out\MANIFEST.MF

echo Packaging JAR...
jar cfm out\DLHA.jar out\MANIFEST.MF -C out\classes .

echo.
echo Build complete! Launching application...
echo ==========================================
echo.

java -jar out\DLHA.jar

pause
