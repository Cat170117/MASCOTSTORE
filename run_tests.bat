@echo off
chcp 65001 >nul
cd /d "%~dp0"

set JAR=
for %%f in (mysql-connector-*.jar) do set JAR=%%f

if "%JAR%"=="" (
    echo KHONG TIM THAY file mysql-connector-*.jar trong thu muc nay:
    echo %cd%
    pause
    exit /b 1
)

javac -encoding UTF-8 -cp ".;%JAR%" *.java
if errorlevel 1 (
    echo Bien dich LOI, xem thong bao o tren.
    pause
    exit /b 1
)

echo.
echo Chay kiem thu. Phan tich hop dung database rieng "mascot_test" (tu tao), KHONG dung database that.
echo.
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dmascot.db=mascot_test -cp ".;%JAR%" AppTests
pause
