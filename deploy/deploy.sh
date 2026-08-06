# ==================== 一键部署脚本 ====================
# 在服务器上以 root 执行: bash deploy.sh
# 确保已安装: java 17, maven, nginx, mysql, redis

set -e

APP_NAME="work-order"
APP_DIR="/opt/${APP_NAME}"
WWW_DIR="/var/www/${APP_NAME}"
UPLOAD_DIR="/data/${APP_NAME}/upload"
GIT_REPO="你的git仓库地址"   # 如果有的话

echo "======================================"
echo "  企协 OfficeHub 一键部署脚本"
echo "======================================"

# 1. 创建目录
echo "[1/7] 创建目录..."
mkdir -p ${APP_DIR} ${WWW_DIR} ${UPLOAD_DIR}

# 2. 构建后端（如果有源码）
echo "[2/7] 构建后端..."
cd /path/to/work-order-1   # 修改为你的后端源码路径
mvnw clean package -DskipTests -Pprod
cp target/*.jar ${APP_DIR}/app.jar

# 3. 构建前端
echo "[3/7] 构建前端..."
cd /path/to/work-order     # 修改为你的前端源码路径
npm install && npm run build
cp -r dist/* ${WWW_DIR}/

# 4. 复制配置文件
echo "[4/7] 配置 Nginx..."
cp deploy/nginx.conf /etc/nginx/conf.d/work-order.conf
nginx -t && nginx -s reload

# 5. 配置 systemd
echo "[5/7] 配置服务..."
cp deploy/work-order.service /etc/systemd/system/
systemctl daemon-reload
systemctl enable work-order

# 6. 初始化数据库
echo "[6/7] 检查数据库..."
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS work_order_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" || true

# 7. 启动服务
echo "[7/7] 启动服务..."
systemctl restart work-order

echo ""
echo "======================================"
echo "  部署完成！"
echo "  访问地址: http://你的服务器IP"
echo "  API地址:  http://你的服务器IP/api"
echo ""
echo "  常用命令:"
echo "  查看日志: journalctl -u work-order -f"
echo "  重启服务: systemctl restart work-order"
echo "  停止服务: systemctl stop work-order"
echo "======================================"
