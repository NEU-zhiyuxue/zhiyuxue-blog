# Zhi Yu Xue

The live site is [zhangjingliang.com](https://zhangjingliang.com).

This is the knowledge-base blog I use myself. Visitors can read public notes, search, and leave comments. Writing, folders, mail, and moderation stay behind the login. Article URLs use short random IDs, so renaming a note does not break the link.

The Android client is not in this repository. It lives at [NEU-zhiyuxue/zhiyuxue-android](https://github.com/NEU-zhiyuxue/zhiyuxue-android). This repository is [NEU-zhiyuxue/zhiyuxue-blog](https://github.com/NEU-zhiyuxue/zhiyuxue-blog).

English | [中文](./README.md)

## Run it

I develop this on Windows with JDK 21 and Maven. The frontend also needs Node.js.

```powershell
cd server
mvn -DskipTests package
java -jar target\tech-blog-server-1.0.0.jar
```

Then open `http://127.0.0.1:8090/`.

For frontend hot reload:

```powershell
cd web
npm install
npm run dev
```

That page is `http://127.0.0.1:5178/` and proxies API calls to 8090.

Local defaults are in `deploy/.env.example`. Change the password and `BLOG_JWT_SECRET` before putting this on a server, and do not commit a real `.env`.

## License

[MIT](./LICENSE)
