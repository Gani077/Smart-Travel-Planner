FROM eclipse-temurin:21-jdk-alpine AS build
COPY . /src/
RUN cd /src && sh mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-alpine
COPY --from=build /src/target/planner-1.0.0.jar /app/planner.jar
ENV JAVA_TOOL_OPTIONS="-Xms48m -Xmx220m -Xss512k -XX:ActiveProcessorCount=2 -XX:+UseSerialGC"
USER 10001
ENTRYPOINT ["java","-jar","/app/planner.jar"]
