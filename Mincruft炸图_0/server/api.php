<?php
/**
 * 方块联机 · 主API路由
 * Nginx配置: location /api/ { rewrite ^/api/(.*)$ /api.php?route=$1 break; fastcgi_pass php-fpm; }
 */
require_once __DIR__ . '/config.php';

// 获取路由（兼容 Nginx rewrite 和 PHP 内置服务器）
$route = $_GET['route'] ?? '';
if (!$route) {
    // PHP 内置服务器模式：从 REQUEST_URI 解析
    $uri = $_SERVER['REQUEST_URI'] ?? '';
    $uri = parse_url($uri, PHP_URL_PATH);
    $uri = trim($uri, '/');
    // 去掉 api/ 前缀
    if (str_starts_with($uri, 'api/')) $uri = substr($uri, 4);
    $route = $uri;
}
// 去掉尾部查询参数（可能已在 route 中）
$route = strtok($route, '?');
$routes = [
    // 用户
    'user/register'     => 'api/auth.php@register',
    'user/login'        => 'api/auth.php@login',
    'user/guest'        => 'api/auth.php@guestLogin',
    'user/me'           => 'api/auth.php@profile',
    'user/profile'      => 'api/auth.php@profile',
    'user/update_avatar'=> 'api/auth.php@updateAvatar',
    // 房间
    'room/create'       => 'api/room.php@create',
    'room/join'         => 'api/room.php@joinRoom',
    'room/leave'        => 'api/room.php@leave',
    'room/list'         => 'api/room.php@listPublic',
    'room/info'         => 'api/room.php@info',
    'room/start'        => 'api/room.php@startGame',
    // 同步
    'sync/push'         => 'api/sync.php@push',
    'sync/pull'         => 'api/sync.php@pull',
    'sync/chat'         => 'api/sync.php@sendChat',
    'sync/chat_history' => 'api/sync.php@chatHistory',
    'sync/world_update' => 'api/sync.php@worldUpdate',
    // 上传
    'upload/avatar'     => 'api/upload.php@avatar',
    // 排行榜
    'rank/global'       => 'api/rank.php@globalRank',
    'rank/room'         => 'api/rank.php@room',
];

if (!isset($routes[$route])) {
    jsonResponse(['error' => '未知API端点', 'route' => $route], 404);
}

[$file, $func] = explode('@', $routes[$route]);
require_once __DIR__ . '/' . $file;
$func($method);
