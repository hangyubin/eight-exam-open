<?php
/**
 * 爱考医院考试系统 - 宝塔网页安装向导
 *
 * 架构说明：
 *   - 本页面（www 用户运行）只做：环境自检、参数收集、生成配置、展示进度
 *   - 真正的安装动作由 install.sh（--auto --web-dir 向导模式）以 root 执行（用户在宝塔终端粘贴一条命令）
 *   - 因此本页面不依赖 shell_exec，不受 PHP 禁用函数影响
 *
 * 用法：
 *   1. 解压部署包到任意目录，如 /www/eight-exam-deploy
 *   2. 宝塔「网站」→ 添加站点：域名填服务器 IP，端口用 80（空闲时）或 8899 等未占用端口
 *      （注意：宝塔面板默认占用 8888，不要用 8888），根目录指向解压目录，PHP 版本 7.2+，
 *      并在「网站目录」里取消勾选「防跨站攻击(open_basedir)」，否则环境检测读不到 /www/server 下组件
 *   3. 浏览器打开 http://服务器IP:端口/install.php
 *   4. 按页面提示完成；安装完成后向导自动锁定并跳转登录页（站点就地转为正式站点，无需删除）
 *
 * 安全机制：
 *   - 安装完成写入 install.lock，页面永久锁定（内网环境，不再设授权码门槛）
 */

error_reporting(E_ALL & ~E_DEPRECATED & ~E_NOTICE & ~E_WARNING);

/* ================= 常量 ================= */
define('PKG_ROOT',     __DIR__);
define('TPL_DIR',      PKG_ROOT . '/templates');
define('DEF_INSTALL',  '/www/wwwroot/eight-exam');
define('DEF_UPLOAD',   '/home/eight/uploadPath');
define('SERVER_PORT',  '8080');
define('PROJECT_NAME', 'eight-exam');
define('WIZ_DIR',      PKG_ROOT . '/.wizard');
define('STATUS_FILE',  WIZ_DIR . '/status.txt');
define('LOG_FILE',     WIZ_DIR . '/install.log');
define('LOCK_FILE',    PKG_ROOT . '/install.lock');

/* 宝塔标准路径（只读检测用） */
define('BT_PANEL_DIR',  '/www/server/panel');
define('BT_NGINX_BIN',  '/www/server/nginx/sbin/nginx');
define('BT_MYSQL_BIN',  '/www/server/mysql/bin/mysql');
define('BT_REDIS_CONF', '/www/server/redis/redis.conf');
$REDIS_CONF_PATHS = array('/www/server/redis/redis.conf', '/etc/redis/redis.conf', '/usr/local/redis/etc/redis.conf');
define('BT_JAVA_DIR',   '/www/server/java');
define('BT_JAVA_PLUGIN','/www/server/panel/plugin/java_manager');   /* 旧版标识为 java，探测函数会多路径兜底 */

/* ================= 工具函数 ================= */

function jout($arr) {
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($arr, JSON_UNESCAPED_UNICODE);
    exit;
}

function bash_quote($v) {
    return "'" . str_replace("'", "'\\''", (string)$v) . "'";
}

function detect_jdk() {
    $list = glob(BT_JAVA_DIR . '/jdk1.8*', GLOB_ONLYDIR);
    if (empty($list)) $list = glob(BT_JAVA_DIR . '/jdk*', GLOB_ONLYDIR);
    if (empty($list)) return '';
    $p = rtrim($list[0], '/');
    return is_executable($p . '/bin/java') ? $p : '';
}

/* Java 项目管理器插件探测：宝塔各版本目录名不同，逐一尝试；JDK 目录存在（由该插件安装）亦可佐证 */
function detect_java_plugin() {
    $candidates = array(
        BT_PANEL_DIR . '/plugin/java_manager',
        BT_PANEL_DIR . '/plugin/java',
        BT_PANEL_DIR . '/plugin/java_project',
        BT_PANEL_DIR . '/plugin/jdk_manager',
    );
    foreach ($candidates as $d) { if (is_dir($d)) return $d; }
    if (is_dir(BT_JAVA_DIR) && (glob(BT_JAVA_DIR . '/*', GLOB_ONLYDIR))) return BT_JAVA_DIR;
    return '';
}

function detect_mysql() {
    if (is_executable(BT_MYSQL_BIN)) return BT_MYSQL_BIN;
    foreach (array('/usr/bin/mysql', '/usr/local/bin/mysql') as $c) {
        if (is_executable($c)) return $c;
    }
    return '';
}

function suggest_xmx() {
    $s = @file_get_contents('/proc/meminfo');
    if ($s && preg_match('/MemTotal:\s+(\d+)\s+kB/', $s, $m)) {
        $mb = (int)($m[1] / 1024);
        return $mb >= 2048 ? 1024 : max(256, (int)($mb * 0.5));
    }
    return 1024;
}

function detect_redis_pass() {
    global $REDIS_CONF_PATHS;
    foreach ($REDIS_CONF_PATHS as $confFile) {
        if (!is_file($confFile)) continue;
        $conf = @file_get_contents($confFile);
        if ($conf !== false && preg_match('/^\s*requirepass\s+["\']?([^"\'\s]+)["\']?\s*$/m', $conf, $m)) return $m[1];
    }
    return '';
}

/* Redis 探测：多路径配置文件 + 端口监听双保险 */
function detect_redis() {
    global $REDIS_CONF_PATHS;
    foreach ($REDIS_CONF_PATHS as $p) { if (is_file($p)) return $p; }
    // 端口探测（PHP 原生 socket，无需 shell）
    $fp = @fsockopen('127.0.0.1', 6379, $errno, $errstr, 2);
    if ($fp) { fclose($fp); return 'port:6379'; }
    return '';
}

/* 探测 8080 是否已被监听（PHP 原生 socket，无需 shell） */
function port_busy($port) {
    $fp = @fsockopen('127.0.0.1', $port, $errno, $errstr, 2);
    if ($fp) { fclose($fp); return true; }
    return false;
}

/* 部署锁校验：锁文件必须由安装程序生成（含 lock_token=32位随机字母数字）才有效。
   误建/残留的无令牌文件不构成锁，改名备份后放行，与 install.sh 判定标准一致。 */
function valid_lock() {
    if (!is_file(LOCK_FILE)) return false;
    $c = @file_get_contents(LOCK_FILE);
    if ($c !== false && preg_match('/^lock_token=[A-Za-z0-9]{32}$/m', $c)) return true;
    @rename(LOCK_FILE, LOCK_FILE . '.invalid');
    return false;
}

/* 网页一键后台安装能力：shell_exec 未禁用 + wizard-init.sh 已写入 sudoers 固定白名单 */
function can_autorun() {
    if (!function_exists('shell_exec')) return false;
    $probe = @shell_exec('sudo -n -l 2>&1');
    if (!is_string($probe) || $probe === '') return false;
    $needle = '/install.sh --auto --conf ' . WIZ_DIR . '/auto.conf';
    return strpos($probe, $needle) !== false;
}

function rand_pass($len = 16) {
    return substr(str_shuffle('abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789'), 0, $len);
}

function host_now() {
    $h = isset($_SERVER['HTTP_HOST']) ? $_SERVER['HTTP_HOST'] : '';
    $p = strpos($h, ':');
    return $p === false ? $h : substr($h, 0, $p);
}

/* ================= Action 分发 ================= */
$action = isset($_GET['action']) ? $_GET['action'] : 'page';
if ($action === 'page') { render_page(); exit; }

header('Content-Type: application/json; charset=utf-8');

/* ---- state ---- */
if ($action === 'state') {
    jout(array(
        'locked'  => valid_lock(),
    ));
}

/* 已锁定（poll 不拦：安装成功后脚本先写锁再写状态，网页需经 poll 拿到最终结果） */
if ($action !== 'poll' && valid_lock()) jout(array('ok' => false, 'msg' => '系统已安装，向导已锁定。重装会清空全部数据；如确需重装，先在终端删除部署锁：rm -f ' . PKG_ROOT . '/install.lock，再刷新本页'));

/* ---- check：环境自检（纯 PHP，不需要任何特殊函数） ---- */
if ($action === 'check') {
    $items = array();
    $add = function ($ok, $name, $msg) use (&$items) {
        $items[] = array('ok' => (bool)$ok, 'name' => $name, 'msg' => $msg);
    };

    /* open_basedir 自诊断：PHP 被限制在站点目录时，系统级检测必然失败 → 降级为"跳过"，由 root 安装脚本最终校验 */
    $basedir   = (string)ini_get('open_basedir');
    $restricted = ($basedir !== '' && !is_dir(BT_PANEL_DIR));
    $skipNote  = '已安装（PHP 受 open_basedir 限制，网页端跳过校验，安装脚本会最终校验）';

    $add($restricted || is_dir(BT_PANEL_DIR), '宝塔面板', $restricted ? $skipNote : (is_dir(BT_PANEL_DIR) ? '已安装' : '未检测到'));
    $add($restricted || is_executable(BT_NGINX_BIN), 'Nginx', $restricted ? $skipNote : (is_executable(BT_NGINX_BIN) ? '已安装' : '未安装（软件商店）'));
    $my = detect_mysql();
    $add($restricted || $my !== '', 'MySQL', $restricted ? $skipNote : ($my !== '' ? $my : '未检测到 mysql 命令（软件商店）'));
    $rd = detect_redis();
    $add($restricted || $rd !== '', 'Redis', $restricted ? $skipNote : ($rd !== '' ? '已安装' . ($rd === 'port:6379' ? '（端口在监听）' : '') : '未安装（软件商店）'));
    $jdk = detect_jdk();
    $add($restricted || $jdk !== '', 'JDK 1.8', $restricted ? $skipNote : ($jdk !== '' ? $jdk : '未安装（软件商店 → Java项目管理器 → JDK管理 → 安装 1.8）'));
    $add($restricted || detect_java_plugin(), 'Java 项目管理器', $restricted ? $skipNote : (detect_java_plugin() ? '已安装' : '未安装（软件商店）'));
    $add(is_file(PKG_ROOT . '/backend/eight-admin.jar'), '后端 jar', is_file(PKG_ROOT . '/backend/eight-admin.jar') ? '完整' : '缺失');
    $add(is_file(PKG_ROOT . '/frontend/index.html'), '前端产物', is_file(PKG_ROOT . '/frontend/index.html') ? '完整' : '缺失');
    $add(is_file(PKG_ROOT . '/sql/3_seed_data.sql'), '数据库脚本', is_file(PKG_ROOT . '/sql/3_seed_data.sql') ? '完整' : '缺失');

    $allOk = true;
    foreach ($items as $it) { if (!$it['ok']) { $allOk = false; break; } }

    /* open_basedir 解除指引（建议解除以获得完整检测；受限模式下已自动放行，非必须） */
    $basedirFix = $restricted ? ('chattr -i ' . PKG_ROOT . '/.user.ini; rm -f ' . PKG_ROOT . '/.user.ini; '
        . 'echo "请在宝塔【软件商店→已安装→PHP 7.x→设置→服务→重启】后刷新本页重新检测"') : '';

    jout(array(
        'ok'        => $allOk,
        'items'     => $items,
        'redis_pass'=> detect_redis_pass(),
        'jdk_path'  => $jdk,
        'mysql_bin' => $my,
        'suggest_xmx' => suggest_xmx(),
        'host'      => host_now(),
        'port8080_busy' => port_busy(8080),
        'can_autorun' => can_autorun(),
        'basedir'   => $basedir,
        'basedir_fix' => $basedirFix,
    ));
}

/* ---- genconf：校验参数并生成配置文件 ---- */
if ($action === 'genconf') {
    $g = function ($k, $d = '') { return isset($_POST[$k]) ? trim((string)$_POST[$k]) : $d; };

    $in = array(
        'server_name'  => host_now(),
        'install_dir'  => rtrim($g('install_dir', DEF_INSTALL), '/'),
        'upload_path'  => rtrim($g('upload_path', DEF_UPLOAD), '/'),
        'root_db_pass' => $g('root_db_pass'),
        'db_name'      => $g('db_name', 'eight-exam'),
        'redis_pass'   => $g('redis_pass'),
        'xmx'          => $g('xmx', '1024'),
        'server_port'  => $g('server_port', '8080'),
        'admin_user'   => $g('admin_user', 'admin'),
        'admin_pass'   => $g('admin_pass'),
        'jdk_path'     => $g('jdk_path'),
    );

    /* 应用直接使用 root 账号连接数据库（与 maccms 同款做法），不创建独立数据库用户 */
    $in['db_user'] = 'root';
    $in['db_pass'] = $in['root_db_pass'];

    $err = '';
    if ($in['install_dir'] === '' || strpos($in['install_dir'], ' ') !== false) $err = '部署目录不能为空且不能含空格';
    elseif ($in['upload_path'] === '') $err = '请填写文件上传目录';
    elseif ($in['root_db_pass'] === '') $err = '请填写 MySQL root 密码';
    elseif (!preg_match('/^\d+$/', $in['xmx']) || (int)$in['xmx'] < 256) $err = 'JVM 内存需为不低于 256 的数字';
    elseif (!preg_match('/^[A-Za-z0-9_\-]+$/', $in['db_name'])) $err = '数据库名只允许字母数字、下划线、连字符';
    elseif (!preg_match('/^[A-Za-z0-9_\-]+$/', $in['db_user'])) $err = '数据库用户名只允许字母数字下划线';
    elseif (!preg_match('/^\d+$/', $in['server_port']) || (int)$in['server_port'] < 1 || (int)$in['server_port'] > 65535) $err = '后端端口需为 1-65535 的数字';
    elseif (!preg_match('/^[A-Za-z0-9_@.\-]{2,30}$/', $in['admin_user'])) $err = '管理员账号只允许字母数字及 _ @ . -（2-30 位）';
    elseif ($in['admin_pass'] !== '' && !preg_match('/^[\x21-\x7e]{6,64}$/', $in['admin_pass'])) $err = '管理员密码需 6-64 位可打印字符（不含空格/中文）';
    elseif ($in['redis_pass'] !== '' && !preg_match('/^[A-Za-z0-9@#%^*_\-]+$/', $in['redis_pass'])) $err = 'Redis 密码只允许字母数字及 @#%^*_ -（无密码请留空）';
    if ($err !== '') jout(array('ok' => false, 'msg' => $err));

    /* JDK 校验与启动命令（open_basedir 受限时 PHP 看不到系统目录，JDK 由 install.sh 自动探测） */
    $basedir    = (string)ini_get('open_basedir');
    $restricted = ($basedir !== '' && !is_dir(BT_PANEL_DIR));
    $jdk = $in['jdk_path'] !== '' ? $in['jdk_path'] : detect_jdk();
    if ($jdk === '' && $restricted) {
        $jdk = '/www/server/java/jdk1.8';   /* 占位值，install.sh 会自行探测真实 JDK 目录 */
    }
    if (!$restricted && $jdk !== '' && !is_dir($jdk)) jout(array('ok' => false, 'msg' => 'JDK 路径不存在'));
    if ($jdk === '') jout(array('ok' => false, 'msg' => '未找到 JDK，请先安装 JDK 1.8'));
    $in['jdk_path'] = $jdk;

    $druidPass = rand_pass(12);
    /* 启动命令：数据源/Redis/上传目录等业务配置由 install.sh 渲染进 jar 同级
       application.yml，经 --spring.config.additional-location（绝对路径）加载，
       不受 Java 项目管理器工作目录影响。
       命令本身不含 & 等特殊字符——su -c 双层 shell 或粘贴到 Java 项目管理器都不会被截断。
       JDK 路径若为 open_basedir 下的占位值，install.sh 会以本机探测结果重建 */
    // -Dfile.encoding/-Dsun.jnu.encoding=UTF-8：防止 su - www 启动时 LANG 丢失导致 JVM 默认字符集非 UTF-8、中文日志乱码
    // -Duser.timezone=Asia/Shanghai：固定 JVM 北京时间，与 jdbc serverTimezone=GMT+8 对齐，防止考试时间窗错位 8 小时
    $startCmd = $jdk . '/bin/java -Xms256m -Xmx' . $in['xmx'] . 'm -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8 -Duser.timezone=Asia/Shanghai -Dlog.path=' . $in['install_dir'] . '/logs -jar ' . $in['install_dir'] . '/backend/eight-admin.jar'
        . ' --spring.profiles.active=prod'
        . ' --spring.config.additional-location=file:' . $in['install_dir'] . '/backend/'
        . ' --server.port=' . (int)$in['server_port'];

    /* 就地转换判定：正式访问地址与当前临时安装站点一致（SERVER_NAME = 当前 Host） */
    $inPlace = (strcasecmp($in['server_name'], host_now()) === 0) ? 'y' : 'n';

    /* 配置写固定路径：sudoers 白名单只放行带此固定参数的命令（参数不可被篡改） */
    if (!is_dir(WIZ_DIR)) @mkdir(WIZ_DIR, 0755, true);
    $confFile = WIZ_DIR . '/auto.conf';
    $conf  = "#!/bin/bash\n# 爱考考试系统网页向导配置（自动生成）\n";
    foreach (array(
        'INSTALL_DIR' => $in['install_dir'], 'UPLOAD_PATH' => $in['upload_path'],
        'SERVER_NAME' => $in['server_name'], 'DB_NAME' => $in['db_name'], 'DB_USER' => $in['db_user'],
        'DB_PASS' => $in['db_pass'], 'ROOT_DB_PASS' => $in['root_db_pass'], 'REDIS_PASS' => $in['redis_pass'],
        'DRUID_PASS' => $druidPass, 'XMX' => $in['xmx'], 'JVM_OPTS' => '-Xms256m -Xmx' . $in['xmx'] . 'm',
        'JDK_PATH' => $jdk, 'SERVER_PORT' => $in['server_port'],
        'ADMIN_USER' => $in['admin_user'],
        'ADMIN_PASS_HASH' => ($in['admin_pass'] !== '' ? password_hash($in['admin_pass'], PASSWORD_BCRYPT) : ''),
        'START_CMD' => $startCmd,
        'IN_PLACE' => $inPlace,
    ) as $k => $v) {
        $conf .= $k . '=' . bash_quote($v) . "\n";
    }
    if (@file_put_contents($confFile, $conf) === false) {
        jout(array('ok' => false, 'msg' => '无法写入 /tmp 配置文件（PHP 权限不足）'));
    }
    @chmod($confFile, 0600);

    // 第二参数为网页站点目录：安装成功后脚本在该目录写 install.lock 锁定向导，
    // 运行日志/状态写本目录 .wizard/（本页轮询），与 install.sh 内置的向导模式对接
    $cmd = 'bash ' . PKG_ROOT . '/install.sh --auto --conf ' . $confFile . ' --web-dir ' . PKG_ROOT;

    jout(array(
        'ok' => true,
        'conf_file' => $confFile,
        'cmd' => $cmd,
        'can_autorun' => can_autorun(),
        'start_cmd' => $startCmd,
        'server_name' => $in['server_name'],
        'install_dir' => $in['install_dir'],
        'jdk_path' => $jdk,
        'admin_user' => $in['admin_user'],
        'in_place' => $inPlace,
    ));
}

/* ---- run：网页一键后台安装（需 wizard-init.sh 授权的 sudoers 固定白名单） ---- */
if ($action === 'run') {
    if (valid_lock()) jout(array('ok' => false, 'msg' => '系统已安装，向导已锁定；如需重装请先在终端删除部署锁'));
    if (!can_autorun()) jout(array('ok' => false, 'msg' => '未获得安装授权（或 shell_exec 被禁用），请先执行一次性授权命令'));
    $confFile = WIZ_DIR . '/auto.conf';
    if (!is_file($confFile)) jout(array('ok' => false, 'msg' => '安装配置不存在，请返回上一步重新生成'));
    $cur = is_file(STATUS_FILE) ? trim((string)@file_get_contents(STATUS_FILE)) : '';
    if ($cur === 'running') jout(array('ok' => false, 'msg' => '安装已在进行中，请等待完成'));

    /* 命令与 sudoers 白名单逐字一致，参数固定无用户输入，杜绝命令注入 */
    $full = 'sudo -n /bin/bash ' . PKG_ROOT . '/install.sh --auto --conf ' . $confFile . ' --web-dir ' . PKG_ROOT;
    @file_put_contents(STATUS_FILE, 'running');
    @chmod(STATUS_FILE, 0644);
    shell_exec($full . ' >/dev/null 2>&1 &');
    jout(array('ok' => true));
}

/* ---- poll：读取安装进度（install.sh 向导模式写入，www 可读） ---- */
if ($action === 'poll') {
    $status = is_file(STATUS_FILE) ? trim((string)@file_get_contents(STATUS_FILE)) : '';
    // 安装成功但网页锁缺失（旧版命令未带站点目录参数）时补写。
    // 双保险：status=0 且配置端口确实在监听，才认定部署真正完成并补锁
    if ($status === '0' && !valid_lock()) {
        $conf = @file_get_contents(WIZ_DIR . '/auto.conf');
        $upPort = 8080;
        if ($conf && preg_match('/^SERVER_PORT=(\d+)$/m', $conf, $pm)) $upPort = (int)$pm[1];
        if (port_busy($upPort)) {
            $tok = substr(str_shuffle('abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'), 0, 32);
            $marker = "# 爱考医院考试系统 · 部署锁\nlock_token=" . $tok . "\ninstalled_at=" . date('Y-m-d H:i:s') . "\n";
            @file_put_contents(LOCK_FILE, $marker);
            @chmod(LOCK_FILE, 0644);
        }
    }
    $log = '';
    if (is_file(LOG_FILE)) {
        $log = (string)@file_get_contents(LOG_FILE);
        if (strlen($log) > 12000) $log = substr($log, -12000);
    }
    /* 安装成功后回传数据库账号信息（读向导生成的 auto.conf，www 可读），
       供完成页展示并让用户记录——宝塔「数据库」列表不显示脚本自建的库/用户 */
    $dbInfo = null;
    if ($status === '0' && is_file(WIZ_DIR . '/auto.conf')) {
        $conf = (string)@file_get_contents(WIZ_DIR . '/auto.conf');
        $pick = function ($k) use ($conf) {
            return preg_match('/^' . $k . '=(.*)$/m', $conf, $m) ? trim(trim($m[1]), "'\"") : '';
        };
        $portFile = WIZ_DIR . '/db_port.txt';
        $dbInfo = array(
            'name' => $pick('DB_NAME'),
            'user' => $pick('DB_USER'),
            'pass' => $pick('DB_PASS'),
            'host' => '127.0.0.1',
            'port' => (is_file($portFile) ? trim((string)@file_get_contents($portFile)) : '') ?: '3306',
            'conf' => $pick('INSTALL_DIR') . '/install.conf',
        );
    }
    jout(array(
        'ok' => true,
        'running' => ($status === '' || $status === 'running'),
        'status' => $status,          // ''/running=运行中, '0'=成功, '1'=失败
        'log' => $log,
        // auto.conf 已生成但 status.txt 不存在 = install.sh 未启动或为旧版（未进入 wizard 模式）
        'no_start' => ($status === '' && $log === '' && is_file(WIZ_DIR . '/auto.conf')),
        /* 成功时返回 install.sh 写入的最终启动命令（含随机 token.secret、真实 JDK 路径），
           供完成页"手动注册 Java 项目管理器"使用——genconf 阶段无法预知这些值 */
        'start_cmd' => ($status === '0' && is_file(WIZ_DIR . '/start_cmd.txt')) ? trim((string)@file_get_contents(WIZ_DIR . '/start_cmd.txt')) : '',
        'db' => $dbInfo,
    ));
}

jout(array('ok' => false, 'msg' => '未知操作'));

/* ================= 页面 ================= */
function render_page() {
?><!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>爱考医院考试系统 · 安装向导</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
body{font-family:"PingFang SC","Microsoft YaHei",sans-serif;background:#f0f2f5;color:#333;min-height:100vh;padding:24px 12px}
.wrap{max-width:860px;margin:0 auto}
.card{background:#fff;border-radius:10px;box-shadow:0 2px 12px rgba(0,0,0,.08);padding:28px;margin-bottom:16px}
h1{font-size:20px;margin-bottom:4px}
.sub{color:#888;font-size:13px;margin-bottom:20px}
.steps{display:flex;gap:8px;margin-bottom:22px;flex-wrap:wrap}
.step{flex:1;min-width:105px;text-align:center;padding:10px 4px;border-radius:6px;background:#f5f6f8;color:#999;font-size:13px}
.step.active{background:#1a7f64;color:#fff;font-weight:600}
.step.done{background:#e3f5ef;color:#1a7f64}
.btn{display:inline-block;border:none;border-radius:6px;padding:10px 26px;font-size:14px;cursor:pointer;background:#1a7f64;color:#fff}
.btn:disabled{background:#aaa;cursor:not-allowed}
.btn.plain{background:#eef1f4;color:#555}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:14px 20px}
.field{display:flex;flex-direction:column;gap:5px}
.field.full{grid-column:1/-1}
label{font-size:13px;color:#555}
label small{color:#999}
input[type=text],input[type=password],select{padding:9px 11px;border:1px solid #d9dde3;border-radius:6px;font-size:14px;width:100%;background:#fff}
input:focus,select:focus{outline:none;border-color:#1a7f64}
.section{font-size:14px;font-weight:600;color:#1a7f64;margin:18px 0 10px;border-left:3px solid #1a7f64;padding-left:8px}
#log{background:#141a22;color:#7ee2a8;font-family:Consolas,Monaco,monospace;font-size:12px;line-height:1.6;padding:14px;border-radius:8px;max-height:300px;overflow:auto;white-space:pre-wrap;display:none}
.check-item{display:flex;align-items:center;gap:10px;padding:8px 0;border-bottom:1px dashed #eee;font-size:14px}
.badge{min-width:22px;height:22px;border-radius:50%;display:inline-flex;align-items:center;justify-content:center;font-size:13px;color:#fff;flex-shrink:0}
.badge.ok{background:#1a7f64}.badge.bad{background:#d9534f}
.msg{padding:12px 16px;border-radius:8px;font-size:14px;margin:12px 0;display:none;line-height:1.8}
.msg.err{background:#fdecea;color:#b71c1c}
.msg.warn{background:#fff8e1;color:#8a6d00}
.msg.tip{background:#e8f4fd;color:#0b5a8a}
code{background:#f0f2f5;padding:2px 6px;border-radius:4px;font-size:13px;word-break:break-all}
pre.cmd{background:#141a22;color:#cde8ff;padding:14px;border-radius:8px;font-size:13px;overflow:auto;white-space:pre-wrap;word-break:break-all;margin:8px 0}
.center{text-align:center;margin-top:18px}
.hidden{display:none}
a{color:#1a7f64}
#poll-tip{font-size:13px;color:#666;margin-top:10px}
</style>
</head>
<body>
<div class="wrap">
  <div class="card">
    <h1>爱考医院考试系统 · 安装向导</h1>
    <div class="sub">SpringBoot 2.5 + Vue2 · 宝塔面板专用</div>
    <div class="steps">
      <div class="step active" data-s="1">1 环境检测</div>
      <div class="step" data-s="2">2 参数配置</div>
      <div class="step" data-s="3">3 执行安装</div>
      <div class="step" data-s="4">4 完成</div>
    </div>

    <!-- 锁定 -->
    <div id="v-locked" class="hidden">
      <div class="msg warn" style="display:block">
        <b>系统已完成安装，向导已锁定。</b>日常运维不需要重装：更新程序请替换部署目录下 backend/eight-admin.jar 后在 Java 项目管理器重启。<br>
        如确需重新安装（<b>数据库全部数据清空</b>），先在终端删除部署锁再刷新本页：<br>
        <code>rm -f <?php echo PKG_ROOT; ?>/install.lock</code><br>
        <small>本页平时会自动跳转到登录页；重新打开向导请访问 <code>install.php?wizard=1</code></small>
      </div>
    </div>

    <!-- 步骤1 -->
    <div id="v-check" class="hidden">
      <div id="check-list"></div>
      <div class="msg err" id="check-err"></div>
      <div class="center">
        <button class="btn plain" onclick="startCheck()">重新检测</button>
        <button class="btn" id="btn-to-form" onclick="goto(2)" disabled>下一步：参数配置</button>
      </div>
    </div>

    <!-- 步骤2 -->
    <div id="v-form" class="hidden">
      <div class="section">站点与目录</div>
      <div class="grid">
        <div class="field"><label>后端端口 <small>（仅内部访问）</small></label><input type="text" id="f-server_port" value="8080"></div>
        <div class="field"><label>JVM 最大内存 (MB) <small id="xmx-tip"></small></label><input type="text" id="f-xmx" value="1024"></div>
        <div class="field"><label>管理员登录账号</label><input type="text" id="f-admin_user" value="admin"></div>
        <div class="field"><label>管理员密码 <small>（留空=默认 admin123）</small></label><input type="password" id="f-admin_pass"></div>
        <div class="field full"><label>程序部署目录 <small>（前后端程序安装位置）</small></label><input type="text" id="f-install_dir" value="<?php echo DEF_INSTALL; ?>"></div>
        <div class="field full"><label>文件上传目录 <small>（试题图片/头像/抓拍照，建议数据盘）</small></label><input type="text" id="f-upload_path" value="/home/eight/uploadPath"></div>
      </div>

      <div class="section">MySQL</div>
      <div class="grid">
        <div class="field"><label>root 密码 <small>（建库 + 应用连接均使用 root 账号）</small></label><input type="password" id="f-root_db_pass"></div>
        <div class="field"><label>业务数据库名 <small>（不存在时自动创建）</small></label><input type="text" id="f-db_name" value="eight-exam"></div>
      </div>

      <div class="section">Redis</div>
      <div class="grid">
        <div class="field full"><label>Redis 密码 <small>（无密码留空；已自动探测）</small></label><input type="text" id="f-redis_pass"></div>
      </div>

      <div class="msg err" id="form-err"></div>
      <div class="center">
        <button class="btn plain" onclick="goto(1)">上一步</button>
        <button class="btn" id="btn-gen" onclick="doGen()">下一步</button>
      </div>
    </div>

    <!-- 步骤3：执行 -->
    <div id="v-run" class="hidden">
      <div class="msg tip" id="autorun-box" style="display:none">
        <b>已获得一键安装授权，点击按钮即可在后台自动完成安装：</b>
        <div class="center">
          <button class="btn" id="btn-run" onclick="doRun()">开始安装</button>
        </div>
        <div style="text-align:center;font-size:12px;color:#888;margin-top:6px">或在宝塔终端手动执行下方命令，效果相同</div>
      </div>
      <div class="msg tip" style="display:block">
        <b>在宝塔终端执行以下命令完成安装：</b>
        <pre class="cmd" id="run-cmd"><?php
          /* 如果 auto.conf 已存在（之前 genconf 过），直接预填命令，不依赖 JS */
          if (is_file(WIZ_DIR . '/auto.conf')) {
              echo 'bash ' . PKG_ROOT . '/install.sh --auto --conf ' . WIZ_DIR . '/auto.conf --web-dir ' . PKG_ROOT;
          }
        ?></pre>
        <div class="center">
          <button class="btn" onclick="copyCmd()">一键复制命令</button>
          <button class="btn" onclick="checkDone()">安装完成，检查状态</button>
        </div>
        <div id="poll-tip" style="margin-top:10px;text-align:center"></div>
      </div>
      <pre id="log"></pre>
      <div class="msg err" id="run-err"></div>
      <div class="center hidden" id="retry-box">
        <button class="btn" onclick="reRun()">已修复问题，重新执行</button>
      </div>
    </div>

    <!-- 步骤4：完成 -->
    <div id="v-done" class="hidden">
      <div class="msg tip" id="done-msg" style="display:block"></div>
      <div id="manual-box" class="msg warn">
        <b>最后一步（手动注册 Java 项目，约 1 分钟）：</b><br>
        打开宝塔「Java 项目管理器」→ 添加 Java 项目 → 类型 <b>SpringBoot</b>：<br>
        项目名称 <code>eight-exam</code> · jar 路径 <code id="m-jar"></code> · JDK <code id="m-jdk"></code> ·
        运行用户 <code>www</code> · 端口 <code>8080</code> · 启动命令：
        <pre class="cmd" id="manual-cmd"></pre>
        <small>脚本已先行启动后端用于验证。添加项目时若提示端口被占，终端执行 <code>pkill -f eight-admin.jar</code> 后在管理器点「启动」即可。</small>
      </div>
      <div class="msg tip" id="done-db" style="display:none"></div>
      <div class="msg warn" style="display:block" id="done-final">
        <b>收尾：</b>安装完成。防火墙仅需放行 80 端口（8080 为后端内部端口，无需对外开放）。
        安装配置在 <code id="m-conf"></code>（含数据库密码，0600 权限，请妥善保管）。
      </div>
      <div class="center"><a id="visit-link" href="#"><button class="btn">立即进入登录页</button></a></div>
      <div class="center" id="auto-jump" style="display:none;font-size:13px;color:#888;margin-top:4px">
        <span id="countdown">10</span> 秒后自动进入登录页（向导将自动关闭） · <a href="javascript:cancelJump()">取消自动跳转</a>
      </div>
    </div>
  </div>

  <div class="card" style="font-size:12px;color:#999;line-height:1.8">
    终端向导备用：<code>bash install.sh</code>（交互式）· 安装日志：<code>部署包/.wizard/install.log</code>
  </div>
</div>

<script>
var S = {jdk:'', gen:null, timer:null, canRun:false};
var $ = function(id){ return document.getElementById(id); };

function goto(n){
  var map = {1:'v-check',2:'v-form',3:'v-run',4:'v-done'};
  ['v-check','v-form','v-run','v-done'].forEach(function(v){ $(v).classList.add('hidden'); });
  $(map[n]).classList.remove('hidden');
  document.querySelectorAll('.step').forEach(function(el){
    var s = +el.getAttribute('data-s');
    el.classList.toggle('active', s===n);
    el.classList.toggle('done', s<n);
  });
}

function api(action, data, cb){
  fetch('?action='+action, {method: data?'POST':'GET', body: data||undefined})
    .then(function(r){ return r.json(); }).then(cb)
    .catch(function(e){ cb({ok:false, msg:'网络请求失败: '+e}); });
}

window.onload = function(){
  api('state', null, function(st){
    if (st.locked){
      /* 已安装：默认跳转前端首页验证系统；带 ?wizard=1 才显示锁定/解锁说明 */
      if (location.search.indexOf('wizard=1') !== -1){ $('v-locked').classList.remove('hidden'); return; }
      /* 直达登录页：history 模式下 nginx 已将 /exam/* 经 try_files 回退到 index.html */
      location.replace('/exam/login');
      return;
    }
    startCheck();
  });
};

function startCheck(){
  goto(1);
  $('check-list').innerHTML = '<div class="check-item">检测中……</div>';
  $('btn-to-form').disabled = true;
  api('check', null, function(r){
    if (!r.items){ $('check-err').style.display='block'; $('check-err').textContent = r.msg||'检测失败'; return; }
    var html = '';
    r.items.forEach(function(it){
      html += '<div class="check-item"><span class="badge '+(it.ok?'ok':'bad')+'">'+(it.ok?'✓':'✗')+'</span><b>'+it.name+'</b><span style="color:#888;font-size:12px">'+it.msg+'</span></div>';
    });
    if (r.port8080_busy){
      html += '<div class="check-item"><span class="badge ok">!</span><b>8080 端口</b><span style="color:#8a6d00;font-size:12px">已被监听（可能是旧后端进程，安装时会自动处理；若为其他程序会中止并提示）</span></div>';
    } else {
      html += '<div class="check-item"><span class="badge ok">✓</span><b>8080 端口</b><span style="color:#888;font-size:12px">空闲（后端使用，仅内部访问，无需放行防火墙）</span></div>';
    }
    $('check-list').innerHTML = html;
    $('btn-to-form').disabled = !r.ok;
    $('check-err').style.display = r.ok ? 'none' : 'block';
    $('check-err').textContent = r.ok ? '' : '存在未就绪项，请按提示在宝塔安装后点击「重新检测」';
    if (!r.ok && r.basedir && r.basedir_fix){
      $('check-err').innerHTML = '<b>PHP 被 open_basedir 限制（当前值: '+r.basedir+'），系统级检测必然失败。</b><br>'
        + '服务实际已安装时，请在终端执行：<br><code style="user-select:all">'+r.basedir_fix.replace(/; /g,';</code><br><code style="user-select:all>')+'</code>';
    }
    if (r.redis_pass) $('f-redis_pass').value = r.redis_pass;
    $('xmx-tip').textContent = '（建议 '+r.suggest_xmx+'）';
    $('f-xmx').value = r.suggest_xmx;
    S.jdk = r.jdk_path;
    S.canRun = !!r.can_autorun;
  });
}

function doGen(){
  var fd = new FormData();
  ['install_dir','upload_path','root_db_pass','db_name','redis_pass','xmx','server_port','admin_user','admin_pass'].forEach(function(k){
    fd.append(k, $('f-'+k).value.trim());
  });
  fd.append('jdk_path', S.jdk||'');
  $('form-err').style.display='none';
  $('btn-gen').disabled = true;
  api('genconf', fd, function(r){
    $('btn-gen').disabled = false;
    if (!r.ok){
      $('form-err').style.display='block';
      $('form-err').textContent = r.msg;
      return;
    }
    S.gen = r;
    S.finalCmd = r.start_cmd;
    if (typeof r.can_autorun !== 'undefined') S.canRun = !!r.can_autorun;
    goto(3);
    $('run-cmd').textContent = r.cmd;
    $('autorun-box').style.display = S.canRun ? 'block' : 'none';
    $('poll-tip').textContent = S.canRun ? '' : '复制命令到宝塔终端执行，完成后点击「检查状态」';
    /* 命令粘贴模式下也自动轮询：终端执行完页面自动进入完成/失败态 */
    startAutoPoll();
  });
}

/* 网页一键安装：install.sh 以后台进程运行，页面轮询进度 */
function doRun(){
  $('btn-run').disabled = true;
  $('poll-tip').innerHTML = '<span style="color:#e6a23c">正在启动安装...</span>';
  api('run', null, function(r){
    if (!r.ok){
      $('btn-run').disabled = false;
      $('poll-tip').innerHTML = '<span style="color:#f56c6c">'+ (r.msg||'启动失败') +'</span>';
      return;
    }
    $('poll-tip').innerHTML = '<span style="color:#e6a23c">安装进行中，请勿关闭页面...</span>';
    startAutoPoll();
  });
}

/* 每 3 秒轮询安装状态；成功自动进完成页，失败显示日志与重试入口 */
function startAutoPoll(){
  if (S.timer) return;
  S.timer = setInterval(function(){
    api('poll', null, function(r){
      if (!r.ok) return;
      if (r.log) showLog(r.log);
      if (r.running) return;
      clearInterval(S.timer); S.timer = null;
      if (r.status === '0'){
        if (r.start_cmd) S.finalCmd = r.start_cmd;
        if (r.db) S.db = r.db;
        done();
      } else if (r.status === '1'){
        $('btn-run').disabled = false;
        $('run-err').style.display='block';
        $('run-err').textContent = '安装失败，请查看上方日志定位问题';
        $('retry-box').classList.remove('hidden');
        $('poll-tip').textContent = '';
      }
      /* status 为空且尚无日志 = 命令尚未被执行，继续等待 */
    });
  }, 3000);
}

function copyCmd(){
  var cmd = $('run-cmd').textContent;
  /* http 非安全上下文下 navigator.clipboard 不存在，降级用 execCommand */
  var ok = false;
  if (navigator.clipboard && navigator.clipboard.writeText){
    navigator.clipboard.writeText(cmd).then(function(){
      $('poll-tip').innerHTML = '<span style="color:#67c23a">命令已复制，请到宝塔终端粘贴执行</span>';
    }).catch(function(){ fallbackCopy(cmd); });
    return;
  }
  fallbackCopy(cmd);
}
function fallbackCopy(cmd){
  var ta = document.createElement('textarea');
  ta.value = cmd;
  ta.style.position = 'fixed';
  ta.style.opacity = '0';
  document.body.appendChild(ta);
  ta.select();
  try { ok = document.execCommand('copy'); } catch(e) { ok = false; }
  document.body.removeChild(ta);
  $('poll-tip').innerHTML = ok
    ? '<span style="color:#67c23a">命令已复制，请到宝塔终端粘贴执行</span>'
    : '<span style="color:#f56c6c">自动复制不可用，请手动选中上方命令复制</span>';
}

function checkDone(){
  $('poll-tip').textContent = '正在检查安装状态...';
  api('poll', null, function(r){
    if (!r.ok){ $('poll-tip').textContent = '检查失败，请稍后重试'; return; }
    if (r.log){ showLog(r.log); }
    if (r.running){
      $('poll-tip').innerHTML = '<span style="color:#e6a23c">安装仍在进行中，请稍后再点击「检查状态」</span>';
      return;
    }
    if (r.status === '0'){ if (r.start_cmd) S.finalCmd = r.start_cmd; if (r.db) S.db = r.db; done(); }
    else {
      $('run-err').style.display='block';
      $('run-err').textContent = '安装失败，请查看上方日志定位问题';
      $('retry-box').classList.remove('hidden');
      $('poll-tip').textContent = '';
    }
  });
}

function reRun(){
  $('run-err').style.display='none';
  $('retry-box').classList.add('hidden');
  goto(3);
  $('autorun-box').style.display = S.canRun ? 'block' : 'none';
  $('poll-tip').textContent = S.canRun ? '' : '复制命令到宝塔终端执行，完成后点击「检查状态」';
  startAutoPoll();
}

function showLog(t){ var l=$('log'); l.style.display='block'; l.textContent=t; }

function cancelJump(){ if (S.cdTimer){ clearInterval(S.cdTimer); S.cdTimer = null; } $('auto-jump').style.display = 'none'; }

function done(){
  goto(4);
  var g = S.gen;
  /* 成功页地址一律以浏览器当前访问来源为准（协议+主机+端口，如 http://192.168.2.253:8000），
     不再用服务端 server_name 拼地址——它是 nginx server_name 用途的纯主机名（不含端口），
     且正式站点端口（80/8000/自定义）与前端子路径由部署形态决定，写死会与实际不符。
     根路径在两种形态下都可达：就地转换站点 / 301 到 /exam/，独立前端站点 / 直达。 */
  var origin = location.protocol + '//' + location.host;
  var url = origin + '/exam/login';   // 直达登录页（nginx try_files 已回退 history 路由）
  $('visit-link').href = url;
  /* 向导自动关闭：倒计时结束在当前标签页跳转登录页，可取消 */
  var sec = 10;
  $('auto-jump').style.display = 'block';
  S.cdTimer = setInterval(function(){
    sec--;
    if (sec <= 0){ clearInterval(S.cdTimer); S.cdTimer = null; location.replace(url); return; }
    $('countdown').textContent = sec;
  }, 1000);
  $('m-conf').textContent = g.install_dir + '/install.conf';
  if (g.in_place === 'y'){
    var webPort = location.port || '80';
    $('done-final').innerHTML = '<b>收尾：</b>临时安装站点已<b>就地转换为正式站点</b>，无需删除。防火墙仅需放行当前 Web 端口（' + webPort + '）；8080 为后端内部端口，无需对外开放。<br>' +
      '安装配置在 <code>' + g.install_dir + '/install.conf</code>（含数据库密码，0600 权限，请妥善保管）。<br>' +
      '以后如需重装/升级：浏览器打开 <code>' + origin + '/install.php?wizard=1</code> 进入向导。';
  }
  $('done-msg').innerHTML = '<b>安装成功！</b>后端进程已启动，请按下方指引在 Java 项目管理器中注册（用于开机自启/守护/日志）。<br>访问地址：<a href="'+url+'" target="_blank">'+url+'</a> · 账号 ' + (g.admin_user||'admin') + ' / 安装时设置的密码（未改则为 admin123）';
  /* 数据库账号：安装时由脚本创建，宝塔「数据库」列表不会显示，必须在此明示并让用户记录 */
  if (S.db && S.db.name){
    $('done-db').style.display = 'block';
    $('done-db').innerHTML = '<b>数据库连接信息（应用使用 root 账号）：</b><br>' +
      '地址 <code>' + S.db.host + ':' + S.db.port + '</code> · 库名 <code>' + S.db.name + '</code> · ' +
      '用户 <code>' + S.db.user + '</code> · 密码 <code>' + S.db.pass + '</code><br>' +
      '<small>该库由安装脚本直接创建，<b>宝塔「数据库」页面不会列出</b>；管理请用 phpMyAdmin / Navicat 或终端 mysql 命令。' +
      '密码已写入 <code>' + S.db.conf + '</code> 与 <code>' + g.install_dir + '/backend/application.yml</code>（均 600 权限），该文件等同服务器 root 凭据，切勿外传。</small>';
  }
  $('manual-box').classList.remove('hidden');
  $('m-jar').textContent = g.install_dir + '/backend/eight-admin.jar';
  $('m-jdk').textContent = g.jdk_path || S.jdk;
  /* 最终启动命令以 install.sh 写入的 start_cmd.txt 为准（含随机 token.secret 与本机探测的真实 JDK），
     genconf 时 PHP 无法预知这些值；旧包/手动模式下回退到 genconf 生成的命令 */
  $('manual-cmd').textContent = S.finalCmd || g.start_cmd;
}
</script>
</body>
</html>
<?php } ?>
