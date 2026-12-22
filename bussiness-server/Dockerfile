# ---------- 构建阶段：在容器里编译出 war，Render 上不需要本地 target/ ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 先只拷 pom，利用 Docker 层缓存，避免每次改代码都重新拉依赖
COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline

# 再拷源码打包
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- 运行阶段：Tomcat 9（Spring 5.3 + javax，不能用 Tomcat 10 的 jakarta） ----------
FROM tomcat:9-jdk17-openjdk

# 清掉官方镜像自带的示例应用（ROOT 会被我们的 war 占用）
RUN rm -rf /usr/local/tomcat/webapps/*

# 以 ROOT.war 部署 → 上下文路径为 "/"，接口地址就是 https://<服务名>.onrender.com/api/...
COPY --from=build /build/target/*.war /usr/local/tomcat/webapps/ROOT.war

# 跨站 Cookie 配置（SameSite=None; Secure）+ 识别 Render 反代的 X-Forwarded-Proto
COPY docker/ROOT.xml /usr/local/tomcat/conf/Catalina/localhost/ROOT.xml

# 启动脚本：把 Tomcat 的监听端口换成 Render 注入的 $PORT
COPY docker/entrypoint.sh /usr/local/bin/entrypoint.sh
RUN chmod +x /usr/local/bin/entrypoint.sh

# Render 会注入 PORT，这里只是声明，实际值以环境变量为准
ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
