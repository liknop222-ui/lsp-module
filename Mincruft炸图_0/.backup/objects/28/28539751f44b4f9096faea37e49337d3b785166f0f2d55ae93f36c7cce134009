<?php
/**
 * 方块联机 · Cron定时清理脚本
 * 调度: */1 * * * * /usr/bin/php /var/www/block-game/server/cron_cleanup.php
 * 功能: 清理过期房间、离线玩家、旧备份
 */

require_once __DIR__ . '/config.php';

function logCleanup(string $msg): void {
    echo '[' . date('Y-m-d H:i:s') . '] ' . $msg . PHP_EOL;
}

try {
    $db = getDB();
    
    // 1. 清理结束超过1小时的房间
    $stmt = $db->prepare('SELECT id, room_code, room_name FROM rooms WHERE status = "ended" AND updated_at < DATE_SUB(NOW(), INTERVAL 1 HOUR)');
    $stmt->execute();
    $endedRooms = $stmt->fetchAll();
    
    if (!empty($endedRooms)) {
        $ids = array_column($endedRooms, 'id');
        $placeholders = implode(',', array_fill(0, count($ids), '?'));
        
        // 删除关联数据
        $db->prepare("DELETE FROM chat_messages WHERE room_id IN ($placeholders)")->execute($ids);
        $db->prepare("DELETE FROM world_backups WHERE room_id IN ($placeholders)")->execute($ids);
        $db->prepare("DELETE FROM room_players WHERE room_id IN ($placeholders)")->execute($ids);
        $db->prepare("DELETE FROM rooms WHERE id IN ($placeholders)")->execute($ids);
        
        foreach ($endedRooms as $r) {
            logCleanup("已清理房间: {$r['room_code']} ({$r['room_name']})");
        }
    }
    
    // 2. 清理离线超过5分钟的玩家记录
    $stmt = $db->prepare('DELETE FROM room_players WHERE is_online = 0 AND last_sync < DATE_SUB(NOW(), INTERVAL 5 MINUTE)');
    $stmt->execute();
    $offlineCleaned = $stmt->rowCount();
    if ($offlineCleaned > 0) {
        logCleanup("已清理 $offlineCleaned 条离线玩家记录");
    }
    
    // 3. 清理30天前的旧世界备份
    $stmt = $db->prepare('DELETE FROM world_backups WHERE created_at < DATE_SUB(NOW(), INTERVAL 30 DAY)');
    $stmt->execute();
    $backupsCleaned = $stmt->rowCount();
    if ($backupsCleaned > 0) {
        logCleanup("已清理 $backupsCleaned 条旧世界备份");
    }
    
    // 4. 清理Redis中的过期key（Redis会自行过期，此处仅做兜底）
    $redis = getRedis();
    if ($redis) {
        $keys = $redis->keys('bg:room:*:players');
        foreach ($keys as $key) {
            $ttl = $redis->ttl($key);
            if ($ttl < 0) {
                $redis->del($key);
                logCleanup("已清理Redis过期key: $key");
            }
        }
    }
    
    logCleanup('定时清理完成');
    
} catch (Exception $e) {
    logCleanup('清理失败: ' . $e->getMessage());
    exit(1);
}
