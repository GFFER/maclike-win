@echo off
setlocal
cd /d "%~dp0.."

where javac >nul 2>nul || (echo [ERROR] javac not found. Install JDK 22+ and add to PATH. & exit /b 1)
where jpackage >nul 2>nul || (echo [ERROR] jpackage not found. Install JDK 22+ and add to PATH. & exit /b 1)

if exist build rmdir /s /q build
mkdir build\classes build\jar

echo [1/3] javac ...
javac -encoding UTF-8 -d build\classes src\maclike\*.java || exit /b 1

echo [2/3] jar ...
jar --create --file build\jar\maclike.jar --main-class maclike.MacLike -C build\classes . || exit /b 1

echo [3/3] jpackage app-image ...
if exist dist rmdir /s /q dist
jpackage --type app-image --name MacLike --input build\jar --main-jar maclike.jar ^
  --main-class maclike.MacLike --dest dist ^
  --java-options "--enable-native-access=ALL-UNNAMED" --java-options "-Xmx96m" ^
  --add-modules java.desktop,java.logging --icon packaging\MacLike.ico ^
  --app-version 0.1.0 --vendor "MacLike OSS" --description "macOS-like display comfort for Windows" || exit /b 1

echo.
echo Done: dist\MacLike\MacLike.exe
endlocal
