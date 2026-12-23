FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY src ./src
RUN mkdir -p out/main && javac -encoding UTF-8 -d out/main src/main/java/com/anwarcorp/server/*.java

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/out/main ./out/main
COPY public ./public
COPY res ./res
RUN mkdir -p data
ENV BIND_HOST=0.0.0.0
ENV PORT=8080
ENV WEB_ROOT=/app/public
ENV DATA_DIR=/app/data
ENV RES_DIR=/app/res
EXPOSE 8080
CMD ["java", "-cp", "out/main", "com.anwarcorp.server.Main"]

