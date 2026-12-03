@echo off
REM Linsoft Browser - Automated Release Script (Windows)
REM Usage: release.bat [version]

setlocal enabledelayedexpansion

set VERSION=%1
if "%VERSION%"=="" set VERSION=2.0.32

set INSTALLER=dist\Linsoft-Browser-Setup-%VERSION%.exe
set REPO=Linsoft1/v2.0.1

echo.
echo 🚀 Releasing Linsoft Browser v%VERSION%
echo ==================================

if not exist "%INSTALLER%" (
    echo ❌ Error: Installer not found: %INSTALLER%
    exit /b 1
)

for %%A in ("%INSTALLER%") do set SIZE=%%~zA
echo ✅ Installer found: %INSTALLER% (%SIZE% bytes^)

REM Check if gh CLI is installed
where gh >nul 2>nul
if errorlevel 1 (
    echo ❌ GitHub CLI not installed. Install from: https://cli.github.com/
    exit /b 1
)

echo ✅ GitHub CLI found

REM Check authentication
gh auth status >nul 2>nul
if errorlevel 1 (
    echo ❌ Not authenticated with GitHub. Run: gh auth login
    exit /b 1
)

echo ✅ GitHub authenticated

echo.
echo 📝 Creating GitHub release...
echo.

gh release create "v%VERSION%" "%INSTALLER%" ^
  --repo "%REPO%" ^
  --title "Linsoft Browser %VERSION% - Security and Performance Release" ^
  --notes-file "RELEASE_NOTES_v%VERSION%.md" ^
  --target main

if errorlevel 1 (
    echo ❌ Failed to create release
    exit /b 1
)

echo.
echo ✅ Release created successfully!
echo.
echo 📍 Release URL:
echo    https://github.com/%REPO%/releases/tag/v%VERSION%
echo.
echo 📝 Next steps:
echo    1. Update website with download link
echo    2. Copy content from WEBSITE_UPDATE_v%VERSION%.md
echo    3. Share on social media
echo.
echo 🎉 Done!
echo.

endlocal
