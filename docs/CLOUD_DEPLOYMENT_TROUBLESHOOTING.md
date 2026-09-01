# 云平台部署故障排查指南

## 问题：404 错误 - `/admin-api/bio/statistics/media-overview`

### 症状
部署到云平台后，前端访问 `/admin-api/bio/statistics/media-overview` 等 bio 模块接口时返回 404 错误。

### 根本原因
Bio 模块的 Controller 未被正确加载到云服务器的 Spring Boot 应用中。

### 解决方案

#### 1. 验证本地构建包含 bio 模块

检查 `yudao-server/pom.xml` 确保包含 bio 模块依赖：

```xml
<!-- BIO 生物多样性模块 -->
<dependency>
    <groupId>cn.iocoder.boot</groupId>
    <artifactId>yudao-module-bio-biz</artifactId>
    <version>${revision}</version>
</dependency>
```

#### 2. 重新构建后端 JAR 包

在项目根目录执行：

```bash
# 清理旧的构建文件
mvn clean

# 重新编译打包（跳过测试以加快速度）
mvn package -DskipTests

# 或者使用 install 确保所有模块都被安装到本地仓库
mvn clean install -DskipTests
```

#### 3. 验证 JAR 包包含 bio 模块

检查生成的 JAR 包是否包含 bio 模块的类：

```bash
# 查看 JAR 包内容
jar -tf yudao-server/target/yudao-server.jar | grep "bio/controller"

# 应该能看到类似以下输出：
# BOOT-INF/classes/cn/iocoder/yudao/module/bio/controller/admin/species/BioStatisticsController.class
```

#### 4. 检查 Spring Boot 组件扫描配置

确保 `YudaoServerApplication.java` 的组件扫描包含 bio 模块：

```java
@SpringBootApplication(scanBasePackages = {"cn.iocoder.yudao"})
```

或者在 `application.yaml` 中检查：

```yaml
spring:
  application:
    name: ruoyi-vue-pro
```

#### 5. 上传新的 JAR 包到云服务器

```bash
# 使用 scp 上传到云服务器
scp yudao-server/target/yudao-server.jar user@59.110.221.78:/path/to/deploy/

# 或使用其他部署方式（Docker、Jenkins 等）
```

#### 6. 重启云服务器上的应用

```bash
# 停止旧进程
kill -9 $(lsof -ti:48080)

# 启动新应用
nohup java -jar yudao-server.jar --spring.profiles.active=prod > app.log 2>&1 &

# 或使用 systemd 服务重启
systemctl restart yudao-server
```

#### 7. 验证接口可用性

```bash
# 测试 bio 统计接口
curl -X GET "http://59.110.221.78/admin-api/bio/statistics/media-overview" \
  -H "tenant-id: 1" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 应该返回 JSON 数据而不是 404
```

### 快速检查清单

- [ ] `yudao-server/pom.xml` 包含 `yudao-module-bio-biz` 依赖
- [ ] 执行 `mvn clean package -DskipTests` 重新构建
- [ ] 验证 JAR 包包含 bio 模块类文件
- [ ] 上传新 JAR 包到云服务器
- [ ] 重启云服务器应用
- [ ] 测试接口返回正常

### 其他可能的问题

#### 问题 A：数据库连接失败
如果接口返回 500 而不是 404，可能是数据库连接问题。

**解决方案**：
```bash
# 检查云服务器的 application-prod.yaml 数据库配置
# 确保数据库 host、port、用户名、密码正确
```

#### 问题 B：缺少数据库表
如果接口返回数据库表不存在的错误。

**解决方案**：
```bash
# 在云服务器的 MySQL 中执行建表脚本
mysql -h localhost -u root -p < sql/bio/01_core_schema/01_bio_database_schema.sql
mysql -h localhost -u root -p < sql/bio/03_sample_data/01_plant_sample_data.sql
```

#### 问题 C：权限配置问题
如果返回 403 Forbidden。

**解决方案**：
检查 `BioStatisticsController` 的注解，确保使用了 `@PermitAll`：

```java
@GetMapping("/media-overview")
@Operation(summary = "获取媒体统计概览")
@PermitAll  // 允许所有人访问
public CommonResult<BioMediaStatisticsOverviewRespVO> getMediaOverview() {
    return success(bioStatisticsService.getMediaOverview());
}
```

### 日志排查

查看云服务器应用日志：

```bash
# 查看启动日志，确认 bio 模块被加载
tail -f app.log | grep "bio"

# 应该能看到类似：
# Mapped "{[/bio/statistics/media-overview],methods=[GET]}"
```

### 联系信息

如果问题仍未解决，请检查：
1. 云服务器的 Java 版本是否与本地一致
2. 云服务器的内存是否足够
3. 防火墙是否阻止了相关端口
4. Nginx 反向代理配置是否正确
