#!/usr/bin/env python3
"""Build a TrollStore install link from a direct HTTPS IPA download URL."""
import argparse
from urllib.parse import quote, urlsplit


def install_link(url: str) -> str:
    if any(c.isspace() or ord(c) < 32 for c in url):
        raise ValueError("Encode spaces in the IPA URL before passing it in.")
    parts = urlsplit(url)
    if (parts.scheme != "https" or not parts.hostname or parts.username is not None
            or parts.fragment or not parts.path.lower().endswith(".ipa")):
        raise ValueError("Use a direct HTTPS .ipa URL, not a GitHub Actions artifact or ZIP.")
    return "apple-magnifier://install?url=" + quote(url, safe="")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("ipa_url")
    args = parser.parse_args()
    try:
        print(install_link(args.ipa_url))
    except ValueError as error:
        parser.error(str(error))
