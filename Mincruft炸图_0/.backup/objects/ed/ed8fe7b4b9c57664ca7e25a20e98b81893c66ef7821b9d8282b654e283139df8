<?php
/**
 * 方块联机 · 文件上传API（头像图片等）
 * POST /api/upload/avatar — multipart 上传脸部图片
 */

function avatar($method) {
    if ($method !== 'POST') jsonResponse(['error' => '请使用POST'], 405);
    $user = authenticateUser();
    if (!$user) jsonResponse(['error' => '请先登录'], 401);
    
    // 检查是否有上传文件
    if (empty($_FILES['file'])) {
        jsonResponse(['error' => '请选择文件'], 400);
    }
    
    $file = $_FILES['file'];
    if ($file['error'] !== UPLOAD_ERR_OK) {
        $errors = [
            UPLOAD_ERR_INI_SIZE   => '文件超过服务器限制',
            UPLOAD_ERR_FORM_SIZE  => '文件超过表单限制',
            UPLOAD_ERR_PARTIAL    => '文件上传不完整',
            UPLOAD_ERR_NO_FILE    => '没有文件上传',
            UPLOAD_ERR_NO_TMP_DIR => '服务器临时目录缺失',
            UPLOAD_ERR_CANT_WRITE => '服务器写入失败',
        ];
        jsonResponse(['error' => $errors[$file['error']] ?? '上传失败'], 500);
    }
    
    // 校验文件类型
    $finfo = finfo_open(FILEINFO_MIME_TYPE);
    $mime = finfo_file($finfo, $file['tmp_name']);
    finfo_close($finfo);
    
    $allowedMime = ['image/png', 'image/jpeg', 'image/gif', 'image/webp'];
    if (!in_array($mime, $allowedMime)) {
        jsonResponse(['error' => '仅支持 PNG/JPG/GIF/WebP 格式'], 400);
    }
    
    // 校验文件大小（最大2MB）
    if ($file['size'] > 2 * 1024 * 1024) {
        jsonResponse(['error' => '文件不能超过2MB'], 400);
    }
    
    // 确定扩展名
    $extMap = [
        'image/png'  => 'png',
        'image/jpeg' => 'jpg',
        'image/gif'  => 'gif',
        'image/webp' => 'webp',
    ];
    $ext = $extMap[$mime];
    
    // 生成唯一文件名
    $dir = __DIR__ . '/../uploads/faces/' . $user['id'];
    if (!is_dir($dir)) {
        mkdir($dir, 0755, true);
    }
    
    // 清理旧文件
    $oldFiles = glob($dir . '/face.*');
    foreach ($oldFiles as $f) {
        unlink($f);
    }
    
    $filename = 'face.' . $ext;
    $dest = $dir . '/' . $filename;
    
    if (!move_uploaded_file($file['tmp_name'], $dest)) {
        jsonResponse(['error' => '保存文件失败'], 500);
    }
    
    // 构建URL
    $faceUrl = '/uploads/faces/' . $user['id'] . '/' . $filename . '?v=' . time();
    
    // 更新数据库
    $db = getDB();
    $stmt = $db->prepare('UPDATE users SET avatar_face_url = ? WHERE id = ?');
    $stmt->execute([$faceUrl, $user['id']]);
    
    jsonResponse([
        'success' => true,
        'face_url' => $faceUrl,
        'message' => '头像上传成功',
    ]);
}
