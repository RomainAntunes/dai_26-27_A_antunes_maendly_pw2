# https://docs.docker.com/build/building/multi-platform/#cross-compilation
FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jdk AS build
WORKDIR /build

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -B -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /build/target/dai-pw2.jar dai-pw2.jar

EXPOSE 4444

ENTRYPOINT ["java", "-jar", "dai-pw2.jar"]
CMD ["--help"]
