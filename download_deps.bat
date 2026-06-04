@echo off
REM ============================================================
REM  download_deps.bat
REM  Downloads sqlite-jdbc and FlatLaf JARs into the /lib folder
REM  Requires internet access and PowerShell (built into Windows 10+)
REM ============================================================

echo.
echo  ┌────────────────────────────────────────┐
echo  │  Expense Tracker — Dependency Download │
echo  └────────────────────────────────────────┘
echo.

if not exist lib mkdir lib
echo  [INFO] /lib directory ready.
echo.

REM ── sqlite-jdbc ───────────────────────────────────────────────────────────────
set SQLITE_VER=3.47.1.0
set SQLITE_URL=https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/%SQLITE_VER%/sqlite-jdbc-%SQLITE_VER%.jar
set SQLITE_JAR=lib\sqlite-jdbc-%SQLITE_VER%.jar

if exist %SQLITE_JAR% (
    echo  [SKIP] %SQLITE_JAR% already exists.
) else (
    echo  [DOWN] Downloading sqlite-jdbc-%SQLITE_VER%.jar ...
    powershell -Command "Invoke-WebRequest -Uri '%SQLITE_URL%' -OutFile '%SQLITE_JAR%' -UseBasicParsing"
    if exist %SQLITE_JAR% (
        echo  [OK]   sqlite-jdbc downloaded successfully.
    ) else (
        echo  [FAIL] Could not download sqlite-jdbc. Check your internet connection.
    )
)

echo.

REM ── FlatLaf ───────────────────────────────────────────────────────────────────
set FLAT_VER=3.4.1
set FLAT_URL=https://repo1.maven.org/maven2/com/formdev/flatlaf/%FLAT_VER%/flatlaf-%FLAT_VER%.jar
set FLAT_JAR=lib\flatlaf-%FLAT_VER%.jar

if exist %FLAT_JAR% (
    echo  [SKIP] %FLAT_JAR% already exists.
) else (
    echo  [DOWN] Downloading flatlaf-%FLAT_VER%.jar ...
    powershell -Command "Invoke-WebRequest -Uri '%FLAT_URL%' -OutFile '%FLAT_JAR%' -UseBasicParsing"
    if exist %FLAT_JAR% (
        echo  [OK]   FlatLaf downloaded successfully.
    ) else (
        echo  [WARN] Could not download FlatLaf. App will use system L^&F instead.
    )
)

echo.
echo  ✔ Done!  Check the /lib folder for the JAR files.
echo.
pause
