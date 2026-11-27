@echo off
chcp 65001 >nul
cd /d "%~dp0"

set JAR=
for %%f in (mysql-connector-*.jar) do set JAR=%%f

if "%JAR%"=="" (
    echo KHONG TIM THAY file mysql-connector-*.jar trong thu muc nay:
    echo %cd%
    echo Hay chep file .jar cua MySQL Connector/J vao day roi chay lai.
    pause
    exit /b 1
)

echo Dung thu vien: %JAR%
javac -encoding UTF-8 -cp ".;%JAR%" *.java
if errorlevel 1 (
    echo Bien dich LOI, xem thong bao o tren.
    pause
    exit /b 1
)

java -cp ".;%JAR%" MainApp
pause
