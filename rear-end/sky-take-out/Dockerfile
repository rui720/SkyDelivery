# ============================================
# 苍穹外卖 - 多阶段构建 Dockerfile
# ============================================

# Stage 1: 构建管理端前端
FROM node:22-alpine AS frontend-builder

WORKDIR /app/front
COPY front/package.json front/package-lock.json* ./
RUN npm ci
COPY front/ .
RUN npm run build-only

# Stage 2: 构建后端
FROM eclipse-temurin:17-jdk-alpine AS backend-builder

WORKDIR /app
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    cd sky-server && \
    ../mvnw clean package -DskipTests -q || \
    mvn clean package -DskipTests -q

# Stage 3: 运行环境
FROM eclipse-temurin:17-jre-alpine

RUN apk add --no-cache nginx

WORKDIR /app

COPY --from=backend-builder /app/sky-server/target/sky-server-*.jar app.jar
COPY --from=frontend-builder /app/front/dist /usr/share/nginx/html
COPY rear-end/sky-take-out/nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80 8080

ENV SPRING_PROFILES_ACTIVE=prod

COPY rear-end/sky-take-out/docker-entrypoint.sh /usr/local/bin/
RUN chmod +x /usr/local/bin/docker-entrypoint.sh

ENTRYPOINT ["docker-entrypoint.sh"]