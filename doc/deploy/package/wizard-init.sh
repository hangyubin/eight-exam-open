#!/bin/bash
# ============================================================
# 爱考考试系统 · 网页向导一键安装授权（只需执行一次）
#
# 作用：
#   1. 配置 sudoers 白名单，允许 www 用户免密以 root 执行本目录的 install.sh
#      （命令参数完全固定，仅能触发安装，不能用于执行其他任何命令）
#   2. 解除宝塔 PHP 对 shell_exec/proc_open 的禁用（网页后台拉起安装所必需）
#
# 安全说明：
#   - 安装成功后 install.sh 会自动删除本脚本写入的 sudoers 授权，无需手动收回
#   - 也可随时手动收回： rm -f /etc/sudoers.d/eight-exam-wizard
#
# 用法：bash wizard-init.sh
# ============================================================

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; BOLD='\033[1m'; NC='\033[0m'
info()  { echo -e "${GREEN}[✓]${NC} $1"; }
warn()  { echo -e "${YELLOW}[!]${NC} $1"; }
error() { echo -e "${RED}[✗]${NC} $1"; }

[ "$(id -u)" = "0" ] || { error "请使用 root 执行：bash wizard-init.sh"; exit 1; }

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
INSTALL_SH="$SCRIPT_DIR/install.sh"
CONF_FIXED="$SCRIPT_DIR/.wizard/auto.conf"
SUDOERS_FILE="/etc/sudoers.d/eight-exam-wizard"

[ -f "$INSTALL_SH" ] || { error "未找到 install.sh，请确认与本脚本在同一目录"; exit 1; }

# ---------- 1. sudoers 白名单（命令与参数完全固定） ----------
cat > "$SUDOERS_FILE" <<EOF
# 爱考考试系统网页安装向导授权（安装成功后由 install.sh 自动删除本文件）
www ALL=(root) NOPASSWD: /bin/bash $INSTALL_SH --auto --conf $CONF_FIXED --web-dir $SCRIPT_DIR
EOF
chmod 440 "$SUDOERS_FILE"

if visudo -cf "$SUDOERS_FILE" >/dev/null 2>&1; then
    info "sudoers 白名单已写入：$SUDOERS_FILE"
else
    rm -f "$SUDOERS_FILE"
    error "sudoers 语法校验失败，已回滚（请确认系统 sudo/visudo 正常）"
    exit 1
fi

# 固定配置文件目录预先建好（网页 www 用户需可写）
mkdir -p "$SCRIPT_DIR/.wizard"
chmod 755 "$SCRIPT_DIR/.wizard"
chown www:www "$SCRIPT_DIR/.wizard" 2>/dev/null || true
info "向导工作目录就绪：$SCRIPT_DIR/.wizard"

# ---------- 2. PHP disable_functions 放行 shell_exec / proc_open ----------
RELOAD_PHP=""
for ini in /www/server/php/*/etc/php.ini; do
    [ -f "$ini" ] || continue
    if grep -qE '^[[:space:]]*disable_functions' "$ini"; then
        before=$(grep -E '^[[:space:]]*disable_functions' "$ini")
        # 仅删除这两个函数名，其余禁用项保持不变
        sed -i -E 's/(^|[,[:space:]])(shell_exec|proc_open)([,[:space:]]|$)/\1\3/g' "$ini"
        # 清理可能残留的连续逗号
        sed -i -E 's/,(,[[:space:]]*)+/,/g; s/=[[:space:]]*,/=/' "$ini"
        after=$(grep -E '^[[:space:]]*disable_functions' "$ini")
        ver=$(basename "$(dirname "$(dirname "$ini")")")
        if [ "$before" != "$after" ]; then
            info "PHP $ver 已放行 shell_exec/proc_open"
            RELOAD_PHP="$RELOAD_PHP $ver"
        else
            info "PHP $ver 无需调整"
        fi
    fi
done

# ---------- 3. 重启受影响的 PHP-FPM ----------
for ver in $RELOAD_PHP; do
    if [ -x "/etc/init.d/php-fpm-$ver" ]; then
        "/etc/init.d/php-fpm-$ver" reload >/dev/null 2>&1 || "/etc/init.d/php-fpm-$ver" restart >/dev/null 2>&1 \
            && info "PHP-FPM $ver 已重载" || warn "PHP-FPM $ver 重载失败，请在宝塔面板手动重启 PHP $ver"
    else
        warn "未找到 /etc/init.d/php-fpm-$ver，请在宝塔面板手动重启 PHP $ver"
    fi
done

# ---------- 4. 自检 ----------
echo ""
if sudo -u www sudo -n -l 2>/dev/null | grep -qF "$INSTALL_SH --auto --conf $CONF_FIXED"; then
    info "授权验证通过：网页向导现在可以一键后台安装"
else
    warn "自检未通过（部分系统 sudo 默认禁止 root 外用户使用），请刷新向导页面查看检测结果"
fi

echo ""
echo -e "${CYAN}${BOLD}全部完成。回到浏览器刷新安装向导页面，第 3 步会出现「开始安装」按钮。${NC}"
echo -e "安装成功后授权自动收回；手动收回命令：${YELLOW}rm -f $SUDOERS_FILE${NC}"
