# JDK 8 → JDK 17 升级兼容性评估报告

## 📋 评估概述

| 项目 | 当前值 | 目标值 |
|------|--------|--------|
| **JDK版本** | 1.8.0_331 | 17 或 21 |
| **项目版本** | 2.4.1-jdk8-SNAPSHOT | 需切换到 master-jdk17 分支 |
| **Spring Boot** | 2.7.18 | 需升级到 3.2.x |
| **AI模块** | Spring AI 1.0.0-M6 | 需要 JDK 17+ |

---

## ⚠️ 关键发现

### 重要结论

**当前的 `yudao-module-ai` 模块是为 JDK 17 设计的，无法在 JDK 8 环境下运行！**

原因：
- Spring AI 1.0.0-M6 需要 Spring Boot 3.x
- Spring Boot 3.x 需要 JDK 17+

### 升级方案选择

| 方案 | 描述 | 工作量 | 风险 |
|------|------|--------|------|
| **方案A** | 整体升级到 JDK 17 + Spring Boot 3.x | 高 | 中 |
| **方案B** | 保持 JDK 8，使用 LangChain4J 替代 Spring AI | 中 | 低 |
| **方案C** | 保持 JDK 8，直接调用 LLM API（无框架） | 低 | 低 |

---

## 📈 代码影响统计

### javax 包使用统计

| 包类型 | 使用次数 | 需变更为 |
|--------|----------|----------|
| `javax.annotation.Resource` | 659 | `jakarta.annotation.Resource` |
| `javax.validation.Valid` | 411 | `jakarta.validation.Valid` |
| `javax.validation.constraints.NotNull` | 393 | `jakarta.validation.constraints.NotNull` |
| `javax.validation.constraints.NotEmpty` | 208 | `jakarta.validation.constraints.NotEmpty` |
| `javax.servlet.http.HttpServletResponse` | 85 | `jakarta.servlet.http.HttpServletResponse` |
| `javax.annotation.security.PermitAll` | 50 | `jakarta.annotation.security.PermitAll` |
| `javax.servlet.http.HttpServletRequest` | 35 | `jakarta.servlet.http.HttpServletRequest` |
| 其他 javax 导入 | ~100+ | 需逐一检查 |

**总计**: 约 **1388 个 Java 文件** 包含 `javax.*` 导入需要修改

### Spring Security 配置

- `YudaoWebSecurityConfigurerAdapter` - 需重构为 `SecurityFilterChain` Bean 方式

---

## 📊 详细兼容性分析

### 1. 核心框架依赖

| 依赖 | 当前版本 | JDK 17兼容 | 需升级版本 | 说明 |
|------|----------|------------|------------|------|
| Spring Boot | 2.7.18 | ⚠️ 部分 | 3.2.x | 需要升级 |
| Spring Framework | 5.3.39 | ✅ 是 | 6.x | 随Boot升级 |
| Spring Security | 5.8.14 | ✅ 是 | 6.x | 随Boot升级 |
| MyBatis Plus | 3.5.9 | ✅ 是 | - | 兼容 |
| Druid | 1.2.24 | ✅ 是 | - | 兼容 |
| Flowable | 6.8.0 | ✅ 是 | - | 兼容 |

### 2. 已知JDK8限制的依赖

```xml
<!-- pom.xml 中明确标注的JDK8限制 -->

<!-- 1. Velocity -->
<velocity.version>2.4</velocity.version> 
<!-- 注释: JDK8 不能从 2.4 升级到 2.4.1，会报包不存在！ -->
<!-- JDK17: 可升级到 2.4.1+ -->

<!-- 2. Tika -->
<tika-core.version>2.9.3</tika-core.version>
<!-- 注释: JDK8 不能从 2.9.3 升级到 3.X -->
<!-- JDK17: 可升级到 3.x -->

<!-- 3. Logback -->
<logback.version>1.2.13</logback.version>
<!-- 注释: 无法使用 1.3.X 版本，启动会报错 -->
<!-- JDK17: 可升级到 1.4.x (配合 Spring Boot 3.x) -->
```

### 3. AI模块依赖（需JDK 17）

```xml
<!-- Spring AI 依赖 - 必须 JDK 17+ -->
<spring-ai.version>1.0.0-M6</spring-ai.version>

<!-- 包含的AI服务 -->
- spring-ai-openai-spring-boot-starter
- spring-ai-azure-openai-spring-boot-starter
- spring-ai-ollama-spring-boot-starter
- spring-ai-alibaba-starter (通义千问)
- spring-ai-qianfan-spring-boot-starter (文心一言)
- spring-ai-zhipuai-spring-boot-starter (智谱GLM)

<!-- 向量数据库支持 -->
- spring-ai-qdrant-store
- spring-ai-redis-store
- spring-ai-milvus-store
```

---

## 🔄 方案A：升级到 JDK 17（推荐）

### 升级步骤

#### Step 1: 获取 JDK 17 分支代码
```bash
# 方式1：从官方获取 master-jdk17 分支的更新
cd /Users/yunlongyao/Downloads/BiodiveristySystem
git remote add upstream https://gitee.com/zhijiantianya/ruoyi-vue-pro.git
git fetch upstream master-jdk17
git checkout -b jdk17-upgrade
git merge upstream/master-jdk17 --allow-unrelated-histories

# 方式2：或者参考官方文档手动升级关键依赖
```

#### Step 2: 安装 JDK 17
```bash
# macOS (Homebrew)
brew install openjdk@17
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# 或使用 SDKMAN
curl -s "https://get.sdkman.io" | bash
sdk install java 17.0.9-tem
sdk use java 17.0.9-tem
```

#### Step 3: 更新项目配置

**pom.xml (根目录)**
```xml
<properties>
    <revision>2.4.1-jdk17-SNAPSHOT</revision>
    <java.version>17</java.version>
    <maven.compiler.source>17</maven.compiler.source>
    <maven.compiler.target>17</maven.compiler.target>
    <spring.boot.version>3.2.x</spring.boot.version>
</properties>
```

#### Step 4: 主要代码变更

| 变更项 | JDK 8 | JDK 17 |
|--------|-------|--------|
| javax.* 包 | javax.servlet.* | jakarta.servlet.* |
| 注解 | javax.annotation.* | jakarta.annotation.* |
| 验证 | javax.validation.* | jakarta.validation.* |
| Spring Security | extends WebSecurityConfigurerAdapter | SecurityFilterChain Bean |

**示例代码变更**
```java
// JDK 8 (javax)
import javax.servlet.http.HttpServletRequest;
import javax.validation.constraints.NotNull;

// JDK 17 (jakarta)
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotNull;
```

#### Step 5: 编译测试
```bash
# 设置 JDK 17
export JAVA_HOME=$(/usr/libexec/java_home -v 17)

# 清理并编译
mvn clean compile -DskipTests

# 检查错误
mvn clean package -DskipTests
```

### 预期工作量

| 任务 | 估时 |
|------|------|
| 环境准备 (JDK 17安装) | 0.5天 |
| 核心框架升级 (Spring Boot 3.x) | 2-3天 |
| javax → jakarta 迁移 | 1-2天 |
| 依赖冲突解决 | 1-2天 |
| 单元测试修复 | 1-2天 |
| 集成测试 | 1-2天 |
| **总计** | **7-12天** |

### 风险点

1. **Spring Security 配置变更** - 需重写安全配置
2. **第三方库兼容性** - 部分库可能需要升级
3. **自定义代码兼容性** - 需要检查反射、动态代理等使用

---

## 🔄 方案B：保持 JDK 8，使用 LangChain4J

### 技术选型

[LangChain4J](https://github.com/langchain4j/langchain4j) - 支持 JDK 8 的 LLM 框架

```xml
<!-- LangChain4J 依赖 (支持 JDK 8) -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j</artifactId>
    <version>0.35.0</version>
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId>
    <version>0.35.0</version>
</dependency>
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-embeddings</artifactId>
    <version>0.35.0</version>
</dependency>
```

### 支持的功能

| 功能 | LangChain4J 支持 |
|------|------------------|
| ChatGPT/OpenAI | ✅ 是 |
| 通义千问 | ✅ 是 (通过 OpenAI 兼容接口) |
| DeepSeek | ✅ 是 (通过 OpenAI 兼容接口) |
| 向量存储 | ✅ 是 (Milvus, Qdrant, Redis) |
| RAG | ✅ 是 |
| 文档加载 | ✅ 是 |

### 工作量

| 任务 | 估时 |
|------|------|
| LangChain4J 集成 | 2-3天 |
| 业务模块开发 | 5-7天 |
| 测试 | 2-3天 |
| **总计** | **9-13天** |

---

## 🔄 方案C：直接调用 LLM API（轻量方案）

### 实现方式

直接使用 HTTP 客户端调用 LLM API，无需额外框架：

```java
// 使用 OkHttp 或 RestTemplate 调用 DeepSeek API
public class DeepSeekClient {
    private static final String API_URL = "https://api.deepseek.com/chat/completions";
    
    public String chat(String message) {
        // 构建请求
        JSONObject request = new JSONObject();
        request.put("model", "deepseek-chat");
        request.put("messages", Arrays.asList(
            new JSONObject().fluentPut("role", "user").fluentPut("content", message)
        ));
        
        // 发送请求
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        ResponseEntity<String> response = restTemplate.exchange(
            API_URL, HttpMethod.POST, 
            new HttpEntity<>(request.toJSONString(), headers), 
            String.class
        );
        
        return parseResponse(response.getBody());
    }
}
```

### 工作量

| 任务 | 估时 |
|------|------|
| API 封装 | 1-2天 |
| 向量数据库集成 | 2-3天 |
| 业务模块开发 | 5-7天 |
| **总计** | **8-12天** |

---

## ✅ 推荐方案

### 短期（快速启动AI功能）

**推荐方案C：直接调用 LLM API**
- 最小改动，快速上线
- 可与现有 JDK 8 环境完全兼容
- 后续可平滑迁移到方案A或B

### 长期（完整AI能力）

**推荐方案A：升级到 JDK 17**
- 可使用完整的 `yudao-module-ai` 功能
- 获得框架级别的向量数据库、RAG、工作流支持
- 跟随项目主线版本，便于后续升级

---

## 🚀 下一步行动

### 如果选择方案A（JDK 17升级）

```bash
# 1. 检查系统是否有 JDK 17
/usr/libexec/java_home -V

# 2. 如果没有，安装 JDK 17
brew install openjdk@17

# 3. 创建升级分支
git checkout -b jdk17-upgrade

# 4. 尝试用 JDK 17 编译当前代码（预览问题）
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
mvn clean compile -DskipTests 2>&1 | head -100
```

### 如果选择方案B/C（保持 JDK 8）

创建新的 AI 模块 `yudao-module-bioai`，不依赖 Spring AI：

```bash
# 创建模块目录结构
mkdir -p yudao-module-bioai/yudao-module-bioai-api/src/main/java
mkdir -p yudao-module-bioai/yudao-module-bioai-biz/src/main/java
```

---

## 📝 兼容性检查清单

### JDK 17 编译前检查

- [ ] 检查所有 `javax.*` 导入（需改为 `jakarta.*`）
- [ ] 检查 Spring Security 配置（`WebSecurityConfigurerAdapter` 已弃用）
- [ ] 检查反射API使用（JDK 17 强封装模块）
- [ ] 检查第三方 JAR 兼容性
- [ ] 检查 Maven 插件版本

### 运行时检查

- [ ] 应用启动无错误
- [ ] 登录功能正常
- [ ] 数据库连接正常
- [ ] Redis 连接正常
- [ ] 所有现有 API 正常工作

---

*报告生成时间: 2024-12-10*
*当前JDK版本: 1.8.0_331*
