FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/shopcalc.jar app.jar
EXPOSE 8080
ENV REG_NO=FA23-BSE-051
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
