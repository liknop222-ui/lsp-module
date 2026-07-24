<?php
/**
 * 方块联机 · 实时同步API（SQLite版 · 纯DB直连）
 */

function push($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    $roomId = (int)($data['room_id'] ?? 0);
    if (!$roomId) jsonResponse(['error' => '请提供房间ID'], 400);
    $db = getDB();
    $stmt = $db->prepare('SELECT id, status FROM rooms WHERE id = ?');
    $stmt->execute([$roomId]);
    $room = $stmt->fetch();
    if (!$room) jsonResponse(['error' => '房间不存在'], 404);
    $stmt = $db->prepare('UPDATE room_players SET last_sync = datetime("now","localtime"), position_x = ?, position_y = ?, position_z = ?, rotation_y = ?, health = ?, score = ? WHERE room_id = ? AND user_id = ? AND is_online = 1');
    $stmt->execute([(float)($data['position_x'] ?? 0),(float)($data['position_y'] ?? 10),(float)($data['position_z'] ?? 0),(float)($data['rotation_y'] ?? 0),(float)($data['health'] ?? 100),(int)($data['score'] ?? 0),$roomId,$user['id']]);
    if (!empty($data['world_changes'])) {
        foreach ($data['world_changes'] as $wc) {
            $stmt = $db->prepare('INSERT INTO world_changes (room_id, bx, by, bz, action, by_user) VALUES (?, ?, ?, ?, ?, ?)');
            $stmt->execute([$roomId, (int)($wc['bx']??0), (int)($wc['by']??0), (int)($wc['bz']??0), $wc['action']??'remove', $user['username']]);
        }
    }
    jsonResponse(['success' => true, 'server_time' => time()]);
}

function pull($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $roomId = (int)($_GET['room_id'] ?? 0);
    $lastChatId = (int)($_GET['last_chat_id'] ?? 0);
    if (!$roomId) jsonResponse(['error' => '请提供房间ID'], 400);
    $db = getDB();
    $stmt = $db->prepare('SELECT status FROM rooms WHERE id = ?');
    $stmt->execute([$roomId]);
    $room = $stmt->fetch();
    if (!$room) jsonResponse(['error' => '房间不存在'], 404);
    $stmt = $db->prepare("SELECT rp.user_id, rp.player_name, rp.avatar_skin, rp.avatar_color, rp.avatar_face_url, rp.position_x, rp.position_y, rp.position_z, rp.rotation_y, rp.health, rp.score FROM room_players rp WHERE rp.room_id = ? AND rp.is_online = 1 AND rp.user_id != ? AND rp.last_sync > datetime('now','localtime','-30 seconds')");
    $stmt->execute([$roomId, $user['id']]);
    $rows = $stmt->fetchAll();
    $players = [];
    foreach ($rows as $r) {
        $players[] = ['user_id'=>(int)$r['user_id'],'username'=>$r['player_name'],'skin'=>$r['avatar_skin'],'color'=>$r['avatar_color'],'pos_x'=>(float)$r['position_x'],'pos_y'=>(float)$r['position_y'],'pos_z'=>(float)$r['position_z'],'rot_y'=>(float)$r['rotation_y']];
    }
    $chats = [];
    if ($lastChatId > 0) {
        $stmt = $db->prepare('SELECT id, sender_name, message FROM chat_messages WHERE room_id = ? AND id > ? ORDER BY id ASC LIMIT 50');
        $stmt->execute([$roomId, $lastChatId]);
        $rows = $stmt->fetchAll();
        foreach ($rows as $r) { $chats[] = ['id'=>(int)$r['id'],'username'=>$r['sender_name'],'message'=>$r['message']]; }
    }
    $worldChanges = [];
    $stmt = $db->prepare("SELECT bx, by, bz, action FROM world_changes WHERE room_id = ? AND created_at > datetime('now','localtime','-5 seconds') ORDER BY id ASC LIMIT 200");
    $stmt->execute([$roomId]);
    foreach ($stmt->fetchAll() as $wc) { $worldChanges[] = ['bx'=>(int)$wc['bx'],'by'=>(int)$wc['by'],'bz'=>(int)$wc['bz'],'action'=>$wc['action']]; }
    jsonResponse(['success'=>true,'players'=>$players,'chats'=>$chats,'world_changes'=>$worldChanges,'server_time'=>time()]);
}

function sendChat($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    $roomId = (int)($data['room_id'] ?? 0);
    $message = trim($data['message'] ?? '');
    if (!$roomId) jsonResponse(['error' => '请提供房间ID'], 400);
    if ($message === '') jsonResponse(['error' => '消息不能为空'], 400);
    if (mb_strlen($message) > 500) jsonResponse(['error' => '消息不能超过500字'], 400);
    $db = getDB();
    $stmt = $db->prepare('SELECT id FROM room_players WHERE room_id = ? AND user_id = ? AND is_online = 1');
    $stmt->execute([$roomId, $user['id']]);
    if (!$stmt->fetch()) jsonResponse(['error' => '你不在该房间中'], 403);
    $stmt = $db->prepare('INSERT INTO chat_messages (room_id, sender_name, message) VALUES (?, ?, ?)');
    $stmt->execute([$roomId, $user['username'], $message]);
    $msgId = $db->lastInsertId();
    jsonResponse(['success' => true, 'chat_id' => (int)$msgId]);
}

function chatHistory($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $roomId = (int)($_GET['room_id'] ?? 0);
    $sinceId = (int)($_GET['since_id'] ?? 0);
    if (!$roomId) jsonResponse(['error' => '请提供房间ID'], 400);
    $db = getDB();
    if ($sinceId > 0) {
        $stmt = $db->prepare('SELECT id, sender_name, message, created_at FROM chat_messages WHERE room_id = ? AND id > ? ORDER BY id ASC LIMIT 200');
        $stmt->execute([$roomId, $sinceId]);
    } else {
        $stmt = $db->prepare('SELECT id, sender_name, message, created_at FROM chat_messages WHERE room_id = ? ORDER BY id DESC LIMIT 50');
        $stmt->execute([$roomId]);
    }
    $messages = $stmt->fetchAll();
    $result = [];
    foreach ($messages as $m) { $result[] = ['id'=>(int)$m['id'],'sender'=>$m['sender_name'],'msg'=>$m['message'],'time'=>$m['created_at']]; }
    jsonResponse(['success' => true, 'messages' => $result]);
}

function worldUpdate($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    $roomId = (int)($data['room_id'] ?? 0);
    $blocks = $data['blocks'] ?? [];
    if (!$roomId) jsonResponse(['error' => '请提供房间ID'], 400);
    if (empty($blocks)) jsonResponse(['error' => '没有方块更新数据'], 400);
    $db = getDB();
    $stmt = $db->prepare('SELECT status FROM rooms WHERE id = ?');
    $stmt->execute([$roomId]);
    if (!$stmt->fetch()) jsonResponse(['error' => '房间不存在'], 404);
    foreach ($blocks as $block) {
        $stmt = $db->prepare('INSERT INTO world_changes (room_id, bx, by, bz, action, by_user) VALUES (?, ?, ?, ?, ?, ?)');
        $stmt->execute([$roomId,(int)($block['x']??0),(int)($block['y']??0),(int)($block['z']??0),$block['action']??'break',$user['username']]);
    }
    jsonResponse(['success' => true, 'count' => count($blocks)]);
}