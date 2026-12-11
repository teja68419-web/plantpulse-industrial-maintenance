"""Local, dependency-free predictive maintenance scoring service."""
import json
import math
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


def assess(nominal, samples):
    if not isinstance(nominal, (int, float)) or not math.isfinite(nominal) or nominal <= 0:
        raise ValueError('Invalid nominal voltage')
    if not isinstance(samples, list) or len(samples) > 30:
        raise ValueError('Expected at most 30 samples')
    values = []
    for sample in samples:
        row = [sample[k] for k in ('temperature', 'voltage', 'vibration')]
        if not all(isinstance(v, (int, float)) and math.isfinite(v) for v in row):
            raise ValueError('Invalid sample')
        values.append(row)
    n = len(values)
    if n < 10:
        return dict(score=None, level='INSUFFICIENT', driver='Collect at least 10 readings', samples=n, engine='Python')
    series = [[r[0]/70 for r in values], [abs(r[1]-nominal)/(nominal*.10) for r in values], [r[2]/4.5 for r in values]]
    k = min(5, n//2)
    def metric_score(a):
        recent = sum(a[-k:])/k
        trend = max(0, recent-sum(a[:k])/k)
        return 30*sum(a)/n + 30*recent + 25*trend + 15*sum(x >= 1 for x in a)/n
    scores = [metric_score(a) for a in series]
    driver = max(range(3), key=scores.__getitem__)
    score = math.floor(min(100, max(0, scores[driver]))+.5)
    return dict(score=score, level='HIGH' if score >= 75 else 'MEDIUM' if score >= 50 else 'LOW',
                driver=['Temperature', 'Voltage deviation', 'Vibration'][driver], samples=n, engine='Python')


class Handler(BaseHTTPRequestHandler):
    def send_json(self, code, payload):
        body = json.dumps(payload).encode('utf-8')
        self.send_response(code)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        self.send_json(200 if self.path == '/health' else 404, {'status': 'UP'} if self.path == '/health' else {'error': 'Not found'})

    def do_POST(self):
        if self.path != '/predict':
            self.send_json(404, {'error': 'Not found'})
            return
        try:
            length = int(self.headers.get('Content-Length', '0'))
            if not 0 < length <= 32768:
                raise ValueError('Invalid body length')
            data = json.loads(self.rfile.read(length))
            self.send_json(200, assess(data['nominalVoltage'], data['samples']))
        except (ValueError, KeyError, TypeError, OverflowError) as exc:
            self.send_json(400, {'error': str(exc)})

    def log_message(self, fmt, *args):
        pass


if __name__ == '__main__':
    server = ThreadingHTTPServer((os.getenv('RISK_HOST', '127.0.0.1'), int(os.getenv('PORT', '8001'))), Handler)
    print('Predictive maintenance service: http://127.0.0.1:8001', flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
