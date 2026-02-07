@echo off
echo Building SuperTetris...
call mvnw clean package -DskipTests
if %ERRORLEVEL% EQU 0 (
    echo.
    echo Build successful!
    echo Run with: run.cmd [--windowed] [--debug]
) else (
    echo.
    echo Build failed!
)
