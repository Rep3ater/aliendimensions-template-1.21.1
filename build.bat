@echo off

rem Build the mod and copy the output JAR to a distribution folder

rem Ensure we are in the correct directory
cd /d "%~dp0"

rem Run a clean build
call gradlew clean build
if %errorlevel% neq 0 (
    echo Build failed with error %errorlevel%.
    exit /b %errorlevel%
)

rem Find generated JAR (assumes only one mod JAR in build/libs)
for %%F in (build\libs\*.jar) do set JAR_PATH=%%F

rem Define distribution directory
set DIST_DIR=%~dp0dist
if not exist "%DIST_DIR%" mkdir "%DIST_DIR%"
copy /Y "%JAR_PATH%" "%DIST_DIR%\"

if %errorlevel% neq 0 (
    echo Failed to copy JAR to %DIST_DIR%.
    exit /b %errorlevel%
)

echo Build and copy complete. JAR available at %DIST_DIR%\%JAR_NAME%
exit /b 0