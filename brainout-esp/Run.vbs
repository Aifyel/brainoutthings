' Launch without a console window (double-click this file).
' Searches the running BrainOut JVM and injects the agent with a dialog.
Option Explicit

Dim sh, fso, scriptDir, jarPath
Set sh = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
scriptDir = fso.GetParentFolderName(WScript.ScriptFullName)
jarPath = scriptDir & "\brainout-esp.jar"

If Not fso.FileExists(jarPath) Then
    sh.Popup "brainout-esp.jar не найден. Сначала запусти build.bat", 10, "BrainOut", 48
    WScript.Quit 1
End If

' window style 0 = hidden; wait = wait for the dialog to close
sh.Run "java --add-modules jdk.attach -cp """ & jarPath & """ brainout.esp.QuickRun """ & fso.BuildPath(scriptDir, "config.properties") & """", 0, True
