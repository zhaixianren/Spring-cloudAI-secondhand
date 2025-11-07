# 校园二手交易平台 - 后端

## 启动步骤

### 1. 确保数据库已创建
- 数据库名：`secondhand_db`
- 用户名：`root`
- 密码：`20040612ccAA`
- 执行项目根目录下的 SQL 脚本创建表结构

### 2. 编译项目
```bash
mvn clean package -DskipTests
```

### 3. 运行项目
```bash
java -jar target/secondhand-backend-0.0.1-SNAPSHOT.jar
```

或者使用 Maven 直接运行：
```bash
mvn spring-boot:run
```

### 4. 验证启动
访问 `http://localhost:8080`，应该能看到 Spring Boot 的默认响应或错误页面（说明服务已启动）

## API 接口

- 认证：`/api/auth/*`
- 商品：`/api/goods/*`
- 用户：`/api/user/*`
- 管理：`/api/admin/*`
- 信用：`/api/credit/*`
- 推荐：`/api/recommend/*`

## 常见问题

### 启动失败：collectMapper Bean 定义错误
已通过 `DatabaseInitializationConfig` 配置类解决，如果仍有问题，请检查：
1. MyBatis-Plus 版本是否为 3.5.7
2. Spring Boot 版本是否为 3.3.4
3. 数据库连接是否正常

