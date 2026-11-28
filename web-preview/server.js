const http = require('http');
const https = require('https');
const fs = require('fs');
const path = require('path');

const PORT = 4173;
const TARGET_HOST = 'parking-management-git-main-amitrizzs-projects.vercel.app';

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
};

const server = http.createServer((req, res) => {
  const reqUrl = req.url || '/';

  // Proxy /api/* and /health to Vercel backend (avoids browser CORS on localhost)
  if (reqUrl.startsWith('/api/') || reqUrl === '/health') {
    const proxyReq = https.request(
      {
        hostname: TARGET_HOST,
        port: 443,
        path: reqUrl,
        method: req.method,
        headers: {
          ...req.headers,
          host: TARGET_HOST,
        },
      },
      (proxyRes) => {
        res.writeHead(proxyRes.statusCode || 500, proxyRes.headers);
        proxyRes.pipe(res);
      },
    );
    proxyReq.on('error', (err) => {
      res.writeHead(502, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ message: err.message }));
    });
    req.pipe(proxyReq);
    return;
  }

  const urlPath = reqUrl.split('?')[0];
  const filePath = path.join(__dirname, urlPath === '/' ? 'index.html' : urlPath);
  if (!fs.existsSync(filePath) || fs.statSync(filePath).isDirectory()) {
    res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
    fs.createReadStream(path.join(__dirname, 'index.html')).pipe(res);
    return;
  }
  const ext = path.extname(filePath);
  res.writeHead(200, { 'Content-Type': MIME[ext] || 'application/octet-stream' });
  fs.createReadStream(filePath).pipe(res);
});

server.listen(PORT, () => {
  console.log(`Parking Manager Web Preview running at http://localhost:${PORT}`);
});
