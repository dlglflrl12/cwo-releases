#!/usr/bin/env python3
"""자동 검사용 가짜 런처. launcher/lib/bridge.js 와 같은 방식으로 대답하지만 계정과 토큰은 전부 가짜.
사용: fake-bridge.py <연결 정보를 쓸 파일>"""
import http.server, json, secrets, sys, time

KEY = secrets.token_hex(32)
ACCOUNTS = [{'uuid': 'c06f89064c8a49119c29ea1dbd1aab82', 'name': 'MHF_Steve'},
            {'uuid': '6ab4317889fd490597f60f67d9d76fd9', 'name': 'MHF_Alex'}]
NEW = {'uuid': '057b1c4713214863a6fe8887f9ec265f', 'name': 'MHF_Creeper'}


class Handler(http.server.BaseHTTPRequestHandler):
    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers.get('Content-Length', 0))) or b'{}')
        if self.headers.get('Authorization') != 'Bearer ' + KEY:
            return self.reply(403, {'error': 'Not allowed'})
        if self.path == '/accounts':
            return self.reply(200, {'selected': ACCOUNTS[0]['uuid'], 'list': ACCOUNTS})
        if self.path == '/add':
            time.sleep(4)
            ACCOUNTS.append(NEW)
            return self.reply(200, self.session(NEW))
        if self.path == '/switch':
            return self.reply(200, self.session(next(a for a in ACCOUNTS if a['uuid'] == body['uuid'])))
        self.reply(200, {})

    def session(self, a):
        return {**a, 'token': 'not-a-real-token', 'xuid': ''}

    def reply(self, status, obj):
        data = json.dumps(obj).encode()
        self.send_response(status)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, fmt, *args):
        print('[bridge]', fmt % args, flush=True)


server = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Handler)
with open(sys.argv[1], 'w') as f:
    json.dump({'port': server.server_port, 'key': KEY}, f)
server.serve_forever()
