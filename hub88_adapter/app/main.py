import json
from fastapi import FastAPI, Header, HTTPException, Request
from pydantic import BaseModel, Field
from .config import get_settings
from .security import SignatureError, verify_hub88_signature
from .store import Store

settings = get_settings()
store = Store(settings.database_path)
app = FastAPI(title="PilotSlot Hub88 Operator Adapter", version="0.1.0",
              description="Staging-first Seamless Wallet adapter. Real-money mode is disabled by default.")

class UserRequest(BaseModel):
    user: str = Field(min_length=1, max_length=128)
    currency: str = Field(min_length=3, max_length=8)

class TransactionRequest(UserRequest):
    transaction_uuid: str = Field(min_length=1, max_length=128)
    amount: int = Field(gt=0)
    request_uuid: str | None = None

def validate_currency(currency: str) -> str:
    currency = currency.upper()
    if currency not in settings.allowed_currencies:
        raise HTTPException(400, "Currency is not enabled for this environment")
    return currency

async def signed_payload(request: Request, signature: str | None) -> dict:
    raw = await request.body()
    try:
        verify_hub88_signature(raw, signature or "", settings.hub88_public_key_pem_path)
    except SignatureError as exc:
        raise HTTPException(401, str(exc)) from exc
    try:
        return json.loads(raw or b"{}")
    except json.JSONDecodeError as exc:
        raise HTTPException(400, "Invalid JSON") from exc

@app.get("/health")
def health():
    return {"ok": True, "mode": settings.hub88_mode, "real_money_enabled": False}

@app.post("/user/info")
async def user_info(request: Request, x_hub88_signature: str | None = Header(default=None)):
    payload = await signed_payload(request, x_hub88_signature)
    data = UserRequest.model_validate(payload)
    currency = validate_currency(data.currency)
    balance = store.get_balance(data.user, currency, settings.demo_start_balance)
    return {"status": "RS_OK", "user": data.user, "currency": currency, "balance": balance}

@app.post("/user/balance")
async def user_balance(request: Request, x_hub88_signature: str | None = Header(default=None)):
    payload = await signed_payload(request, x_hub88_signature)
    data = UserRequest.model_validate(payload)
    currency = validate_currency(data.currency)
    balance = store.get_balance(data.user, currency, settings.demo_start_balance)
    return {"status": "RS_OK", "currency": currency, "balance": balance}

async def process_transaction(request: Request, signature: str | None, kind: str):
    payload = await signed_payload(request, signature)
    data = TransactionRequest.model_validate(payload)
    currency = validate_currency(data.currency)
    try:
        result = store.transact(data.transaction_uuid, data.user, currency, kind,
                                data.amount, settings.demo_start_balance)
    except ValueError as exc:
        code = 402 if str(exc) == "insufficient funds" else 400
        raise HTTPException(code, str(exc)) from exc
    return {**result, "request_uuid": data.request_uuid}

@app.post("/transaction/bet")
async def transaction_bet(request: Request, x_hub88_signature: str | None = Header(default=None)):
    return await process_transaction(request, x_hub88_signature, "bet")

@app.post("/transaction/win")
async def transaction_win(request: Request, x_hub88_signature: str | None = Header(default=None)):
    return await process_transaction(request, x_hub88_signature, "win")

@app.post("/transaction/rollback")
async def transaction_rollback(request: Request, x_hub88_signature: str | None = Header(default=None)):
    # Rollbacks must reference and reverse a prior transaction according to the
    # operator's approved Hub88 contract. Do not guess its payload semantics.
    await signed_payload(request, x_hub88_signature)
    raise HTTPException(501, "Rollback requires the exact Hub88 rollback contract and original transaction lookup")
