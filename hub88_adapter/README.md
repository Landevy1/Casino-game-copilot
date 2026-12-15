# PilotSlot Hub88 Seamless Wallet adapter (staging scaffold)

This is a separate FastAPI service. It does not change the LibGDX/C++ demo game or turn its simulated reels into a certified game.

## Included
- Signed inbound Hub88 requests using `X-Hub88-Signature` (RSA-SHA256 over the exact raw body).
- `/user/info`, `/user/balance`, `/transaction/bet`, and `/transaction/win`.
- SQLite wallet ledger with transaction UUID idempotency and atomic balance updates.
- Currency allow-list and demo balance; `XXX` is the example/demo currency.
- Rollback route deliberately returns 501 until the exact rollback contract is configured and tested.

## Run locally
```bash
cd hub88_adapter
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
pip install pydantic-settings
copy .env.example .env
uvicorn app.main:app --host 127.0.0.1 --port 8000
```
Open `http://127.0.0.1:8000/docs`.

Place Hub88's public key at the configured path. Do not use fake keys to claim signature validation works. The app intentionally fails closed when the key is missing or invalid.

## Integration boundary
Hub88 is the aggregator/operator integration. Pragmatic Play should be selected from the provider/game catalog and launched through the Hub88 Games API using the operator credentials and game IDs supplied during onboarding. This repository does not contain licensed Pragmatic Play credentials or a provider-direct API contract, so it does not fabricate either.

Before staging: confirm the exact current Hub88 schema, signature encoding, callback payloads, rollback semantics, endpoint region, operator ID, currencies, and required response fields with Hub88. Add their official staging test vectors and run the full certification suite.

## Safety / production gate
- Real-money mode is hard-disabled in the health response and not implemented as a live wagering switch.
- The included SQLite ledger is a local integration scaffold, not production accounting infrastructure.
- Do not expose this service publicly without TLS, network allowlisting, durable database backups, monitoring, replay controls, rate limits, and an audited ledger.
- Production requires operator licensing, Hub88 approval, secrets management, a production database, reconciliation, and independent security review.
