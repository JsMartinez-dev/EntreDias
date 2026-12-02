FROM node:24-alpine AS web
WORKDIR /work/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build
FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /work/backend
COPY backend/ ./
COPY --from=web /work/frontend/dist/ src/main/resources/static/
RUN mvn -B -ntp package
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=api /work/backend/target/diario-1.0.0.jar /app/diario.jar
ENV BIND_ADDRESS=0.0.0.0
ENV FRONTEND_STATIC_LOCATION=classpath:/static/
USER 10001
EXPOSE 8087
ENTRYPOINT ["java","-jar","/app/diario.jar"]

