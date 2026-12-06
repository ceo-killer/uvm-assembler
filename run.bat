@echo off
setlocal
cd /d "%~dp0"
if not exist build\classes mkdir build\classes
if not exist build\classes exit /b 1
(for %%F in ("src\uvm\*.java") do @echo "src/uvm/%%~nxF") > build\sources.args
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d build\classes @build\sources.args
if errorlevel 1 exit /b 1
java -cp build\classes uvm.Main %*
exit /b %errorlevel%
