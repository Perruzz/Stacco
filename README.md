<!--
  Questa pagina parla la lingua di chi la apre: italiano se il browser è in italiano, inglese in ogni altro caso.
  Lo fanno le tavole in docs/readme/: ognuna contiene i due testi e il browser mostra il suo.
  Per cambiare una frase: docs/readme/build.py, poi `python3 docs/readme/build.py`.

  This page speaks the reader's language: Italian if the browser is in Italian, English otherwise.
  The panels in docs/readme/ do it: each one holds both texts and the browser shows its own.
  To change a sentence: docs/readme/build.py, then `python3 docs/readme/build.py`.
-->

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/hero-m.svg">
  <img src="docs/readme/hero.svg" width="100%" alt="Stacco. Sai sempre a che ora stacchi: app Android per timbrature, pausa pranzo e banca ore. — Always know when you can leave: an Android app for badge stamps, lunch breaks and your hour bank.">
</picture>

<div align="center">
  <br>
  <a href="https://github.com/Perruzz/Stacco/releases/latest/download/Stacco.apk"><img src="docs/readme/download.svg" width="300" alt="Scarica l'APK — Download the APK"></a>
  <br><br>

[![Release](https://img.shields.io/github/v/release/Perruzz/Stacco?style=flat-square&color=0E6E50&label=Stacco)](https://github.com/Perruzz/Stacco/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Perruzz/Stacco/android.yml?branch=main&style=flat-square&label=CI)](https://github.com/Perruzz/Stacco/actions/workflows/android.yml)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-0E6E50?style=flat-square)
[![MIT](https://img.shields.io/badge/MIT-open%20source-0E6E50?style=flat-square)](LICENSE)

**[Manuale d'uso](docs/manuale.md)** &nbsp;·&nbsp; **[User manual](docs/manual.md)**
</div>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/steps-m.svg">
  <img src="docs/readme/steps.svg" width="100%" alt="Primi passi — Getting started">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/today-m.svg">
  <img src="docs/readme/today.svg" width="100%" alt="Fig. 1. Oggi — Today">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/calendar-m.svg">
  <img src="docs/readme/calendar.svg" width="100%" alt="Fig. 2. Calendario — Calendar">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/bank-m.svg">
  <img src="docs/readme/bank.svg" width="100%" alt="Fig. 3. Banca ore — Hour bank">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/outside-m.svg">
  <img src="docs/readme/outside.svg" width="100%" alt="Fig. 4. Senza aprire l'app — Without opening the app">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/sums-m.svg">
  <img src="docs/readme/sums.svg" width="100%" alt="Come si contano le ore — How the hours are counted">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/rules-m.svg">
  <img src="docs/readme/rules.svg" width="100%" alt="Le regole della tua azienda — Your company's rules">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/fixes-m.svg">
  <img src="docs/readme/fixes.svg" width="100%" alt="Se qualcosa non torna — If something is off">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/privacy-m.svg">
  <img src="docs/readme/privacy.svg" width="100%" alt="Privacy: nessun account, tutto resta sul telefono — no account, everything stays on the phone">
</picture>

<picture>
  <source media="(max-width: 640px)" srcset="docs/readme/dev-m.svg">
  <img src="docs/readme/dev.svg" width="100%" alt="Per chi sviluppa — For developers">
</picture>

```bash
git clone https://github.com/Perruzz/Stacco.git
cd Stacco
./gradlew testGithubDebugUnitTest assembleGithubDebug
```

```properties
# keystore.properties → ./gradlew assembleGithubRelease
storeFile=keystore/stacco-release.jks
storePassword=…
keyAlias=stacco
keyPassword=…
```

<div align="center">
  <br>
  <a href="https://buymeacoffee.com/peruzz"><img src="docs/readme/coffee.svg" width="300" alt="Offrimi un caffè — Buy me a coffee"></a>
  <br><br>

[Manuale d'uso](docs/manuale.md) · [User manual](docs/manual.md) · [Privacy](docs/privacy.md) · [Issues](https://github.com/Perruzz/Stacco/issues) · [MIT](LICENSE) · [Outfit](https://github.com/Outfitio/Outfit-Fonts) + [Manrope](https://github.com/davelab6/manrope) [OFL 1.1](licenses/)
</div>
