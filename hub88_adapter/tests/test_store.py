from app.store import Store

def test_transaction_is_idempotent(tmp_path):
    store = Store(str(tmp_path / "wallet.db"))
    first = store.transact("tx-1", "player-1", "XXX", "bet", 100, 1000)
    second = store.transact("tx-1", "player-1", "XXX", "bet", 100, 1000)
    assert first == second
    assert first["balance"] == 900

def test_insufficient_funds_does_not_debit(tmp_path):
    store = Store(str(tmp_path / "wallet.db"))
    try:
        store.transact("tx-2", "player-1", "XXX", "bet", 2000, 1000)
        assert False, "expected insufficient funds"
    except ValueError as exc:
        assert str(exc) == "insufficient funds"
    assert store.get_balance("player-1", "XXX", 1000) == 1000

def test_win_credits_wallet(tmp_path):
    store = Store(str(tmp_path / "wallet.db"))
    result = store.transact("tx-3", "player-1", "XXX", "win", 250, 1000)
    assert result["balance"] == 1250
