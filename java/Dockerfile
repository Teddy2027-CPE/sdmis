# Un service par image : docker build --build-arg MODULE=backend java
FROM maven:3.9-eclipse-temurin-25 AS build
ARG MODULE
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q package -pl "$MODULE" -am -Dmaven.test.skip=true -Dspotless.check.skip=true -Dcheckstyle.skip=true -Djacoco.skip=true

FROM eclipse-temurin:25-jre-alpine
ARG MODULE
# « install » plutôt que COPY : COPY garde les ACL du dossier source, qui rendent le fichier illisible.
RUN --mount=type=bind,from=build,source=/build,target=/build \
    install -D -m 644 /build/"$MODULE"/target/"$MODULE"-*-SNAPSHOT.jar /application/application.jar
USER 1000
ENTRYPOINT ["java", "-jar", "/application/application.jar"]
