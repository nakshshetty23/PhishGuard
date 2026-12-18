"""Run: py -m pytest backend   (or: py backend/test_app.py)"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from fastapi.testclient import TestClient  # noqa: E402

import app as appmod  # noqa: E402
import features as featmod  # noqa: E402

client = TestClient(appmod.app)
KEYS = {"url", "host", "verdict", "score", "threshold", "factors",
        "impersonates", "guidance", "source", "checked_ms"}


def test_health():
    assert client.get("/health").json()["status"] == "ok"


def test_allowlist_safe():
    r = client.post("/check", json={"url": "https://accounts.google.com/signin"}).json()
    assert KEYS <= r.keys()
    assert r["verdict"] == "safe" and r["source"] == "allowlist"


def test_blocklist_malicious():
    appmod.blocklist.add("evil-test.invalid")
    try:
        r = client.post("/check", json={"url": "http://login.evil-test.invalid/x"}).json()
    finally:
        appmod.blocklist.discard("evil-test.invalid")
    assert r["verdict"] == "malicious" and r["source"] == "blocklist"


def test_model_malicious():
    r = client.post("/check", json={
        "url": "http://paypal.com.secure-login.gq/account/verify"}).json()
    assert KEYS <= r.keys()
    assert r["source"] == "model"
    assert r["verdict"] == "malicious", r
    assert r["impersonates"] == "paypal"
    assert 0 < len(r["factors"]) <= 5
    assert max(f["weight"] for f in r["factors"]) == 1.0


def test_malformed_url_does_not_crash():
    assert client.post("/check", json={"url": "http://[::1/broken"}).status_code == 200


def test_report(tmp_path):
    appmod.REPORT_LOG = tmp_path / "reports.jsonl"
    r = client.post("/report", json={"url": "http://x.tk", "user_verdict": "phishing"})
    assert r.json()["status"] == "recorded"
    assert "x.tk" in appmod.REPORT_LOG.read_text()


def test_bare_root_urls_canonicalized_and_consistent():
    f_no_slash_com = featmod.extract_features("https://eduflourish.com")
    f_slash_com = featmod.extract_features("https://eduflourish.com/")
    assert f_no_slash_com == f_slash_com
    assert f_no_slash_com["path_length"] == 1
    assert f_no_slash_com["num_slash"] == 3

    f_no_slash_in = featmod.extract_features("https://Eduflourish.in")
    f_slash_in = featmod.extract_features("https://Eduflourish.in/")
    assert f_no_slash_in == f_slash_in
    assert f_no_slash_in["path_length"] == 1

    f_query = featmod.extract_features("https://eduflourish.com?x=1")
    f_query_slash = featmod.extract_features("https://eduflourish.com/?x=1")
    assert f_query == f_query_slash
    assert f_query["path_length"] == 1

    r_com_bare = client.post("/check", json={"url": "https://eduflourish.com"}).json()
    r_com_slash = client.post("/check", json={"url": "https://eduflourish.com/"}).json()
    assert r_com_bare["verdict"] == r_com_slash["verdict"] == "safe"
    assert r_com_bare["score"] == r_com_slash["score"]

    r_in_bare = client.post("/check", json={"url": "https://Eduflourish.in"}).json()
    r_in_slash = client.post("/check", json={"url": "https://Eduflourish.in/"}).json()
    assert r_in_bare["verdict"] == r_in_slash["verdict"] == "safe"
    assert r_in_bare["score"] == r_in_slash["score"]

    r_in_noscheme = client.post("/check", json={"url": "Eduflourish.in"}).json()
    assert r_in_noscheme["verdict"] == "safe"


def test_path_length_label_not_misleading_for_minimal_path():
    assert appmod._factor_label("path_length", 0.0) == "Root or minimal path"
    assert appmod._factor_label("path_length", 1.0) == "Root or minimal path"
    assert appmod._factor_label("path_length", 24.0) == "Long path after the site name"


if __name__ == "__main__":
    import pytest
    sys.exit(pytest.main([__file__, "-q"]))
