@echo off
REM ============================================================
REM  run.bat
REM  Runs the compiled Expense Tracker application.
REM  Make sure you have run compile.bat first.
REM ============================================================

setlocal

set SQLITE_VER=3.47.1.0
set FLAT_VER=3.4.1

REM ── Check compiled output exists ─────────────────────────────────────────────
if not exist out\Main.class (
    echo  [ERROR] Compiled classes not found. Please run compile.bat first.
    pause & exit /b 1
)

REM ── Build classpath ───────────────────────────────────────────────────────────
set CP=out

if exist lib\sqlite-jdbc-%SQLITE_VER%.jar (
    set CP=%CP%;lib\sqlite-jdbc-%SQLITE_VER%.jar
) else (
    echo  [ERROR] sqlite-jdbc-%SQLITE_VER%.jar not found. Run download_deps.bat first.
    pause & exit /b 1
)

if exist lib\flatlaf-%FLAT_VER%.jar (
    set CP=%CP%;lib\flatlaf-%FLAT_VER%.jar
)

echo.
echo  ┌────────────────────────────────────────┐
echo  │    Launching Expense Tracker…          │
echo  └────────────────────────────────────────┘
echo.

java -cp "%CP%" ^
     -Dfile.encoding=UTF-8 ^
     -Dsun.java2d.opengl=false ^
     Main

endlocal
