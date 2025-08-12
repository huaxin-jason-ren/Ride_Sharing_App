# ---------- Build 阶段 ----------
FROM maven:3.9.3-amazoncorretto-17-debian AS build
WORKDIR /app

# 把 Maven 项目的源码拷贝进去
COPY . .

# 使用 Maven 打包成 WAR 文件
RUN mvn clean package -DwarName=react-example-api

# ---------- Run 阶段 ----------
FROM tomcat:10.1.44-jre17-temurin
# 可选：删除默认的 ROOT 应用，避免冲突
RUN rm -rf $CATALINA_HOME/webapps/*

# 把 WAR 文件拷贝到 Tomcat 的 webapps 目录
COPY --from=build /app/target/react-example-api.war $CATALINA_HOME/webapps/

# 设置 Tomcat 启动端口（默认 8080）
EXPOSE 8080

# 启动 Tomcat
CMD ["catalina.sh", "run"]
