import json, pathlib, sys
import pytest

ROOT = pathlib.Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from service.split_service import start  # noqa: E402


@pytest.fixture()
def start_service(tmp_path):
    """Start the mock split-payment service (fixed or buggy) with its own SQLite file; stopped after the test."""
    servers = []

    def _start(buggy=False):
        db_path = str(tmp_path / ("split_buggy.db" if buggy else "split.db"))
        server, url = start(db_path, buggy=buggy)
        servers.append(server)
        return url, db_path

    yield _start
    for server in servers:
        server.shutdown()


@pytest.fixture()
def service(start_service):
    """The fixed service; only its URL."""
    url, _ = start_service()
    return url


@pytest.fixture()
def sample():
    return lambda name: json.loads((ROOT / "samples" / name).read_text())


@pytest.fixture()
def schema():
    return lambda name: json.loads((ROOT / "schemas" / name).read_text())
