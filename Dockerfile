# =====================================================================
# Imagen para desplegar demospring en Render (Web Service, runtime Docker)
# Etapa 1: compila el .jar con Maven y Java 25
# Etapa 2: solo el JRE + el .jar (imagen más liviana)
# =====================================================================
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Primero el wrapper y el pom: así Docker reutiliza las dependencias descargadas
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Por si mvnw se guardó con saltos de línea de Windows (CRLF)
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/ src/
# Los tests ya se corren en local con .\mvnw.cmd test
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# El plan gratis de Render tiene 512 MB de RAM
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
# Render indica el puerto en la variable PORT (application.properties la lee)
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]