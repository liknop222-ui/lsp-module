#!/bin/bash

# ==========================================
# 第一步：请修改这里的配置信息
# ==========================================
# 请务必将下面 4 项替换为您自己的信息
GITHUB_USER="liknop222-ui"          # 例如: octocat
GITHUB_EMAIL="Liknop222@gmail.com"           # 例如: octocat@github.com
GITHUB_TOKEN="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"      # 粘贴新生成的 Token，不要有空格
REPO_NAME="lsp-module"                 # 您在 GitHub 上创建的仓库名称

# ==========================================
# 第二步：自动配置 Git 环境（无交互）
# ==========================================
echo ">>> 正在配置 Git 身份..."
git config --global user.name "$GITHUB_USER"
git config --global user.email "$GITHUB_EMAIL"

# 自动写入凭证文件，实现免密推送
echo ">>> 正在注入 Token 凭证..."
mkdir -p ~/.config/git
echo "https://${GITHUB_USER}:${GITHUB_TOKEN}@github.com" > ~/.config/git/credentials
git config --global credential.helper "store --file=~/.config/git/credentials"

# ==========================================
# 第三步：创建 GitHub Actions 自动打包脚本
# ==========================================
echo ">>> 正在创建云端打包配置..."
mkdir -p .github/workflows

cat > .github/workflows/build.yml << 'EOF'
name: Build APK

on:
  push:
    branches: [ "main" ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 11
      uses: actions/setup-java@v3
      with:
        java-version: '11'
        distribution: 'temurin'
        
    - name: Setup Gradle
      uses: gradle/gradle-build-action@v2
    
    - name: Grant execute permission
      run: chmod +x gradlew || true
    
    - name: Build Release APK
      run: ./gradlew assembleRelease || gradle assembleRelease
      
    - name: Upload APK Artifact
      uses: actions/upload-artifact@v3
      with:
        name: module-apk
        path: app/build/outputs/apk/release/*.apk
EOF

# ==========================================
# 第四步：提交代码并推送
# ==========================================
echo ">>> 正在初始化本地仓库..."
# 防止重复初始化报错
rm -rf .git > /dev/null 2>&1
git init

# 创建 .gitignore 避免上传无用文件
echo "build/" > .gitignore
echo ".gradle/" >> .gitignore
echo "local.properties" >> .gitignore

echo ">>> 正在添加文件..."
git add .
git commit -m "项目初始化: 添加自动打包配置"

echo ">>> 正在关联远程仓库..."
git branch -M main
git remote add origin "https://github.com/${GITHUB_USER}/${REPO_NAME}.git"

echo ">>> 正在推送到 GitHub (使用 Token 认证)..."
git push -u origin main

# ==========================================
# 结束提示
# ==========================================
echo ""
echo "✅ 推送完成！"
echo "👉 请访问浏览器查看打包进度："
echo "   https://github.com/${GITHUB_USER}/${REPO_NAME}/actions"
echo "   打包成功后，在 Actions 页面即可下载 APK。"
