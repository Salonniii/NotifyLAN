; NotifyLAN Client - Inno Setup script (produces a setup .exe, not an MSI)
; Open in Inno Setup Compiler and press Compile (Ctrl+F9).
; Run package.bat first so ..\dist\app-image\NotifyLAN-Client exists.

#define AppName "NotifyLAN Client"
#define AppExe  "NotifyLAN-Client.exe"

[Setup]
AppId={{NotifyLAN-Client-2026}
AppName={#AppName}
AppVersion=1.0.0
AppPublisher=NotifyLAN
DefaultDirName={autopf}\NotifyLAN Client
DefaultGroupName=NotifyLAN
OutputDir=..\dist\installers
OutputBaseFilename=NotifyLAN-Client-Setup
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
Source: "..\dist\app-image\NotifyLAN-Client\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion

[Icons]
Name: "{group}\{#AppName}"; Filename: "{app}\{#AppExe}"
Name: "{group}\Uninstall {#AppName}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon

[Run]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall add rule name=""NotifyLAN Client"" dir=in action=allow program=""{app}\NotifyLAN-Client.exe"" enable=yes profile=any"; Flags: runhidden
Filename: "{app}\{#AppExe}"; Description: "Launch {#AppName}"; Flags: nowait postinstall skipifsilent

[UninstallRun]
Filename: "{sys}\netsh.exe"; Parameters: "advfirewall firewall delete rule name=""NotifyLAN Client"""; Flags: runhidden; RunOnceId: "fw1"
