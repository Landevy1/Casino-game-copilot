import base64
from pathlib import Path
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding

class SignatureError(Exception):
    pass

def verify_hub88_signature(raw_body: bytes, signature_header: str, public_key_path: str) -> None:
    """Verify X-Hub88-Signature as RSA-SHA256 over the exact raw request body."""
    if not signature_header:
        raise SignatureError("Missing X-Hub88-Signature")
    try:
        key = serialization.load_pem_public_key(Path(public_key_path).read_bytes())
        signature = base64.b64decode(signature_header, validate=True)
        key.verify(signature, raw_body, padding.PKCS1v15(), hashes.SHA256())
    except Exception as exc:
        raise SignatureError("Invalid Hub88 request signature") from exc

def sign_hub88_request(raw_body: bytes, private_key_path: str, password: str = "") -> str:
    """Return base64 RSA-SHA256 signature for outbound Operator API requests."""
    try:
        key = serialization.load_pem_private_key(
            Path(private_key_path).read_bytes(),
            password=password.encode() if password else None,
        )
        signature = key.sign(raw_body, padding.PKCS1v15(), hashes.SHA256())
        return base64.b64encode(signature).decode("ascii")
    except Exception as exc:
        raise SignatureError("Unable to sign outbound Hub88 request") from exc
