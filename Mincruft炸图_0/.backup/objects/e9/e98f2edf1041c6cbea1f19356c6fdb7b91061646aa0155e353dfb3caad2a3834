<?php
/**
 * SQLite 数据库初始化
 * 用法: php init_db.php
 */

require_once __DIR__ . '/config.php';

$db = getDB();

echo "创建数据表...\n";

// 用户表
$db->exec("CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    token TEXT UNIQUE,
    avatar_skin TEXT DEFAULT 'steve',
    avatar_color TEXT DEFAULT '#F5C6A0',
    avatar_face_url TEXT,
    level INTEGER DEFAULT 1,
    experience INTEGER DEFAULT 0,
    total_blocks_broken INTEGER DEFAULT 0,
    total_games INTEGER DEFAULT 0,
    created_at TEXT DEFAULT (datetime('now','localtime')),
    last_login TEXT DEFAULT (datetime('now','localtime'))
)");
$db->exec('CREATE INDEX IF NOT EXISTS idx_users_token ON users(token)');
$db->exec('CREATE INDEX IF NOT EXISTS idx_users_username ON users(username)');

// 房间表
$db->exec("CREATE TABLE IF NOT EXISTS rooms (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    room_code TEXT NOT NULL UNIQUE,
    host_user_id INTEGER,
    room_name TEXT DEFAULT '新房间',
    is_public INTEGER DEFAULT 0,
    max_players INTEGER DEFAULT 5,
    current_players INTEGER DEFAULT 0,
    game_mode TEXT DEFAULT 'creative',
    map_seed INTEGER DEFAULT 0,
    status TEXT DEFAULT 'waiting',
    world_data TEXT,
    created_at TEXT DEFAULT (datetime('now','localtime')),
    updated_at TEXT DEFAULT (datetime('now','localtime')),
    FOREIGN KEY (host_user_id) REFERENCES users(id) ON DELETE SET NULL
)");
$db->exec('CREATE INDEX IF NOT EXISTS idx_rooms_code ON rooms(room_code)');
$db->exec('CREATE INDEX IF NOT EXISTS idx_rooms_status ON rooms(status)');

// 房间玩家
$db->exec("CREATE TABLE IF NOT EXISTS room_players (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    room_id INTEGER NOT NULL,
    user_id INTEGER,
    player_name TEXT NOT NULL,
    avatar_skin TEXT DEFAULT 'steve',
    avatar_color TEXT DEFAULT '#F5C6A0',
    avatar_face_url TEXT,
    position_x REAL DEFAULT 0,
    position_y REAL DEFAULT 10,
    position_z REAL DEFAULT 0,
    rotation_y REAL DEFAULT 0,
    health REAL DEFAULT 100,
    score INTEGER DEFAULT 0,
    is_ready INTEGER DEFAULT 0,
    is_online INTEGER DEFAULT 1,
    joined_at TEXT DEFAULT (datetime('now','localtime')),
    last_sync TEXT DEFAULT (datetime('now','localtime')),
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    UNIQUE(room_id, user_id)
)");

// 聊天消息
$db->exec("CREATE TABLE IF NOT EXISTS chat_messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    room_id INTEGER NOT NULL,
    sender_name TEXT NOT NULL,
    message TEXT NOT NULL,
    created_at TEXT DEFAULT (datetime('now','localtime')),
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
)");
$db->exec('CREATE INDEX IF NOT EXISTS idx_chat_room ON chat_messages(room_id, created_at)');

// 世界变更
$db->exec("CREATE TABLE IF NOT EXISTS world_changes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    room_id INTEGER NOT NULL,
    bx INTEGER NOT NULL,
    by INTEGER NOT NULL,
    bz INTEGER NOT NULL,
    action TEXT DEFAULT 'remove',
    block_type TEXT DEFAULT 'air',
    by_user TEXT DEFAULT '',
    created_at TEXT DEFAULT (datetime('now','localtime'))
)");
$db->exec('CREATE INDEX IF NOT EXISTS idx_wc_room ON world_changes(room_id, created_at)');

// 世界备份
$db->exec("CREATE TABLE IF NOT EXISTS world_backups (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    room_id INTEGER NOT NULL,
    world_data TEXT NOT NULL,
    created_at TEXT DEFAULT (datetime('now','localtime')),
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
)");

// 创建 updated_at 触发器
$db->exec("CREATE TRIGGER IF NOT EXISTS trg_rooms_updated AFTER UPDATE ON rooms
BEGIN
    UPDATE rooms SET updated_at = datetime('now','localtime') WHERE id = NEW.id;
END");

$db->exec("CREATE TRIGGER IF NOT EXISTS trg_room_players_sync AFTER UPDATE ON room_players
BEGIN
    UPDATE room_players SET last_sync = datetime('now','localtime') WHERE id = NEW.id AND NEW.is_online = 1;
END");

echo "✅ 数据库初始化完成！\n";
echo "   路径: " . DB_PATH . "\n";
