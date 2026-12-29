"""Bug vs. Fix for AI-generated test data: jsonschema checks the shape, the validators check the business rules.
Bad records are stopped before any test uses them."""
import jsonschema, pytest
from service.validators import problems, iban_valid


def test_raw_ai_output_is_rejected_with_reasons(sample, schema):
    raw = sample("test_data_raw_with_mistakes.json")
    jsonschema.validate(raw, schema("test_data.schema.json"))  # the shape is right...
    issues = problems(raw)                                        # ...but the business rules are not
    print("\n[raw output] rejected:", *issues, sep="\n  - ")
    assert any("fails mod-97" in i for i in issues)
    assert any("shares add up to" in i for i in issues)


def test_validated_output_passes(sample, schema):
    record = sample("test_data_validated.json")
    jsonschema.validate(record, schema("test_data.schema.json"))
    print(f"\n[validated output] {len(record['banks'])} banks, problems: {problems(record)}")
    assert problems(record) == []


def test_schema_rejects_a_share_with_three_decimals(sample, schema):
    record = sample("test_data_validated.json")
    record["banks"][0]["share"] = "2083333.333"                  # a typical generated mistake
    with pytest.raises(jsonschema.ValidationError) as error:
        jsonschema.validate(record, schema("test_data.schema.json"))
    print(f"\n[schema] rejected: {error.value.message}")


def test_iban_check_digits():
    assert iban_valid("GB82WEST12345698765432")          # the well-known valid example IBAN
    assert not iban_valid("GB00WEST12345698765432")      # same IBAN, wrong check digits
