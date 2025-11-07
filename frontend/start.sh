#!/bin/bash

echo "正在启动前端开发服务器..."
echo

if [ ! -d "node_modules" ]; then
    echo "正在安装依赖..."
    npm install
    echo
fi

echo "启动 Vite 开发服务器..."
echo "前端地址: http://localhost:3000"
echo "请确保后端已启动在 http://localhost:8080"
echo
npm run dev

