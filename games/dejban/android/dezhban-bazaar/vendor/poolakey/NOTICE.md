# Vendored Cafe Bazaar Poolakey SDK

Source: <https://github.com/cafebazaar/Poolakey> at commit `f48fff5`
(tag `f48fff5`, the latest release tag at time of vendoring, 2026-12).

License: Apache License, Version 2.0 (see LICENSE in this directory).
Copyright Cafe Bazaar.

The build file (`build.gradle.kts`) was rewritten for this repository:
- native android library build with AGP 8.2.0 / Kotlin 1.9.20 / compileSdk 34
- upstream dokka/detekt/publishing plugins were dropped
- the certificate fingerprints from upstream `bazaar.properties` are inlined
  into `buildConfigField`s (they are the public signing fingerprints of the
  Cafe Bazaar apps; they are not secret)
- the deprecated `package=` attribute was removed from the manifest
  (AGP `namespace` is used instead)

No Kotlin sources were modified. If Poolakey is updated upstream, re-vendor
by replacing src/ with the new tag and copying the new certificate hashes
into the buildConfigField values.
