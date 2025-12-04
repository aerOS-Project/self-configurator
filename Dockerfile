FROM sbtscala/scala-sbt:eclipse-temurin-21.0.7_6_1.11.0_3.3.6
# Copy the project sources
COPY . /app

# Build the project
WORKDIR /app
RUN sbt app/assembly

# Create the final image
FROM eclipse-temurin:21-jre-alpine
LABEL org.opencontainers.image.authors="Wiesiek Pawłowski <wieslaw.pawlowski@ibspan.waw.pl>"

# Copy the jar
COPY --from=builder /app/target/scala-3.3.6/self-configurator-assembly.jar /app/

WORKDIR /app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "self-configurator-assembly.jar"]
