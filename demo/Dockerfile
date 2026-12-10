# Backend Spring Boot: build bằng Maven, chạy bằng JRE 21 gọn nhẹ.

# ---- Build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# Tải dependency trước (cache lại, chỉ tải lại khi pom.xml đổi)
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package && cp target/*.jar /app.jar

# ---- Run ----
FROM eclipse-temurin:21-jre-alpine
ENV TZ=Asia/Ho_Chi_Minh \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
RUN apk add --no-cache tzdata && addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /app.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
