from fastapi import FastAPI, UploadFile, File, Form, HTTPException
from cryptography.hazmat.primitives.serialization import pkcs12, Encoding, PrivateFormat, NoEncryption
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import padding, rsa, ec
from cryptography.x509 import load_der_x509_certificate
import hashlib, json, base64, os

app = FastAPI(title="Secure DMS Document Engine", docs_url=None, redoc_url=None)
MAX = int(os.getenv("MAX_UPLOAD_MB", "25")) * 1024 * 1024

@app.get("/health")
def health():
    return {"status":"ok","service":"python-document-engine"}

@app.post("/image-manifest")
async def image_manifest(file: UploadFile = File(...), p12: UploadFile = File(...), p12_password: str = Form(...)):
    image = await file.read()
    bundle = await p12.read()
    if len(image) > MAX or len(bundle) > 2*1024*1024:
        raise HTTPException(413, "File too large")
    if file.content_type not in ("image/jpeg", "image/png"):
        raise HTTPException(415, "Only JPEG and PNG images are accepted")
    try:
        key, cert, chain = pkcs12.load_key_and_certificates(bundle, p12_password.encode())
    except Exception:
        raise HTTPException(400, "Cannot open PKCS#12 bundle")
    if key is None or cert is None:
        raise HTTPException(400, "PKCS#12 must contain a private key and certificate")
    digest = hashlib.sha256(image).digest()
    if isinstance(key, rsa.RSAPrivateKey):
        signature = key.sign(digest, padding.PKCS1v15(), hashes.SHA256())
        algorithm = "RSASSA-PKCS1-v1_5-SHA256"
    elif isinstance(key, ec.EllipticCurvePrivateKey):
        from cryptography.hazmat.primitives.asymmetric import utils
        signature = key.sign(digest, ec.ECDSA(utils.Prehashed(hashes.SHA256())))
        algorithm = "ECDSA-SHA256"
    else:
        raise HTTPException(400, "Unsupported private key type")
    manifest = {
        "format":"secure-dms-detached-image-signature-v1",
        "filename":file.filename,
        "content_type":file.content_type,
        "sha256":digest.hex(),
        "signature_base64":base64.b64encode(signature).decode(),
        "signature_algorithm":algorithm,
        "certificate_der_base64":base64.b64encode(cert.public_bytes(Encoding.DER)).decode(),
        "certificate_subject":cert.subject.rfc4514_string(),
        "certificate_serial":format(cert.serial_number,"x"),
        "note":"Detached signature over the SHA-256 digest. Preserve original image bytes."
    }
    return manifest
