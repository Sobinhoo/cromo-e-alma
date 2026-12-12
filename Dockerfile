# Cromo & Alma na nuvem: compila e testa numa imagem com JDK, roda numa imagem só com JRE.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY . .
RUN bash build.sh

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/cromo-e-alma.jar /app/cromo-e-alma.jar
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Dfile.encoding=UTF-8"
CMD ["java", "-jar", "/app/cromo-e-alma.jar"]
