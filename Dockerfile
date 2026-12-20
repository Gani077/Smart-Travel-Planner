# A single public origin for both the React pages and the Spring REST API.
FROM node:24-alpine AS ui
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src
COPY backend/ ./
COPY --from=ui /ui/dist ./src/main/resources/static/
RUN sh mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-alpine
COPY --from=build /src/target/planner-1.0.0.jar /app/planner.jar
ENV JAVA_TOOL_OPTIONS="-Xms48m -Xmx220m -Xss512k -XX:ActiveProcessorCount=2 -XX:+UseSerialGC"
USER 10001
ENTRYPOINT ["java","-jar","/app/planner.jar"]
