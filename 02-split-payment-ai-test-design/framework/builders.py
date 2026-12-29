"""Layer 1 - builders: build one bank's leg in the format of its channel. Tests never write message text by hand."""
from decimal import Decimal


def mt_leg(uetr: str, bic: str, amount: str, currency: str) -> str:
    """MT-style leg for FIN: block 1 = sender BIC, :121: = UETR, :32A: = date + currency + amount (decimal comma)."""
    mt_amount = str(Decimal(amount)).replace(".", ",")
    return (
        "{1:F01" + bic + "AXXX}{4:\n"
        f":20:{bic}-LEG\n"
        f":121:{uetr}\n"
        f":32A:261215{currency}{mt_amount}\n"
        "-}"
    )


def mx_leg(uetr: str, bic: str, amount: str, currency: str) -> str:
    """MX leg for SNF: a small pacs.008-style (ISO 20022) document."""
    return (
        '<Document xmlns="urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08"><FIToFICstmrCdtTrf><CdtTrfTxInf>'
        f"<PmtId><UETR>{uetr}</UETR></PmtId>"
        f'<IntrBkSttlmAmt Ccy="{currency}">{amount}</IntrBkSttlmAmt>'
        f"<InstgAgt><FinInstnId><BICFI>{bic}</BICFI></FinInstnId></InstgAgt>"
        "</CdtTrfTxInf></FIToFICstmrCdtTrf></Document>"
    )


def api_leg(uetr: str, bic: str, amount: str, currency: str) -> dict:
    """API leg: plain JSON."""
    return {"uetr": uetr, "bic": bic, "amount": amount, "currency": currency}
