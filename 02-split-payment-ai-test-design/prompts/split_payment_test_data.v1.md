# Prompt template: split-payment test data · v1

Variables: {principal} {currency} {bank_count} {edge_case}

You are generating test data for a split-payment service. A transfer of {principal} {currency} is split across
{bank_count} different banks.

Rules (the output is rejected if any rule is broken):
1. Output only JSON: {"uetr": ..., "principal": ..., "currency": ..., "debtorIban": ..., "banks": [{"bic": ..., "iban": ..., "share": ...}]}
2. uetr is a new UUID v4.
3. bank_count is between 2 and 20; every BIC is a valid 8- or 11-character BIC and appears once.
4. Every IBAN has correct ISO 13616 check digits (mod-97 = 1).
5. The shares are decimals with 2 places and add up EXACTLY to the principal (no rounding left over).
6. Edge case to include: {edge_case}

After generation, `service/validators.py` checks every rule; nothing reaches a test without passing it.
