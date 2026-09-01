@echo off
chcp 65001 >nul
echo 正在导入环境监测模块菜单配置...
"d:\11433\Documents\mysql-9.3.0-winx64\mysql-9.3.0-winx64\bin\mysql.exe" --host=127.0.0.1 --port=3306 --user=root --password=123456 --default-character-set=utf8mb4 < import_env_menu.sql
if %errorlevel% equ 0 (
    echo.
    echo ✓ 菜单导入成功！
    echo.
    echo 请刷新浏览器（Ctrl+F5）或重新登录系统查看"环境监测管理"菜单
) else (
    echo.
    echo ✗ 菜单导入失败，错误代码: %errorlevel%
)
pause
