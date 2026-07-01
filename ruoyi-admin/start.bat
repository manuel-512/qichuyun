@echo off
echo 正在启动RuoYi后端服务...
cd /d %~dp0
java -Dsun.net.spi.nameservice.provider.1=dns,sun -Dsun.net.spi.nameservice.nameservers=8.8.8.8 -jar target\ruoyi-admin.jar
pause
