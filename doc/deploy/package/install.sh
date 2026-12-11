#!/bin/bash
# ============================================================
# 爱考医院考试系统 - 宝塔面板安装向导
#
# 功能：
#   1. 环境检测（宝塔/Nginx/MySQL/Redis/Java项目管理器/JDK）
#   2. 交互式收集数据库、Redis、域名、JVM 等参数
#   3. 自动建库、建用户、导入 SQL
#   4. 部署前后端产物到向导指定目录（默认 /www/wwwroot/eight-exam）
#   5. 以 www 用户启动后端并验证（开机自启/守护由用户在 Java 项目管理器手动注册，约 1 分钟）
#   6. 自动生成 Nginx 站点配置并重载
#   7. 启动并验证
#
# 用法：bash install.sh
# ============================================================

set -e

# ---------- 参数解析 ----------
# --auto        非交互模式（配合网页向导或静默重装）
# --conf PATH   配置文件路径（bash 格式 KEY='value'）
# --web-dir PATH  网页向导站点目录（完成后在此写 install.lock 同步锁定网页向导）
AUTO_MODE=0
CONF_ARG=""
WEB_DIR_ARG=""
while [ $# -gt 0 ]; do
    case "$1" in
        --auto) AUTO_MODE=1 ;;
        --conf) CONF_ARG="$2"; shift ;;
        --web-dir) WEB_DIR_ARG="$2"; shift ;;
    esac
    shift
done

# ---------- 基础路径 ----------
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PKG_BACKEND="$SCRIPT_DIR/backend"
PKG_FRONTEND="$SCRIPT_DIR/frontend"
PKG_SQL="$SCRIPT_DIR/sql"
TPL_DIR="$SCRIPT_DIR/templates"

# 以下为默认值，向导运行时可修改
DEFAULT_INSTALL_DIR="/www/wwwroot/eight-exam"
DEFAULT_UPLOAD_PATH="/home/eight/uploadPath"
INSTALL_DIR="$DEFAULT_INSTALL_DIR"
UPLOAD_PATH="$DEFAULT_UPLOAD_PATH"
SERVER_PORT="8080"
ADMIN_USER="admin"
ADMIN_PASS_HASH=""
TOKEN_SECRET=""
PROJECT_NAME="eight-exam"

# ---------- 宝塔路径 ----------
BT_PANEL_DIR="/www/server/panel"
BT_NGINX_BIN="/www/server/nginx/sbin/nginx"
BT_VHOST_DIR="/www/server/panel/vhost/nginx"
BT_MYSQL_BIN="/www/server/mysql/bin/mysql"
BT_MYSQL_CNF="/etc/my.cnf"
BT_REDIS_CONF="/www/server/redis/redis.conf"

# ---------- 颜色 ----------
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; BOLD='\033[1m'; NC='\033[0m'
info()  { echo -e "${GREEN}[✓]${NC} $1"; }
step()  { echo -e "\n${CYAN}${BOLD}==== $1 ====${NC}"; }
warn()  { echo -e "${YELLOW}[!]${NC} $1"; }
error() { echo -e "${RED}[✗]${NC} $1"; }
# die：报错退出；网页向导模式（STATUS_FILE 已设置）同时标记状态为失败，供网页轮询识别
die()   { error "$1"; [ -n "$STATUS_FILE" ] && echo 1 > "$STATUS_FILE" 2>/dev/null && chmod 644 "$STATUS_FILE" 2>/dev/null; exit 1; }

# 部署锁校验：锁文件必须由安装程序生成（含 lock_token=32位随机字母数字）才有效。
# 误建/残留的空文件不含令牌，不构成锁，改名备份后放行，避免安装被假锁卡死。
is_valid_lock() {  # $1=锁文件路径
    [ -f "$1" ] && grep -qE '^lock_token=[A-Za-z0-9]{32}$' "$1" 2>/dev/null
}
quarantine_lock() {  # $1=无效锁文件路径
    warn "发现无效部署锁（非安装程序生成，缺少令牌）：$1，已忽略并备份为 $1.invalid"
    mv -f "$1" "$1.invalid" 2>/dev/null || rm -f "$1" 2>/dev/null || true
}

# ---------- 网页向导模式初始化（--web-dir 指向 install.php 所在站点目录） ----------
# 本脚本全部输出自动附加到 .wizard/install.log，状态写入 .wizard/status.txt（''=运行中, 0=成功, 1=失败）
if [ -n "$WEB_DIR_ARG" ] && [ -d "$WEB_DIR_ARG" ]; then
    WIZ_DIR="$WEB_DIR_ARG/.wizard"
    mkdir -p "$WIZ_DIR" 2>/dev/null || true
    chmod 755 "$WIZ_DIR" 2>/dev/null || true
    chown www:www "$WIZ_DIR" 2>/dev/null || true
    STATUS_FILE="$WIZ_DIR/status.txt"
    LOG_FILE="$WIZ_DIR/install.log"
    # 先创建文件并设置属主权限，确保后续 root 写入的日志 PHP(www) 可读
    touch "$LOG_FILE" 2>/dev/null || true
    chown www:www "$LOG_FILE" 2>/dev/null || true
    chmod 644 "$LOG_FILE" 2>/dev/null || true
    echo running > "$STATUS_FILE" 2>/dev/null || true
    chown www:www "$STATUS_FILE" 2>/dev/null || true
    chmod 644 "$STATUS_FILE" 2>/dev/null || true
    umask 022
    # tee 双输出：终端实时显示安装全过程，同时写入日志文件供网页「检查状态」读取
    # 文件已预先 touch + chown www:www + chmod 644，tee -a 追加不会改变属主权限
    echo "════ 安装开始，过程输出如下（终端与网页向导同步）════"
    exec > >(tee -a "$LOG_FILE") 2>&1
fi

# ---------- 交互输入 ----------
# ask "提示" 变量名 默认值
ask() {
    local prompt="$1" var="$2" default="$3" input
    if [ -n "$default" ]; then
        read -rp "$(echo -e "${BOLD}$prompt${NC} [${YELLOW}$default${NC}]: ")" input
        eval "$var=\"\${input:-$default}\""
    else
        while :; do
            read -rp "$(echo -e "${BOLD}$prompt${NC}: ")" input
            if [ -n "$input" ]; then eval "$var=\"$input\""; break; fi
        done
    fi
}
# ask_secret 密码输入（不回显），可空
ask_secret() {
    local prompt="$1" var="$2" default="$3" input
    if [ -n "$default" ]; then
        read -srp "$(echo -e "${BOLD}$prompt${NC} [回车沿用已保存值]: ")" input
        echo
        eval "$var=\"\${input:-$default}\""
    else
        read -srp "$(echo -e "${BOLD}$prompt${NC}: ")" input
        echo
        eval "$var=\"$input\""
    fi
}

# ---------- 自动探测 MySQL root 密码 ----------
# 按优先级探测：MYSQL_PWD 环境变量 → /root/.my.cnf → socket 无密码登录
# 都探测不到时才进入交互式输入（用户说"用 root 权限不想手动输"，所以尽力自动）
detect_mysql_root_pass() {
    local bin="$BT_MYSQL_BIN"
    # 1. 环境变量（可能由调用方设置）
    if [ -n "${MYSQL_PWD:-}" ] && "$bin" -uroot -e "SELECT 1;" >/dev/null 2>&1; then
        echo "$MYSQL_PWD"; return 0
    fi
    # 2. /root/.my.cnf
    if [ -f /root/.my.cnf ]; then
        local p
        p=$(grep -m1 '^password=' /root/.my.cnf 2>/dev/null | cut -d= -f2- | tr -d '"'"'"' ')
        if [ -n "$p" ] && "$bin" -uroot -p"$p" -e "SELECT 1;" >/dev/null 2>&1; then
            echo "$p"; return 0
        fi
    fi
    # 3. socket 无密码登录（本机 root 走 unix_socket 常不需要密码）
    if "$bin" -uroot -e "SELECT 1;" >/dev/null 2>&1; then
        echo ""; return 0
    fi
    return 1
}

echo -e "${CYAN}${BOLD}"
cat <<'BANNER'
╔══════════════════════════════════════════════╗
║        爱考医院考试系统 · 宝塔安装向导        ║
╚══════════════════════════════════════════════╝
BANNER
echo -e "${NC}"

# ---------- 自动模式提前加载配置：环境检测需使用用户配置的后端端口 ----------
if [ "$AUTO_MODE" = "1" ] && [ -n "$CONF_ARG" ] && [ -f "$CONF_ARG" ]; then
    # shellcheck disable=SC1090
    source "$CONF_ARG"
    INSTALL_DIR="${INSTALL_DIR%/}"
    SERVER_PORT="${SERVER_PORT:-8080}"
fi

# ---------- 0. 权限与产物检查 ----------
[ "$(id -u)" = "0" ] || die "请使用 root 用户运行（宝塔终端默认即 root）：bash install.sh"
[ -f "$PKG_BACKEND/eight-admin.jar" ] || die "未找到后端产物 backend/eight-admin.jar，请确认部署包完整"
[ -f "$PKG_FRONTEND/index.html" ]     || die "未找到前端产物 frontend/index.html，请确认部署包完整"
[ -f "$PKG_SQL/3_seed_data.sql" ]     || die "未找到 sql/ 目录下的数据库脚本"

# ---------- 0.1 自动模式预检：MySQL root 密码（网页向导场景提前给明确提示） ----------
if [ "$AUTO_MODE" = "1" ] && [ -n "$ROOT_DB_PASS" ]; then
    MYBIN="mysql"; [ -x "$BT_MYSQL_BIN" ] && MYBIN="$BT_MYSQL_BIN"
    if ! "$MYBIN" -uroot -p"$ROOT_DB_PASS" -e "SELECT 1;" >/dev/null 2>&1; then
        die "MySQL root 密码验证不通过，请回到网页向导修改后重新生成安装命令"
    fi
    info "[预检] MySQL root 连接成功"
fi

# ---------- 1. 环境检测 ----------
step "第 1 步 / 共 6 步：环境检测"

ENV_OK=1
[ -d "$BT_PANEL_DIR" ] && info "宝塔面板已安装" || { error "未检测到宝塔面板（$BT_PANEL_DIR）"; ENV_OK=0; }
[ -x "$BT_NGINX_BIN" ] && info "Nginx 已安装" || { error "未检测到宝塔 Nginx，请在软件商店安装 Nginx"; ENV_OK=0; }
[ -x "$BT_MYSQL_BIN" ] && info "MySQL 已安装" || { error "未检测到宝塔 MySQL，请在软件商店安装 MySQL 5.7/8.0"; ENV_OK=0; }
[ -f "$BT_REDIS_CONF" ] && info "Redis 已安装" || { error "未检测到宝塔 Redis，请在软件商店安装 Redis"; ENV_OK=0; }

JDK_PATH=""
if [ -d /www/server/java ]; then
    JDK_PATH=$(ls -d /www/server/java/jdk1.8* 2>/dev/null | head -1)
    JDK_PATH=${JDK_PATH%/}
fi
if [ -n "$JDK_PATH" ] && [ -x "$JDK_PATH/bin/java" ]; then
    info "JDK 8：$JDK_PATH"
else
    error "未在 Java 项目管理器中安装 JDK 8"
    echo -e "    ${YELLOW}请操作：宝塔软件商店 → 安装「Java项目管理器」→ 打开 → JDK 管理 → 安装 JDK 1.8${NC}"
    ENV_OK=0
fi

# Java 项目管理器插件目录（宝塔各版本命名不同，逐一探测；JDK 由其安装，JDK 目录存在亦可佐证）
JAVA_PLUGIN_DIR=""
for d in "$BT_PANEL_DIR/plugin/java_manager" "$BT_PANEL_DIR/plugin/java" "$BT_PANEL_DIR/plugin/java_project" "$BT_PANEL_DIR/plugin/jdk_manager"; do
    [ -d "$d" ] && { JAVA_PLUGIN_DIR="$d"; break; }
done
if [ -n "$JAVA_PLUGIN_DIR" ]; then
    info "Java 项目管理器已安装（$JAVA_PLUGIN_DIR）"
elif [ -d /www/server/java ] && [ -n "$(ls -A /www/server/java 2>/dev/null)" ]; then
    info "Java 项目管理器已安装（通过 JDK 安装目录 /www/server/java 判定）"
    JAVA_PLUGIN_DIR="detected-by-jdk"
else
    error "未检测到「Java 项目管理器」插件，请在软件商店安装"
    echo -e "    ${YELLOW}请操作：宝塔软件商店 → 搜索「Java 项目管理器」→ 安装${NC}"
    ENV_OK=0
fi

# ---------- 端口占用检测 ----------
PORT_LISTEN() { ss -tln 2>/dev/null | awk '{print $4}' | grep -E ":$1\$" | head -1; }

if [ -n "$(PORT_LISTEN 80)" ]; then
    info "80 端口已被监听（Nginx 站点正常状态）"
fi

if [ -n "$(PORT_LISTEN $SERVER_PORT)" ]; then
    PORT_PROC=$(ss -tlnp 2>/dev/null | grep -E ":$SERVER_PORT\s" | grep -oE 'users:\(\("[^"]+"' | head -1 | tr -d '("')
    if echo "$PORT_PROC" | grep -qi "eight-admin"; then
        warn "$SERVER_PORT 端口由旧的考试系统后端占用，安装时会自动停止它"
    elif [ -n "$PORT_PROC" ]; then
        error "$SERVER_PORT 端口被其他程序占用（$PORT_PROC），请先停止该程序或修改后端端口"
        ENV_OK=0
    else
        warn "$SERVER_PORT 端口已有监听（无法识别进程），若安装启动失败请排查该端口"
    fi
else
    info "$SERVER_PORT 端口空闲（后端将使用此端口，仅内部访问，无需对防火墙放行）"
fi

[ "$ENV_OK" = "1" ] || die "环境检测未通过，请按上述提示安装后重新运行本向导"

# ---------- 2. 读取/收集参数 ----------
step "第 2 步 / 共 6 步：配置参数"

if [ "$AUTO_MODE" = "1" ]; then
    # 自动模式：全部参数来自配置文件（网页向导生成或上次安装保存）
    if [ -z "$CONF_ARG" ] || [ ! -f "$CONF_ARG" ]; then
        die "自动模式需要有效的 --conf 配置文件"
    fi
    # shellcheck disable=SC1090
    source "$CONF_ARG"
    INSTALL_DIR="${INSTALL_DIR%/}"
    UPLOAD_PATH="${UPLOAD_PATH%/}"
    DB_USER="${DB_USER:-root}"   # 应用统一使用 root 连接（与 maccms 同款做法）
    # conf 里没给 MySQL root 密码时自动探测，避免 auto 模式卡壳
    if [ -z "${ROOT_DB_PASS:-}" ]; then
        if DETECTED=$(detect_mysql_root_pass 2>/dev/null); then
            ROOT_DB_PASS="$DETECTED"
            info "自动模式：已探测 MySQL root 密码"
        else
            die "自动模式缺少 ROOT_DB_PASS 且无法自动探测，请在配置文件中补充或手动在 /root/.my.cnf 写入"
        fi
    fi
    CONF_FILE="$INSTALL_DIR/install.conf"
    info "自动模式：配置来源 $CONF_ARG（域名 $SERVER_NAME，库 $DB_NAME）"
else
    # 交互模式
    # 先确定部署目录（安装记录保存在该目录下）
    ask "程序部署目录（前后端程序安装位置）" INSTALL_DIR "$DEFAULT_INSTALL_DIR"
    # 去掉结尾斜杠
    INSTALL_DIR="${INSTALL_DIR%/}"
    CONF_FILE="$INSTALL_DIR/install.conf"

    # 已安装过则询问
    REUSE=""
    if [ -f "$CONF_FILE" ]; then
        warn "检测到已有安装配置：$CONF_FILE"
        ask "输入 1=沿用上次配置重新部署（更新程序），2=重新填写配置" REUSE "1"
    fi

    if [ "$REUSE" = "1" ]; then
        source "$CONF_FILE"
        info "已沿用上次配置（域名：$SERVER_NAME，库：$DB_NAME）"
    else
        DEFAULT_IP=$(hostname -I 2>/dev/null | awk '{print $1}')
        [ -z "$DEFAULT_IP" ] && DEFAULT_IP="你的服务器IP"
        ask "域名或服务器 IP（访问地址用）" SERVER_NAME "$DEFAULT_IP"
        ask "后端端口（仅服务器内部访问）" SERVER_PORT "$SERVER_PORT"
        case "$SERVER_PORT" in
            ''|*[!0-9]*) warn "端口需为纯数字，已回退默认 8080"; SERVER_PORT="8080" ;;
        esac

        echo ""
        echo -e "${BOLD}管理员账号${NC}"
        ask "管理员登录账号（默认 admin）" ADMIN_USER "admin"
        echo -e "    密码保持默认 admin123，建议安装完成后登录系统修改"

        echo ""
        echo -e "${BOLD}目录配置${NC}"
        ask "文件上传目录（试题图片/头像/抓拍照，建议放在数据盘）" UPLOAD_PATH "$DEFAULT_UPLOAD_PATH"
        UPLOAD_PATH="${UPLOAD_PATH%/}"

        echo ""
        echo -e "${BOLD}MySQL 配置${NC}"
        # 优先自动探测 root 密码（/root/.my.cnf / MYSQL_PWD / socket 无密码），
        # 探测到就直接用，不再交互式输入
        if ROOT_DB_PASS=$(detect_mysql_root_pass 2>/dev/null); then
            if [ -n "$ROOT_DB_PASS" ]; then
                info "已自动读取 MySQL root 密码（来源：/root/.my.cnf 或 MYSQL_PWD）"
            else
                info "本机 root 可直接登录 MySQL（socket 无密码）"
            fi
        else
            warn "无法自动探测 MySQL root 密码，请手动输入"
            while :; do
                ask_secret "请输入 MySQL root 密码" ROOT_DB_PASS ""
                if "$BT_MYSQL_BIN" -uroot -p"$ROOT_DB_PASS" -e "SELECT 1;" >/dev/null 2>&1; then
                    info "MySQL 连接成功"; break
                fi
                error "root 密码连接失败，请重新输入"
            done
        fi

        ask "业务数据库名" DB_NAME "eight-exam"
        # 使用 root 账号连接数据库（与 maccms 一致），不创建额外数据库用户
        DB_USER="root"
        DB_PASS="$ROOT_DB_PASS"

        echo ""
        echo -e "${BOLD}Redis 配置${NC}"
        DETECTED_REDIS_PASS=$(grep -E "^[[:space:]]*requirepass" "$BT_REDIS_CONF" 2>/dev/null | tail -1 | awk '{print $2}' | tr -d '"'"'"'')
        if [ -n "$DETECTED_REDIS_PASS" ]; then
            info "已自动读取 Redis 密码（来源：$BT_REDIS_CONF）"
            REDIS_PASS="$DETECTED_REDIS_PASS"
        else
            info "Redis 未设置密码"
            REDIS_PASS=""
        fi

        echo ""
        echo -e "${BOLD}JVM 与端口${NC}"
        MEM_MB=$(free -m | awk '/Mem:/{print int($2*0.5)}')
        [ "$MEM_MB" -gt 1024 ] && XMX="1024" || XMX="$MEM_MB"
        info "自动分配 JVM 最大内存 ${XMX}MB（按物理内存 50%，上限 1024MB）"
        JVM_OPTS="-Xms256m -Xmx${XMX}m"
    fi
fi

# ---------- 部署锁：防止重复部署清空数据库 ----------
# 安装成功后在脚本目录写入唯一锁文件 install.lock（内含安装时生成的 32 位令牌 lock_token）；
# 只有令牌合法的锁才被承认，重跑安装会 drop 并重建全部表，导致数据丢失
if is_valid_lock "$SCRIPT_DIR/install.lock"; then
    error "检测到本系统已完成部署（部署锁：$SCRIPT_DIR/install.lock），重复执行会清空数据库全部数据（试题/试卷/考试记录/成绩）！"
    echo ""
    echo -e "  ${BOLD}日常操作不需要重新安装：${NC}"
    echo -e "  · 重启后端：宝塔「Java 项目管理器」→ eight-exam → 重启"
    echo -e "  · 更新程序：替换 $INSTALL_DIR/backend/eight-admin.jar 后重启即可，不要重跑安装脚本"
    echo ""
    echo -e "  ${YELLOW}如确需重新安装（全部数据清空），先删除部署锁：${NC}"
    echo -e "  ${YELLOW}rm -f $SCRIPT_DIR/install.lock${NC}"
    echo -e "  ${YELLOW}然后重新运行本脚本${NC}"
    echo ""
    die "安装已中止（部署锁保护）"
elif [ -f "$SCRIPT_DIR/install.lock" ]; then
    # 文件存在但无合法令牌 = 误建/残留的假锁，不阻断安装
    quarantine_lock "$SCRIPT_DIR/install.lock"
fi

# ---------- 3. 部署文件 ----------
step "第 3 步 / 共 6 步：部署程序文件"

mkdir -p "$INSTALL_DIR/backend" "$INSTALL_DIR/frontend"

# 同路径保护：部署包目录与安装目录重合时，cp 源=目标会报错中止
safe_cp_file() {
    local src="$1" dst="$2"
    if [ "$(realpath "$src" 2>/dev/null)" = "$(realpath "$dst" 2>/dev/null)" ]; then
        info "（$src 与目标相同，跳过复制）"
        return 0
    fi
    cp -f "$src" "$dst"
}
safe_cp_dir() {
    local src="$1" dst="$2"
    if [ "$(realpath "$src" 2>/dev/null)" = "$(realpath "$dst" 2>/dev/null)" ]; then
        info "（$src 与目标相同，跳过复制）"
        return 0
    fi
    cp -rf "$src/." "$dst/"
}

info "复制后端 jar ..."
safe_cp_file "$PKG_BACKEND/eight-admin.jar" "$INSTALL_DIR/backend/eight-admin.jar"

info "复制前端文件 ..."
safe_cp_dir "$PKG_FRONTEND" "$INSTALL_DIR/frontend"

mkdir -p "$UPLOAD_PATH"
chown -R www:www "$UPLOAD_PATH" 2>/dev/null || true
chmod -R 755 "$UPLOAD_PATH"

# 后端 logback 日志目录：部署目录/logs（启动参数 -Dlog.path 指向此处）
LOG_HOME="$INSTALL_DIR/logs"
mkdir -p "$LOG_HOME"
chown -R www:www "$LOG_HOME" 2>/dev/null || true
chmod -R 755 "$LOG_HOME" 2>/dev/null || true

chown -R www:www "$INSTALL_DIR" 2>/dev/null || true
info "上传目录就绪：$UPLOAD_PATH"
info "后端日志目录就绪：$LOG_HOME"

# ---------- 4. 数据库初始化 ----------
step "第 4 步 / 共 6 步：初始化数据库"

MYSQL_CMD="$BT_MYSQL_BIN -uroot -p$ROOT_DB_PASS"

# 探测 MySQL 实际端口（宝塔默认 3306，改过端口的服务器必须用真实端口，否则应用连不上）
DB_PORT=$(grep -E "^[[:space:]]*port[[:space:]]*=" "$BT_MYSQL_CNF" 2>/dev/null | tail -1 | sed 's/[^0-9]//g')
[ -z "$DB_PORT" ] && DB_PORT=3306
info "MySQL 端口：$DB_PORT"

info "创建数据库 $DB_NAME ..."
$MYSQL_CMD -e "CREATE DATABASE IF NOT EXISTS \`$DB_NAME\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"

# 应用直接使用 root 账号连接（与 maccms 同款做法），不创建独立数据库用户、无需授权
DB_USER="root"
DB_PASS="$ROOT_DB_PASS"

# 连通性验证：用 root + 密码走 TCP 实连一次，提前暴露「库建好了但连不上」的问题
if MYSQL_PWD="$DB_PASS" "$BT_MYSQL_BIN" -h127.0.0.1 -P"$DB_PORT" -u"$DB_USER" -e "SELECT 1;" >/dev/null 2>&1; then
    info "数据库连通性验证通过：$DB_USER@127.0.0.1:$DB_PORT"
else
    die "root 无法通过 127.0.0.1:$DB_PORT 连接数据库，请检查 MySQL 端口/监听地址/root 密码是否正确"
fi

# 向导页展示用：记录真实端口
[ -n "$WIZ_DIR" ] && printf '%s' "$DB_PORT" > "$WIZ_DIR/db_port.txt" 2>/dev/null && chmod 644 "$WIZ_DIR/db_port.txt" 2>/dev/null


info "导入数据库脚本（按序）..."
for f in 1_system_schema.sql 2_exam_schema.sql 3_seed_data.sql; do
    echo "    → $f"
    $MYSQL_CMD "$DB_NAME" < "$PKG_SQL/$f"
done

# 管理员账号/密码自定义（密码哈希由网页向导用 PHP password_hash 生成，
# $2y$ 前缀与 Spring Security BCrypt 兼容；终端安装只支持改账号，密码登录后修改）
if [ -n "$ADMIN_USER" ] && [ "$ADMIN_USER" != "admin" ]; then
    info "设置管理员账号为 $ADMIN_USER ..."
    $MYSQL_CMD "$DB_NAME" -e "UPDATE sys_user SET user_name='$ADMIN_USER' WHERE user_id=1;"
fi
if [ -n "$ADMIN_PASS_HASH" ]; then
    info "设置管理员自定义密码 ..."
    $MYSQL_CMD "$DB_NAME" -e "UPDATE sys_user SET password='$ADMIN_PASS_HASH' WHERE user_id=1;"
fi
if [ -n "$ADMIN_PASS_HASH" ]; then
    info "数据库初始化完成（管理员：$ADMIN_USER，密码为安装向导中自定义）"
else
    info "数据库初始化完成（管理员：$ADMIN_USER，密码：admin123，请登录后修改）"
fi

# Druid 监控控制台密码（随机；自动模式下沿用配置文件中的值）
if [ -z "$DRUID_PASS" ]; then
    DRUID_PASS=$(tr -dc 'A-Za-z0-9' </dev/urandom | head -c 12)
fi

# MySQL 密码含特殊字符时的 shell 转义
printf -v QPASS '%q' "$ROOT_DB_PASS"
MYSQL_CMD="$BT_MYSQL_BIN -uroot -p$QPASS"

# sed 替换值转义（防止密码含 \\、&、# 破坏替换）
sed_esc() { printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/[&#]/\\&/g'; }
# 写入 YAML 单引号值时额外把 ' 转成 ''（YAML 单引号转义规则），避免密码含单引号导致配置解析失败
sed_esc_yaml() { sed_esc "$1" | sed -e "s/'/''/g"; }
ESC_DB_PASS=$(sed_esc_yaml "$DB_PASS")
ESC_REDIS_PASS=$(sed_esc_yaml "$REDIS_PASS")
ESC_DRUID_PASS=$(sed_esc_yaml "$DRUID_PASS")
ESC_UPLOAD=$(sed_esc "$UPLOAD_PATH")

# ---------- 5. 生成后端配置 ----------
step "第 5 步 / 共 6 步：生成配置"

# 单一外部配置：安装目录/backend/application.yml
# 同一份文件同时支持两种加载方式，密码只存一处：
#   1) 启动命令 --spring.config.additional-location=file:$INSTALL_DIR/backend/（目录形式，读取其中的 application.yml）
#   2) Java 项目管理器工作目录在 jar 同级时，Spring Boot 自动加载 file:./application.yml
# 为什么统一叫 application.yml 而不是 application-prod.yml：
#   application-prod.yml 属于 profile 专属资源，Spring Boot 2.4+ 禁止其中出现 spring.profiles.active
#   （会直接报 InvalidConfigDataPropertyException 起不来）；application.yml 非 profile 专属，
#   可以写 spring.profiles.active: prod，从而在启动命令丢参时仍能激活生产配置。
BASE_YML="$INSTALL_DIR/backend/application.yml"
sed \
    -e "s#__DB_HOST__#127.0.0.1#g" \
    -e "s#__DB_PORT__#$DB_PORT#g" \
    -e "s#__DB_NAME__#$DB_NAME#g" \
    -e "s#__DB_USER__#$DB_USER#g" \
    -e "s#__DB_PASS__#$ESC_DB_PASS#g" \
    -e "s#__REDIS_HOST__#127.0.0.1#g" \
    -e "s#__REDIS_PORT__#6379#g" \
    -e "s#__REDIS_PASS__#$ESC_REDIS_PASS#g" \
    -e "s#__DRUID_PASS__#$ESC_DRUID_PASS#g" \
    -e "s#__UPLOAD_PATH__#$ESC_UPLOAD#g" \
    "$TPL_DIR/application.yml.tpl" > "$BASE_YML"
# profile 激活（spring.profiles.active: prod）已由模板自带，无需再次注入，避免 YAML 重复键
# 清理旧版本遗留的 profile 配置，避免与新配置同时加载造成歧义
rm -f "$INSTALL_DIR/backend/application-prod.yml"
chmod 600 "$BASE_YML"
chown www:www "$BASE_YML" 2>/dev/null || true
info "后端配置：$BASE_YML"

# www 用户需要可登录 shell，Java 项目管理器才能以 www 启动
WWW_SHELL=$(getent passwd www | cut -d: -f7)
if [ "$WWW_SHELL" != "/bin/bash" ] && [ "$WWW_SHELL" != "/bin/sh" ]; then
    usermod -s /bin/bash www 2>/dev/null && info "已将 www 用户 shell 设置为 /bin/bash" || warn "无法修改 www 用户 shell，如需以 www 运行请手动执行：usermod -s /bin/bash www"
fi

# 完整启动命令（供 Java 项目管理器与脚本启动使用）
# 业务配置（数据源/Redis/上传目录）全部渲染进 jar 同级 application.yml，
# 经 --spring.config.additional-location 绝对路径加载（不受 Java 项目管理器工作目录影响）；
# 命令不含 & 等特殊字符——su -c 双层 shell 或粘进管理器都不会被截断。
# 始终重建：JDK 以本机探测结果为准（open_basedir 下网页向导可能写入占位假路径）
# -Dfile.encoding/-Dsun.jnu.encoding：BT 管理器经 su - www 启动时 LANG 易丢失，
# 不指定时 JVM/Logback 回退系统默认字符集，中文日志会变成 ńł▒ĶĆā 类乱码
# -Duser.timezone=Asia/Shanghai：固定 JVM 为北京时间，与 jdbc serverTimezone=GMT+8 对齐，
# 避免系统时区为 UTC 时考试时间窗 NOW()/begin_time 比较错位 8 小时
START_CMD="$JDK_PATH/bin/java $JVM_OPTS -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8 -Duser.timezone=Asia/Shanghai -Dlog.path=$INSTALL_DIR/logs -jar $INSTALL_DIR/backend/eight-admin.jar --spring.profiles.active=prod --spring.config.additional-location=file:$INSTALL_DIR/backend/ --server.port=$SERVER_PORT"
# Redis 有密码时同样走命令行参数（jar 内默认无密码）
[ -n "$REDIS_PASS" ] && START_CMD="$START_CMD --spring.redis.password=$REDIS_PASS"

# ---------- 登录密钥（JWT token.secret）----------
# 安装时随机生成 64 位密钥并写入 install.conf，与本次部署绑定：
#   · 沿用配置重装时密钥保持不变，已登录用户不受影响
#   · 手工更换密钥会使所有登录状态立即失效（等同重新部署才能恢复）
case "$START_CMD" in
    *--token.secret*) : ;;
    *)
        [ -z "$TOKEN_SECRET" ] && TOKEN_SECRET=$(tr -dc 'A-Za-z0-9' </dev/urandom | head -c 64)
        START_CMD="$START_CMD --token.secret=$TOKEN_SECRET"
        ;;
esac

# 网页向导模式：把最终启动命令写成 www 可读文件，供完成页"手动注册 Java 项目管理器"展示
# （含 token.secret 与本机探测的真实 JDK 路径，genconf 阶段无法预知）
if [ -n "$WIZ_DIR" ] && [ -d "$WIZ_DIR" ]; then
    printf '%s\n' "$START_CMD" > "$WIZ_DIR/start_cmd.txt" 2>/dev/null || true
    chmod 644 "$WIZ_DIR/start_cmd.txt" 2>/dev/null || true
fi

# ---------- 6. Nginx 站点配置 ----------
step "第 6 步 / 共 6 步：配置站点"

# 后端不在此启动——由用户在宝塔 Java 项目管理器中手动注册并启动

# 6.1 Nginx 站点
WIZ_ROOT="$SCRIPT_DIR"
SITE_CONF="$BT_VHOST_DIR/eight-exam.conf"
IN_PLACE_CONF=""

# 就地转换：当正式访问地址就是临时安装站点本身（SERVER_NAME=IP 且站点根目录=解压目录），
# 找到该临时站点的配置文件，直接改写为正式站点配置，免去建两个站点
if [ "${IN_PLACE:-n}" = "y" ]; then
    for c in "$BT_VHOST_DIR"/*.conf; do
        [ -f "$c" ] || continue
        # 固定字符串匹配：配置里同时出现正式地址和解压目录，即认定是临时安装站点
        if grep -qF "$SERVER_NAME" "$c" 2>/dev/null && grep -qF "$WIZ_ROOT" "$c" 2>/dev/null; then
            IN_PLACE_CONF="$c"
            break
        fi
    done
fi

if [ -n "$IN_PLACE_CONF" ]; then
    # 保留宝塔的 PHP 运行配置（install.php 以后仍可访问，用于重装/升级向导）
    PHP_INC=$(grep -o 'include enable-php[^;]*;' "$IN_PLACE_CONF" | head -1)
    [ -z "$PHP_INC" ] && PHP_INC="#（未检测到 PHP 运行配置）"
    # 保留临时站点原监听端口：就地转换为 80 后，向导页（仍停留在原端口）才能继续轮询安装状态
    WIZ_PORT=$(grep -m1 -o 'listen[^;]*' "$IN_PLACE_CONF" | grep -o '[0-9]\+' | tail -1)
    if [ -n "$WIZ_PORT" ] && [ "$WIZ_PORT" != "80" ]; then
        EXTRA_LISTEN=" listen $WIZ_PORT;"
    else
        EXTRA_LISTEN=""
    fi
    sed \
        -e "s#__SERVER_NAME__#$SERVER_NAME#g" \
        -e "s#__WIZ_ROOT__#$WIZ_ROOT#g" \
        -e "s#__FRONTEND_DIR__#$INSTALL_DIR/frontend#g" \
        -e "s#__SERVER_PORT__#$SERVER_PORT#g" \
        -e "s#__PHP_INCLUDE__#$PHP_INC#g" \
        -e "s#__EXTRA_LISTEN__#$EXTRA_LISTEN#g" \
        "$TPL_DIR/nginx-inplace.conf.tpl" > "$IN_PLACE_CONF"
    SITE_CONF="$IN_PLACE_CONF"
    info "临时站点已就地转换为正式站点：$IN_PLACE_CONF（监听 80$([ -n "$EXTRA_LISTEN" ] && echo " 与原端口 $WIZ_PORT")）"
elif [ "${IN_PLACE:-n}" = "y" ]; then
    warn "未找到与解压目录关联的临时站点配置，改用独立配置 $BT_VHOST_DIR/eight-exam.conf"
    warn "若 $SERVER_NAME 上已有站点，两者将冲突；请到宝塔「网站」删除旧站点后重跑安装"
    SITE_CONF="$BT_VHOST_DIR/eight-exam.conf"
elif [ -f "$BT_VHOST_DIR/$SERVER_NAME.conf" ]; then
    SITE_CONF="$BT_VHOST_DIR/$SERVER_NAME.conf"
else
    SITE_CONF="$BT_VHOST_DIR/eight-exam.conf"
fi

# 非就地转换时渲染独立站点配置（就地转换的配置已在前一步写入）
if [ -z "$IN_PLACE_CONF" ]; then
    sed \
        -e "s#__SERVER_NAME__#$SERVER_NAME#g" \
        -e "s#__FRONTEND_DIR__#$INSTALL_DIR/frontend#g" \
        -e "s#__SERVER_PORT__#$SERVER_PORT#g" \
        "$TPL_DIR/nginx.conf.tpl" > "$SITE_CONF"
    info "Nginx 配置：$SITE_CONF"
fi

if "$BT_NGINX_BIN" -t 2>/dev/null; then
    "$BT_NGINX_BIN" -s reload
    info "Nginx 配置检测通过并已重载"
else
    die "Nginx 配置检测失败，请检查 $SITE_CONF"
fi

# ---------- 保存安装配置 ----------
cat > "$CONF_FILE" <<EOF
# 爱考考试系统安装配置（由安装向导生成，chmod 600）
INSTALL_DIR="$INSTALL_DIR"
UPLOAD_PATH="$UPLOAD_PATH"
SERVER_NAME="$SERVER_NAME"
DB_NAME="$DB_NAME"
DB_USER="$DB_USER"
DB_PASS="$DB_PASS"
ROOT_DB_PASS="$ROOT_DB_PASS"
REDIS_PASS="$REDIS_PASS"
DRUID_PASS="$DRUID_PASS"
JVM_OPTS="$JVM_OPTS"
JDK_PATH="$JDK_PATH"
SERVER_PORT="$SERVER_PORT"
ADMIN_USER="$ADMIN_USER"
ADMIN_PASS_HASH="$ADMIN_PASS_HASH"
TOKEN_SECRET="$TOKEN_SECRET"
START_CMD="$START_CMD"
EOF
chmod 600 "$CONF_FILE"

# 标记已安装：唯一锁文件 install.lock（与网页向导 install.php 同目录，一并锁定向导与终端脚本）
# lock_token 为安装时生成的 32 位随机令牌：只有含合法令牌的锁才会被 install.sh / 网页向导承认
LOCK_NOW="$(date '+%F %T')"
LOCK_TOKEN="$(tr -dc 'A-Za-z0-9' </dev/urandom | head -c 32)"
LOCK_CONTENT="# 爱考医院考试系统 · 部署锁
# 本文件由安装程序生成，存在且 lock_token 合法即表示系统已安装；重新运行向导会清空全部数据
lock_token=$LOCK_TOKEN
installed_at=$LOCK_NOW
install_dir=$INSTALL_DIR
db_name=$DB_NAME
server_port=$SERVER_PORT"

write_lock() {  # $1=锁文件完整路径
    printf '%s\n' "$LOCK_CONTENT" > "$1"
    chmod 644 "$1"
}

write_lock "$SCRIPT_DIR/install.lock"
# 网页向导目录与脚本目录不同（脚本被拷贝执行）时，同步锁到向导目录
if [ -n "$WEB_DIR_ARG" ] && [ -d "$WEB_DIR_ARG" ] \
   && [ "$(realpath "$WEB_DIR_ARG/install.lock" 2>/dev/null)" != "$(realpath "$SCRIPT_DIR/install.lock" 2>/dev/null)" ]; then
    write_lock "$WEB_DIR_ARG/install.lock"
fi

# ---------- 部署完成，写入锁 ----------
# 网页向导模式：标记安装成功
[ -n "$STATUS_FILE" ] && echo 0 > "$STATUS_FILE" && chmod 644 "$STATUS_FILE" 2>/dev/null

# 收回网页向导的一次性 sudoers 授权（wizard-init.sh 写入），避免 www 长期持有 root 通道
if [ -f /etc/sudoers.d/eight-exam-wizard ]; then
    rm -f /etc/sudoers.d/eight-exam-wizard
    info "已自动收回网页向导的临时安装授权（/etc/sudoers.d/eight-exam-wizard）"
fi
echo ""
echo -e "${GREEN}${BOLD}╔══════════════════════════════════════════════╗${NC}"
echo -e "${GREEN}${BOLD}║              部署完成                        ║${NC}"
echo -e "${GREEN}${BOLD}╚══════════════════════════════════════════════╝${NC}"
echo ""
info "部署配置已全部完成，部署锁已写入"
echo ""
echo -e "${BOLD}访问地址：${NC}http://$SERVER_NAME/exam/"
if [ -n "$ADMIN_PASS_HASH" ]; then
    echo -e "${BOLD}登录账号：${NC}$ADMIN_USER（密码为安装时自定义）"
else
    echo -e "${BOLD}登录账号：${NC}$ADMIN_USER / admin123"
fi
echo ""
echo -e "${BOLD}部署目录：${NC}$INSTALL_DIR"
echo -e "${BOLD}上传目录：${NC}$UPLOAD_PATH"
echo -e "${BOLD}Nginx 配置：${NC}$SITE_CONF"
echo ""
echo -e "${BOLD}数据库（应用以 root 账号连接）：${NC}"
echo -e "    地址：127.0.0.1:$DB_PORT   库名：$DB_NAME   用户：root"
echo -e "    密码：$DB_PASS"
echo -e "    宝塔「数据库」页面不会列出该库（由本脚本直接创建），管理请用 phpMyAdmin / Navicat"
echo -e "    凭据另存于：$CONF_FILE 与 $INSTALL_DIR/backend/application.yml（均 600 权限）"

# 安装成功后始终需要手动注册到 Java 项目管理器（开机自启/守护/日志）
echo ""
echo -e "${YELLOW}${BOLD}还需最后一步（在宝塔界面操作一次，约 1 分钟）：${NC}"
echo -e "  1. 打开 ${BOLD}Java 项目管理器 → 添加 Java 项目${NC}"
echo -e "  2. 项目类型：${BOLD}SpringBoot${NC}"
echo -e "  3. 按以下内容填写："
echo -e "     项目名称：${BOLD}$PROJECT_NAME${NC}"
echo -e "     jar 路径：${BOLD}$INSTALL_DIR/backend/eight-admin.jar${NC}"
echo -e "     JDK：${BOLD}$JDK_PATH${NC}"
echo -e "     运行用户：${BOLD}www${NC}"
echo -e "     项目端口：${BOLD}$SERVER_PORT${NC}"
echo -e "     启动命令："
echo -e "${CYAN}$START_CMD${NC}"
echo -e "  4. 点击启动，等待约 30-60 秒后访问上方地址验证"
echo ""
echo -e "  注册后项目即具备开机自启、掉线守护与日志管理。"

echo ""
echo -e "${BOLD}常用操作：${NC}"
echo -e "  更新程序：替换 backend/eight-admin.jar 后，在 Java 项目管理器点「重启」"
echo -e "  重新部署：bash install.sh（选择沿用上次配置）"
