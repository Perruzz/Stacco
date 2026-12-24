#!/usr/bin/env python3
"""Demo data for the Play Store screenshots and video: a fictional employee, "Giulia".

Writes one stacco.json per scenario into the folder given as first argument:

  fixed_morning   16 Dec 2026, before stamping in (Today greets and the dial waits)
  fixed_entered   16 Dec 2026, in at 08:37 and nothing else yet
  fixed_working   16 Dec 2026 afternoon: in at 08:37, lunch 12:31-13:01, out at 17:07
  fixed_novac     like fixed_working, but 28-31 Dec not yet booked
  fixed_book      like fixed_entered, but 28-31 Dec not yet booked (the video books them)
  shifts_night    shift work, night shift of 15 Dec running (Today at 02:30, dark theme)
  shifts_plan     shift work, the December rota half planned (light theme)
  shifts_night_light  the night shift in the light theme, for the theme switch in the video

Everything is made up. The numbers are tuned so the screens tell a clear story: a hour bank of
+3h 10m that expires on 31 December, a month with office, smart working, a business trip,
two holidays and the Christmas vacation booked.
"""
import json
import random
import sys
from datetime import date, timedelta
from pathlib import Path

TODAY = date(2026, 12, 16)
NAME = sys.argv[2] if len(sys.argv) > 2 else "Giulia"

# Italian national holidays in 2026, plus the patron of Milan (7 December).
HOLIDAYS = {
    date(2026, 1, 1), date(2026, 1, 6), date(2026, 4, 5), date(2026, 4, 6), date(2026, 4, 25),
    date(2026, 5, 1), date(2026, 6, 2), date(2026, 8, 15), date(2026, 10, 4), date(2026, 11, 1),
    date(2026, 12, 7), date(2026, 12, 8), date(2026, 12, 25), date(2026, 12, 26),
}


def hm(h, m):
    return h * 60 + m


def workday(d):
    return d.weekday() < 5 and d not in HOLIDAYS


def office(entry, out_, in_, delta):
    """An office day: entry, a lunch break and the exit that gives [delta] against 8h."""
    brk = max(30, in_ - out_)
    return {"entry": entry, "breakOut": out_, "breakIn": in_, "exit": entry + 480 + brk + delta}


def base(theme="LIGHT"):
    return {
        "schemaVersion": 2,
        "onboardingDone": True,
        "profile": {"name": NAME},
        "work": {
            "mode": "FIXED",
            "dailyMinutes": 480,
            "minDailyMinutes": 420,
            "minBreakMinutes": 30,
            "workDays": [1, 2, 3, 4, 5],
            "italianHolidays": True,
            "patronDay": 1207,
            "shifts": [],
            "dailyByDay": {},
        },
        "bank": {"positiveExpiry": "QUARTERLY", "negativeMustBeRecovered": True,
                 "resetNegativeAtMonthEnd": True, "alertLeadDays": 3},
        "smart": {"allowance": 10, "period": "MONTH"},
        "notifications": {"exitReminder": True, "exitReminderLeadMinutes": 5, "exitTarget": "STANDARD",
                          "liveNotification": True, "bankAlerts": True, "shiftStartReminder": True,
                          "shiftStartLeadMinutes": 30, "updateCheck": False},
        "appearance": {"theme": theme, "dynamicColor": False},
        "days": {},
        "adjustments": [],
        "vacation": {"annualMinutes": 160 * 60, "carryOver": True, "adjustments": {"2026": 24 * 60}},
        "support": {"dismissed": True},
    }


def fixed(scenario):
    rng = random.Random(7)
    data = base()
    days = data["days"]

    # Vacation taken earlier in the year (Easter week and two weeks in August).
    for d in [date(2026, 4, 7), date(2026, 4, 8), date(2026, 4, 9), date(2026, 4, 10)]:
        days[d.isoformat()] = {"type": "VACATION"}
    d = date(2026, 8, 10)
    while d <= date(2026, 8, 21):
        if workday(d):
            days[d.isoformat()] = {"type": "VACATION"}
        d += timedelta(days=1)

    # September to November: mostly office, two smart days a week, a trip now and then.
    deltas = []
    d = date(2026, 9, 1)
    plan = []
    while d < date(2026, 12, 1):
        if workday(d):
            plan.append(d)
        d += timedelta(days=1)
    for d in plan:
        wd = d.weekday()
        key = d.isoformat()
        if d == date(2026, 10, 20):
            days[key] = {"type": "SICK"}
        elif d in (date(2026, 9, 24), date(2026, 10, 29), date(2026, 11, 19)):
            days[key] = {"type": "TRAVEL"}
        elif wd in (1, 3) and rng.random() < 0.8:
            days[key] = {"type": "SMART"}
        else:
            entry = hm(8, 20) + rng.randint(0, 28)
            out_ = hm(12, 25) + rng.randint(0, 25)
            in_ = out_ + rng.choice([30, 30, 30, 35, 40, 45])
            delta = rng.choice([-25, -15, -10, -5, 0, 0, 5, 5, 10, 12, 15, 18, 20, 25, 30])
            rec = office(entry, out_, in_, delta)
            if d == date(2026, 11, 13):  # doctor's appointment: 2h permit, leaves early
                rec = office(hm(8, 30), hm(12, 30), hm(13, 0), -120)
                rec["leaveMinutes"] = 120
                rec["note"] = "Visita medica"
            days[key] = rec
            if d >= date(2026, 10, 1) and d != date(2026, 11, 13):
                deltas.append((key, delta))

    # Tune October and November so that the quarter adds up to +3h 10m on 16 December:
    # 27m in December, +1h of approved overtime, the rest from these two months.
    target = 190 - 27 - 60
    diff = target - sum(x for _, x in deltas)
    i = 0
    while diff != 0:
        key, _ = deltas[-1 - (i % len(deltas))]
        step = max(-5, min(5, diff))
        days[key]["exit"] += step
        diff -= step
        i += 1

    data["adjustments"].append({"id": 1, "date": "2026-11-27", "kind": "MANUAL", "minutes": 60,
                                "note": "Straordinario approvato"})

    # December, the month on screen.
    dec = {
        1: office(hm(8, 32), hm(12, 35), hm(13, 5), 12),
        2: {"type": "SMART"},
        3: {"type": "TRAVEL", "note": "Cliente a Torino"},
        4: office(hm(8, 45), hm(12, 40), hm(13, 10), -20),
        9: office(hm(8, 30), hm(12, 30), hm(13, 0), 0),
        10: {"type": "SMART"},
        11: office(hm(8, 28), hm(12, 33), hm(13, 3), 15),
        14: office(hm(8, 35), hm(12, 30), hm(13, 0), 20),
        15: {"type": "SMART"},
        18: {"type": "SMART"},
        22: {"type": "SMART"},
        24: {"type": "VACATION"},
    }
    if scenario not in ("fixed_novac", "fixed_book"):
        for n in (28, 29, 30, 31):
            dec[n] = {"type": "VACATION"}
    for n, rec in dec.items():
        days[date(2026, 12, n).isoformat()] = rec

    if scenario in ("fixed_entered", "fixed_book"):
        days[TODAY.isoformat()] = {"entry": hm(8, 37)}
    if scenario in ("fixed_working", "fixed_novac"):
        days[TODAY.isoformat()] = {"entry": hm(8, 37), "breakOut": hm(12, 31), "breakIn": hm(13, 1)}
    return data


SHIFTS = [
    {"id": "m", "name": "Mattina", "start": hm(7, 0), "end": hm(14, 0), "breakMinutes": 0, "color": 0},
    {"id": "p", "name": "Pomeriggio", "start": hm(14, 0), "end": hm(21, 0), "breakMinutes": 0, "color": 1},
    {"id": "n", "name": "Notte", "start": hm(21, 0), "end": hm(7, 0), "breakMinutes": 0, "color": 2},
]
SHIFT_NAMES_EN = {"m": "Morning", "p": "Afternoon", "n": "Night"}


def shifts(scenario, english=False):
    rng = random.Random(11)
    data = base("DARK" if scenario == "shifts_night" else "LIGHT")
    data["work"].update({"mode": "SHIFTS", "workDays": [1, 2, 3, 4, 5, 6, 7], "italianHolidays": False,
                         "patronDay": 0, "dailyMinutes": 420, "minDailyMinutes": 420, "minBreakMinutes": 0,
                         "shifts": [dict(s, name=SHIFT_NAMES_EN[s["id"]]) if english else s for s in SHIFTS]})
    days = data["days"]
    rota = ["m", "m", "p", "p", "n", "n", None, None]  # two mornings, two afternoons, two nights, two off
    start = date(2026, 11, 1)
    last = date(2026, 12, 31) if scenario == "shifts_night" else date(2026, 12, 20)
    d = start
    i = 0
    while d <= last:
        sid = rota[i % len(rota)]
        rec = {"shiftId": sid} if sid else {}
        if sid and d < TODAY - timedelta(days=1):
            s = next(x for x in SHIFTS if x["id"] == sid)
            end = s["end"] + (1440 if s["end"] <= s["start"] else 0)
            delta = rng.choice([0, 0, 5, 10, 12, 15, -5, 20])
            rec.update({"entry": s["start"] - rng.randint(0, 6), "exit": end + delta})
            rec["exit"] = max(rec["exit"], end)  # never earlier than the end of the shift
        if rec:
            days[d.isoformat()] = rec
        d += timedelta(days=1)
        i += 1
    if scenario == "shifts_night":
        # The night shift of 15 December is running: in at 20:58.
        days["2026-12-15"] = {"shiftId": "n", "entry": hm(20, 58)}
        days["2026-12-16"] = {"shiftId": "n"}
    return data


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    english = NAME != "Giulia"
    for sc in ["fixed_morning", "fixed_entered", "fixed_working", "fixed_novac", "fixed_book"]:
        data = fixed(sc)
        if english:
            data["adjustments"][0]["note"] = "Approved overtime"
            for rec in data["days"].values():
                if rec.get("note") == "Visita medica":
                    rec["note"] = "Doctor's appointment"
                if rec.get("note") == "Cliente a Torino":
                    rec["note"] = "Client visit in Turin"
        (out / f"{sc}.json").write_text(json.dumps(data, ensure_ascii=False))
    for sc in ["shifts_night", "shifts_plan"]:
        (out / f"{sc}.json").write_text(json.dumps(shifts(sc, english), ensure_ascii=False))
    # The same night, still in the light theme: the video switches it to dark.
    night = shifts("shifts_night", english)
    night["appearance"]["theme"] = "LIGHT"
    (out / "shifts_night_light.json").write_text(json.dumps(night, ensure_ascii=False))
    print("written to", out)


if __name__ == "__main__":
    main()
