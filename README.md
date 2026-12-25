# 志于学

线上站点在 [zhangjingliang.com](https://zhangjingliang.com)。

这是我自己在用的知识库博客。外面的人可以翻公开文章、搜内容、留评论；登录之后才进后台写稿、改目录、看评论和邮件。文章地址用的是随机短 ID，改标题不会把链接改掉。

Android 客户端不放在这个仓库里，单独在 [NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android)。这个仓库自己的地址是 [NEU-zhiyuxue/zhiyuxue-blog](https://github.com/NEU-zhiyuxue/zhiyuxue-blog)。

## 怎么跑

我这边是在 Windows 上开发的，需要 JDK 21、Maven，前端再加 Node.js。

后端：

```powershell
cd server
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

起来之后打开 `http://127.0.0.1:8090/`。

前端如果要边改边看：

```powershell
cd web
npm install
npm run dev
```

开发页在 `http://127.0.0.1:5178/`，接口会转到 8090。

本地账号写在 `deploy/.env.example`。真要部署，先改密码和 `BLOG_JWT_SECRET`，真实的 `.env` 不要提交。

## 目录

- `server/`：接口，也负责把打包后的页面一起端出去
- `web/`：前台和后台页面
- `deploy/`：打包脚本。Windows 下可以跑 `powershell -File deploy\pack.ps1`，结果在 `deploy\dist\`

## 协议

[MIT](./LICENSE)
