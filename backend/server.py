#!/usr/bin/env python3
"""Minimal Gemini proxy. Keeps the API key on the server.

    export GEMINI_API_KEY=...        # your key
    export ULTRON_TOKEN=...          # a long random string, also typed into the app
    python server.py

Listens on 127.0.0.1:8080. For access over the internet, put it behind an HTTPS
reverse proxy; never expose plain HTTP.
"""
import hmac
import os
import re
import sys
import urllib.error
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

UPSTREAM = "https://generativelanguage.googleapis.com"
GET_PATH = re.compile(r"^/v1beta/models(\?[A-Za-z0-9=&_.\-%]*)?$")
POST_PATH = re.compile(r"^/v1beta/models/gemini[A-Za-z0-9.\-]*:generateContent$")
MAX_BODY = 2_000_000


class Handler(BaseHTTPRequestHandler):
    timeout = 130

    def reply(self, status, body):
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def authorised(self):
        given = self.headers.get("X-Ultron-Token", "")
        return hmac.compare_digest(given.encode(), self.server.token.encode())

    def forward(self, data=None):
        request = urllib.request.Request(
            UPSTREAM + self.path, data=data,
            headers={"x-goog-api-key": self.server.api_key, "Content-Type": "application/json"},
        )
        try:
            with urllib.request.urlopen(request, timeout=120) as response:
                self.reply(response.status, response.read())
        except urllib.error.HTTPError as error:
            self.reply(error.code, error.read())
        except OSError:
            self.reply(502, b'{"error":{"message":"Backend could not reach Gemini"}}')

    def do_GET(self):
        if not self.authorised():
            return self.reply(401, b'{"error":{"message":"Wrong backend token"}}')
        if not GET_PATH.match(self.path):
            return self.reply(404, b'{"error":{"message":"Not found"}}')
        self.forward()

    def do_POST(self):
        if not self.authorised():
            return self.reply(401, b'{"error":{"message":"Wrong backend token"}}')
        if not POST_PATH.match(self.path):
            return self.reply(404, b'{"error":{"message":"Not found"}}')
        try:
            length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            length = -1
        if not 0 < length <= MAX_BODY:
            return self.reply(413, b'{"error":{"message":"Bad request size"}}')
        self.forward(self.rfile.read(length))


def main():
    key = os.environ.get("GEMINI_API_KEY", "")
    token = os.environ.get("ULTRON_TOKEN", "")
    if not key or len(token) < 16:
        sys.exit("Set GEMINI_API_KEY and ULTRON_TOKEN (16+ characters).")
    server = ThreadingHTTPServer(("127.0.0.1", int(os.environ.get("PORT", "8080"))), Handler)
    server.api_key, server.token = key, token
    print("ULTRON backend on http://127.0.0.1:%d" % server.server_port)
    server.serve_forever()


if __name__ == "__main__":
    main()
