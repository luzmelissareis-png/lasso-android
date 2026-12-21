# lasso-android

Detecção de laço em traço e contorno côncavo da seleção (Kotlin), reimplementados a partir da lógica observada.

- `Lasso.kt`: `isStrokeLasso` (decide se um traço é laço; razão área/perímetro).
- `ConcaveHull.kt`: contorno côncavo, port do hull.js (MIT). `concavity` = comprimento máximo de aresta, em pixels.
- O GitHub Actions roda os testes e gera o APK: Actions → Build APK → Artifacts → lasso-apk.
