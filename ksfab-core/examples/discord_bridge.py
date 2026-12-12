"""Local, standard-library client for the KSFAB Discord bridge."""

import argparse
import base64
import hashlib
import hmac
import json
import os
import secrets
import time
import urllib.error
import urllib.request

PATH = "/v1/admin"
ACTIONS = ("server.status", "employee.inspect", "employee.difficulty",
           "employee.incidents", "handbook.issue")


def prepare(actor, action, target=None, tier=None, *, timestamp=None, nonce=None):
    """Create a signed request. The actor must come from an authenticated Discord interaction."""
    payload = {"actor": str(actor), "action": action}
    if target is not None:
        payload["target"] = str(target)
    if tier is not None:
        payload["tier"] = tier
    body = json.dumps(payload, separators=(",", ":"), ensure_ascii=True).encode()
    timestamp = str(int(time.time()) if timestamp is None else timestamp)
    nonce = secrets.token_hex(16) if nonce is None else nonce
    encoded = os.environ["KSFAB_DISCORD_BRIDGE_SECRET"]
    secret = base64.urlsafe_b64decode(encoded + "=" * (-len(encoded) % 4))
    canonical = f"POST\n{PATH}\n{timestamp}\n{nonce}\n".encode("ascii") + body
    return body, {
        "Content-Type": "application/json",
        "X-KSFAB-Time": timestamp,
        "X-KSFAB-Nonce": nonce,
        "X-KSFAB-Signature": hmac.new(secret, canonical, hashlib.sha256).hexdigest(),
    }


def send(actor, action, target=None, tier=None, *, port=27631):
    body, headers = prepare(actor, action, target, tier)
    request = urllib.request.Request(f"http://127.0.0.1:{int(port)}{PATH}", body, headers, method="POST")
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    try:
        with opener.open(request, timeout=6) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        return error.code, json.load(error)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("actor", help="Allowed Discord user ID")
    parser.add_argument("action", choices=ACTIONS)
    parser.add_argument("--target", help="Online Minecraft player UUID")
    parser.add_argument("--tier", help="KSFAB tier ID or reset")
    parser.add_argument("--port", type=int, default=27631)
    args = parser.parse_args()
    status, payload = send(args.actor, args.action, args.target, args.tier, port=args.port)
    print(json.dumps(payload, indent=2))
    return 0 if status == 200 else 1


if __name__ == "__main__":
    raise SystemExit(main())
