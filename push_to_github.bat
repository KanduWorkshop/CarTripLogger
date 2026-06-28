@echo off
setlocal

cd /d "%~dp0"

echo ================================
echo  Car Trip Logger - GitHub Push
echo ================================
echo.

:: Check if git is initialised
if not exist ".git" (
    echo Initialising git repo...
    git init
    git remote add origin https://github.com/KanduWorkshop/CarTripLogger.git
    echo.
)

:: Show current status
echo Current status:
git status --short
echo.

:: Ask for commit message
set /p COMMIT_MSG="Enter commit message (or press Enter for default): "
if "%COMMIT_MSG%"=="" set COMMIT_MSG=Update CarTripLogger

:: Stage, commit, push
echo.
echo Staging all changes...
git add .

echo Committing: %COMMIT_MSG%
git commit -m "%COMMIT_MSG%"

echo Pushing to GitHub...
git push -u origin main

echo.
if %errorlevel%==0 (
    echo  Done! Changes pushed to KanduWorkshop/CarTripLogger
) else (
    echo  Push failed. Check your credentials or network connection.
)

echo.
pause
