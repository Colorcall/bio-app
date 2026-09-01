#!/bin/bash
# Bio AI Service 启动脚本

set -e

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

# 脚本目录
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"

# 默认配置
ENV_FILE="${SCRIPT_DIR}/.env.prod"
COMPOSE_FILE="${SCRIPT_DIR}/docker-compose.prod.yml"
SERVICE_NAME="bio-ai-service"

# 帮助信息
show_help() {
    echo "Usage: $0 [command] [options]"
    echo ""
    echo "Commands:"
    echo "  start       启动服务"
    echo "  stop        停止服务"
    echo "  restart     重启服务"
    echo "  status      查看服务状态"
    echo "  logs        查看日志"
    echo "  build       构建镜像"
    echo "  dev         开发模式启动"
    echo "  test        运行测试"
    echo "  health      检查健康状态"
    echo ""
    echo "Options:"
    echo "  -e, --env FILE    指定环境变量文件"
    echo "  -h, --help        显示帮助信息"
}

# 检查依赖
check_deps() {
    if ! command -v docker &> /dev/null; then
        echo -e "${RED}错误: 未安装 Docker${NC}"
        exit 1
    fi
    
    if ! command -v docker-compose &> /dev/null && ! docker compose version &> /dev/null; then
        echo -e "${RED}错误: 未安装 Docker Compose${NC}"
        exit 1
    fi
}

# Docker Compose 命令
docker_compose() {
    if docker compose version &> /dev/null; then
        docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" "$@"
    else
        docker-compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" "$@"
    fi
}

# 启动服务
start_service() {
    echo -e "${GREEN}启动 Bio AI Service...${NC}"
    
    if [ ! -f "$ENV_FILE" ]; then
        echo -e "${YELLOW}警告: 未找到 $ENV_FILE，使用默认配置${NC}"
        echo -e "${YELLOW}请复制 .env.prod.template 为 .env.prod 并配置${NC}"
    fi
    
    docker_compose up -d
    
    echo -e "${GREEN}服务已启动${NC}"
    echo -e "健康检查: curl http://localhost:8000/ai-api/v1/health"
}

# 停止服务
stop_service() {
    echo -e "${YELLOW}停止 Bio AI Service...${NC}"
    docker_compose down
    echo -e "${GREEN}服务已停止${NC}"
}

# 重启服务
restart_service() {
    echo -e "${YELLOW}重启 Bio AI Service...${NC}"
    docker_compose restart
    echo -e "${GREEN}服务已重启${NC}"
}

# 查看状态
show_status() {
    echo -e "${GREEN}服务状态:${NC}"
    docker_compose ps
}

# 查看日志
show_logs() {
    docker_compose logs -f --tail=100 "$@"
}

# 构建镜像
build_image() {
    echo -e "${GREEN}构建 Docker 镜像...${NC}"
    docker_compose build --no-cache
    echo -e "${GREEN}构建完成${NC}"
}

# 开发模式
dev_mode() {
    echo -e "${GREEN}启动开发模式...${NC}"
    cd "$PROJECT_DIR"
    
    # 检查虚拟环境
    if [ ! -d "venv" ]; then
        echo -e "${YELLOW}创建虚拟环境...${NC}"
        python3 -m venv venv
    fi
    
    # 激活虚拟环境
    source venv/bin/activate
    
    # 安装依赖
    pip install -r requirements.txt -q
    
    # 启动服务
    echo -e "${GREEN}启动开发服务器...${NC}"
    uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
}

# 运行测试
run_tests() {
    echo -e "${GREEN}运行测试...${NC}"
    cd "$PROJECT_DIR"
    
    if [ -d "venv" ]; then
        source venv/bin/activate
    fi
    
    python -m pytest tests/ -v "$@"
}

# 健康检查
health_check() {
    echo -e "${GREEN}检查服务健康状态...${NC}"
    
    response=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8000/ai-api/v1/health 2>/dev/null || echo "000")
    
    if [ "$response" = "200" ]; then
        echo -e "${GREEN}✓ 服务运行正常${NC}"
        curl -s http://localhost:8000/ai-api/v1/health | python3 -m json.tool 2>/dev/null || true
    else
        echo -e "${RED}✗ 服务不可用 (HTTP $response)${NC}"
        exit 1
    fi
}

# 解析参数
while [[ $# -gt 0 ]]; do
    case $1 in
        -e|--env)
            ENV_FILE="$2"
            shift 2
            ;;
        -h|--help)
            show_help
            exit 0
            ;;
        start)
            check_deps
            start_service
            exit 0
            ;;
        stop)
            check_deps
            stop_service
            exit 0
            ;;
        restart)
            check_deps
            restart_service
            exit 0
            ;;
        status)
            check_deps
            show_status
            exit 0
            ;;
        logs)
            check_deps
            shift
            show_logs "$@"
            exit 0
            ;;
        build)
            check_deps
            build_image
            exit 0
            ;;
        dev)
            dev_mode
            exit 0
            ;;
        test)
            shift
            run_tests "$@"
            exit 0
            ;;
        health)
            health_check
            exit 0
            ;;
        *)
            echo -e "${RED}未知命令: $1${NC}"
            show_help
            exit 1
            ;;
    esac
done

# 无参数时显示帮助
show_help
