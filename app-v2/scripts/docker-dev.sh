#!/bin/bash

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Functions
print_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if .env exists
if [ ! -f .env ]; then
    print_warning ".env file not found. Creating from .env.example..."
    cp .env.example .env
    print_info ".env file created. Please review and update if needed."
fi

case "$1" in
    start)
        print_info "Starting development environment..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml up -d
        print_info "Waiting for services to be healthy..."
        sleep 10
        print_info "Application: http://localhost:8080"
        print_info "PHPMyAdmin: http://localhost:8081"
        print_info "Debug port: 5005"
        ;;
    stop)
        print_info "Stopping development environment..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml down
        ;;
    restart)
        print_info "Restarting development environment..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml restart
        ;;
    logs)
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml logs -f "${2:-app}"
        ;;
    clean)
        print_warning "This will remove all containers and volumes. Are you sure? (y/N)"
        read -r response
        if [[ "$response" =~ ^([yY][eE][sS]|[yY])$ ]]; then
            print_info "Cleaning up..."
            docker-compose -f docker-compose.yml -f docker-compose.dev.yml down -v
            docker system prune -f
            print_info "Cleanup complete."
        fi
        ;;
    build)
        print_info "Building Docker images..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml build
        ;;
    shell)
        print_info "Opening shell in ${2:-app} container..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml exec "${2:-app}" sh
        ;;
    mysql)
        print_info "Opening MySQL shell..."
        docker-compose -f docker-compose.yml -f docker-compose.dev.yml exec mysql mysql -u${MYSQL_USER:-hospital_user} -p${MYSQL_PASSWORD:-hospital_pass} ${MYSQL_DATABASE:-hospital_v2_db}
        ;;
    *)
        echo "Usage: $0 {start|stop|restart|logs|clean|build|shell|mysql}"
        echo ""
        echo "Commands:"
        echo "  start    - Start all services"
        echo "  stop     - Stop all services"
        echo "  restart  - Restart all services"
        echo "  logs     - View logs (optional: specify service name)"
        echo "  clean    - Remove all containers and volumes"
        echo "  build    - Rebuild Docker images"
        echo "  shell    - Open shell in container (optional: specify service name)"
        echo "  mysql    - Open MySQL command line"
        exit 1
        ;;
esac
