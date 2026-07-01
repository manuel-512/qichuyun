# 使用Eclipse Temurin 21作为基础镜像（OpenJDK的官方继任者）
FROM eclipse-temurin:21-jdk-alpine

# compose healthcheck 使用 curl + 录音转码依赖 ffmpeg
RUN apk add --no-cache curl ffmpeg

# 设置工作目录
WORKDIR /app

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 复制Maven构建产物
COPY target/ruoyi-admin-exec.jar /app/app.jar

# 创建日志和上传文件目录
RUN mkdir -p /app/logs /app/uploadPath

# 暴露端口
EXPOSE 8080

# 设置JVM参数
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC"

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
