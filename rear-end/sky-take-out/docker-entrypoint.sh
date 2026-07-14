#!/bin/sh
# 苍穹外卖 Docker 入口脚本
# 同时启动 Nginx 和 Spring Boot 后端

nginx -g 'daemon off;' &
java -jar /app/app.jar