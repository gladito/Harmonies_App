# ==============================================================================
# Etapa 1: Compilación del ejecutable con Gradle 8.14 y JDK 17
# ==============================================================================
FROM gradle:8.14.3-jdk17 AS build
WORKDIR /workspace

COPY build.gradle settings.gradle ./
COPY src ./src

RUN gradle bootJar -x test --no-daemon \
    -Dorg.gradle.jvmargs="-Xmx384m -XX:MaxMetaspaceSize=192m"

# ==============================================================================
# Etapa 2: Imagen liviana de ejecución (JRE 17) optimizada para Render Free (512 MB)
# ==============================================================================
FROM eclipse-temurin:17-jre
WORKDIR /app

# Directorios escribibles para la base H2 portable (perfil demo) y avatares subidos
RUN mkdir -p /app/data/avatars

COPY --from=build /workspace/build/libs/*.jar /app/harmony.jar

# Configuración por defecto para Render (Opción A: perfil demo con DataSeeder automático)
ENV SPRING_PROFILES_ACTIVE=demo
ENV SERVER_ADDRESS=0.0.0.0
ENV PORT=8080
ENV JAVA_TOOL_OPTIONS="-Xms128m -Xmx300m -XX:MaxMetaspaceSize=120m -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/harmony.jar"]
