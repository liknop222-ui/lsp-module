<?php
/**
 * 方块联机 · 排行榜API
 */

/**
 * 全局排行榜
 * GET /api/rank/global?type=score|blocks|games
 */
function global_rank($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $type = $_GET['type'] ?? 'score';
    $page = max(1, (int)($_GET['page'] ?? 1));
    $limit = min(50, max(10, (int)($_GET['limit'] ?? 20)));
    $offset = ($page - 1) * $limit;
    
    $db = getDB();
    
    switch ($type) {
        case 'blocks':
            $orderBy = 'total_blocks_broken DESC';
            break;
        case 'games':
            $orderBy = 'total_games DESC';
            break;
        case 'score':
        default:
            $orderBy = 'experience DESC';
            break;
    }
    
    $stmt = $db->prepare("SELECT id, username, avatar_skin, avatar_color, avatar_face_url, level, experience, total_blocks_broken, total_games FROM users ORDER BY $orderBy, id ASC LIMIT ? OFFSET ?");
    $stmt->execute([$limit, $offset]);
    $players = $stmt->fetchAll();
    
    foreach ($players as &$p) {
        $p['id'] = (int)$p['id'];
        $p['level'] = (int)$p['level'];
        $p['experience'] = (int)$p['experience'];
        $p['total_blocks_broken'] = (int)$p['total_blocks_broken'];
        $p['total_games'] = (int)$p['total_games'];
    }
    
    jsonResponse(['success' => true, 'type' => $type, 'page' => $page, 'players' => $players]);
}

/**
 * 房间内排行榜
 * GET /api/rank/room?room_id=xxx
 */
function room($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $roomId = (int)($_GET['room_id'] ?? 0);
    if (!$roomId) jsonResponse(['error' => '请提供房间ID'], 400);
    
    $db = getDB();
    $stmt = $db->prepare('SELECT rp.player_name, rp.avatar_skin, rp.avatar_color, rp.score, rp.health, rp.is_online FROM room_players rp WHERE rp.room_id = ? ORDER BY rp.score DESC, rp.player_name ASC');
    $stmt->execute([$roomId]);
    $players = $stmt->fetchAll();
    
    foreach ($players as &$p) {
        $p['score'] = (int)$p['score'];
        $p['health'] = (float)$p['health'];
        $p['is_online'] = (bool)$p['is_online'];
    }
    
    jsonResponse(['success' => true, 'players' => $players]);
}

// 函数别名（路由中 global 是保留字段，用 global_rank 替代）
function globalRank($method) { global_rank($method); }
