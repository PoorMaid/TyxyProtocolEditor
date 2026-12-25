import io
import json
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PORT = 8765
_engine = None


def engine():
    global _engine
    if _engine is None:
        from rapidocr_onnxruntime import RapidOCR
        _engine = RapidOCR()
    return _engine


def run(data):
    import numpy as np
    from PIL import Image
    img = Image.open(io.BytesIO(data)).convert("RGB")
    arr = np.array(img)
    res, _ = engine()(arr)
    items = []
    texts = []
    if res:
        for box, txt, score in res:
            xs = [p[0] for p in box]
            ys = [p[1] for p in box]
            items.append({
                "text": txt,
                "score": float(score),
                "x": int(min(xs)), "y": int(min(ys)),
                "w": int(max(xs) - min(xs)), "h": int(max(ys) - min(ys)),
            })
            texts.append(txt)
    return {"text": "\n".join(texts), "items": items, "size": [img.width, img.height]}


class H(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        sys.stderr.write(("%s - %s\n" % (self.address_string(), fmt % args)))

    def do_GET(self):
        body = b'{"ok":true,"hint":"POST image bytes to /ocr"}'
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        n = int(self.headers.get("Content-Length") or 0)
        data = self.rfile.read(n) if n > 0 else b""
        try:
            out = run(data)
            body = json.dumps(out, ensure_ascii=False).encode("utf-8")
            self.send_response(200)
        except Exception as e:
            body = json.dumps({"error": str(e)}, ensure_ascii=False).encode("utf-8")
            self.send_response(500)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


if __name__ == "__main__":
    print("OCR bridge on http://0.0.0.0:%d/ocr" % PORT)
    print("install: pip install rapidocr_onnxruntime pillow numpy")
    ThreadingHTTPServer(("0.0.0.0", PORT), H).serve_forever()