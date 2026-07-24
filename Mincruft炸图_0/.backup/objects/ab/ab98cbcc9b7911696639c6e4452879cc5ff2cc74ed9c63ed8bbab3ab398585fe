<?php
/**
 * 方块联机 · 后端配置文件（安卓/SQLite版）
 */

// SQLite 数据库路径
define('DB_PATH', __DIR__ . '/data/block_game.db');
define('DB_DSN', 'sqlite:' . DB_PATH);

// 会话配置
define('TOKEN_EXPIRE', 86400 * 7);
define('GUEST_PREFIX', '游客');

// 游戏配置
define('MAX_PLAYERS_PER_ROOM', 5);
define('ROOM_CODE_LENGTH', 6);
define('SYNC_INTERVAL_MS', 50);
define('ROOM_CLEANUP_SECONDS', 3600);

// CORS
define('ALLOW_ORIGIN', '*');

/**
 * 获取PDO数据库连接（SQLite）
 */
function getDB(): PDO {
    static $pdo = null;
    if ($pdo === null) {
        $dir = dirname(DB_PATH);
        if (!is_dir($dir)) mkdir($dir, 0755, true);
        $pdo = new PDO(DB_DSN, null, null, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);
        $pdo->exec('PRAGMA journal_mode=WAL');
        $pdo->exec('PRAGMA foreign_keys=ON');
        $pdo->exec('PRAGMA busy_timeout=5000');
    }
    return $pdo;
}

/**
 * 发送JSON响应
 */
function jsonResponse(array $data, int $code = 200): void {
    http_response_code($code);
    header('Content-Type: application/json; charset=utf-8');
    header('Access-Control-Allow-Origin: ' . ALLOW_ORIGIN);
    header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
    header('Access-Control-Allow-Headers: Content-Type, Authorization');
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

/**
 * 获取Authorization头中的token
 */
function getBearerToken(): ?string {
    $header = $_SERVER['HTTP_AUTHORIZATION'] ?? ($_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '');
    if (preg_match('/Bearer\s+(\S+)/', $header, $matches)) {
        return $matches[1];
    }
    return null;
}

/**
 * 验证用户Token
 */
function authenticateUser(): ?array {
    $token = getBearerToken();
    if (!$token) return null;
    try {
        $stmt = getDB()->prepare('SELECT id, username, avatar_skin, avatar_color, avatar_face_url, level, experience FROM users WHERE token = ?');
        $stmt->execute([$token]);
        return $stmt->fetch() ?: null;
    } catch (Exception $e) {
        return null;
    }
}

/**
 * 生成随机房间号
 */
function generateRoomCode(): string {
    $chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    $code = '';
    for ($i = 0; $i < ROOM_CODE_LENGTH; $i++) {
        $code .= $chars[random_int(0, strlen($chars) - 1)];
    }
    return $code;
}

/**
 * 生成Token
 */
function generateToken(): string {
    return bin2hex(random_bytes(32));
}

// 处理OPTIONS预检请求
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    header('Access-Control-Allow-Origin: ' . ALLOW_ORIGIN);
    header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
    header('Access-Control-Allow-Headers: Content-Type, Authorization');
    http_response_code(204);
    exit;
}

// 获取请求路径
$requestUri = $_SERVER['REQUEST_URI'];
$path = parse_url($requestUri, PHP_URL_PATH);
$path = rtrim($path, '/');
$method = $_SERVER['REQUEST_METHOD'];