"""pytest + requests + jsonschema against the split-payment service, using only validated test data."""
from decimal import Decimal
import jsonschema, requests

LEG = {"type": "object", "required": ["leg", "bic", "iban", "amount", "status"],
       "properties": {"leg": {"type": "integer"}, "amount": {"type": "string", "pattern": r"^\d+\.\d{2}$"},
                      "status": {"enum": ["ACCEPTED"]}}}
RESPONSE = {"type": "object", "required": ["uetr", "principal", "currency", "legs"],
            "properties": {"legs": {"type": "array", "minItems": 2, "maxItems": 20, "items": LEG}}}


def test_valid_split_creates_one_leg_per_bank(service, sample):
    record = sample("test_data_validated.json")
    r = requests.post(f"{service}/v1/split-payments", json=record)
    assert r.status_code == 201
    body = r.json()
    jsonschema.validate(body, RESPONSE)                                   # contract of the response
    total = sum(Decimal(l["amount"]) for l in body["legs"])
    print(f"\n[api] 201, {len(body['legs'])} legs, legs add up to {total} {body['currency']}")
    assert total == Decimal(record["principal"])


def test_invalid_split_is_rejected(service, sample):
    r = requests.post(f"{service}/v1/split-payments", json=sample("test_data_raw_with_mistakes.json"))
    print(f"\n[api] {r.status_code} {r.json()['code']}")
    assert r.status_code == 422 and r.json()["code"] == "SPLIT_INVALID"


def test_too_few_banks_is_rejected(service, sample):
    record = sample("test_data_validated.json")
    record["banks"] = record["banks"][:1]
    record["principal"] = str(sum(Decimal(b["share"]) for b in record["banks"]))
    r = requests.post(f"{service}/v1/split-payments", json=record)
    assert r.status_code == 422 and "1 banks (must be 2-20)" in r.json()["problems"]
