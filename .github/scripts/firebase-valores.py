#!/usr/bin/env python3
"""Gera os recursos do Firebase (o que o plugin google-services faria) a partir do
google-services.json no stdin, só para o pacote com.termux. Sem o plugin no Gradle,
o merge semanal com o upstream não ganha mais um ponto de conflito."""
import json
import sys
from xml.sax.saxutils import escape

PACOTE = "com.termux"
g = json.load(sys.stdin)
cliente = next(c for c in g["client"]
               if c["client_info"]["android_client_info"]["package_name"] == PACOTE)
valores = {
    "google_app_id": cliente["client_info"]["mobilesdk_app_id"],
    "gcm_defaultSenderId": g["project_info"]["project_number"],
    "project_id": g["project_info"]["project_id"],
    "google_api_key": cliente["api_key"][0]["current_key"],
    "google_crash_reporting_api_key": cliente["api_key"][0]["current_key"],
}
if g["project_info"].get("storage_bucket"):
    valores["google_storage_bucket"] = g["project_info"]["storage_bucket"]
print('<?xml version="1.0" encoding="utf-8"?>')
print('<resources xmlns:tools="http://schemas.android.com/tools" tools:keep="@string/*">')
for k, v in valores.items():
    print(f'    <string name="{k}" translatable="false">{escape(str(v))}</string>')
print("</resources>")
