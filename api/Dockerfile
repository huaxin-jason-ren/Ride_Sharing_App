# ---------- Build ----------
FROM maven:3.9.3-amazoncorretto-17-debian AS build
WORKDIR /app

COPY . .

RUN mvn clean package -DwarName=react-example-api

# ---------- Run  ----------
FROM tomcat:10.1.44-jre17-temurin

RUN rm -rf $CATALINA_HOME/webapps/*

COPY --from=build /app/target/react-example-api.war $CATALINA_HOME/webapps/

EXPOSE 8080

CMD ["catalina.sh", "run"]
