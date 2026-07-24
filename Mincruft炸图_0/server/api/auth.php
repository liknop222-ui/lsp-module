<?php
/**
 * 方块联机 · 用户认证API
 */

function register($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $data = json_decode(file_get_contents('php://input'), true);
    $username = trim($data['username'] ?? '');
    $password = $data['password'] ?? '';
    
    if (mb_strlen($username) < 2 || mb_strlen($username) > 16) {
        jsonResponse(['error' => '用户名2-16个字符'], 400);
    }
    if (strlen($password) < 6) {
        jsonResponse(['error' => '密码至少6位'], 400);
    }
    
    $db = getDB();
    $stmt = $db->prepare('SELECT id FROM users WHERE username = ?');
    $stmt->execute([$username]);
    if ($stmt->fetch()) {
        jsonResponse(['error' => '用户名已存在'], 409);
    }
    
    $hash = password_hash($password, PASSWORD_BCRYPT);
    $token = generateToken();
    $stmt = $db->prepare('INSERT INTO users (username, password_hash, token) VALUES (?, ?, ?)');
    $stmt->execute([$username, $hash, $token]);
    $userId = $db->lastInsertId();
    
    jsonResponse([
        'success' => true,
        'token' => $token,
        'user' => [
            'id' => (int)$userId,
            'username' => $username,
            'avatar_skin' => 'steve',
            'avatar_color' => '#F5C6A0',
            'level' => 1,
            'experience' => 0,
        ]
    ]);
}

function login($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $data = json_decode(file_get_contents('php://input'), true);
    $username = trim($data['username'] ?? '');
    $password = $data['password'] ?? '';
    
    $db = getDB();
    $stmt = $db->prepare('SELECT id, username, password_hash, avatar_skin, avatar_color, avatar_face_url, level, experience FROM users WHERE username = ?');
    $stmt->execute([$username]);
    $user = $stmt->fetch();
    
    if (!$user || !password_verify($password, $user['password_hash'])) {
        jsonResponse(['error' => '用户名或密码错误'], 401);
    }
    
    $token = generateToken();
    $stmt = $db->prepare('UPDATE users SET token = ? WHERE id = ?');
    $stmt->execute([$token, $user['id']]);
    
    unset($user['password_hash']);
    $user['token'] = $token;
    $user['id'] = (int)$user['id'];
    $user['level'] = (int)$user['level'];
    $user['experience'] = (int)$user['experience'];
    
    jsonResponse(['success' => true, 'user' => $user]);
}

function guestLogin($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $data = json_decode(file_get_contents('php://input'), true);
    $guestName = trim($data['username'] ?? '') ?: (GUEST_PREFIX . substr(bin2hex(random_bytes(3)), 0, 6));
    
    $db = getDB();
    $token = generateToken();
    $stmt = $db->prepare('INSERT INTO users (username, password_hash, token) VALUES (?, ?, ?)');
    $hash = password_hash(bin2hex(random_bytes(16)), PASSWORD_BCRYPT);
    $stmt->execute([$guestName, $hash, $token]);
    $userId = $db->lastInsertId();
    
    jsonResponse([
        'success' => true,
        'token' => $token,
        'user' => [
            'id' => (int)$userId,
            'username' => $guestName,
            'avatar_skin' => 'steve',
            'avatar_color' => '#F5C6A0',
            'avatar_face_url' => null,
            'level' => 1,
            'experience' => 0,
        ]
    ]);
}

function profile($method) {
    if ($method !== 'GET') jsonResponse(['error' => '请使用GET'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '未登录'], 401);
    jsonResponse(['success' => true, 'user' => $user]);
}

function updateAvatar($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '未登录'], 401);
    $data = json_decode(file_get_contents('php://input'), true);
    
    $fields = [];
    $params = [];
    if (isset($data['avatar_skin'])) { $fields[] = 'avatar_skin = ?'; $params[] = $data['avatar_skin']; }
    if (isset($data['avatar_color'])) { $fields[] = 'avatar_color = ?'; $params[] = $data['avatar_color']; }
    if (isset($data['avatar_face_url'])) { $fields[] = 'avatar_face_url = ?'; $params[] = $data['avatar_face_url']; }
    if (empty($fields)) jsonResponse(['error' => '没有要更新的字段'], 400);
    
    $params[] = $user['id'];
    $db = getDB();
    $db->prepare('UPDATE users SET ' . implode(', ', $fields) . ' WHERE id = ?')->execute($params);
    jsonResponse(['success' => true]);
}