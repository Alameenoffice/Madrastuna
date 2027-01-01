#!/usr/bin/env python3
import datetime
import json
import os
import pathlib
import re
import sys
import time
import urllib.parse
from zoneinfo import ZoneInfo

import requests
from google.auth.transport.requests import Request
from google.oauth2 import service_account

BAGHDAD_TZ = ZoneInfo("Asia/Baghdad")

FIRESTORE_AVAILABLE: bool | None = None


def is_fs_db_missing(resp) -> bool:
    body = (resp.text or '').lower()
    return resp.status_code == 404 and 'database' in body and 'does not exist' in body
ARABIC_DIGITS = str.maketrans("٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹", "01234567890123456789")
SCOPES = [
    "https://www.googleapis.com/auth/userinfo.email",
    "https://www.googleapis.com/auth/firebase.database",
    "https://www.googleapis.com/auth/datastore",
]
ARABIC_WEEKDAYS = {
    0: "الاثنين",
    1: "الثلاثاء",
    2: "الاربعاء",
    3: "الخميس",
    4: "الجمعه",
    5: "السبت",
    6: "الاحد",
}


def norm_digits(val) -> str:
    return str(val or "").translate(ARABIC_DIGITS).strip()


def norm_ar(val) -> str:
    s = norm_digits(val)
    s = re.sub(r"[\u0610-\u061A\u064B-\u065F\u0670]", "", s)
    s = re.sub(r"[أإآ]", "ا", s).replace("ة", "ه").replace("ى", "ي")
    return re.sub(r"\s+", " ", s).strip()


def norm_date_iso(val) -> str:
    s = norm_digits(val).split("T")[0].split(" ")[0]
    s = s.replace("/", "-").replace(".", "-")
    m = re.match(r"^(\d{4})-(\d{1,2})-(\d{1,2})$", s)
    if m:
        y, mo, d = int(m.group(1)), int(m.group(2)), int(m.group(3))
        try:
            return datetime.date(y, mo, d).isoformat()
        except ValueError:
            return ""
    m2 = re.match(r"^(\d{1,2})-(\d{1,2})-(\d{4})$", s)
    if m2:
        d, mo, y = int(m2.group(1)), int(m2.group(2)), int(m2.group(3))
        try:
            return datetime.date(y, mo, d).isoformat()
        except ValueError:
            return ""
    return ""


def parse_time_mins(raw: str, fallback: int) -> int:
    s = norm_digits(raw)
    m = re.search(r"(\d{1,2}):(\d{1,2})", s)
    if not m:
        return fallback
    h, mi = int(m.group(1)), int(m.group(2))
    if 0 <= h <= 23 and 0 <= mi <= 59:
        return h * 60 + mi
    return fallback


def py_wd_to_java_cal(py_wd: int) -> int:
    return ((py_wd + 1) % 7) + 1


def load_firebase_config(sa_project_id: str) -> tuple[str, str]:
    db_url = os.environ.get("FIREBASE_DATABASE_URL", "").strip().rstrip("/")
    proj_id = os.environ.get("FIREBASE_PROJECT_ID", "").strip() or sa_project_id
    models_path = pathlib.Path("app/src/main/java/com/example/model/SchoolModels.kt")
    if models_path.exists() and (not db_url or not proj_id):
        txt = models_path.read_text(encoding="utf-8", errors="ignore")
        if not db_url:
            m = re.search(r'const\s+val\s+DATABASE_URL\s*=\s*"([^"]+)"', txt)
            if m:
                db_url = m.group(1).strip().rstrip("/")
        if not proj_id:
            m2 = re.search(r'const\s+val\s+PROJECT_ID\s*=\s*"([^"]+)"', txt)
            if m2:
                proj_id = m2.group(1).strip()
    if not db_url or not proj_id:
        raise RuntimeError("تعذر تحديد DATABASE_URL أو PROJECT_ID — أضفهما في GitHub Secrets.")
    return db_url, proj_id


def auth_session() -> tuple[requests.Session, str]:
    raw_sa = os.environ.get("FIREBASE_SERVICE_ACCOUNT", "").strip()
    if not raw_sa:
        raise RuntimeError("المتغير السري FIREBASE_SERVICE_ACCOUNT غير مضبوط في GitHub Secrets.")
    sa_info = json.loads(raw_sa)
    creds = service_account.Credentials.from_service_account_info(sa_info, scopes=SCOPES)
    creds.refresh(Request())
    sess = requests.Session()
    sess.headers.update({"Authorization": f"Bearer {creds.token}"})
    return sess, str(sa_info.get("project_id", "")).strip()


def rtdb_get(sess: requests.Session, url: str):
    r = sess.get(url, timeout=20)
    if r.status_code == 404 or r.text.strip() in ("", "null"):
        return None
    r.raise_for_status()
    return r.json()


def fs_doc_url(proj_id: str, school_id: str, col: str) -> str:
    sid = urllib.parse.quote(school_id, safe="")
    return f"https://firestore.googleapis.com/v1/projects/{proj_id}/databases/(default)/documents/schools/{sid}/{col}/state"


def rtdb_col_url(db_url: str, school_id: str, col: str) -> str:
    sid = urllib.parse.quote(school_id, safe="")
    return f"{db_url}/schools/{sid}/{col}.json"


def fetch_envelope(sess: requests.Session, db_url: str, proj_id: str, school_id: str, col: str):
    global FIRESTORE_AVAILABLE
    rtdb_ts, rtdb_payload = -1, None
    try:
        data = rtdb_get(sess, rtdb_col_url(db_url, school_id, col))
        if isinstance(data, dict) and data.get("payloadJson"):
            rtdb_ts = int(data.get("updatedAt") or 0)
            rtdb_payload = str(data.get("payloadJson"))
    except Exception as e:
        print(f"  [تحذير RTDB] {school_id}/{col}: {e}")

    fs_ts, fs_payload = -1, None
    if FIRESTORE_AVAILABLE is not False:
        try:
            r = sess.get(fs_doc_url(proj_id, school_id, col), timeout=20)
            if r.status_code == 200:
                FIRESTORE_AVAILABLE = True
                fields = (r.json() or {}).get("fields") or {}
                pv = (fields.get("payloadJson") or {}).get("stringValue")
                tv = (fields.get("updatedAt") or {}).get("integerValue")
                if pv:
                    fs_ts = int(tv or 0)
                    fs_payload = str(pv)
            elif is_fs_db_missing(r):
                FIRESTORE_AVAILABLE = False
                print("ملاحظة: قاعدة Firestore غير مفعّلة في المشروع — سيعتمد التزامن على Realtime Database فقط.")
        except Exception as e:
            print(f"  [تحذير Firestore] {school_id}/{col}: {e}")

    if fs_payload is not None and fs_ts > rtdb_ts:
        return fs_payload
    if rtdb_payload is not None:
        return rtdb_payload
    return fs_payload


def push_envelope(sess: requests.Session, db_url: str, proj_id: str, school_id: str, col: str, payload_str: str, now_ms: int) -> bool:
    global FIRESTORE_AVAILABLE
    size_bytes = len(payload_str.encode("utf-8"))
    if size_bytes > 950_000:
        print(f"  [تحذير حجم] {school_id}/{col} = {size_bytes} بايت")
    rtdb_body = {"schoolId": school_id, "updatedAt": now_ms, "payloadJson": payload_str}
    r1 = sess.put(rtdb_col_url(db_url, school_id, col), json=rtdb_body, timeout=25)
    r1.raise_for_status()
    if FIRESTORE_AVAILABLE is False:
        return False
    fs_body = {
        "fields": {
            "schoolId": {"stringValue": school_id},
            "updatedAt": {"integerValue": str(now_ms)},
            "payloadJson": {"stringValue": payload_str},
        }
    }
    r2 = sess.patch(fs_doc_url(proj_id, school_id, col), json=fs_body, timeout=25)
    if is_fs_db_missing(r2):
        FIRESTORE_AVAILABLE = False
        print("ملاحظة: قاعدة Firestore غير مفعّلة في المشروع — سيعتمد التزامن على Realtime Database فقط.")
        return False
    r2.raise_for_status()
    FIRESTORE_AVAILABLE = True
    return True


def safe_json(raw: str | None, default):
    if not raw:
        return default
    try:
        parsed = json.loads(raw)
        return parsed if isinstance(parsed, type(default)) else default
    except Exception:
        return default


def is_student_blocked(stu: dict, today_iso: str) -> bool:
    if not stu.get("isActive", True):
        return True
    es = str(stu.get("enrollmentStatus") or "ACTIVE").strip().upper()
    if es in ("EXPELLED", "DEREGISTERED", "TRANSFERRED"):
        return True
    if es == "SUSPENDED_TEMP":
        start_iso = norm_date_iso(stu.get("suspensionStartDate", ""))
        end_iso = norm_date_iso(stu.get("suspensionEndDate", ""))
        if start_iso and today_iso < start_iso:
            return False
        if end_iso and today_iso > end_iso:
            return False
        return True
    return False


def is_leave_covering(req: dict, target_iso: str) -> bool:
    start_iso = norm_date_iso(req.get("leaveDate", ""))
    if not start_iso:
        return False
    try:
        dur = max(1, int(req.get("durationDays", 1) or 1))
        sd = datetime.date.fromisoformat(start_iso)
        td = datetime.date.fromisoformat(target_iso)
        return sd <= td <= (sd + datetime.timedelta(days=dur - 1))
    except Exception:
        return False


def is_date_holiday(date_iso: str, official_dates: set[str], weekly_off_norm: set[str]) -> bool:
    if date_iso in official_dates:
        return True
    try:
        wd = datetime.date.fromisoformat(date_iso).weekday()
        return ARABIC_WEEKDAYS.get(wd, "") in weekly_off_norm
    except Exception:
        return False


def process_school(sess: requests.Session, db_url: str, proj_id: str, school_id: str, now_dt: datetime.datetime, dry_run: bool) -> dict:
    today_iso = now_dt.date().isoformat()
    today_java_wd = py_wd_to_java_cal(now_dt.weekday())
    today_ar_wd = ARABIC_WEEKDAYS[now_dt.weekday()]

    # 1. إعدادات المدرسة (تجاهل المدارس الموقوفة)
    cfg = safe_json(fetch_envelope(sess, db_url, proj_id, school_id, "settings"), {})
    if cfg.get("isSuspended") is True or cfg.get("isActive") is False:
        return {"status": "skip", "reason": "المدرسة موقوفة أو غير فعّالة"}

    # 2. جدول الدوام الخاص بالمدرسة (لا نفرض أي وقت ثابت)
    shift_url = rtdb_col_url(db_url, school_id, "school_shift_schedule")
    shift = rtdb_get(sess, shift_url)
    if not isinstance(shift, dict):
        return {"status": "skip", "reason": "لا يوجد جدول دوام مسجّل"}
    is_cfg = bool(shift["isConfigured"]) if "isConfigured" in shift else int(shift.get("updatedAt") or 0) > 0
    if not is_cfg:
        return {"status": "skip", "reason": "جدول الدوام غير مُثبَّت"}

    if "weekendDays" in shift:
        raw_wk = shift.get("weekendDays") or []
        weekend_days = {int(d) for d in raw_wk if isinstance(d, (int, float)) and 1 <= int(d) <= 7}
    else:
        weekend_days = {6, 7}
    if today_java_wd in weekend_days:
        return {"status": "skip", "reason": "عطلة أسبوعية في جدول دوام المدرسة"}

    start_m = parse_time_mins(str(shift.get("shiftStart", "")), 8 * 60)
    end_m = parse_time_mins(str(shift.get("shiftEnd", "")), 12 * 60 + 30)
    abs_hrs = max(1, min(8, int(shift.get("absenceAfterHours", 2) or 2)))
    deadline_m = min(start_m + abs_hrs * 60, end_m)
    now_m = now_dt.hour * 60 + now_dt.minute
    if now_m < deadline_m:
        dh, dm = divmod(deadline_m, 60)
        return {"status": "skip", "reason": f"لم يحن موعد غياب المدرسة بعد ({dh:02d}:{dm:02d})"}

    # 3. تفعيل الغياب التلقائي من إعدادات الميزات
    feat = safe_json(fetch_envelope(sess, db_url, proj_id, school_id, "feature_settings"), {})
    if feat.get("autoAbsenceEnabled") is False:
        return {"status": "skip", "reason": "الغياب التلقائي معطّل في إعدادات المدرسة"}

    # 4. العطل الرسمية والأسبوعية المسجّلة للمدرسة
    hol = safe_json(fetch_envelope(sess, db_url, proj_id, school_id, "holidays"), {})
    official_dates = {
        norm_date_iso(item.get("dateIso", ""))
        for item in (hol.get("officialHolidays") or [])
        if isinstance(item, dict)
    }
    official_dates.discard("")
    weekly_off_norm = {norm_ar(d) for d in (hol.get("weeklyDaysOff") or []) if str(d).strip()}
    if today_iso in official_dates or today_ar_wd in weekly_off_norm:
        return {"status": "skip", "reason": "عطلة رسمية أو أسبوعية مسجّلة للمدرسة"}

    # 5. جلب الطلبة + الحضور + الإجازات الموافَق عليها
    students = safe_json(fetch_envelope(sess, db_url, proj_id, school_id, "honor_roll"), [])
    attendance = safe_json(fetch_envelope(sess, db_url, proj_id, school_id, "attendance"), [])
    leaves = safe_json(fetch_envelope(sess, db_url, proj_id, school_id, "leave_requests"), [])
    if not students:
        return {"status": "skip", "reason": "لا يوجد طلبة مسجّلين"}

    approved_leave_ids = {
        str(req.get("studentId", "")).strip()
        for req in leaves
        if isinstance(req, dict)
        and str(req.get("status", "")).strip().upper() == "APPROVED"
        and is_leave_covering(req, today_iso)
    }
    recorded_att_ids = {
        str(e.get("studentId", "")).strip()
        for e in attendance
        if isinstance(e, dict)
        and norm_date_iso(e.get("date", "")) == today_iso
        and str(e.get("status", "")).strip().upper() not in ("", "UNRECORDED", "HOLIDAY")
    }
    auto_absent_att_ids = {
        str(e.get("studentId", "")).strip()
        for e in attendance
        if isinstance(e, dict)
        and norm_date_iso(e.get("date", "")) == today_iso
        and str(e.get("status", "")).strip().upper() == "ABSENT"
        and "احتساب غياب تلقائي" in str(e.get("note", ""))
    }

    unrecorded = []
    heal_only = []
    for stu in students:
        if not isinstance(stu, dict):
            continue
        stu_sid = str(stu.get("schoolId") or "").strip()
        if stu_sid and stu_sid != school_id:
            continue
        if is_student_blocked(stu, today_iso):
            continue
        sid = str(stu.get("id") or "").strip()
        if not sid or sid in approved_leave_ids:
            continue
        raw_daily = stu.get("dailyAttendance") if isinstance(stu.get("dailyAttendance"), dict) else {}
        norm_daily = {norm_date_iso(k): str(v).strip().upper() for k, v in raw_daily.items() if norm_date_iso(k)}
        daily_st = norm_daily.get(today_iso, "")
        today_st = str(stu.get("todayStatus", "")).strip().upper() if norm_date_iso(stu.get("todayStatusDate", "")) == today_iso else ""
        stu_has_recorded = (daily_st not in ("", "UNRECORDED", "HOLIDAY")) or (today_st not in ("", "UNRECORDED", "HOLIDAY"))
        if sid in recorded_att_ids:
            if sid in auto_absent_att_ids and not stu_has_recorded:
                heal_only.append(stu)
            continue
        if stu_has_recorded:
            continue
        unrecorded.append(stu)

    if not unrecorded and not heal_only:
        return {"status": "ok", "count": 0, "reason": "جميع الطلبة مرصودون أو مجازون"}

    if dry_run:
        target = unrecorded + heal_only
        sample = ", ".join(str(s.get("studentName", "?")) for s in target[:5])
        return {"status": "dry_run", "count": len(target), "reason": f"سيُحتسب/يُستكمل غيابهم (عينة: {sample})"}

    target_students = unrecorded + heal_only
    target_ids = {str(s.get("id", "")).strip() for s in target_students}
    unrec_ids = {str(s.get("id", "")).strip() for s in unrecorded}
    merged_att = attendance
    if unrecorded:
        note_txt = "احتساب غياب تلقائي بعد انتهاء مهلة الدوام المحددة للمدرسة"
        new_entries = [
            {
                "id": f"attendance_{today_iso}_{str(s.get('id', '')).strip()}",
                "studentId": str(s.get("id", "")).strip(),
                "studentName": str(s.get("studentName", "")),
                "gradeClass": str(s.get("gradeClass", "")),
                "sectionName": str(s.get("sectionName", "")),
                "date": today_iso,
                "status": "ABSENT",
                "note": note_txt,
                "schoolId": school_id,
            }
            for s in unrecorded
        ]
        remaining_att = [
            e for e in attendance
            if not (
                isinstance(e, dict)
                and str(e.get("studentId", "")).strip() in unrec_ids
                and norm_date_iso(e.get("date", "")) == today_iso
            )
        ]
        merged_att = new_entries + remaining_att

    for stu in students:
        if not isinstance(stu, dict):
            continue
        if str(stu.get("id", "")).strip() in target_ids:
            raw_daily = stu.get("dailyAttendance") if isinstance(stu.get("dailyAttendance"), dict) else {}
            new_daily = {}
            for k, v in raw_daily.items():
                nk = norm_date_iso(k)
                if nk and str(v).strip():
                    new_daily[nk] = str(v).strip().upper()
            new_daily[today_iso] = "ABSENT"
            stu["dailyAttendance"] = new_daily
            prev_date = norm_date_iso(stu.get("todayStatusDate", ""))
            if not prev_date or prev_date <= today_iso:
                stu["todayStatus"] = "ABSENT"
                stu["todayStatusDate"] = today_iso
            stu["absenceDays"] = sum(
                1 for dk, dv in new_daily.items()
                if dv == "ABSENT" and not is_date_holiday(dk, official_dates, weekly_off_norm)
            )

    now_ms = int(time.time() * 1000)
    fs_ok = False
    if unrecorded:
        fs_ok = push_envelope(sess, db_url, proj_id, school_id, "attendance", json.dumps(merged_att, ensure_ascii=False, separators=(",", ":")), now_ms)
    fs_ok2 = push_envelope(sess, db_url, proj_id, school_id, "honor_roll", json.dumps(students, ensure_ascii=False, separators=(",", ":")), now_ms)
    synced_where = "RTDB وFirestore" if (fs_ok or fs_ok2) else "Realtime Database"
    action_lbl = "استكمال مزامنة ملف الطالب" if (not unrecorded and heal_only) else "تم توثيق الغياب"
    return {"status": "updated", "count": len(target_students), "reason": f"{action_lbl} في {synced_where}"}

def main():
    dry_run = os.environ.get("DRY_RUN", "true").strip().lower() != "false"
    now_dt = datetime.datetime.now(BAGHDAD_TZ)
    mode_label = "DRY_RUN (فحص آمن بدون تعديل)" if dry_run else "LIVE (كتابة فعلية)"
    print(f"=== Auto-Absence Cron | {now_dt.isoformat()} | {mode_label} ===")

    sess, sa_proj = auth_session()
    db_url, proj_id = load_firebase_config(sa_proj)
    keys_map = rtdb_get(sess, f"{db_url}/schools.json?shallow=true") or {}
    school_ids = sorted(k for k in keys_map.keys() if k and not str(k).startswith("_"))
    print(f"عدد المدارس المكتشفة: {len(school_ids)}")

    had_error = False
    for sid in school_ids:
        try:
            res = process_school(sess, db_url, proj_id, sid, now_dt, dry_run)
            print(f"• [{sid}] {res['status']} | count={res.get('count', 0)} | {res['reason']}")
        except Exception as e:
            had_error = True
            print(f"• [{sid}] ERROR | {e}")

    if had_error:
        sys.exit(1)


if __name__ == "__main__":
    main()
