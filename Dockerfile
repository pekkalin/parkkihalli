# The frontend is built first and dropped into the backend's static resources, so the
# deployed application is a single container serving the UI and the API from one port.
# Same origin, which is why the application has no CORS configuration.

FROM node:22-alpine AS frontend
WORKDIR /frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /backend
COPY backend/pom.xml ./
RUN mvn -B dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /frontend/dist ./src/main/resources/static
# Tests are skipped here on purpose: they drive a PostgreSQL container through
# Testcontainers, which needs a Docker daemon the image build does not have. CI runs them.
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=backend /backend/target/*.jar app.jar
# OpenShift runs the container as an arbitrary UID in the root group, so the files have to
# be group-readable rather than owned by a named user.
RUN chgrp -R 0 /app && chmod -R g=u /app
USER 1001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
