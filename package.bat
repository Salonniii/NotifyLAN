@echo off
REM ===== NotifyLAN - build Windows app folders (NotifyLAN-Server.exe / NotifyLAN-Client.exe) =====
REM Uses jpackage --type app-image (needs only the JDK, no WiX).
REM The setup .exe installers are then made with Inno Setup (installer\*.iss).
cd /d "%~dp0"

call build.bat
if errorlevel 1 exit /b 1

set ICON=icons\NotifyLAN.ico
if not exist %ICON% set ICON=icons\NotifyLAN-generated.ico
set MODS=java.base,java.desktop,java.sql,java.naming,java.management,java.logging,jdk.charsets

if exist dist\app-image rmdir /s /q dist\app-image

echo Packaging server...
jpackage --type app-image --name NotifyLAN-Server --app-version 1.0.0 ^
  --input dist\server --main-jar NotifyLAN-Server.jar --main-class com.notifylan.server.ServerApp ^
  --icon %ICON% --vendor "NotifyLAN" --add-modules %MODS% --dest dist\app-image
if errorlevel 1 ( echo SERVER PACKAGING FAILED & pause & exit /b 1 )

echo Packaging client...
jpackage --type app-image --name NotifyLAN-Client --app-version 1.0.0 ^
  --input dist\client --main-jar NotifyLAN-Client.jar --main-class com.notifylan.client.ClientApp ^
  --icon %ICON% --vendor "NotifyLAN" --add-modules %MODS% --dest dist\app-image
if errorlevel 1 ( echo CLIENT PACKAGING FAILED & pause & exit /b 1 )

echo.
echo Done:
echo   dist\app-image\NotifyLAN-Server\NotifyLAN-Server.exe
echo   dist\app-image\NotifyLAN-Client\NotifyLAN-Client.exe
echo Next: open installer\NotifyLAN-Server.iss and installer\NotifyLAN-Client.iss in Inno Setup and press Compile.
pause
