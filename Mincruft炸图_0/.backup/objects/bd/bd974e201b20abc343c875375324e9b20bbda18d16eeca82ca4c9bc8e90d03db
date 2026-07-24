#!/bin/bash
# 方块联机 · 一键部署脚本
# 用法: sudo bash deploy.sh
set -e

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'
log() { echo -e "${GREEN}[OK]${NC} $1"; }
warn() { echo -e "${YELLOW}[!]${NC} $1"; }
err() { echo -e "${RED}[XX]${NC} $1"; exit 1; }

echo "===== 方块联机服务器部署 ====="
echo ""
if [ "$EUID" -ne 0 ]; then err "请使用 sudo 运行"; fi

# 1. 安装依赖
log "安装系统依赖..."
apt-get update -qq
apt-get install -y -qq nginx mariadb-server redis-server php-fpm php-mysql php-redis php-mbstring php-fileinfo php-gd 2>/dev/null
log "依赖安装完成"

# 2. 项目目录
APP_DIR="/var/www/block-game"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
log "部署路径: $APP_DIR"

mkdir -p "$APP_DIR"
cp -r "$PROJECT_DIR"/*.html "$APP_DIR"/ 2>/dev/null || true
cp -r "$PROJECT_DIR"/*.js "$APP_DIR"/ 2>/dev/null || true
cp -r "$PROJECT_DIR"/sounds "$APP_DIR"/ 2>/dev/null || true
cp -r "$PROJECT_DIR"/textures "$APP_DIR"/ 2>/dev/null || true
cp -r "$PROJECT_DIR"/ui "$APP_DIR"/ 2>/dev/null || true
cp -r "$PROJECT_DIR"/server/* "$APP_DIR"/ 2>/dev/null || true
mkdir -p "$APP_DIR/uploads/faces"
chown -R www-data:www-data "$APP_DIR"
chmod -R 755 "$APP_DIR"
chmod -R 777 "$APP_DIR/uploads"
log "项目文件部署完成"

# 3. MariaDB
log "配置数据库..."
DB_PASS=$(openssl rand -base64 16)
mysql -u root <<SQL
CREATE DATABASE IF NOT EXISTS block_game DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'block_game_user'@'localhost' IDENTIFIED BY '$DB_PASS';
GRANT ALL PRIVILEGES ON block_game.* TO 'block_game_user'@'localhost';
FLUSH PRIVILEGES;
SQL
mysql -u block_game_user -p"$DB_PASS" block_game < "$SCRIPT_DIR/schema.sql"
sed -i "s/change_this_password/$DB_PASS/" "$APP_DIR/config.php"
log "数据库配置完成"

# 4. Nginx
log "配置Nginx..."
cp "$SCRIPT_DIR/nginx.conf" /etc/nginx/sites-available/block-game
ln -sf /etc/nginx/sites-available/block-game /etc/nginx/sites-enabled/
rm -f /etc/nginx/sites-enabled/default
nginx -t && systemctl reload nginx
log "Nginx配置完成"

# 5. 重启服务
systemctl restart php*-fpm
systemctl restart redis-server
log "服务重启完成"

# 6. Cron
(crontab -l 2>/dev/null | grep -v "cron_cleanup.php"; echo "* * * * * /usr/bin/php $APP_DIR/cron_cleanup.php >> /var/log/block-cleanup.log 2>&1") | crontab -
log "Cron任务完成"

# 7. 权限
chmod 640 "$APP_DIR/config.php"
chown www-data:www-data "$APP_DIR/config.php"

echo ""
echo "===== 部署完成 ====="
echo "  地址: http://$(hostname -I | awk '{print $1}')"
echo "  数据库密码: $DB_PASS"