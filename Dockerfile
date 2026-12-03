# Build and test, then assemble a runtime containing only the two JDK modules the app uses.
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -B package
RUN jlink --add-modules java.base,java.management \
    --strip-java-debug-attributes --no-man-pages --no-header-files --compress=zip-6 \
    --output /jre

FROM alpine:3.21
RUN adduser -D -u 10001 app
COPY --from=build /jre /opt/jre
COPY --from=build /app/target/ad-aggregator.jar /opt/app/ad-aggregator.jar
USER app
WORKDIR /data
ENTRYPOINT ["/opt/jre/bin/java", "-jar", "/opt/app/ad-aggregator.jar"]
