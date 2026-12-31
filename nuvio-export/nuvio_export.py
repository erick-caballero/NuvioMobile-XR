#!/usr/bin/env python3
"""Export your Nuvio account to a file that Nuvio XR can import.

Does the same as index.html, for when a browser can't reach the server. Needs only Python 3.8+:

    python3 nuvio_export.py            # asks for your email and password
    python3 nuvio_export.py --keys     # also saves your debrid, TMDB and other API keys

The server, its public key and the export call are the ones Nuvio's own self-host importer uses:
https://github.com/NuvioMedia/self-host/blob/main/scripts/import-account.sh
"""
import argparse
import datetime
import getpass
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request

SERVER = "https://api.nuvio.tv"
PUBLISHABLE_KEY = "sb_publishable_1Clq8rlTVACkdcZuqr6_AD__xUUC_EN"
KEY_PROVIDERS = {"tmdb", "mdblist", "animeskip", "introdb"}


class ExportError(Exception):
    pass


def call(server, key, path, token, body):
    headers = {"apikey": key, "Content-Type": "application/json", "User-Agent": "nuvio-export"}
    if token:
        headers["Authorization"] = "Bearer " + token
    request = urllib.request.Request(server + path, json.dumps(body).encode(), headers, method="POST")
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            text = response.read().decode()
    except urllib.error.HTTPError as error:
        try:
            data = json.loads(error.read().decode())
            detail = data.get("msg") or data.get("error_description") or data.get("message")
        except (ValueError, AttributeError):
            detail = None
        raise ExportError(detail or "The server answered with error %d." % error.code) from error
    except OSError as error:
        raise ExportError("Could not reach the server: %s" % error) from error
    try:
        return json.loads(text) if text else None
    except ValueError as error:
        raise ExportError("The server returned something unreadable.") from error


def export_account(server, key, email, password, include_keys):
    session = call(server, key, "/auth/v1/token?grant_type=password", None, {"email": email, "password": password})
    token = (session or {}).get("access_token")
    if not token:
        raise ExportError("The server did not sign you in.")
    try:
        backup = call(server, key, "/rest/v1/rpc/sync_export_account_backup", token, {})
        if not isinstance(backup, dict) or backup.get("format") != "nuvio_account_backup" or not backup.get("data"):
            raise ExportError("The server returned something that is not a Nuvio backup.")
        if include_keys:
            backup["provider_credentials"] = []
            for profile_id in [row["profile_index"] for row in backup["data"].get("profiles") or []] or [1]:
                rows = call(server, key, "/rest/v1/rpc/sync_pull_provider_credentials", token, {"p_profile_id": profile_id})
                for row in rows or []:
                    if row["provider"] in KEY_PROVIDERS or row["provider"].startswith("debrid:"):
                        backup["provider_credentials"].append({
                            "profile_id": profile_id,
                            "provider": row["provider"],
                            "credential_json": row["credential_json"],
                        })
        return backup
    finally:
        # End only this session. Other devices stay signed in.
        try:
            call(server, key, "/auth/v1/logout?scope=local", token, {})
        except ExportError:
            pass


def main():
    parser = argparse.ArgumentParser(description="Export your Nuvio account to a file that Nuvio XR can import.")
    parser.add_argument("--email")
    parser.add_argument("--keys", action="store_true", help="include debrid, TMDB, MDBList, IntroDB and AnimeSkip keys")
    parser.add_argument("--output", default="nuvio-backup-%s.json" % datetime.date.today().isoformat())
    parser.add_argument("--server", default=SERVER)
    parser.add_argument("--server-key", default=PUBLISHABLE_KEY)
    options = parser.parse_args()

    server = options.server.rstrip("/")
    address = urllib.parse.urlsplit(server)
    if address.scheme != "https" and address.hostname not in ("localhost", "127.0.0.1"):
        sys.exit("The server address has to start with https://, so your password is encrypted on the way.")
    email = options.email or input("Nuvio email: ").strip()
    password = getpass.getpass("Nuvio password: ")
    try:
        backup = export_account(server, options.server_key, email, password, options.keys)
    except ExportError as error:
        sys.exit("Error: %s" % error)

    # Only readable by you: add-on addresses often contain a debrid key.
    with os.fdopen(os.open(options.output, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600), "w", encoding="utf-8") as file:
        json.dump(backup, file)
    for name, rows in backup["data"].items():
        if rows:
            print("  %s: %d" % (name.replace("_", " "), len(rows)))
    if options.keys:
        print("  API keys: %d" % len(backup["provider_credentials"]))
    print("Saved to %s\nKeep it to yourself, and delete it after importing." % options.output)


if __name__ == "__main__":
    main()
