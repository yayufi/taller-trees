@echo off
setlocal
cd /d "%~dp0" || exit /b 1
if exist "%JAVA_HOME%\bin\javac.exe" goto ready
for %%V in (17 21) do (
  for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-%%V*") do (
    if exist "%%~fD\bin\javac.exe" (
      set "JAVA_HOME=%%~fD"
      goto ready
    )
  )
)
set "JAVA_HOME="
where javac.exe >nul 2>nul
if errorlevel 1 (
  echo Install Temurin JDK 17 or 21, then try again.
  pause
  exit /b 1
)
:ready
echo Taller Trees 1.0.0. First launch downloads Gradle and RuneLite.
echo Look for Taller Trees in Configuration. Use RuneLite GPU or 117 HD with the legacy renderer off.
call "%~dp0gradlew.bat" --no-daemon --console=plain run
if errorlevel 1 (
  echo Launch failed. Keep this window open for the error message.
  pause
  exit /b 1
)
