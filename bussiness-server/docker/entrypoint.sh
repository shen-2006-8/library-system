#!/bin/sh
# Tomcat 启动入口：把监听端口改成 Render 注入的 $PORT，然后前台运行（日志直接进 Render 日志）
set -e

PORT="${PORT:-8080}"
SERVER_XML="${CATALINA_HOME}/conf/server.xml"

if [ -f "$SERVER_XML" ]; then
  # 官方镜像默认是 8080，替换成 $PORT（只替换第一个 Connector 端口即可，这里全量替换也无副作用）
  sed -i "s/port=\"8080\"/port=\"${PORT}\"/g" "$SERVER_XML"
fi

# UTF-8 + 中国时区：避免中文乱码、时间差 8 小时
export CATALINA_OPTS="${CATALINA_OPTS} -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

echo "[entrypoint] starting Tomcat on port ${PORT}"
exec "${CATALINA_HOME}/bin/catalina.sh" run
