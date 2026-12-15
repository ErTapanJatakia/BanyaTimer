#!/usr/bin/env python3
"""Scan every Kotlin source in the isolated QA variant for prohibited collection paths."""
from __future__ import annotations

import re
from pathlib import Path

FORBIDDEN_PATTERNS = {
    "Android logging": r"\b(?:android\.util\.Log|Log\.[vdiwe]|println)\s*(?:\.|\()",
    "preferences or local databases": r"\b(?:getSharedPreferences|SharedPreferences|SQLiteDatabase|RoomDatabase|SessionDao|SessionEntity)\b",
    "content or account/device services": r"\b(?:ContentResolver|TelephonyManager|LocationManager|AdvertisingIdClient|FirebaseAnalytics|AppSetId)\b",
    "device identifiers": r"\b(?:ANDROID_ID|Build\.(?:SERIAL|DEVICE|MODEL|FINGERPRINT)|getDeviceId|getImei|getSubscriberId|getLine1Number|getMacAddress)\b",
    "external app storage": r"\bgetExternalFilesDir\s*\(",
    "cleartext or raw network clients": r"\b(?:HttpURLConnection|OkHttpClient|Retrofit|WebSocket)\b",
}

def verify(root: Path) -> list[str]:
    source_root = root / "diagnostics/src/qa"
    if not source_root.is_dir():
        return ["QA source set is missing."]
    sources = sorted(source_root.rglob("*.kt"))
    if not sources:
        return ["QA source set contains no Kotlin sources."]
    errors: list[str] = []
    for source in sources:
        content = source.read_text(encoding="utf-8", errors="ignore")
        relative = source.relative_to(root).as_posix()
        for label, pattern in FORBIDDEN_PATTERNS.items():
            if re.search(pattern, content):
                errors.append(f"{relative}: prohibited {label} access detected.")
    return errors
