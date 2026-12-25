# Zhi Yu Xue

The site is [zhangjingliang.com](https://zhangjingliang.com).

The first page is a list of knowledge bases. Public notes can be read, searched, and commented on without an account. The focus page shows my own study time. Writing, folders, comments, and the site mailbox are behind the login. Deleted notes wait in the recycle bin.

While reading, demo mode can mark the page with a loupe and a pen. Renaming a note does not break the old link, because the address is a short ID.

The phone app is a separate repository: [NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android). This repository is [NEU-zhiyuxue/zhiyuxue-blog](https://github.com/NEU-zhiyuxue/zhiyuxue-blog).

[中文](./README.md)

## Run it locally

I work on Windows. The server needs JDK 21 and Maven. Frontend changes also need Node.js.

```powershell
cd server
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

Then open `http://127.0.0.1:8090/`.

To edit pages only:

```powershell
cd web
npm install
npm run dev
```

That page is `http://127.0.0.1:5178/`, and API calls go to 8090.

Default account values are in `deploy/.env.example`. Change the password and `BLOG_JWT_SECRET` before deploying. Do not commit a real `.env`.

The server is in `server/`, the pages are in `web/`, and the pack script is in `deploy/`. On Windows, `powershell -File deploy\pack.ps1` writes the result to `deploy\dist\`.

## License

[MIT](./LICENSE)
