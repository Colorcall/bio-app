"""
AES-256-GCM encryption for sensitive data (API keys, secrets).

Phase 4 Task 4.7 — Encrypt API Keys at Rest.

Usage:
    from app.core.crypto import get_cipher

    cipher = get_cipher()
    encrypted = cipher.encrypt("sk-my-secret-key")
    plaintext = cipher.decrypt(encrypted)

Environment variable:
    BIO_AI_ENCRYPTION_KEY — 32-byte hex-encoded master key (64 hex chars).
                            If not set, a deterministic dev-only key is used (NOT for production).

Encrypted format:
    "enc:v1:<base64(nonce + ciphertext + tag)>"

    - nonce: 12 bytes (AES-GCM standard)
    - tag:   16 bytes (appended by AESGCM)
    - The "enc:v1:" prefix allows distinguishing encrypted from plaintext values,
      enabling transparent migration of existing plaintext keys.
"""

import os
import base64
import hashlib
from typing import Optional

from cryptography.hazmat.primitives.ciphers.aead import AESGCM

from app.core.logging import get_logger

logger = get_logger(__name__)

_ENCRYPTED_PREFIX = "enc:v1:"
_DEV_KEY_SEED = "bio-ai-dev-only-do-not-use-in-production"


class FieldCipher:
    """AES-256-GCM field-level cipher for encrypting individual column values."""

    def __init__(self, key: bytes):
        if len(key) != 32:
            raise ValueError("Encryption key must be exactly 32 bytes (256 bits)")
        self._aesgcm = AESGCM(key)

    # ── public API ──────────────────────────────────────────────────

    def encrypt(self, plaintext: str) -> str:
        """Encrypt a plaintext string → ``enc:v1:<base64>`` token.

        Returns the original value unchanged if it is already encrypted.
        """
        if not plaintext:
            return plaintext
        if self.is_encrypted(plaintext):
            return plaintext

        nonce = os.urandom(12)
        ct = self._aesgcm.encrypt(nonce, plaintext.encode("utf-8"), None)
        payload = base64.b64encode(nonce + ct).decode("ascii")
        return f"{_ENCRYPTED_PREFIX}{payload}"

    def decrypt(self, token: str) -> str:
        """Decrypt an ``enc:v1:<base64>`` token → plaintext string.

        Returns the original value unchanged if it is NOT encrypted
        (transparent migration support for legacy plaintext values).
        """
        if not token:
            return token
        if not self.is_encrypted(token):
            return token

        try:
            payload = token[len(_ENCRYPTED_PREFIX):]
            raw = base64.b64decode(payload)
            nonce = raw[:12]
            ct = raw[12:]
            return self._aesgcm.decrypt(nonce, ct, None).decode("utf-8")
        except Exception as e:
            logger.error(f"Failed to decrypt value: {e}")
            raise ValueError("Decryption failed — key mismatch or corrupted data") from e

    @staticmethod
    def is_encrypted(value: str) -> bool:
        """Check whether a value has the encrypted prefix."""
        return value.startswith(_ENCRYPTED_PREFIX) if value else False

    # ── key rotation helper ─────────────────────────────────────────

    def rotate(self, token: str, new_cipher: "FieldCipher") -> str:
        """Re-encrypt a value with a new key.

        Decrypts with *this* cipher, encrypts with *new_cipher*.
        If the value is plaintext, it is simply encrypted with the new cipher.
        """
        plaintext = self.decrypt(token)
        return new_cipher.encrypt(plaintext)


# ── singleton accessor ──────────────────────────────────────────────

_cipher: Optional[FieldCipher] = None


def _derive_dev_key() -> bytes:
    """Derive a deterministic dev-only key (NEVER use in production)."""
    return hashlib.sha256(_DEV_KEY_SEED.encode()).digest()


def get_cipher() -> FieldCipher:
    """Return the global ``FieldCipher`` instance.

    Reads ``BIO_AI_ENCRYPTION_KEY`` from the environment on first call.
    """
    global _cipher
    if _cipher is not None:
        return _cipher

    hex_key = os.environ.get("BIO_AI_ENCRYPTION_KEY", "")
    if hex_key:
        try:
            key = bytes.fromhex(hex_key)
        except ValueError:
            raise ValueError(
                "BIO_AI_ENCRYPTION_KEY must be a 64-character hex string (32 bytes)"
            )
    else:
        logger.warning(
            "BIO_AI_ENCRYPTION_KEY not set — using dev-only key. "
            "DO NOT use this in production!"
        )
        key = _derive_dev_key()

    _cipher = FieldCipher(key)
    return _cipher


def reset_cipher(cipher: Optional[FieldCipher] = None) -> None:
    """Replace the global cipher (for testing)."""
    global _cipher
    _cipher = cipher
