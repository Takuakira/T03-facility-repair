// Optional loopback server for development without Docker. No request logging.
import http from "node:http";
import { readFile } from "node:fs/promises";

const types = { html: "text/html", js: "text/javascript", css: "text/css" };
http
  .createServer(async (req, res) => {
    const path = req.url.split("?")[0];
    const fail = (status) => {
      res.writeHead(status);
      res.end();
    };
    if (path.startsWith("/api/")) {
      const proxy = http.request(
        {
          agent: false,
          host: "127.0.0.1",
          port: process.env.BACKEND_PORT || 18080,
          method: req.method,
          path: req.url,
          headers: req.headers
        },
        (response) => {
          res.writeHead(response.statusCode, response.headers);
          response.pipe(res);
        }
      );
      proxy.on("error", () => fail(502));
      req.pipe(proxy);
      return;
    }
    const file = path === "/" ? "index.html" : path.slice(1);
    if (!/^[a-z-]+\.(html|js|css)$/.test(file)) return fail(404);
    try {
      const bytes = await readFile(new URL(file, import.meta.url));
      res.writeHead(200, {
        "Content-Type": types[file.split(".")[1]] + "; charset=utf-8",
        "Cache-Control": "no-store"
      });
      res.end(bytes);
    } catch {
      fail(404);
    }
  })
  .listen(process.env.FRONTEND_PORT || 18081, "127.0.0.1");
