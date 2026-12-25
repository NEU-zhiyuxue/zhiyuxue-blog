# Zhi Yu Xue

Zhi Yu Xue is a knowledge-base blog. Live site: <https://zhangjingliang.com>

[中文](./README.md)

The Android client is maintained separately at [NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android).

## Screenshots

The screenshots below are taken from the live site.

### Home

![Home](./docs/images/home.png)

### Knowledge base

![Knowledge base](./docs/images/knowledge-base.png)

### Document

![Document](./docs/images/document.png)

### Search

![Search](./docs/images/search.png)

### Focus stats

![Focus stats](./docs/images/focus.png)

### Signed-in document

![Signed-in document](./docs/images/author-article.png)

### Admin reading view

![Admin reading view](./docs/images/author-preview.png)

### Document editor

![Document editor](./docs/images/author-editor.png)

### Admin document list

![Admin document list](./docs/images/author-docs.png)

### Compose mail

![Compose mail](./docs/images/author-mail.png)

### Comment moderation

![Comment moderation](./docs/images/author-comments.png)

## Demo

The Chinese introduction video is a walkthrough of the live pages: [docs/zhiyuxue-intro.mp4](./docs/zhiyuxue-intro.mp4)

## Features

- Articles are organized by knowledge base and can be read without an account
- Search covers titles and body text; visitors can leave comments
- Document URLs use short IDs, so renaming a note does not break the link
- The focus page publishes study-time statistics
- After login, the admin area manages knowledge bases, documents, comments, mail, and the recycle bin

## Requirements

- JDK 21
- Maven
- Node.js, only when changing the frontend

The project is developed on Windows. The server listens on port `8090` by default.

## Run locally

```powershell
cd server
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

Then open <http://127.0.0.1:8090/>.

Frontend development:

```powershell
cd web
npm install
npm run dev
```

The dev server is <http://127.0.0.1:5178/> and proxies API requests to `8090`.

Default settings are in `deploy/.env.example`. Change the admin password and `BLOG_JWT_SECRET` before deployment, and do not commit a real `.env` file.

## Layout

```text
server/    Server, also serving the built frontend
web/       Public site and admin pages
deploy/    Pack and deploy scripts
docs/      README screenshots
```

On Windows, `powershell -File deploy\pack.ps1` writes the output to `deploy\dist\`.

## License

[MIT](./LICENSE)
