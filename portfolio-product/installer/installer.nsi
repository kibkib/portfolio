# Per-user Custom distribution. No file/protocol associations or shared settings.
Unicode true
RequestExecutionLevel user
!include LogicLib.nsh
!ifndef CUSTOM_RELEASE
  !error "CUSTOM_RELEASE must be the reviewed distribution release tag"
!endif
!define APPNAME "Portfolio Performance Custom"
!define APPID "kibkib.pp.custom"
!define EXECUTABLENAME "PortfolioPerformanceCustom"
!define FOLDER_NAME "PortfolioPerformanceCustom"
!define INPUT_DIR "..\target\products\name.abuchen.portfolio.distro.product\win32\win32\x86_64\portfolio-custom"
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APPNAME}"
!define MARKER "pp-custom-install.ini"

OutFile "..\target\products\${EXECUTABLENAME}-${CUSTOM_RELEASE}-setup.exe"
Name "${APPNAME} ${CUSTOM_RELEASE}"
BrandingText "${APPNAME}"
Icon "install.ico"
ShowInstDetails show
ManifestDPIAware true
InstallDir "$LOCALAPPDATA\Programs\${FOLDER_NAME}"
Page directory "" "" ValidateDirectory
Page instfiles
UninstPage uninstConfirm
UninstPage instfiles

Function .onInit
  SetShellVarContext current
  SetRegView 64
FunctionEnd

# Check the selected directory and existing Custom registration, also with /S /D.
Function ValidateDirectory
  StrCmp $INSTDIR "" unsafe
  # NSIS GetFullPathName empties its result when the new directory is absent.
  # The Win32 API normalizes a new path without requiring it to exist.
  System::Call 'kernel32::GetFullPathNameW(w "$INSTDIR", i ${NSIS_MAX_STRLEN}, w .r1, p 0) i .r2'
  ${If} $2 == 0
  ${OrIf} $2 >= ${NSIS_MAX_STRLEN}
    Goto unsafe
  ${EndIf}
  StrCpy $INSTDIR $1
  StrCmp $INSTDIR "$LOCALAPPDATA\Programs\PortfolioPerformance" unsafe
  IfFileExists "$INSTDIR\PortfolioPerformance.exe" unsafe
  IfFileExists "$INSTDIR\PortfolioPerformance.ini" unsafe
  ReadRegStr $R0 HKCU "${UNINSTALL_KEY}" "InstallLocation"
  StrCmp $R0 "" checkdirectory
  StrCmp $R0 $INSTDIR checkdirectory
  IfFileExists "$R0\${EXECUTABLENAME}.exe" unsafe
checkdirectory:
  IfFileExists "$INSTDIR\${MARKER}" checkmarker
  IfFileExists "$INSTDIR\*.*" 0 safe
  FindFirst $R1 $R2 "$INSTDIR\*.*"
directoryloop:
  StrCmp $R2 "" directoryempty
  StrCmp $R2 "." directorynext
  StrCmp $R2 ".." directorynext
  FindClose $R1
  Goto unsafe
directorynext:
  ClearErrors
  FindNext $R1 $R2
  IfErrors directoryempty directoryloop
directoryempty:
  FindClose $R1
  Goto safe
checkmarker:
  ReadINIStr $R0 "$INSTDIR\${MARKER}" "identity" "id"
  StrCmp $R0 "${APPID}" checkbusy unsafe
checkbusy:
  IfFileExists "$INSTDIR\${EXECUTABLENAME}.exe" 0 safe
  ClearErrors
  FileOpen $R1 "$INSTDIR\${EXECUTABLENAME}.exe" a
  IfErrors busy
  FileClose $R1
  Goto safe
busy:
  MessageBox MB_ICONSTOP "Close ${APPNAME} and check that its installation folder is writable before updating." /SD IDOK
  SetErrorLevel 4
  Abort
unsafe:
  MessageBox MB_ICONSTOP "Choose a new empty folder or an existing ${APPNAME} installation. Official PP and other nonempty folders are protected." /SD IDOK
  SetErrorLevel 2
  Abort
safe:
FunctionEnd

Section "${APPNAME}"
  Call ValidateDirectory
  IfFileExists "$INSTDIR\uninstall.exe" 0 install
  ExecWait '"$INSTDIR\uninstall.exe" /S _?=$INSTDIR' $R0
  ${If} $R0 != 0
    SetErrorLevel 3
    Abort "Could not uninstall the previous Custom installation"
  ${EndIf}
install:
  SetOutPath "$INSTDIR"
  File /r "${INPUT_DIR}\*"
  WriteINIStr "$INSTDIR\${MARKER}" "identity" "id" "${APPID}"
  WriteINIStr "$INSTDIR\${MARKER}" "identity" "release" "${CUSTOM_RELEASE}"
  WriteUninstaller "$INSTDIR\uninstall.exe"
  CreateDirectory "$SMPROGRAMS\${APPNAME}"
  CreateShortCut "$SMPROGRAMS\${APPNAME}\${APPNAME}.lnk" "$INSTDIR\${EXECUTABLENAME}.exe" "" "$INSTDIR\${EXECUTABLENAME}.exe"
  CreateShortCut "$SMPROGRAMS\${APPNAME}\Uninstall ${APPNAME}.lnk" "$INSTDIR\uninstall.exe"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayName" "${APPNAME}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayVersion" "${CUSTOM_RELEASE}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "Publisher" "kibkib; based on Portfolio Performance by Andreas Buchen"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayIcon" "$INSTDIR\${EXECUTABLENAME}.exe"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "UninstallString" '$\"$INSTDIR\uninstall.exe$\"'
  WriteRegStr HKCU "${UNINSTALL_KEY}" "QuietUninstallString" '$\"$INSTDIR\uninstall.exe$\" /S'
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoRepair" 1
SectionEnd

Function un.onInit
  SetShellVarContext current
  SetRegView 64
  StrCmp $INSTDIR "" unsafe
  System::Call 'kernel32::GetFullPathNameW(w "$INSTDIR", i ${NSIS_MAX_STRLEN}, w .r1, p 0) i .r2'
  ${If} $2 == 0
  ${OrIf} $2 >= ${NSIS_MAX_STRLEN}
    Goto unsafe
  ${EndIf}
  StrCpy $INSTDIR $1
  ReadINIStr $R0 "$INSTDIR\${MARKER}" "identity" "id"
  StrCmp $R0 "${APPID}" checkofficial unsafe
checkofficial:
  IfFileExists "$INSTDIR\PortfolioPerformance.exe" unsafe checkbusy
checkbusy:
  IfFileExists "$INSTDIR\${EXECUTABLENAME}.exe" 0 safe
  ClearErrors
  FileOpen $R1 "$INSTDIR\${EXECUTABLENAME}.exe" a
  IfErrors busy
  FileClose $R1
  Goto safe
busy:
  SetErrorLevel 4
  Abort "Close ${APPNAME} before uninstalling it"
unsafe:
  SetErrorLevel 2
  Abort "This is not an owned Custom installation"
safe:
FunctionEnd

Section "Uninstall"
  # Ownership checked above. The workspace outside INSTDIR is retained.
  RMDir /r "$INSTDIR\configuration"
  RMDir /r "$INSTDIR\features"
  RMDir /r "$INSTDIR\p2"
  RMDir /r "$INSTDIR\plugins"
  Delete "$INSTDIR\artifacts.xml"
  Delete "$INSTDIR\${EXECUTABLENAME}.exe"
  Delete "$INSTDIR\${EXECUTABLENAME}.ini"
  ReadRegStr $R0 HKCU "${UNINSTALL_KEY}" "InstallLocation"
  StrCmp $R0 $INSTDIR 0 keepregistration
  DeleteRegKey HKCU "${UNINSTALL_KEY}"
  RMDir /r "$SMPROGRAMS\${APPNAME}"
keepregistration:
  Delete "$INSTDIR\${MARKER}"
  Delete "$INSTDIR\uninstall.exe"
  RMDir "$INSTDIR"
SectionEnd
