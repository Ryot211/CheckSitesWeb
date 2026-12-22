# Etapa 1: compila el proyecto con el JDK completo.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Las dependencias se descargan en una capa aparte: mientras el pom.xml no
# cambie, Docker reutiliza esa capa y los builds siguientes son mucho más rápidos.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline

COPY src src
RUN ./mvnw -q -DskipTests package

# Etapa 2: la imagen final solo lleva el JRE y el .jar, sin el código ni Maven.
FROM eclipse-temurin:21-jre
WORKDIR /app

# El servicio no corre como root.
RUN useradd --system --uid 1001 detector
USER detector

COPY --from=build /app/target/detector-backend-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
