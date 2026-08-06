@echo off
chcp 65001 >nul
title 企协 OfficeHub

:: ==================== 配置 ====================
set JAVA_OPTS=-Xms256m -Xmx512m
set JAR_FILE=app.jar
set PROFILE=prod

:: ==================== 启动 ====================
echo ======================================
echo   企协 OfficeHub 启动中...
echo ======================================
echo.

cd /d "%~dp0"

if not exist "%JAR_FILE%" (
    echo [错误] 找不到 %JAR_FILE%，请确保 app.jar 在当前目录
    pause
    exit /b 1
)

echo [提示] 访问地址: http://localhost:8081
echo [提示] 关闭此窗口即可停止服务
echo.

java %JAVA_OPTS% -jar %JAR_FILE% --spring.profiles.active=%PROFILE%

pause
