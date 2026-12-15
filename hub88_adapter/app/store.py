import json
import sqlite3
from contextlib import contextmanager
from pathlib import Path
from typing import Iterator

class Store:
    def __init__(self, db_path: str):
        self.db_path = db_path
        Path(db_path).parent.mkdir(parents=True, exist_ok=True) if Path(db_path).parent != Path(".") else None
        with self.connection() as db:
            db.executescript("""
            CREATE TABLE IF NOT EXISTS wallets (
              user_code TEXT NOT NULL, currency TEXT NOT NULL, balance INTEGER NOT NULL,
              PRIMARY KEY(user_code, currency)
            );
            CREATE TABLE IF NOT EXISTS transactions (
              transaction_uuid TEXT PRIMARY KEY, user_code TEXT NOT NULL,
              currency TEXT NOT NULL, tx_type TEXT NOT NULL, amount INTEGER NOT NULL,
              balance_after INTEGER NOT NULL, response_json TEXT NOT NULL
            );
            """)
    @contextmanager
    def connection(self) -> Iterator[sqlite3.Connection]:
        db = sqlite3.connect(self.db_path, timeout=15, isolation_level="IMMEDIATE")
        db.row_factory = sqlite3.Row
        try:
            yield db
            db.commit()
        except Exception:
            db.rollback()
            raise
        finally:
            db.close()

    def ensure_wallet(self, user: str, currency: str, initial: int) -> int:
        with self.connection() as db:
            db.execute("INSERT OR IGNORE INTO wallets VALUES (?, ?, ?)", (user, currency, initial))
            row = db.execute("SELECT balance FROM wallets WHERE user_code=? AND currency=?", (user, currency)).fetchone()
            return int(row["balance"])

    def get_balance(self, user: str, currency: str, initial: int) -> int:
        return self.ensure_wallet(user, currency, initial)

    def transact(self, txid: str, user: str, currency: str, tx_type: str, amount: int, initial: int) -> dict:
        if amount <= 0:
            raise ValueError("amount must be positive")
        with self.connection() as db:
            prior = db.execute("SELECT response_json FROM transactions WHERE transaction_uuid=?", (txid,)).fetchone()
            if prior:
                return json.loads(prior["response_json"])
            db.execute("INSERT OR IGNORE INTO wallets VALUES (?, ?, ?)", (user, currency, initial))
            row = db.execute("SELECT balance FROM wallets WHERE user_code=? AND currency=?", (user, currency)).fetchone()
            balance = int(row["balance"])
            if tx_type == "bet":
                if balance < amount:
                    raise ValueError("insufficient funds")
                new_balance = balance - amount
            elif tx_type == "win":
                new_balance = balance + amount
            else:
                raise ValueError("unsupported transaction type")
            db.execute("UPDATE wallets SET balance=? WHERE user_code=? AND currency=?", (new_balance, user, currency))
            response = {"status": "RS_OK", "balance": new_balance, "currency": currency}
            db.execute("INSERT INTO transactions VALUES (?, ?, ?, ?, ?, ?, ?)",
                       (txid, user, currency, tx_type, amount, new_balance, json.dumps(response)))
            return response
