@echo off
chcp 65001
cls

echo ============================================
echo   微信登录功能数据库部署脚本
echo ============================================
echo.

REM 请根据实际情况修改以下配置
set MYSQL_CONTAINER=ruoyi-mysql
set MYSQL_USER=root
set MYSQL_PASSWORD=your_password
set MYSQL_DATABASE=ruoyi
set SQL_FILE=sql/wechat_login.sql

echo 正在执行数据库脚本...
echo 容器: %MYSQL_CONTAINER%
echo 数据库: %MYSQL_DATABASE%
echo.

REM 检查 SQL 文件是否存在
if not exist %SQL_FILE% (
    echo [错误] SQL 文件不存在: %SQL_FILE%
    pause
    exit /b 1
)

REM 执行 SQL 脚本
docker exec -i %MYSQL_CONTAINER% mysql -u %MYSQL_USER% -p%MYSQL_PASSWORD% %MYSQL_DATABASE% < %SQL_FILE%

if %errorlevel% == 0 (
    echo.
    echo [成功] 数据库脚本执行完成！
    echo.
    echo 请检查以下内容：
    echo   1. sys_user 表已添加微信相关字段
    echo   2. sys_wechat_login_qrcode 表已创建
    echo   3. 微信配置参数已插入 sys_config 表
) else (
    echo.
    echo [失败] 数据库脚本执行失败，请检查：
    echo   1. Docker 容器是否运行: docker ps
    echo   2. 数据库连接信息是否正确
    echo   3. SQL 文件路径是否正确
)

echo.
pause
