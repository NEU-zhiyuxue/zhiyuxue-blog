# 个人技术博客 tech-blog

语雀风格知识库博客：游客浏览 + 作者后台。医疗蓝白配色。文章 URL 使用随机短 ID（非标题转拼音）。

Android 客户端在单独仓库：[NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android)。

## 结构

- `server/` — Spring Boot 3.3 / Java 21 / WebFlux / R2DBC
- `web/` — Vue 3 + Vite + TipTap
- `deploy/` — 打包脚本

## 本地开发

### 后端

```powershell
cd tech-blog\server
# 需 JDK 21 + Maven
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

- 地址：`http://127.0.0.1:8090/`
- 本地默认账号见 `deploy/.env.example`（`BLOG_ADMIN_USER` / `BLOG_ADMIN_PASSWORD`）。**上线前务必改密码与 `BLOG_JWT_SECRET`，勿提交真实 `.env`。**

### 前端热更新

```powershell
cd tech-blog\web
npm install
npm run dev
```

Vite：`http://127.0.0.1:5178/`（代理 `/api`、`/uploads` 到 8090）

## URL 约定

- 公开：`/{kbSlug}`、`/{kbSlug}/{docSlug}`
- 专享分享：`/s/{token}`

短 ID 由服务端生成，创建后不随标题变更。

## 打包

```powershell
powershell -File deploy\pack.ps1
```

产物在 `deploy\dist\`。

## 功能

- 游客：首页、知识库页、文章阅读（侧栏目录 + 大纲）、搜索、评论提交
- 作者：登录、知识库/文档 CRUD、TipTap 编辑、发布/草稿、图片上传、标签、评论审核、回收站
- 读缓存：Caffeine（首页 / 知识库 / 文档）
