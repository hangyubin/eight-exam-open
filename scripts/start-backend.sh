#!/bin/bash
# Eight Exam Backend 开机自启 & 崩溃重启（由用户 crontab @reboot 调用）
# ============================================================
# 敏感配置通过环境变量注入，**不要在本脚本里写密码**
#
# 方式一：在 scripts/backend.env 文件里设置（推荐）
#   该文件已被 .gitignore 忽略，不会提交到仓库
#   格式示例：
#     DB_PASSWORD=your_mysql_password
#     JWT_SECRET=at_least_64_char_random_secret_key_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
#     REDIS_PASSWORD=your_redis_password   # 无密码可留空
#     DRUID_ENABLED=false                  # 生产建议关闭
#     SWAGGER_ENABLED=false                # 生产建议关闭
#     LOG_LEVEL=info
#     SPRING_PROFILES_ACTIVE=dev
#
# 方式二：直接在 crontab / systemd 里 export 环境变量
# ============================================================

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ENV_FILE="$SCRIPT_DIR/backend.env"

# 加载环境变量文件（如果存在）
if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  . "$ENV_FILE"
  set +a
fi

PROJECT_ROOT=/home/bing/Documents/trae_projects/MedTrainExam/eight-exam-open
JAVA=/home/bing/.local/jdk8/bin/java
JAR="$PROJECT_ROOT/eight-admin/target/eight-admin.jar"
# JVM 工作目录设为项目根，使相对路径 ./uploadPath 正确解析到 uploadPath/
# 若设为 eight-admin/target/，则 ./uploadPath 会指向 target/uploadPath（文件不存在）
WORKDIR="$PROJECT_ROOT"
LOG="$PROJECT_ROOT/logs/backend-systemd.log"

# 确保 uploadPath 目录存在（首次启动时自动创建）
mkdir -p "$PROJECT_ROOT/uploadPath"

mkdir -p "$(dirname "$LOG")"

# 避免重复启动
if ss -ltn 2>/dev/null | grep -q ':8080 '; then
  echo "$(date '+%F %T') backend already running on 8080, skip" >> "$LOG"
  exit 0
fi

# 记录启动时关键环境变量状态（不记录密码值）
{
  echo "========================================"
  echo "$(date '+%F %T') Starting backend..."
  echo "  SPRING_PROFILES_ACTIVE=${SPRING_PROFILES_ACTIVE:-dev}"
  echo "  DB_HOST=${DB_HOST:-127.0.0.1}"
  echo "  DB_NAME=${DB_NAME:-eight-exam}"
  if [ -n "$DB_PASSWORD" ]; then echo "  DB_PASSWORD=[SET]"; else echo "  DB_PASSWORD=[EMPTY]"; fi
  if [ -n "$JWT_SECRET" ]; then echo "  JWT_SECRET=[SET, ${#JWT_SECRET} chars]"; else echo "  JWT_SECRET=[EMPTY, USING DEFAULT PLACEHOLDER]"; fi
  echo "  SWAGGER_ENABLED=${SWAGGER_ENABLED:-false}"
  echo "  DRUID_ENABLED=${DRUID_ENABLED:-false}"
  echo "  LOG_LEVEL=${LOG_LEVEL:-info}"
} >> "$LOG"

while true; do
  # 每次循环都重新 cd，避免 target 目录被 mvn clean 删除重建后工作目录失效
  cd "$WORKDIR" || exit 1
  "$JAVA" -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai -jar "$JAR" --spring.profiles.active="${SPRING_PROFILES_ACTIVE:-dev}" >> "$LOG" 2>&1
  echo "$(date '+%F %T') backend exited, restarting in 5s" >> "$LOG"
  sleep 5
done
