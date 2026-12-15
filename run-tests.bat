@echo off
setlocal
pushd "%~dp0"
set "JUNIT=lib\junit-platform-console-standalone-1.11.4.jar"
set "BUILD=%TEMP%\rescue-junit-%RANDOM%-%RANDOM%"
mkdir "%BUILD%" || exit /b 1
javac -cp "%JUNIT%" -d "%BUILD%" src\rescue\*.java src\rescue\models\*.java src\rescue\managers\*.java src\rescue\exceptions\*.java test\rescue\*.java
if errorlevel 1 goto failed
java -jar "%JUNIT%" execute --class-path "%BUILD%" --scan-class-path --details tree --fail-if-no-tests
set "RESULT=%ERRORLEVEL%"
goto finish
:failed
set "RESULT=1"
:finish
rmdir /s /q "%BUILD%"
popd
exit /b %RESULT%
