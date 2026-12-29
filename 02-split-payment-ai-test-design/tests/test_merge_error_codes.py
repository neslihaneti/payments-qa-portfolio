"""Layer 4 - test cases: the merge stage of a split payment and its error codes.

Drafted with Claude Code from prompts/split_payment_merge_tests.v1.md, then reviewed and run.
Each bank's leg comes back through FIN, SNF or API; the merge must check that every leg arrived
and that the legs add up exactly to the principal.
"""
from decimal import Decimal
import jsonschema, pytest, requests
from framework.channels import channel_for
from framework.checks import merge_record, channels_used


def send_split_and_merge(base_url, record, skip_bic=None, short_by="0.00", over_bic=None, over_by="0.00"):
    """Open the split, send every bank's leg through its channel, then ask for the merge."""
    r = requests.post(f"{base_url}/v1/split-payments", json=record, timeout=5)
    assert r.status_code == 201
    banks = record["banks"]
    for number, bank in enumerate(banks):
        if bank["bic"] == skip_bic:
            continue                                                  # this bank's money has not arrived
        amount = Decimal(bank["share"])
        if number == len(banks) - 1:
            amount -= Decimal(short_by)                               # the last bank sends a little less
        if bank["bic"] == over_bic:
            amount += Decimal(over_by)                                # too much was taken from this bank's side
        sent = channel_for(number, base_url).send_leg(record["uetr"], bank["bic"], str(amount), record["currency"])
        assert sent.status_code == 202
    return requests.post(f"{base_url}/v1/split-payments/{record['uetr']}/merge", timeout=5)


def test_all_legs_arrive_through_three_channels_and_merge(start_service, sample, schema):
    url, db = start_service()
    record = sample("test_data_validated.json")
    r = send_split_and_merge(url, record)
    assert r.status_code == 200
    jsonschema.validate(r.json(), schema("merge_response.schema.json"))
    assert merge_record(db, record["uetr"]) == {"status": "MERGED", "code": None, "total": record["principal"]}
    assert channels_used(db, record["uetr"]) == ["API", "FIN", "SNF"]
    print(f"\n[merge] 200 MERGED, total {r.json()['total']}, legs came through {channels_used(db, record['uetr'])}")


@pytest.mark.parametrize("version", [
    "fixed",
    pytest.param("buggy", marks=pytest.mark.xfail(strict=True, reason="buggy merge compares rounded amounts")),
])
def test_short_total_is_rejected_with_SP101(start_service, sample, schema, version):
    url, db = start_service(buggy=(version == "buggy"))
    record = sample("test_data_validated.json")
    r = send_split_and_merge(url, record, short_by="0.04")
    print(f"\n[{version} merge] {r.status_code} {r.json()}")
    assert r.status_code == 422
    jsonschema.validate(r.json(), schema("merge_response.schema.json"))
    assert r.json()["code"] == "SP101"
    assert merge_record(db, record["uetr"])["code"] == "SP101"


def test_missing_leg_is_rejected_with_SP103(start_service, sample, schema):
    url, db = start_service()
    record = sample("test_data_validated.json")
    late_bank = record["banks"][4]["bic"]
    r = send_split_and_merge(url, record, skip_bic=late_bank)
    print(f"\n[merge] {r.status_code} {r.json()['code']}: {r.json()['message']}")
    assert r.status_code == 422
    jsonschema.validate(r.json(), schema("merge_response.schema.json"))
    assert r.json()["code"] == "SP103" and late_bank in r.json()["message"]
    assert merge_record(db, record["uetr"])["status"] == "REJECTED"


def test_leg_over_its_share_is_rejected_with_SP102(start_service, sample, schema):
    url, db = start_service()
    record = sample("test_data_validated.json")
    big_bank = record["banks"][2]["bic"]
    r = send_split_and_merge(url, record, over_bic=big_bank, over_by="1000.00")
    print(f"\n[merge] {r.status_code} {r.json()['code']}: {r.json()['message']}")
    assert r.status_code == 422
    jsonschema.validate(r.json(), schema("merge_response.schema.json"))
    assert r.json()["code"] == "SP102" and big_bank in r.json()["message"]
    assert merge_record(db, record["uetr"])["code"] == "SP102"
