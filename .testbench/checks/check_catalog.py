"""Static integrity checks for AppKit: module layout, version catalog, theme and permission invariants.

Runs in well under a second with no Gradle, emulator or network. Exit code 0 = all checks pass.
"""

from __future__ import annotations

import re
import sys
import tomllib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SKIP_DIRS = {"build", "tmp", ".gradle", ".testbench", ".git", ".idea", "node_modules"}

failures: list[str] = []


def fail(msg: str) -> None:
    failures.append(msg)


def ok(msg: str) -> None:
    print(f"ok   {msg}")


def kt_files(under: Path):
    for path in under.rglob("*.kt"):
        if not SKIP_DIRS.intersection(path.relative_to(ROOT).parts):
            yield path


def settings_modules() -> list[str]:
    text = (ROOT / "settings.gradle.kts").read_text(encoding="utf-8")
    return re.findall(r'include\(":([^"]+)"\)', text)


def check_modules() -> list[str]:
    modules = settings_modules()
    if len(modules) != len(set(modules)):
        fail("settings.gradle.kts: duplicate include() entries")
    for name in modules:
        module_dir = ROOT / name
        if not module_dir.is_dir():
            fail(f"module {name}: directory missing")
        elif not (module_dir / "build.gradle.kts").is_file():
            fail(f"module {name}: build.gradle.kts missing")
    if not failures:
        ok(f"{len(modules)} modules in settings.gradle.kts have dir + build.gradle.kts")
    return modules


def check_catalog(modules: list[str]) -> None:
    toml_path = ROOT / "gradle" / "libs.versions.toml"
    try:
        # tomllib rejects duplicate keys within a table, which is the duplicate check.
        data = tomllib.loads(toml_path.read_text(encoding="utf-8"))
    except tomllib.TOMLDecodeError as err:
        fail(f"libs.versions.toml does not parse: {err}")
        return
    versions = data.get("versions", {})
    libraries = data.get("libraries", {})

    dangling = []
    for alias, spec in libraries.items():
        if isinstance(spec, dict) and "version" in spec and "ref" in spec["version"]:
            ref = spec["version"]["ref"]
            if ref not in versions:
                dangling.append(f"{alias} -> {ref}")
    if dangling:
        fail("libs.versions.toml: version.ref without a [versions] entry: " + ", ".join(dangling))
    else:
        ok(f"libs.versions.toml parses; {len(libraries)} libraries, all version refs resolve")

    published = {
        spec["module"].split(":", 1)[1]
        for alias, spec in libraries.items()
        if isinstance(spec, dict) and spec.get("module", "").startswith("com.github.raghavsatyadev.AppKit:")
    }
    expected = set(modules) - {"catalog"}
    if published != expected:
        missing = sorted(expected - published)
        extra = sorted(published - expected)
        fail(f"appkit-* catalog entries out of sync with settings: missing={missing} extra={extra}")
    else:
        ok(f"catalog lists all {len(published)} AppKit library modules (catalog itself excluded)")


def check_theme_invariants() -> None:
    mode_file = ROOT / "theme-reveal" / "src" / "commonMain" / "kotlin" / "io" / "github" / "raghavsatyadev" / "appkit" / "theme" / "AppThemeMode.kt"
    if not mode_file.is_file():
        fail("AppThemeMode.kt not found in theme-reveal commonMain")
        return
    body = mode_file.read_text(encoding="utf-8")
    entries = re.search(r"enum class AppThemeMode\s*\{\s*([^}]*?);", body, re.S)
    names = [n.strip() for n in entries.group(1).split(",")] if entries else []
    if names != ["LIGHT", "DARK"]:
        fail(f"AppThemeMode must be exactly LIGHT, DARK; found {names}")
    else:
        ok("AppThemeMode has exactly LIGHT and DARK (no follow-system value)")

    # UI code must never offer a follow-system choice. Legacy strings are allowed only in the
    # storage coercion inside AppThemeMode.kt itself.
    banned = re.compile(r'"Follow System"|Follow System|AppThemeMode\.SYSTEM|"System theme"', re.I)
    offenders = []
    for path in kt_files(ROOT):
        if path == mode_file:
            continue
        for lineno, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if line.lstrip().startswith(("*", "//", "/*")):
                continue  # KDoc/comments may say "no follow-system mode"
            if banned.search(line):
                offenders.append(f"{path.relative_to(ROOT)}:{lineno}")
    if offenders:
        fail("follow-system theme option found in UI code: " + ", ".join(offenders))
    else:
        ok("no 'Follow System' theme option in any .kt source")


def check_install_permissions() -> None:
    # Play-safe rule: the library never declares install/delete-package permissions; each app
    # declares them only in its non-Play variant, so only the installer module's manifest is inspected.
    risky = re.compile(r"REQUEST_INSTALL_PACKAGES|REQUEST_DELETE_PACKAGES|UPDATE_PACKAGES_WITHOUT_USER_ACTION")
    offenders = []
    for manifest in ROOT.rglob("AndroidManifest.xml"):
        if SKIP_DIRS.intersection(manifest.relative_to(ROOT).parts):
            continue
        for lineno, line in enumerate(manifest.read_text(encoding="utf-8").splitlines(), 1):
            if "<uses-permission" in line and risky.search(line):
                offenders.append(f"{manifest.relative_to(ROOT)}:{lineno}")
    if offenders:
        fail("install/delete permission declared in a library manifest (must stay in apps): " + ", ".join(offenders))
    else:
        ok("no library manifest declares REQUEST_INSTALL_PACKAGES / REQUEST_DELETE_PACKAGES")


def main() -> int:
    modules = check_modules()
    check_catalog(modules)
    check_theme_invariants()
    check_install_permissions()
    if failures:
        print("\nFAILURES:")
        for msg in failures:
            print(f"FAIL {msg}")
        return 1
    print("\nall static checks passed")
    return 0


if __name__ == "__main__":
    sys.exit(main())
