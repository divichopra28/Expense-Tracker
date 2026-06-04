@echo off
REM ============================================================
REM  compile.bat
REM  Compiles the full Expense Tracker project.
REM  Run download_deps.bat first if you haven't already.
REM ============================================================

setlocal

set SQLITE_VER=3.47.1.0
set FLAT_VER=3.4.1

REM ── Detect which JARs are present ────────────────────────────────────────────
set CP=src

if exist lib\sqlite-jdbc-%SQLITE_VER%.jar (
    set CP=%CP%;lib\sqlite-jdbc-%SQLITE_VER%.jar
) else (
    echo [WARN] sqlite-jdbc-%SQLITE_VER%.jar not found in /lib — compilation will fail.
    echo        Run download_deps.bat first.
    pause & exit /b 1
)

if exist lib\flatlaf-%FLAT_VER%.jar (
    set CP=%CP%;lib\flatlaf-%FLAT_VER%.jar
    echo [INFO] FlatLaf found — modern UI will be applied.
) else (
    echo [INFO] FlatLaf not found — app will use system Look and Feel.
)

REM ── Create output directory ───────────────────────────────────────────────────
if not exist out mkdir out

echo.
echo  ┌────────────────────────────────────────┐
echo  │    Expense Tracker — Compiling…        │
echo  └────────────────────────────────────────┘
echo.

REM ── Compile (javac walks src tree automatically with -sourcepath) ─────────────
javac -cp "%CP%" ^
      -sourcepath src ^
      -d out ^
      -encoding UTF-8 ^
      src\Main.java ^
      src\model\Expense.java ^
      src\db\DatabaseManager.java ^
      src\storage\ExpenseStorage.java ^
      src\service\UserService.java ^
      src\service\ExpenseService.java ^
      src\ui\Theme.java ^
      src\ui\RoundedButton.java ^
      src\ui\LoginFrame.java ^
      src\ui\DashboardPanel.java ^
      src\ui\ExpensePanel.java ^
      src\ui\BudgetPanel.java ^
      src\ui\SearchPanel.java ^
      src\ui\ExportPanel.java ^
      src\ui\MainFrame.java

if %ERRORLEVEL% == 0 (
    echo.
    echo  ✔ Compilation successful!  Run run.bat to launch the app.
) else (
    echo.
    echo  ✘ Compilation failed. Check error messages above.
)

echo.
pause
endlocal
