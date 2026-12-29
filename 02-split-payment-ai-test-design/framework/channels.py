"""Layer 2 - channels: one adapter per channel, paired one to one with a builder.

MT -> FIN, MX -> SNF, JSON -> API. All three are sent with Python requests.
If a channel changes, only its adapter changes, not the tests.
"""
import requests
from . import builders


class FinChannel:
    name = "FIN"

    def __init__(self, base_url):
        self.base_url = base_url

    def send_leg(self, uetr, bic, amount, currency):
        body = builders.mt_leg(uetr, bic, amount, currency)
        return requests.post(f"{self.base_url}/fin", data=body, headers={"Content-Type": "text/plain"}, timeout=5)


class SnfChannel:
    name = "SNF"

    def __init__(self, base_url):
        self.base_url = base_url

    def send_leg(self, uetr, bic, amount, currency):
        body = builders.mx_leg(uetr, bic, amount, currency)
        return requests.post(f"{self.base_url}/snf", data=body, headers={"Content-Type": "application/xml"}, timeout=5)


class ApiChannel:
    name = "API"

    def __init__(self, base_url):
        self.base_url = base_url

    def send_leg(self, uetr, bic, amount, currency):
        return requests.post(f"{self.base_url}/v1/legs", json=builders.api_leg(uetr, bic, amount, currency), timeout=5)


CHANNELS = [FinChannel, SnfChannel, ApiChannel]


def channel_for(bank_number: int, base_url: str):
    """Banks take turns: bank 0 -> FIN, bank 1 -> SNF, bank 2 -> API, bank 3 -> FIN ..."""
    return CHANNELS[bank_number % len(CHANNELS)](base_url)
