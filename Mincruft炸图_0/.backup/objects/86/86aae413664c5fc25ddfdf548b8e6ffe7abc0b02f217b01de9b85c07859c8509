<?php
/**
 * 方块联机 · 房间管理API
 */

function create($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    
    $roomName = trim($data['room_name'] ?? '新房间');
    $isPublic = !empty($data['is_public']) ? 1 : 0;
    $gameMode = $data['game_mode'] ?? 'creative';
    $allowedModes = ['creative','survival','battle','race','parkour','build'];
    if (!in_array($gameMode, $allowedModes)) $gameMode = 'creative';
    $mapSeed = $data['map_seed'] ?? random_int(0, 99999);
    
    $db = getDB();
    // 生成唯一房间号
    $maxAttempts = 20;
    $roomCode = '';
    for ($i = 0; $i < $maxAttempts; $i++) {
        $code = generateRoomCode();
        $stmt = $db->prepare('SELECT id FROM rooms WHERE room_code = ? AND status != "ended"');
        $stmt->execute([$code]);
        if (!$stmt->fetch()) { $roomCode = $code; break; }
    }
    if (!$roomCode) jsonResponse(['error' => '房间号生成失败，请重试'], 500);
    
    $db->beginTransaction();
    try {
        $stmt = $db->prepare('INSERT INTO rooms (room_code, host_user_id, room_name, is_public, max_players, current_players, game_mode, map_seed, status) VALUES (?, ?, ?, ?, ?, 1, ?, ?, "waiting")');
        $stmt->execute([$roomCode, $user['id'], $roomName, $isPublic, MAX_PLAYERS_PER_ROOM, $gameMode, $mapSeed]);
        $roomId = $db->lastInsertId();
        
        // 房主自动加入
        $stmt = $db->prepare('INSERT INTO room_players (room_id, user_id, player_name, avatar_skin, avatar_color, avatar_face_url, is_ready, is_online) VALUES (?, ?, ?, ?, ?, ?, 1, 1)');
        $stmt->execute([$roomId, $user['id'], $user['username'], $user['avatar_skin'], $user['avatar_color'], $user['avatar_face_url']]);
        
        $db->commit();
        jsonResponse([
            'success' => true,
            'room' => [
                'id' => (int)$roomId,
                'room_code' => $roomCode,
                'room_name' => $roomName,
                'is_public' => (bool)$isPublic,
                'game_mode' => $gameMode,
                'map_seed' => (int)$mapSeed,
                'current_players' => 1,
                'max_players' => MAX_PLAYERS_PER_ROOM,
                'status' => 'waiting',
                'host_id' => (int)$user['id'],
            ]
        ]);
    } catch (Exception $e) {
        $db->rollBack();
        jsonResponse(['error' => '创建房间失败: ' . $e->getMessage()], 500);
    }
}

function joinRoom($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    $roomCode = strtoupper(trim($data['room_code'] ?? ''));
    
    if (strlen($roomCode) !== ROOM_CODE_LENGTH) {
        jsonResponse(['error' => '房间号必须是6位'], 400);
    }
    
    $db = getDB();
    $stmt = $db->prepare('SELECT id, room_name, is_public, max_players, current_players, game_mode, map_seed, status, host_user_id FROM rooms WHERE room_code = ? AND status != "ended"');
    $stmt->execute([$roomCode]);
    $room = $stmt->fetch();
    
    if (!$room) jsonResponse(['error' => '房间不存在或已结束'], 404);
    if ($room['status'] === 'playing') jsonResponse(['error' => '游戏已经开始，无法加入'], 403);
    if ($room['current_players'] >= $room['max_players']) jsonResponse(['error' => '房间已满（最多' . $room['max_players'] . '人）'], 403);
    
    // 检查是否已在房间中
    $stmt = $db->prepare('SELECT id FROM room_players WHERE room_id = ? AND user_id = ? AND is_online = 1');
    $stmt->execute([$room['id'], $user['id']]);
    if ($stmt->fetch()) jsonResponse(['error' => '你已在此房间中'], 409);
    
    $db->beginTransaction();
    try {
        $stmt = $db->prepare('INSERT INTO room_players (room_id, user_id, player_name, avatar_skin, avatar_color, avatar_face_url, is_online) VALUES (?, ?, ?, ?, ?, ?, 1)');
        $stmt->execute([$room['id'], $user['id'], $user['username'], $user['avatar_skin'], $user['avatar_color'], $user['avatar_face_url']]);
        
        $stmt = $db->prepare('UPDATE rooms SET current_players = current_players + 1 WHERE id = ?');
        $stmt->execute([$room['id']]);
        
        $db->commit();
        jsonResponse([
            'success' => true,
            'room' => [
                'id' => (int)$room['id'],
                'room_code' => $roomCode,
                'room_name' => $room['room_name'],
                'is_public' => (bool)$room['is_public'],
                'game_mode' => $room['game_mode'],
                'map_seed' => (int)$room['map_seed'],
                'current_players' => $room['current_players'] + 1,
                'max_players' => (int)$room['max_players'],
                'status' => $room['status'],
                'host_id' => (int)$room['host_user_id'],
            ]
        ]);
    } catch (Exception $e) {
        $db->rollBack();
        jsonResponse(['error' => '加入房间失败: ' . $e->getMessage()], 500);
    }
}

function leave($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    $roomId = (int)($data['room_id'] ?? 0);
    
    if (!$roomId) jsonResponse(['error' => '请指定房间ID'], 400);
    
    $db = getDB();
    $db->beginTransaction();
    try {
        $stmt = $db->prepare('UPDATE room_players SET is_online = 0 WHERE room_id = ? AND user_id = ?');
        $stmt->execute([$roomId, $user['id']]);
        
        $stmt = $db->prepare('UPDATE rooms SET current_players = MAX(0, current_players - 1) WHERE id = ?');
        $stmt->execute([$roomId]);
        
        // 检查房间是否为空，如空则结束
        $stmt = $db->prepare('SELECT COUNT(*) as cnt FROM room_players WHERE room_id = ? AND is_online = 1');
        $stmt->execute([$roomId]);
        $cnt = $stmt->fetch()['cnt'];
        if ($cnt == 0) {
            $stmt = $db->prepare('UPDATE rooms SET status = "ended" WHERE id = ?');
            $stmt->execute([$roomId]);
        }
        
        $db->commit();
        jsonResponse(['success' => true]);
    } catch (Exception $e) {
        $db->rollBack();
        jsonResponse(['error' => '离开房间失败: ' . $e->getMessage()], 500);
    }
}

function listPublic($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $page = max(1, (int)($_GET['page'] ?? 1));
    $limit = 20;
    $offset = ($page - 1) * $limit;
    
    $db = getDB();
    $stmt = $db->prepare('SELECT r.id, r.room_code, r.room_name, r.game_mode, r.max_players, r.current_players, r.status, u.username as host_name FROM rooms r LEFT JOIN users u ON r.host_user_id = u.id WHERE r.is_public = 1 AND r.status = "waiting" ORDER BY r.current_players DESC, r.created_at DESC LIMIT ? OFFSET ?');
    $stmt->execute([$limit, $offset]);
    $rooms = $stmt->fetchAll();
    
    foreach ($rooms as &$r) {
        $r['id'] = (int)$r['id'];
        $r['max_players'] = (int)$r['max_players'];
        $r['current_players'] = (int)$r['current_players'];
    }
    
    jsonResponse(['success' => true, 'rooms' => $rooms, 'page' => $page]);
}

function info($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $roomId = (int)($_GET['room_id'] ?? 0);
    $roomCode = $_GET['room_code'] ?? '';
    
    if (!$roomId && !$roomCode) jsonResponse(['error' => '请提供房间ID或房间号'], 400);
    
    $db = getDB();
    if ($roomId) {
        $stmt = $db->prepare('SELECT r.*, u.username as host_name FROM rooms r LEFT JOIN users u ON r.host_user_id = u.id WHERE r.id = ?');
        $stmt->execute([$roomId]);
    } else {
        $stmt = $db->prepare('SELECT r.*, u.username as host_name FROM rooms r LEFT JOIN users u ON r.host_user_id = u.id WHERE r.room_code = ? AND r.status != "ended"');
        $stmt->execute([strtoupper($roomCode)]);
    }
    $room = $stmt->fetch();
    if (!$room) jsonResponse(['error' => '房间不存在'], 404);
    
    // 获取玩家列表
    $stmt = $db->prepare('SELECT rp.player_name, rp.avatar_skin, rp.avatar_color, rp.avatar_face_url, rp.is_ready, rp.is_online, rp.position_x, rp.position_y, rp.position_z, rp.health, rp.score FROM room_players rp WHERE rp.room_id = ? AND rp.is_online = 1');
    $stmt->execute([$room['id']]);
    $players = $stmt->fetchAll();
    
    $room['id'] = (int)$room['id'];
    $room['max_players'] = (int)$room['max_players'];
    $room['current_players'] = (int)$room['current_players'];
    $room['map_seed'] = (int)$room['map_seed'];
    $room['host_user_id'] = (int)$room['host_user_id'];
    $room['world_data'] = $room['world_data'] ? json_decode($room['world_data'], true) : null;
    
    jsonResponse(['success' => true, 'room' => $room, 'players' => $players]);
}

function startGame($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    $roomId = (int)($data['room_id'] ?? 0);
    
    if (!$roomId) jsonResponse(['error' => '请指定房间ID'], 400);
    
    $db = getDB();
    $stmt = $db->prepare('SELECT host_user_id, status FROM rooms WHERE id = ?');
    $stmt->execute([$roomId]);
    $room = $stmt->fetch();
    
    if (!$room) jsonResponse(['error' => '房间不存在'], 404);
    if ($room['host_user_id'] != $user['id']) jsonResponse(['error' => '只有房主可以开始游戏'], 403);
    if ($room['status'] !== 'waiting') jsonResponse(['error' => '游戏已经开始或已结束'], 400);
    
    $stmt = $db->prepare('UPDATE rooms SET status = "playing" WHERE id = ?');
    $stmt->execute([$roomId]);
    
    // 将未准备的玩家也设为准备
    $stmt = $db->prepare('UPDATE room_players SET is_ready = 1 WHERE room_id = ? AND is_online = 1');
    $stmt->execute([$roomId]);
    
    jsonResponse(['success' => true, 'message' => '游戏开始！']);
}