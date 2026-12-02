#!/usr/bin/env python3
"""Exercise the report-to-repair flow on a disposable, seeded database."""

from concurrent.futures import ThreadPoolExecutor
import json
import os
from threading import Barrier
import urllib.error
import urllib.request

BASE = os.environ.get("SF_API_URL", "http://127.0.0.1:8081/api").rstrip("/")


def call(method, path, body=None, token=None, *, expected=200):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=10) as response:
            status, result = response.status, json.load(response)
    except urllib.error.HTTPError as error:
        status, result = error.code, json.load(error)
    allowed = expected if isinstance(expected, tuple) else (expected,)
    assert status in allowed, (method, path, status, result)
    return result


def login(email, role):
    user = call("POST", "/auth/login", {"email": email, "password": "demo1234"})
    assert user["role"] == role, user
    return user["token"]


def concurrent(fn, tokens):
    ready = Barrier(len(tokens))

    def run(token):
        ready.wait(timeout=10)
        return fn(token)

    with ThreadPoolExecutor(max_workers=len(tokens)) as pool:
        return list(pool.map(run, tokens))


def main():
    student_a = login("student1@connect.hku.hk", "STUDENT")
    student_b = login("student2@connect.hku.hk", "STUDENT")
    staff = login("estates@hku.hk", "MAINTENANCE")
    students = (student_a, student_b)
    before = {token: call("GET", "/auth/me", token=token) for token in students}

    buildings = call("GET", "/buildings")
    assert len(buildings) == 4, buildings
    campus = next(building for building in buildings if building["code"] == "CW")
    rooms = call("GET", f"/buildings/{campus['id']}/rooms")
    room_id = next(room["id"] for room in rooms if room["code"] == "L1-A")
    room_path = f"/rooms/{room_id}"
    room = call("GET", room_path)
    untouched = [
        socket for seat in room["seats"] for socket in seat["sockets"]
        if socket["state"] == "UNKNOWN" and socket["lastReportAt"] is None
    ]
    assert len(untouched) >= 2, "Use a freshly seeded demo/test database"
    socket_id, duplicate_id = (socket["id"] for socket in untouched[:2])
    report_path = f"/sockets/{socket_id}/report"
    repair_path = f"/sockets/{socket_id}/repair"
    fault = {"state": "NO_POWER"}

    assert call("GET", "/maintenance/queue", token=student_a, expected=403)["code"] == "FORBIDDEN"
    assert call("POST", report_path, fault, expected=401)["code"] == "UNAUTHORISED"
    assert call("POST", report_path, {"state": "BROKEN"}, student_a, expected=400)["code"] == "BAD_STATE"

    competing = concurrent(lambda token: call("POST", report_path, fault, token), students)
    saved, flipped = sorted(competing, key=lambda result: result["flipped"])
    assert not saved["flipped"] and saved["socket"]["state"] == "UNKNOWN", saved
    assert flipped["flipped"] and flipped["socket"]["state"] == "NO_POWER", flipped
    assert flipped["socket"]["lastReportAt"], flipped
    for token in students:
        assert call("POST", report_path, fault, token, expected=429)["code"] == "TOO_SOON"

    duplicate_path = f"/sockets/{duplicate_id}/report"
    duplicate = concurrent(
        lambda token: call("POST", duplicate_path, fault, token, expected=(200, 429)),
        (student_a, student_a),
    )
    assert sum(item.get("code") == "TOO_SOON" for item in duplicate) == 1, duplicate
    assert sum(item.get("flipped") is False for item in duplicate) == 1, duplicate

    queue = call("GET", "/maintenance/queue", token=staff)
    assert next(row for row in queue if row["socketId"] == socket_id)["reporters"] == 2, queue
    assert call("POST", repair_path, {"note": "x" * 201}, staff, expected=400)["code"] == "BAD_NOTE"
    repaired, retry = concurrent(
        lambda token: call("POST", repair_path, {"note": "Replaced the socket plate"}, token),
        (staff, staff),
    )
    assert repaired["state"] == "REPAIRED", repaired
    assert repaired["lastCheckedAt"] == retry["lastCheckedAt"], (repaired, retry)
    assert repaired["lastReportAt"], repaired

    queue = call("GET", "/maintenance/queue", token=staff)
    assert all(row["socketId"] != socket_id for row in queue), queue
    room = call("GET", room_path, token=student_a)
    read_back = next(socket for seat in room["seats"] for socket in seat["sockets"] if socket["id"] == socket_id)
    assert read_back["state"] == "REPAIRED" and read_back["myReportsToday"] == 1, read_back
    for token in students:
        account = call("GET", "/auth/me", token=token)
        assert account["confirmed"] == before[token]["confirmed"] + 1, account
        assert account["refuted"] == before[token]["refuted"], account
        assert account["weight"] > before[token]["weight"], account

    print("Catalog, role checks, concurrent reports, rate limit, repair retry and reputation: passed")


if __name__ == "__main__":
    main()
