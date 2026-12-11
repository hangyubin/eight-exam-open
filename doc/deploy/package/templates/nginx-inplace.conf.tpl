# 爱考医院考试系统 · 临时站点就地转换为正式站点
# 由安装向导生成；保留 PHP 运行配置使 install.php 仍可访问（用于以后重装/升级）

server {
    listen 80;__EXTRA_LISTEN__
    server_name __SERVER_NAME__;

    # 站点根目录 = 部署包解压目录（install.php 所在）
    root __WIZ_ROOT__;
    index index.php index.html;

    __PHP_INCLUDE__

    # ---------- 安全：保护部署包内敏感内容 ----------
    location ~* ^/(backend|sql|templates|lib|\.wizard)/ { deny all; }
    location ~* /(install_key\.txt|install\.lock|shellwiz\.sh|install\.sh|install\.php\.bak)$ { deny all; }

    # ---------- 前端静态资源 ----------
    location /exam/ {
        alias __FRONTEND_DIR__/;
        index index.html;
        try_files $uri $uri/ /exam/index.html;
    }

    # ---------- 后端接口反代 ----------
    location /exam-api/ {
        proxy_pass http://127.0.0.1:__SERVER_PORT__/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        client_max_body_size 500m;
        proxy_read_timeout 600s;
    }

    # 根路径跳转前端
    location = / { return 301 /exam/; }

    gzip on;
    gzip_static on;
    gzip_types text/plain text/css application/json application/javascript text/xml application/xml;
    gzip_min_length 1k;
}
