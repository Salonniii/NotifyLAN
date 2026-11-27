@echo off
REM ===== NotifyLAN - compile and create the two JAR files =====
cd /d "%~dp0"

if exist out rmdir /s /q out
if exist dist\server rmdir /s /q dist\server
if exist dist\client rmdir /s /q dist\client
mkdir out\classes dist\server dist\client

echo Compiling...
dir /s /b src\*.java > out\sources.txt
javac --release 17 -encoding UTF-8 -d out\classes @out\sources.txt
if errorlevel 1 ( echo COMPILE FAILED & pause & exit /b 1 )
xcopy /e /i /y resources out\classes >nul

echo Main-Class: com.notifylan.server.ServerApp> out\server-manifest.txt
echo Class-Path: mysql-connector-j.jar>> out\server-manifest.txt
echo Main-Class: com.notifylan.client.ClientApp> out\client-manifest.txt

jar cfm dist\server\NotifyLAN-Server.jar out\server-manifest.txt -C out\classes .
jar cfm dist\client\NotifyLAN-Client.jar out\client-manifest.txt -C out\classes .

if exist lib\mysql-connector-j.jar (
    copy /y lib\mysql-connector-j.jar dist\server\ >nul
) else (
    echo WARNING: lib\mysql-connector-j.jar not found - server will run without MySQL
)

echo.
echo Done:  dist\server\NotifyLAN-Server.jar   dist\client\NotifyLAN-Client.jar
