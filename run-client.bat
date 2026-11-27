@echo off
cd /d "%~dp0dist\client"
start "" javaw -jar NotifyLAN-Client.jar
