@echo off
echo 正在启动后端服务（极简配置）...
echo.
echo 内存配置：
echo - 初始堆内存：256MB
echo - 最大堆内存：1536MB
echo - Metaspace：96MB-192MB
echo.

cd /d "%~dp0"
java -Xms256m -Xmx1536m -XX:MetaspaceSize=96m -XX:MaxMetaspaceSize=192m -XX:+UseSerialGC -jar yudao-server\target\yudao-server.jar

pause
