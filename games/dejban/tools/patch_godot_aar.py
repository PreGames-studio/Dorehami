#!/usr/bin/env python3
"""Replace 64-bit native libraries inside a Godot 4.3 Android build-template AAR.

The Godot Gradle build (android/build) consumes the prebuilt
``godot-lib.template_{debug,release}.aar`` archives instead of the prebuilt
APK templates. To keep the same 16 KiB-aligned native libraries that the APK
pipeline produces, this script swaps ``jni/<abi>/libgodot_android.so`` and
``jni/<abi>/libc++_shared.so`` inside the AAR with the rebuilt libraries,
validates them, and rewrites the archive atomically.
"""
from __future__ import annotations

from collections import Counter
from copy import copy
from pathlib import Path
import shutil
import sys
import tempfile
from zipfile import ZipFile

from verify_elf_16kb import validate_elf

LIBRARIES = ("libgodot_android.so", "libc++_shared.so")
ABIS = ("arm64-v8a", "x86_64")


def patch_aar(aar: Path, libraries: Path) -> None:
    if not aar.is_file():
        raise ValueError(f"AAR not found: {aar}")
    replacements = {
        f"jni/{abi}/{name}": libraries / abi / name
        for abi in ABIS
        for name in LIBRARIES
    }
    for name, file in replacements.items():
        if not file.is_file() or file.stat().st_size == 0:
            raise ValueError(f"Missing rebuilt library: {file}")
        abi = name.split("/")[1]
        try:
            validate_elf(file, abi)
        except Exception as error:  # noqa: BLE001 - report any validation failure
            raise ValueError(f"Invalid rebuilt library {file}: {error}") from error

    with ZipFile(aar) as source:
        items = source.infolist()
        counts = Counter(item.filename for item in items)
        duplicates = [name for name, count in counts.items() if count != 1]
        if duplicates:
            raise ValueError(f"Duplicate AAR entries: {duplicates}")

        # The Godot template AAR must contain exactly one copy of each 64-bit library.
        for name in replacements:
            if name not in counts:
                raise ValueError(f"Missing AAR entry: {name}")

        with tempfile.NamedTemporaryFile(
            dir=aar.parent, prefix=".dezhban-aar-", delete=False
        ) as temporary:
            temp_path = Path(temporary.name)
        try:
            with ZipFile(temp_path, "w", allowZip64=True) as result:
                result.comment = source.comment
                for item in items:
                    with result.open(copy(item), "w") as destination:
                        if item.filename in replacements:
                            with replacements[item.filename].open("rb") as replacement:
                                shutil.copyfileobj(replacement, destination)
                        else:
                            with source.open(item) as original:
                                shutil.copyfileobj(original, destination)
            temp_path.replace(aar)
        finally:
            temp_path.unlink(missing_ok=True)
    print(f"Patched {aar} with 16 KiB-aligned ARM64 and x86_64 libraries.")


def main() -> int:
    if len(sys.argv) != 3:
        print(f"Usage: {sys.argv[0]} AAR LIBRARY_DIR", file=sys.stderr)
        return 2
    aar, libraries = map(Path, sys.argv[1:])
    try:
        patch_aar(aar, libraries)
    except ValueError as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
