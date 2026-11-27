; NotifyLAN Server - Inno Setup script (produces a setup .exe, not an MSI)
; Open in Inno Setup Compiler and press Compile (Ctrl+F9).
; Run package.bat first so ..\dist\app-image\NotifyLAN-Server exists.

#define AppName "NotifyLAN Server"
#define AppExe  "NotifyLAN-Server.exe"

[Setup]
AppId={{NotifyLAN-Server-2026}
AppName={#AppName}
AppVersion=1.0.0
AppPublisher=NotifyLAN
DefaultDirName={autopf}\NotifyLAN Server
DefaultGroupName=NotifyLAN
OutputDir=..\dist\installers
OutputBaseFilename=NotifyLAN-Server-Setup
SetupIconFile=..\icons\NotifyLAN.ico
UninstallDisplayIcon={app}\{#AppExe}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=admin
ArchitecturesInstallIn64BitMode=x64compatible

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Shortcuts:"

[Files]
Source: "..\dist\app-image\NotifyLAN-Server\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion

[Icons]
Name: "{group}\{#AppName}"; Filename: "{app}\{#AppExe}"
Name: "{group}\Uninstall {#AppName}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon

[Run]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""NotifyLAN Server"" dir=in action=allow program=""{app}\NotifyLAN-Server.exe"" enable=yes profile=any"; Flags: runhidden
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""NotifyLAN Server TCP 5050"" dir=in action=allow protocol=TCP localport=5050 profile=any"; Flags: runhidden
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""NotifyLAN Server UDP 5051"" dir=in action=allow protocol=UDP localport=5051 profile=any"; Flags: runhidden
Filename: "{app}\{#AppExe}"; Description: "Launch {#AppName}"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""NotifyLAN Server"""; Flags: runhidden; RunOnceId: "fw1"
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""NotifyLAN Server TCP 5050"""; Flags: runhidden; RunOnceId: "fw2"
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""NotifyLAN Server UDP 5051"""; Flags: runhidden; RunOnceId: "fw3"
