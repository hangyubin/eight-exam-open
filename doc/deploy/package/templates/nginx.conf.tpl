# ============================================================
# 爱考医院考试系统 Nginx 站点配置（安装向导自动生成）
# 由宝塔面板 include：/www/server/panel/vhost/nginx/*.conf
# ============================================================
server {
    listen 80;
    server_name __SERVER_NAME__;

    # ---------- 前端静态资源（publicPath=/exam/） ----------
    location /exam/ {
        alias __FRONTEND_DIR__/;
        index index.html;
        # Vue history 模式，刷新不 404
        try_files $uri $uri/ /exam/index.html;
    }

    # ---------- 后端接口反代（/exam-api/xxx → 127.0.0.1:8080/xxx） ----------
    location /exam-api/ {
        proxy_pass http://127.0.0.1:__SERVER_PORT__/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        # 文件上传（在线学习支持视频课程，与后端 multipart.max-request-size 一致）
        client_max_body_size 500m;
        # 考试答题长连接 / 大文件上传
        proxy_read_timeout 600s;
    }

    # ---------- 根路径跳转 ----------
    location = / {
        return 301 /exam/;
    }

    # ---------- gzip（前端已预生成 .gz） ----------
    gzip on;
    gzip_static on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml;
    gzip_min_length 1k;

    access_log  /www/wwwlogs/eight-exam.log;
    error_log   /www/wwwlogs/eight-exam.error.log;
}
