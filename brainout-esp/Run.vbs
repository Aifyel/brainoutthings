' Launch with no console window (double-click this file).
' Searches the running BrainOut JVM and injects the agent with a dialog.
Option Explicit

Dim sh, fso, scriptDir, jarPath, Q
Set sh = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")
scriptDir = fso.GetParentFolderName(WScript.ScriptFullName)
jarPath = scriptDir & "\brainout-esp.jar"
Q = Chr(34)

If Not fso.FileExists(jarPath) Then
    ' Try auto-build if JDK is available
    sh.Run "cmd /c " & Q & scriptDir & "\build.bat" & Q, 0, True
    If Not fso.FileExists(jarPath) Then
        sh.Popup "brainout-esp.jar not found - auto-build failed." & vbCrLf & vbCrLf & _
                 "Make sure JDK 9+ is installed and java/javac are on PATH, then run build.bat manually.", _
                 12, "BrainOut - ESP", 48
        WScript.Quit 1
    End If
End If

' window style 0 = hidden; wait for the dialog to close
sh.Run "java --add-modules jdk.attach -cp " & Q & jarPath & Q & _
        " brainout.esp.QuickRun " & Q & scriptDir & "\config.properties" & Q, 0, True
