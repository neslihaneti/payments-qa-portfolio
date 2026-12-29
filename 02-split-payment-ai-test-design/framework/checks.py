"""Layer 3 - checks: read the result where it is stored, in the database, not only in the HTTP answer."""
import sqlite3
from contextlib import closing


def merge_record(db_path: str, uetr: str):
    """The stored merge result: {"status", "code", "total"}, or None if there was no merge."""
    with closing(sqlite3.connect(db_path)) as con:
        row = con.execute("SELECT status, code, total FROM merges WHERE uetr = ?", (uetr,)).fetchone()
    return None if row is None else {"status": row[0], "code": row[1], "total": row[2]}


def channels_used(db_path: str, uetr: str) -> list:
    """Which channels the legs of this payment arrived through, sorted."""
    with closing(sqlite3.connect(db_path)) as con:
        rows = con.execute("SELECT DISTINCT channel FROM received_legs WHERE uetr = ?", (uetr,)).fetchall()
    return sorted(row[0] for row in rows)
