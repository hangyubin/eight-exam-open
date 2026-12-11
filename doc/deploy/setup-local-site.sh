#!/bin/bash
# ============================================================
# 爱考医院考试系统 - 本机（测试机 192.168.2.166）生产形态站点配置
#
# 作用：
#   1. 把 eight-ui/dist 部署到 /www/wwwroot/eight-exam/frontend
#   2. 新增 Nginx 站点 /www/server/panel/vhost/nginx/eight-exam.conf
#      · 前端：http://192.168.2.166/exam/
#      · 接口：/exam-api/ 反代到 127.0.0.1:8080
#   3. nginx -t 校验并重载，最后跑两条验证
#
# 用法（必须 root）：
#   sudo bash /home/bing/Documents/trae_projects/MedTrainExam/eight-exam-open/doc/deploy/setup-local-site.sh
# ============================================================
set -e

SRC_DIST="/home/bing/Documents/trae_projects/MedTrainExam/eight-exam-open/eight-ui/dist"
WEB_DIR="/www/wwwroot/eight-exam"
NGINX_BIN="/www/server/nginx/sbin/nginx"
SITE_CONF="/www/server/panel/vhost/nginx/eight-exam.conf"
SERVER_NAME="192.168.2.166"
BACKEND="127.0.0.1:8080"

if [ "$(id -u)" != "0" ]; then
    echo "请用 root 运行：sudo bash $0"
    exit 1
fi
[ -d "$SRC_DIST" ] || { echo "未找到前端产物：$SRC_DIST（请先执行 npm run build）"; exit 1; }

echo "==> 1/4 部署前端产物到 $WEB_DIR/frontend"
mkdir -p "$WEB_DIR/frontend" "$WEB_DIR/logs"
cp -rf "$SRC_DIST/." "$WEB_DIR/frontend/"
chown -R www:www "$WEB_DIR"
chmod -R 755 "$WEB_DIR"

echo "==> 2/4 写入 Nginx 站点配置 $SITE_CONF"
if [ -f "$SITE_CONF" ]; then
    cp -a "$SITE_CONF" "$SITE_CONF.bak.$(date +%Y%m%d%H%M%S)"
    echo "    已备份旧配置"
fi

cat > "$SITE_CONF" <<EOF
# 爱考医院考试系统 - 本机测试站点（setup-local-site.sh 生成）
server {
    listen 80;
    server_name $SERVER_NAME;

    # ---------- 前端静态资源（publicPath=/exam/） ----------
    location /exam/ {
        alias $WEB_DIR/frontend/;
        index index.html;
        # Vue history 模式，刷新不 404
        try_files \$uri \$uri/ /exam/index.html;
    }

    # ---------- 后端接口反代（/exam-api/xxx → $BACKEND/xxx） ----------
    location /exam-api/ {
        proxy_pass http://$BACKEND/;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        client_max_body_size 500m;
        proxy_read_timeout 600s;
    }

    location = / {
        return 301 /exam/;
    }

    gzip on;
    gzip_static on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml;
    gzip_min_length 1k;

    access_log /www/wwwlogs/eight-exam.log;
    error_log  /www/wwwlogs/eight-exam.error.log;
}
EOF

echo "==> 3/4 校验并重载 Nginx"
"$NGINX_BIN" -t
"$NGINX_BIN" -s reload

echo "==> 4/4 验证"
curl -s -o /dev/null -w "    前端 /exam/                : %{http_code}\n" -H "Host: $SERVER_NAME" http://127.0.0.1/exam/
curl -s -o /dev/null -w "    接口 /exam-api/captchaImage : %{http_code}\n" -H "Host: $SERVER_NAME" http://127.0.0.1/exam-api/captchaImage
echo ""
echo "完成。浏览器访问： http://$SERVER_NAME/exam/"
echo "日志： /www/wwwlogs/eight-exam.error.log"
