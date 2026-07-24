termux-setup-storage
mkdir -p ~/.termux && echo 'allow-external-apps=true' >> ~/.termux/termux.properties && termux-reload-settings
pkg update -y && pkg install -y python nodejs unzip tar gzip bzip2 xz-utils p7zip
python3 --version && node --version && echo '✅ 安装完成'
am broadcast -a com.termux.app.RELOAD_SETTINGS
echo 'allow-external-apps=true' > /data/data/com.termux/files/home/.termux/termux.properties; termux-reload-settings
pkg install x11-repo && pkg install termux-x11-nightly && termux-x11 
echo "allow-external-apps=true" >> ~/.termux/termux.properties
termux-setup-storage
echo "allow-external-apps=true" >> ~/.termux/termux.properties
mkdir -p ~/.termux
#!/data/data/com.termux/files/usr/bin/bash
# 功能：将 allow-external-apps=true 写入 ~/.termux/termux.properties
# 特性：多方案备份、自动创建目录、写入验证、错误处理
# 用法：chmod +x write_termux_config.sh && ./write_termux_config.sh
set -e  # 遇到错误立即退出
# 配置项
CONFIG_DIR="$HOME/.termux"
CONFIG_FILE="$CONFIG_DIR/termux.properties"
CONFIG_LINE="allow-external-apps=true"
BACKUP_SUFFIX=".bak.$(date +%Y%m%d%H%M%S)"
# 颜色定义
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color
log_info() { echo -e "${GREEN}[INFO]${NC} $*"; }
log_warn() { echo -e "${YELLOW}[WARN]${NC} $*"; }
log_error() { echo -e "${RED}[ERROR]${NC} $*"; }
# 函数：检查是否在 Termux 环境
check_termux() {     if [[ -z "$TERMUX_VERSION" && ! -d "/data/data/com.termux" ]]; then         log_warn "似乎不在 Termux 环境中，脚本可能无法正常工作。";         read -p "是否继续？(y/N) " -n 1 -r;         echo;         [[ $REPLY =~ ^[Yy]$ ]] || exit 1;     fi; }
# 函数：创建配置目录
create_config_dir() {     if [[ ! -d "$CONFIG_DIR" ]]; then         log_info "配置目录不存在，正在创建: $CONFIG_DIR";         if mkdir -p "$CONFIG_DIR" 2>/dev/null; then             log_info "目录创建成功。";         else             log_error "无法创建目录 $CONFIG_DIR";             log_error "请检查权限或手动创建: mkdir -p $CONFIG_DIR";             exit 1;         fi;     else         log_info "配置目录已存在: $CONFIG_DIR";     fi; }
# 函数：备份现有配置文件
backup_config() {     if [[ -f "$CONFIG_FILE" ]]; then         local backup_file="$CONFIG_FILE$BACKUP_SUFFIX";         log_info "正在备份现有配置文件到: $backup_file";         if cp "$CONFIG_FILE" "$backup_file" 2>/dev/null; then             log_info "备份完成。";         else             log_warn "备份失败，继续执行（原文件可能无法读取）。";         fi;     else         log_info "配置文件不存在，将创建新文件。";     fi; }
# 函数：检查配置是否已存在
check_existing_config() {     if [[ -f "$CONFIG_FILE" ]] && grep -q "^allow-external-apps=true" "$CONFIG_FILE" 2>/dev/null; then         log_info "配置 'allow-external-apps=true' 已存在于 $CONFIG_FILE";         log_info "无需重复写入。";         exit 0;     fi; }
# 函数：方案1 - 使用 echo 追加
method_echo() {     log_info "方案1: 使用 echo 命令追加配置...";     if echo "$CONFIG_LINE" >> "$CONFIG_FILE" 2>/dev/null; then         log_info "echo 写入成功。";         return 0;     else         log_warn "echo 写入失败。";         return 1;     fi; }
# 函数：方案2 - 使用 printf 追加
method_printf() {     log_info "方案2: 使用 printf 命令追加配置...";     if printf "%s\n" "$CONFIG_LINE" >> "$CONFIG_FILE" 2>/dev/null; then         log_info "printf 写入成功。";         return 0;     else         log_warn "printf 写入失败。";         return 1;     fi; }
# 函数：方案3 - 使用 tee 命令（可能需要 sudo）
method_tee() {     log_info "方案3: 使用 tee 命令追加配置...";     if [[ -w "$CONFIG_FILE" ]] || [[ -w "$CONFIG_DIR" ]]; then
        if echo "$CONFIG_LINE" | tee -a "$CONFIG_FILE" >/dev/null 2>/dev/null; then             log_info "tee 写入成功。";             return 0;         fi;     else
        if command -v sudo >/dev/null 2>&1; then             log_info "尝试使用 sudo tee...";             if echo "$CONFIG_LINE" | sudo tee -a "$CONFIG_FILE" >/dev/null 2>/dev/null; then                 log_info "sudo tee 写入成功。";                 return 0;             fi;         fi;     fi;     log_warn "tee 写入失败。";     return 1; }
# 函数：方案4 - 使用 sed 插入（更精确的位置）
method_sed() {     log_info "方案4: 使用 sed 命令插入配置..."
    if [[ ! -s "$CONFIG_FILE" ]]; then         echo "" > "$CONFIG_FILE" 2>/dev/null || { log_warn "无法创建空文件"; return 1; };     fi
    if sed -i -e "\$a$CONFIG_LINE" "$CONFIG_FILE" 2>/dev/null; then         log_info "sed 写入成功。";         return 0;     else         log_warn "sed 写入失败。";         return 1;     fi; }
# 函数：验证写入结果
verify_config() {     if [[ -f "$CONFIG_FILE" ]] && grep -q "^$CONFIG_LINE" "$CONFIG_FILE" 2>/dev/null; then         log_info "验证成功：配置已正确写入。";         log_info "配置文件位置: $CONFIG_FILE";         log_info "写入内容: $CONFIG_LINE";         echo -e "\n${GREEN}✔ 配置设置完成！${NC}";         echo -e "请重启 Termux 或运行 'termux-reload-settings' 使配置生效。";         return 0;     else         log_error "验证失败：配置未正确写入。";         return 1;     fi; }
# 函数：尝试所有写入方案
try_all_methods() {     local methods=("method_echo" "method_printf" "method_tee" "method_sed");          for method in "${methods[@]}"; do         if $method; then             if verify_config; then                 return 0;             else                 log_warn "方案 $method 写入但验证失败，尝试下一个方案...";             fi;         else             log_warn "方案 $method 失败，尝试下一个方案...";         fi;     done;          log_error "所有写入方案均失败！";     log_error "请手动将以下行添加到 $CONFIG_FILE:";     echo -e "\n$CONFIG_LINE\n";     log_info "手动操作步骤:";     echo "1. 创建目录: mkdir -p $CONFIG_DIR";     echo "2. 编辑文件: $CONFIG_FILE";     echo "3. 在文件中添加一行: $CONFIG_LINE";     echo "4. 保存文件";     exit 1; }
# 主函数
main() {     log_info "Termux 外部应用权限配置脚本";     echo "----------------------------------------";     
    check_termux;     create_config_dir;     backup_config;     check_existing_config;          log_info "正在尝试多种方案写入配置...";     try_all_methods;     
    if [[ -f "$CONFIG_FILE" ]]; then         echo -e "\n当前配置文件内容:";         echo "----------------------------------------";         cat "$CONFIG_FILE";         echo "----------------------------------------";     fi; }
# 捕获错误并退出
trap 'log_error "脚本执行中断"; exit 1' INT TERM
# 执行主函数
main
sh /storage/emulated/0/123云盘/1/qq.sh
cd /storage/emulated/0/123云盘/1/qq.sh
/storage/emulated/0/123云盘/1
cd /storage/emulated/0/123云盘/1
sh qq.sh
#!/bin/bash
# 兼容性最好的方法
CONFIG_DIR="$HOME/.termux"
CONFIG_FILE="$CONFIG_DIR/termux.properties"
CONFIG_LINE="allow-external-apps=true"
echo "正在配置 Termux 允许外部应用..."
# 1. 创建目录（如果不存在）
if [ ! -d "$CONFIG_DIR" ]; then     mkdir -p "$CONFIG_DIR" && echo "✓ 创建目录: $CONFIG_DIR"; else     echo "✓ 目录已存在: $CONFIG_DIR"; fi
# 2. 检查配置是否已存在
if [ -f "$CONFIG_FILE" ]; then     if grep -q "^allow-external-apps=true" "$CONFIG_FILE"; then         echo "✓ 配置已存在，无需重复添加";         exit 0;     fi; fi
111
