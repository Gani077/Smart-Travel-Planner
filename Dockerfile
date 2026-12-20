# A single public origin for both the React pages and the Spring REST API.
FROM node:24-alpine AS ui
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN VITE_GUEST_ONLY=true npm run build

FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src
COPY backend/ ./
COPY --from=ui /ui/dist ./src/main/resources/static/
RUN sh mvnw -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-jammy AS java
FROM mysql:8.4
COPY --from=java /opt/java/openjdk /opt/java/openjdk
COPY --from=build /src/target/planner-1.0.0.jar /app/planner.jar
COPY demo.sh /app/demo.sh
USER mysql
ENTRYPOINT ["/bin/bash","/app/demo.sh"]
