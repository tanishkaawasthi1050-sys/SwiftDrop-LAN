[Setup]
AppName=SwiftDrop
AppVersion=1.0
AppPublisher=SwiftDrop
DefaultDirName={autopf}\SwiftDrop
DefaultGroupName=SwiftDrop
OutputDir=C:\Users\utkar\IdeaProjects\SwiftDrop\installer
OutputBaseFilename=SwiftDrop-Setup
SetupIconFile=C:\Users\utkar\IdeaProjects\SwiftDrop\SwiftDrop.ico
UninstallDisplayIcon={app}\SwiftDrop.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequiredOverridesAllowed=dialog

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Additional shortcuts:"

[Files]
Source: "C:\Users\utkar\IdeaProjects\SwiftDrop\dist\SwiftDrop\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion

[Icons]
Name: "{group}\SwiftDrop"; Filename: "{app}\SwiftDrop.exe"
Name: "{group}\Uninstall SwiftDrop"; Filename: "{uninstallexe}"
Name: "{autodesktop}\SwiftDrop"; Filename: "{app}\SwiftDrop.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\SwiftDrop.exe"; Description: "Launch SwiftDrop"; Flags: nowait postinstall skipifsilent