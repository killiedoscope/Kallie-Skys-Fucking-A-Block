"""Validate bundled quests and advancements without starting Minecraft."""

import argparse
from collections import Counter
import json
from pathlib import Path
import re
from zipfile import ZipFile


RESOURCES = Path(__file__).resolve().parents[1] / "src/main/resources"
ID = re.compile(r"[a-z0-9_]{1,48}")
RESOURCE = re.compile(r"[a-z0-9_.-]+:[a-z0-9_./-]+")
KINDS = {"acknowledge", "advancement", "craft", "kill", "milestone", "obtain"}


def unique_object(entries):
    result = {}
    for key, value in entries:
        if key in result:
            raise ValueError(f"duplicate JSON property {key}")
        result[key] = value
    return result


def load(path):
    try:
        return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_object)
    except (OSError, ValueError) as error:
        raise ValueError(f"{path}: {error}") from error


def require(condition, message):
    if not condition:
        raise ValueError(message)


def validate_quests(rows):
    quests = {}
    for quest in rows:
        key = quest["id"]
        kind = quest["kind"]
        target = quest["target"]
        count = quest["count"]
        dependencies = quest["requires"]
        require(isinstance(key, str) and ID.fullmatch(key) and key not in quests, f"Invalid or duplicate quest ID: {key}")
        for field, limit in (("chapter", 64), ("title", 96), ("description", 512)):
            value = quest[field]
            require(isinstance(value, str) and value.strip() and len(value) <= limit, f"{key}: invalid {field}")
        require(kind in KINDS, f"{key}: unknown objective {kind}")
        require(type(count) is int and 1 <= count <= 10_000, f"{key}: invalid objective count")
        require(isinstance(dependencies, list) and len(dependencies) <= 32 and len(set(dependencies)) == len(dependencies),
                f"{key}: invalid prerequisites")
        if kind == "acknowledge":
            require(count == 1 and target == "", f"{key}: invalid acknowledgement objective")
        elif kind == "milestone":
            require(count == 1 and target == "renewable_stone", f"{key}: unknown milestone")
        elif not (kind == "kill" and target == "*"):
            require(isinstance(target, str) and RESOURCE.fullmatch(target), f"{key}: invalid target")
            if kind == "advancement":
                require(count == 1, f"{key}: an advancement objective requires count 1")
        reward = quest["reward"]
        amount = quest["rewardCount"]
        require(type(amount) is int and 0 <= amount <= 64, f"{key}: invalid reward count")
        require(not amount or (
            isinstance(reward, str) and RESOURCE.fullmatch(reward)
            and reward not in {"minecraft:air", "ksfab_core:employee_handbook"}
        ), f"{key}: invalid reward")
        quests[key] = quest

    def visit(key, active):
        require(key in quests, f"Missing prerequisite {key}")
        require(key not in active, f"Circular prerequisite at {key}")
        if key in visited:
            return
        active.add(key)
        for dependency in quests[key]["requires"]:
            parent = quests.get(dependency)
            if parent is not None and parent.get("mod"):
                require(parent["mod"] == quests[key].get("mod"),
                        f"{key}: prerequisite {dependency} can disappear when its mod is absent")
            visit(dependency, active)
        active.remove(key)
        visited.add(key)

    visited = set()
    for key in quests:
        visit(key, set())
    return quests


def validate_advancements():
    advancements = {}
    for path in (RESOURCES / "data/ksfab_core/advancement").rglob("*.json"):
        data = load(path)
        criteria = data.get("criteria", {})
        require(criteria and all(RESOURCE.fullmatch(value.get("trigger", "")) for value in criteria.values()),
                f"{path}: invalid criteria")
        require(all(criterion in criteria for group in data.get("requirements", []) for criterion in group),
                f"{path}: invalid requirements")
        advancements["ksfab_core:" + path.relative_to(RESOURCES / "data/ksfab_core/advancement").with_suffix("").as_posix()] = data
    return advancements


def verify_installed(quests, advancements, mods):
    """Cross-check new modded content against exact installed assets and advancement resources."""
    entries = set()
    for jar in sorted(mods.glob("*.jar")):
        with ZipFile(jar) as archive:
            entries.update(archive.namelist())
    for quest in quests.values():
        if not quest["id"].startswith(("ie_", "storage_", "automation_", "pressure_", "magic_", "enhancement_", "power_", "digital_")) or quest["kind"] == "acknowledge":
            continue
        namespace, name = quest["target"].split(":", 1)
        if quest["kind"] == "advancement":
            reference = f"data/{namespace}/advancement/{name}.json"
        else:
            reference = f"assets/{namespace}/models/item/{name}.json"
        require(reference in entries, f"{quest['id']}: installed JARs lack {reference}")

    for identifier, advancement in advancements.items():
        icon = advancement.get("display", {}).get("icon", {}).get("id", "")
        if icon and not icon.startswith(("minecraft:", "ksfab_core:")):
            namespace, name = icon.split(":", 1)
            reference = f"assets/{namespace}/models/item/{name}.json"
            require(reference in entries, f"{identifier}: installed JARs lack {reference}")


def main():
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("--mods", type=Path, help="Cross-check quest and advancement references against installed JARs")
    options = args.parse_args()
    for path in RESOURCES.rglob("*.json"):
        load(path)
    advancement_catalog = validate_advancements()
    quests = validate_quests(row for path in sorted((RESOURCES / "data/ksfab_core/employee_quests").glob("*.json"))
                             for row in load(path))
    for quest in quests.values():
        if quest["kind"] == "advancement" and quest["target"].startswith("ksfab_core:"):
            require(quest["target"] in advancement_catalog, f"{quest['id']}: missing local advancement")
    if options.mods:
        verify_installed(quests, advancement_catalog, options.mods)
    for chapter, count in Counter(q["chapter"] for q in quests.values()).items():
        print(f"{count:3}  {chapter}")
    print(f"{len(quests)} quests, {len(advancement_catalog)} KSFAB advancements")


if __name__ == "__main__":
    try:
        main()
    except (ValueError, KeyError, TypeError) as error:
        raise SystemExit(f"Content validation failed: {error}") from error
