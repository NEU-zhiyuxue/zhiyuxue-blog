# 志于学

志于学是一个知识库博客。线上站点：<https://zhangjingliang.com>

[English](./README.en.md)

Android 客户端不在本仓库，见 [NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android)。

## 界面

以下截图来自线上站点。

### 首页

![首页](./docs/images/home.png)

### 知识库

![知识库目录](./docs/images/knowledge-base.png)

### 文档

![文档阅读](./docs/images/document.png)

### 搜索

![搜索](./docs/images/search.png)

### 专注统计

![专注统计](./docs/images/focus.png)

### 登录后的文档

![登录后的文档](./docs/images/author-article.png)

### 后台阅读

![后台阅读](./docs/images/author-preview.png)

### 文档编辑

![文档编辑](./docs/images/author-editor.png)

### 后台目录

![后台目录](./docs/images/author-docs.png)

### 写邮件

![写邮件](./docs/images/author-mail.png)

### 评论审核

![评论审核](./docs/images/author-comments.png)

## 演示

中文介绍视频按线上页面浏览录制：[docs/zhiyuxue-intro.mp4](./docs/zhiyuxue-intro.mp4)

## 功能

- 按知识库组织文章，公开文档可直接阅读
- 支持按标题和正文搜索，访客可以评论
- 文章地址使用短 ID，修改标题不会改变原链接
- 专注页公开展示学习时长统计
- 登录后可在后台管理知识库、文档、评论、邮件和回收站

## 环境

- JDK 21
- Maven
- Node.js（仅修改前端时需要）

开发环境为 Windows。服务端默认端口 `8090`。

## 本地运行

```powershell
cd server
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

启动后访问 <http://127.0.0.1:8090/>。

前端开发：

```powershell
cd web
npm install
npm run dev
```

开发服务器地址为 <http://127.0.0.1:5178/>，接口代理到 `8090`。

默认配置见 `deploy/.env.example`。部署前请修改管理员密码和 `BLOG_JWT_SECRET`，不要提交真实的 `.env`。

## 目录

```text
server/    服务端，同时提供打包后的前端页面
web/       前台与后台页面
deploy/    打包与部署脚本
docs/      README 截图
```

Windows 下可执行 `powershell -File deploy\pack.ps1`，产物在 `deploy\dist\`。

## 许可证

[MIT](./LICENSE)
