# ==============================================================================
# Etapa 1: Compilación y extracción del ejecutable con Gradle 8.14 y JDK 17
# ==============================================================================
FROM gradle:8.14.3-jdk17 AS build
WORKDIR /workspace

COPY build.gradle settings.gradle ./
COPY src ./src

RUN gradle bootJar -x test --no-daemon \
    -Dorg.gradle.jvmargs="-Xmx384m -XX:MaxMetaspaceSize=192m" \
    && cp /workspace/build/libs/*.jar /workspace/harmony.jar \
    && java -Djarmode=tools -jar /workspace/harmony.jar extract --destination /workspace/extracted

# ==============================================================================
# Etapa 2: Imagen liviana de ejecución (JRE 17) optimizada para Render Free (512 MB / 0.1 CPU)
# ==============================================================================
FROM eclipse-temurin:17-jre
WORKDIR /app

# Directorios escribibles para la base H2 portable (perfil demo), avatares y audios locales subidos
RUN mkdir -p /app/data/avatars /app/data/audio

COPY --from=build /workspace/extracted/lib ./lib
COPY --from=build /workspace/extracted/harmony.jar ./harmony.jar

# Configuración para Render Free (puerto 10000 nativo de Render y arranque rápido C1)
ENV SPRING_PROFILES_ACTIVE=demo
ENV SERVER_ADDRESS=0.0.0.0
ENV PORT=10000
ENV JAVA_TOOL_OPTIONS="-Xms96m -Xmx256m -XX:MaxMetaspaceSize=112m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 10000

ENTRYPOINT ["java", "-XX:TieredStopAtLevel=1", "-Xmx256m", "-jar", "/app/harmony.jar"]
