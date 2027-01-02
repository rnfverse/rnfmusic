; RnfMusic Setup wizard for Windows, built with Inno Setup 6 (free): https://jrsoftware.org/isdl.php
; First build the app:  gradlew :composeApp:mpvSetupAll :desktopApp:createDistributable
; Then open this file in Inno Setup and press F9. The installer appears in packaging\windows\output.

#define AppName "RnfMusic"
#define AppVersion "1.0.0"
#define AppDir "..\..\desktopApp\build\compose\binaries\main\app\RnfMusic"

[Setup]
AppId={{9E0B7D44-3C1A-4F7E-A2D5-6B8C91E4F213}
AppName={#AppName}
AppVersion={#AppVersion}
AppPublisher=rnfverse
; Installs for the current user, so no administrator prompt.
PrivilegesRequired=lowest
DefaultDirName={autopf}\{#AppName}
DefaultGroupName={#AppName}
DisableProgramGroupPage=yes
DisableWelcomePage=no
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=output
OutputBaseFilename=RnfMusic-Setup-{#AppVersion}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
WizardImageFile=wizard.bmp
WizardSmallImageFile=wizard-small.bmp
SetupIconFile=..\..\composeApp\icon\circle_app_icon.ico
UninstallDisplayIcon={app}\RnfMusic.exe
LicenseFile=..\..\LICENSE

[Messages]
WelcomeLabel1=Welcome to RnfMusic
WelcomeLabel2=Your music, your way.%n%nThis will install RnfMusic {#AppVersion} on your computer.
FinishedHeadingLabel=RnfMusic is ready

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"

[Files]
Source: "{#AppDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\RnfMusic"; Filename: "{app}\RnfMusic.exe"
Name: "{autodesktop}\RnfMusic"; Filename: "{app}\RnfMusic.exe"; Tasks: desktopicon

[Registry]
; rnfmusic:// links open the app.
Root: HKA; Subkey: "Software\Classes\rnfmusic"; ValueType: string; ValueData: "URL:RnfMusic"; Flags: uninsdeletekey
Root: HKA; Subkey: "Software\Classes\rnfmusic"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKA; Subkey: "Software\Classes\rnfmusic\shell\open\command"; ValueType: string; ValueData: """{app}\RnfMusic.exe"" ""%1"""

[Run]
Filename: "{app}\RnfMusic.exe"; Description: "Open RnfMusic"; Flags: nowait postinstall skipifsilent
