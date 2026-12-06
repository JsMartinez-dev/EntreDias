FROM node:24-alpine AS web
WORKDIR /work/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build
FROM maven:3.9-eclipse-temurin-25 AS api
WORKDIR /work/backend
COPY backend/ ./
COPY --from=web /work/frontend/dist/ src/main/resources/static/
RUN mvn -B -ntp package
FROM eclipse-temurin:25-jre
RUN apt-get update && apt-get install -y --no-install-recommends ffmpeg && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=api /work/backend/target/diario-1.0.0.jar /app/diario.jar
ENV BIND_ADDRESS=0.0.0.0
ENV FRONTEND_STATIC_LOCATION=classpath:/static/
USER 10001
EXPOSE 8087
ENTRYPOINT ["java","-jar","/app/diario.jar"]

