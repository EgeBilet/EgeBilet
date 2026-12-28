FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
# Testler Docker gerektirir; imaj derlemesinde değil, mvnw verify ile çalışır.
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/notification-service-*.jar app.jar
USER 1000
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
