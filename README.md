# lasso-android

Ferramentas de desenho e seleção por laço (Kotlin), reimplementadas a partir da lógica observada num app iOS.

- `Lasso.kt`: `isStrokeLasso` (decide se um traço é laço; razão área/perímetro).
- `ConcaveHull.kt`: contorno côncavo, port do hull.js (MIT). `concavity` = comprimento máximo de aresta, em pixels.
- `InkView.kt`: caneta, laço, borracha, mover seleção, apagar, cor, desfazer/refazer.
- `MainActivity.kt`: barra de ferramentas.
- O GitHub Actions roda os testes e gera o APK: Actions → Build APK → Artifacts → lasso-apk.
