# ==================== 后端 Dockerfile ====================
# 构建镜像: docker build -t work-order:latest .
# 运行容器: docker run -d --name work-order -p 8081:8081 \
#             -e SPRING_DATASOURCE_URL=jdbc:mysql://host:3306/work_order_db \
#             -e SPRING_DATASOURCE_USERNAME=root \
#             -e SPRING_DATASOURCE_PASSWORD=xxx \
#             -e SPRING_DATA_REDIS_HOST=redis \
#             -e SPRING_AI_OPENAI_API_KEY=xxx \
#             -v /data/upload:/data/work-order/upload \
#             work-order:latest

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app
COPY target/*.jar app.jar

# 上传目录
RUN mkdir -p /data/work-order/upload

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar", "--spring.profiles.active=prod"]
