#!/usr/bin/env python3
"""Walidator danych Pitto (docs/data).

Sprawdza:
- klasy.json: wymagane pola, unikalne id, istniejące pliki klas,
- plik klasy: strukturę planu, godziny i numery lekcji, duplikaty slotów,
- wpisy: unikalne id, znane typy, daty ISO, poprawny numer lekcji.

Użycie:
    python3 tools/validate_json.py             # waliduje docs/data
    python3 tools/validate_json.py sciezka/do/data

Kod wyjścia 0 = dane poprawne, 1 = błędy.
"""

from __future__ import annotations

import json
import re
import sys
from datetime import date
from pathlib import Path

DAYS = {"pon", "wt", "sr", "czw", "pt", "sob", "nd"}
TYPES = {
    "zadanie",
    "kartkowka",
    "sprawdzian",
    "poprawa",
    "odpytywanie",
    "wydarzenie",
    "zmiana",
}
DATE_RE = re.compile(r"^\d{4}-\d{2}-\d{2}$")
TIME_RE = re.compile(r"^\d{2}:\d{2}$")


class Report:
    def __init__(self) -> None:
        self.errors: list[str] = []
        self.warnings: list[str] = []

    def error(self, message: str) -> None:
        self.errors.append(message)

    def warn(self, message: str) -> None:
        self.warnings.append(message)

    def print(self) -> None:
        for warning in self.warnings:
            print(f"OSTRZEŻENIE: {warning}")
        for error in self.errors:
            print(f"BŁĄD: {error}")
        status = "OK" if not self.errors else "NIEPOPRAWNE"
        print(
            f"\nWynik: {status} — {len(self.warnings)} ostrzeżeń, {len(self.errors)} błędów."
        )


def is_date(value: object) -> bool:
    if not isinstance(value, str) or not DATE_RE.match(value):
        return False
    try:
        date.fromisoformat(value)
    except ValueError:
        return False
    return True


def is_time(value: object) -> bool:
    if not isinstance(value, str) or not TIME_RE.match(value):
        return False
    hours, minutes = value.split(":")
    return 0 <= int(hours) <= 23 and 0 <= int(minutes) <= 59


def load_json(path: Path, report: Report) -> dict | None:
    if not path.exists():
        report.error(f"brak pliku {path}")
        return None
    try:
        with path.open(encoding="utf-8") as handle:
            data = json.load(handle)
    except json.JSONDecodeError as exc:
        report.error(f"{path.name}: niepoprawny JSON ({exc})")
        return None
    if not isinstance(data, dict):
        report.error(f"{path.name}: oczekiwano obiektu JSON")
        return None
    return data


def validate_classes(data_dir: Path, report: Report) -> list[str]:
    classes_file = data_dir / "klasy.json"
    data = load_json(classes_file, report)
    if data is None:
        return []

    items = data.get("klasy")
    if not isinstance(items, list) or not items:
        report.error("klasy.json: pole 'klasy' musi być niepustą listą")
        return []

    seen_ids: set[str] = set()
    files: list[str] = []
    for index, item in enumerate(items):
        where = f"klasy.json[klasy/{index}]"
        if not isinstance(item, dict):
            report.error(f"{where}: oczekiwano obiektu")
            continue
        class_id = item.get("id")
        name = item.get("nazwa")
        file_name = item.get("plik")
        if not isinstance(class_id, str) or not class_id.strip():
            report.error(f"{where}: brak pola 'id'")
            continue
        if class_id != class_id.lower():
            report.warn(f"{where}: 'id' powinno być małymi literami ({class_id})")
        if class_id in seen_ids:
            report.error(f"{where}: powtórzone 'id' ({class_id})")
        seen_ids.add(class_id)
        if not isinstance(name, str) or not name.strip():
            report.error(f"{where}: brak pola 'nazwa'")
        if not isinstance(file_name, str) or not file_name.strip():
            report.error(f"{where}: brak pola 'plik'")
            continue
        if not (data_dir / file_name).exists():
            report.error(f"{where}: plik '{file_name}' nie istnieje w {data_dir}")
        files.append(file_name)
    return files


def validate_class(data_dir: Path, file_name: str, report: Report) -> None:
    path = data_dir / file_name
    data = load_json(path, report)
    if data is None:
        return

    where = file_name
    if not isinstance(data.get("klasa"), str) or not data["klasa"].strip():
        report.error(f"{where}: brak pola 'klasa'")
    if data.get("zaktualizowano") is not None and not is_date(data.get("zaktualizowano")):
        report.error(f"{where}: 'zaktualizowano' musi być datą ISO (RRRR-MM-DD)")

    plan = data.get("plan")
    hours_by_number: dict[int, tuple[str, str]] = {}
    if plan is None:
        report.warn(f"{where}: brak sekcji 'plan'")
        plan = {}
    if not isinstance(plan, dict):
        report.error(f"{where}: 'plan' musi być obiektem")
        plan = {}

    for field in ("obowiazuje_od", "obowiazuje_do"):
        value = plan.get(field)
        if value is not None and not is_date(value):
            report.error(f"{where}: plan.{field} musi być datą ISO albo null")

    hours = plan.get("godziny") or []
    if not isinstance(hours, list):
        report.error(f"{where}: plan.godziny musi być listą")
        hours = []
    for index, hour in enumerate(hours):
        spot = f"{where}: plan.godziny[{index}]"
        if not isinstance(hour, dict):
            report.error(f"{spot}: oczekiwano obiektu")
            continue
        number = hour.get("nr")
        if not isinstance(number, int) or number <= 0:
            report.error(f"{spot}: 'nr' musi być dodatnią liczbą")
            continue
        if number in hours_by_number:
            report.error(f"{spot}: powtórzony numer lekcji {number}")
        start, end = hour.get("od"), hour.get("do")
        if not is_time(start):
            report.error(f"{spot}: 'od' musi być godziną HH:MM")
            start = "00:00"
        if not is_time(end):
            report.error(f"{spot}: 'do' musi być godziną HH:MM")
            end = "23:59"
        if start >= end:
            report.error(f"{spot}: 'od' ({start}) nie może być później niż 'do' ({end})")
        hours_by_number[number] = (start, end)

    weeks = plan.get("tygodnie")
    if weeks is not None and not isinstance(weeks, str):
        report.error(f"{where}: plan.tygodnie musi być tekstem albo null")

    lessons = plan.get("lekcje") or []
    if not isinstance(lessons, list):
        report.error(f"{where}: plan.lekcje musi być listą")
        lessons = []
    seen_slots: set[tuple[str, int, str, str]] = set()
    for index, lesson in enumerate(lessons):
        spot = f"{where}: plan.lekcje[{index}]"
        if not isinstance(lesson, dict):
            report.error(f"{spot}: oczekiwano obiektu")
            continue
        day = lesson.get("dzien")
        if day not in DAYS:
            report.error(f"{spot}: 'dzien' musi być jednym z {sorted(DAYS)}")
            continue
        number = lesson.get("nr")
        if not isinstance(number, int) or number <= 0:
            report.error(f"{spot}: 'nr' musi być dodatnią liczbą")
            continue
        if not isinstance(lesson.get("przedmiot"), str) or not lesson["przedmiot"].strip():
            report.error(f"{spot}: brak 'przedmiot'")
        if hours_by_number and number not in hours_by_number:
            report.warn(f"{spot}: numer lekcji {number} nie ma godziny w plan.godziny")
        week = lesson.get("tydzien")
        if week is not None and week not in ("A", "B"):
            report.error(f"{spot}: 'tydzien' musi być null, 'A' albo 'B'")
        group = lesson.get("grupa") or ""
        slot = (day, number, str(group), str(week))
        if slot in seen_slots:
            report.error(
                f"{spot}: duplikat lekcji (dzień {day}, nr {number}, grupa {group or 'brak'}, "
                f"tydzień {week or 'każdy'})"
            )
        seen_slots.add(slot)

    entries = data.get("wpisy") or []
    if not isinstance(entries, list):
        report.error(f"{where}: 'wpisy' musi być listą")
        entries = []
    seen_ids: set[str] = set()
    for index, entry in enumerate(entries):
        spot = f"{where}: wpisy[{index}]"
        if not isinstance(entry, dict):
            report.error(f"{spot}: oczekiwano obiektu")
            continue
        entry_id = entry.get("id")
        if not isinstance(entry_id, str) or not entry_id.strip():
            report.error(f"{spot}: brak 'id'")
        elif entry_id in seen_ids:
            report.error(f"{spot}: powtórzone 'id' ({entry_id})")
        else:
            seen_ids.add(entry_id)
        entry_type = entry.get("typ")
        if entry_type not in TYPES:
            report.error(f"{spot}: 'typ' musi być jednym z {sorted(TYPES)}")
        if not isinstance(entry.get("przedmiot"), str) or not entry["przedmiot"].strip():
            report.error(f"{spot}: brak 'przedmiot'")
        if not is_date(entry.get("data")):
            report.error(f"{spot}: 'data' musi być datą ISO (RRRR-MM-DD)")
        lesson_number = entry.get("lekcja_nr")
        if lesson_number is not None:
            if not isinstance(lesson_number, int) or lesson_number <= 0:
                report.error(f"{spot}: 'lekcja_nr' musi być liczbą dodatnią albo null")
            elif hours_by_number and lesson_number not in hours_by_number:
                report.warn(f"{spot}: 'lekcja_nr' {lesson_number} nie ma godziny w plan.godziny")
        if entry.get("wazne") is not None and not isinstance(entry.get("wazne"), bool):
            report.error(f"{spot}: 'wazne' musi być true/false albo null")


def main(argv: list[str]) -> int:
    data_dir = Path(argv[1]) if len(argv) > 1 else Path(__file__).resolve().parent.parent / "docs" / "data"
    report = Report()

    if not data_dir.is_dir():
        print(f"BŁĄD: katalog {data_dir} nie istnieje")
        return 1

    files = validate_classes(data_dir, report)
    for file_name in files:
        validate_class(data_dir, file_name, report)

    report.print()
    return 0 if not report.errors else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
