# Compagnon Android — PROJECT: EKLIPSE

Programme compagnon opt-in du mod : le téléphone réagit aux
événements de la Galerie (appel caisse = plein écran + vibration
longue + flash, phases d'éclipse, messages interphone).

## Compiler

- CI GitHub Actions : workflow `android.yml`, artefact
  `project-eklipse-companion-debug-apk` (APK debug, Gradle 8.9
  épinglé pour AGP 8.7.3, JDK 17). Signé avec la clé debug du
  runner : installable en sideload, désinstaller avant de
  réinstaller une nouvelle version, pas publiable sur le Play Store.
- Android Studio : ouvrir ce dossier, Run.
- Ligne de commande : `gradle wrapper` une fois, puis
  `./gradlew assembleDebug` → APK dans
  `app/build/outputs/apk/debug/`.

Aucune dépendance externe (Activity + org.json du framework),
minSdk 26.

## Utiliser

1. En jeu (Fabric) : `/eklipse consentement oui` puis
   `/eklipse compagnons oui` — un code d'appairage s'affiche.
2. Dans l'appli : IP du PC Minecraft (réseau local) + code.
3. `/eklipse test` en jeu vérifie que le téléphone réagit.

Réseau local uniquement, aucun compte, aucune donnée envoyée
ailleurs que vers le mod. Protocole :
[../docs/PROTOCOLE-COMPAGNONS.md](../docs/PROTOCOLE-COMPAGNONS.md).
