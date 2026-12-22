FROM eclipse-temurin:21-jdk@sha256:a23dfdaf46f0fed2a5332565fe504fc02cfe0149ca68f6a58722ab96020cf68d AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# Ainda sem código: só baixa as dependências, para ficarem em cache.
# Error Prone e NullAway ficam para o próximo: o Maven só os busca quando há o que compilar.
RUN ./mvnw --batch-mode package -Dmaven.test.skip=true -Dspring-boot.repackage.skip=true
COPY src src
RUN ./mvnw --batch-mode package -Dmaven.test.skip=true \
    && java -Djarmode=tools -jar target/*.jar extract --layers --application-filename app.jar --destination extracted

FROM eclipse-temurin:21-jre@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b
WORKDIR /app
COPY --from=build /app/extracted/dependencies/ ./
COPY --from=build /app/extracted/snapshot-dependencies/ ./
COPY --from=build /app/extracted/application/ ./
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-XX:+ExitOnOutOfMemoryError", "-jar", "app.jar"]
