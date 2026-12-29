"""A tiny mock split-payment service (practice project, invented rules and data).

One transfer is split across several banks (2 to 20 in this demo).
Each bank's leg then comes back through one of three channels, and at the MERGE stage the service checks the legs.

POST /v1/split-payments                -> 201 with one leg per bank, or 422 SPLIT_INVALID
POST /fin                              -> a leg as an MT-style message (FIN)
POST /snf                              -> a leg as an MX, pacs.008-style document (SNF)
POST /v1/legs                          -> a leg as JSON (API)
POST /v1/split-payments/<uetr>/merge   -> 200 MERGED, or 422 with a merge error code:
     SP101  legs total short    the banks sent less than the principal
     SP102  leg over its share  too much was taken from one bank's side
     SP103  leg not received    a bank's leg has not arrived yet
Everything is stored in SQLite, so tests can check the database, not only the HTTP answer.

buggy=True reproduces a defect: the merge compares rounded, whole amounts, so a total that is a few cents short
is MERGED instead of being rejected with SP101.
"""
import json, re, sqlite3, threading
import xml.etree.ElementTree as ET
from contextlib import closing
from decimal import Decimal
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from .validators import problems

TABLES = """
CREATE TABLE IF NOT EXISTS splits        (uetr TEXT PRIMARY KEY, principal TEXT, currency TEXT);
CREATE TABLE IF NOT EXISTS expected_legs (uetr TEXT, bic TEXT, amount TEXT);
CREATE TABLE IF NOT EXISTS received_legs (uetr TEXT, bic TEXT, amount TEXT, channel TEXT);
CREATE TABLE IF NOT EXISTS merges        (uetr TEXT PRIMARY KEY, status TEXT, code TEXT, total TEXT);
"""
NS = "{urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08}"
MERGE_PATH = re.compile(r"^/v1/split-payments/([^/]+)/merge$")
CHANNEL_BY_PATH = {"/fin": "FIN", "/snf": "SNF", "/v1/legs": "API"}


class SplitService:
    def __init__(self, db_path: str, buggy: bool = False):
        self.db_path, self.buggy = db_path, buggy
        with closing(sqlite3.connect(db_path)) as con:
            con.executescript(TABLES)

    def _run(self, sql, params=()):
        with closing(sqlite3.connect(self.db_path)) as con, con:
            return con.execute(sql, params).fetchall()

    # --- split ------------------------------------------------------------------------------------------------
    def create_split(self, payload: dict):
        issues = problems(payload)
        if issues:
            return 422, {"code": "SPLIT_INVALID", "problems": issues}
        self._run("INSERT INTO splits VALUES (?, ?, ?)", (payload["uetr"], payload["principal"], payload["currency"]))
        for b in payload["banks"]:
            self._run("INSERT INTO expected_legs VALUES (?, ?, ?)", (payload["uetr"], b["bic"], b["share"]))
        legs = [{"leg": i + 1, "bic": b["bic"], "iban": b["iban"], "amount": str(Decimal(str(b["share"]))),
                 "status": "ACCEPTED"} for i, b in enumerate(payload["banks"])]
        return 201, {"uetr": payload["uetr"], "principal": str(payload["principal"]), "currency": payload["currency"],
                     "legs": legs}

    # --- legs from the three channels ---------------------------------------------------------------------------
    def receive_leg(self, channel: str, body: bytes):
        if channel == "FIN":      # MT: sender BIC in block 1, UETR in :121:, amount in :32A: with a decimal comma
            text = body.decode()
            bic = re.search(r"\{1:F01([A-Z0-9]{8})", text).group(1)
            uetr = re.search(r":121:(\S+)", text).group(1)
            amount = re.search(r":32A:\d{6}[A-Z]{3}([\d,]+)", text).group(1).replace(",", ".")
        elif channel == "SNF":    # MX: pacs.008-style XML
            doc = ET.fromstring(body)
            uetr = doc.find(f".//{NS}UETR").text
            amount = doc.find(f".//{NS}IntrBkSttlmAmt").text
            bic = doc.find(f".//{NS}InstgAgt/{NS}FinInstnId/{NS}BICFI").text
        else:                     # API: JSON
            data = json.loads(body)
            uetr, bic, amount = data["uetr"], data["bic"], data["amount"]
        self._run("INSERT INTO received_legs VALUES (?, ?, ?, ?)", (uetr, bic, amount, channel))
        return 202, {"received": bic, "channel": channel}

    # --- merge ----------------------------------------------------------------------------------------------------
    def merge(self, uetr: str):
        split = self._run("SELECT principal FROM splits WHERE uetr = ?", (uetr,))
        if not split:
            return 404, {"code": "NOT_FOUND"}
        principal = Decimal(split[0][0])
        expected = dict(self._run("SELECT bic, amount FROM expected_legs WHERE uetr = ?", (uetr,)))
        received = self._run("SELECT bic, amount FROM received_legs WHERE uetr = ?", (uetr,))
        received_bics = {bic for bic, _ in received}
        total = sum((Decimal(amount) for _, amount in received), Decimal("0.00"))

        missing = [bic for bic in expected if bic not in received_bics]
        over = [(bic, Decimal(amount) - Decimal(expected[bic])) for bic, amount in received
                if bic in expected and Decimal(amount) > Decimal(expected[bic])]
        if self.buggy:
            short = round(total) < round(principal)     # the bug: whole amounts, the cents are lost
        else:
            short = total < principal                    # the fix: exact decimals
        if missing:
            status, code, message = "REJECTED", "SP103", "leg not received from " + ", ".join(missing)
        elif over:
            status, code, message = "REJECTED", "SP102", "; ".join(f"leg from {bic} is over its share by {extra}" for bic, extra in over)
        elif short:
            status, code, message = "REJECTED", "SP101", f"legs total {total} is short of {principal} by {principal - total}"
        else:
            status, code, message = "MERGED", None, None

        self._run("INSERT OR REPLACE INTO merges VALUES (?, ?, ?, ?)", (uetr, status, code, str(total)))
        if status == "MERGED":
            return 200, {"uetr": uetr, "status": status, "total": str(total)}
        return 422, {"uetr": uetr, "status": status, "code": code, "message": message}


def start(db_path: str, buggy: bool = False):
    """Start the service on a free port. Returns (server, base_url)."""
    service = SplitService(db_path, buggy)

    class H(BaseHTTPRequestHandler):
        def do_POST(self):
            raw = self.rfile.read(int(self.headers.get("Content-Length") or 0))
            merge = MERGE_PATH.match(self.path)
            if self.path == "/v1/split-payments":
                status, body = service.create_split(json.loads(raw))
            elif self.path in CHANNEL_BY_PATH:
                status, body = service.receive_leg(CHANNEL_BY_PATH[self.path], raw)
            elif merge:
                status, body = service.merge(merge.group(1))
            else:
                status, body = 404, {"code": "NOT_FOUND"}
            out = json.dumps(body).encode()
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(out)))
            self.end_headers()
            self.wfile.write(out)

        def log_message(self, *a):
            pass

    server = ThreadingHTTPServer(("127.0.0.1", 0), H)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server, f"http://127.0.0.1:{server.server_port}"
