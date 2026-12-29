"""Validators for AI-generated split-payment test data. Every generated record must pass them before a test uses it."""
from decimal import Decimal
import re

BIC = re.compile(r"^[A-Z]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?$")


def iban_valid(iban: str) -> bool:
    """ISO 13616 mod-97 check: move the first 4 characters to the end, letters -> numbers, remainder must be 1."""
    s = iban.replace(" ", "").upper()
    if not re.fullmatch(r"[A-Z]{2}\d{2}[A-Z0-9]{10,30}", s):
        return False
    digits = "".join(str(int(c, 36)) for c in s[4:] + s[:4])
    return int(digits) % 97 == 1


def problems(record: dict) -> list[str]:
    """Return every rule a generated split payment breaks (empty list = valid)."""
    out = []
    for field in ("uetr", "principal", "currency", "debtorIban", "banks"):
        if field not in record:
            out.append(f"missing field {field}")
    if out:
        return out
    banks = record["banks"]
    if not 2 <= len(banks) <= 20:
        out.append(f"{len(banks)} banks (must be 2-20)")
    if not iban_valid(record["debtorIban"]):
        out.append(f"debtor IBAN {record['debtorIban']} fails mod-97")
    for b in banks:
        if not BIC.match(b.get("bic", "")):
            out.append(f"invalid BIC {b.get('bic')}")
        if not iban_valid(b.get("iban", "")):
            out.append(f"bank {b.get('bic')} IBAN {b.get('iban')} fails mod-97")
    if len({b.get("bic") for b in banks}) != len(banks):
        out.append("duplicate BIC")
    total = sum(Decimal(str(b["share"])) for b in banks)
    if total != Decimal(str(record["principal"])):
        out.append(f"shares add up to {total}, principal is {record['principal']}")
    return out
