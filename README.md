# 志于学

网页在 [zhangjingliang.com](https://zhangjingliang.com)。

打开先看到知识库。公开的文章不用登录就能读，也能搜、能评论。专注那一页放的是我自己的学习时长。写稿、改目录、回评论、收站点邮件，都要进后台；删掉的文章先在回收站。

读文章时可以开演示，用放大镜和彩笔在页面上画。标题改了也不要紧，文章地址是短 ID，旧链接还能打开。

手机客户端不在这个仓库，在 [NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android)。网页这边的仓库是 [NEU-zhiyuxue/zhiyuxue-blog](https://github.com/NEU-zhiyuxue/zhiyuxue-blog)。

[English](./README.en.md)

## 本地怎么跑

我是在 Windows 上做的。后端要 JDK 21 和 Maven，改前端再装 Node.js。

```powershell
cd server
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

起来以后打开 `http://127.0.0.1:8090/`。

只改页面的话：

```powershell
cd web
npm install
npm run dev
```

开发页在 `http://127.0.0.1:5178/`，接口转到 8090。

账号默认值在 `deploy/.env.example`。自己部署之前，把密码和 `BLOG_JWT_SECRET` 换掉。真的 `.env` 不要提交。

后端在 `server/`，页面在 `web/`，打包脚本在 `deploy/`。Windows 下可以跑 `powershell -File deploy\pack.ps1`，结果在 `deploy\dist\`。

## 协议

[MIT](./LICENSE)
