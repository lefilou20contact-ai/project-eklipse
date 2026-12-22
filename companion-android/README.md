# Compagnon Android — PROJECT: EKLIPSE

Programme compagnon opt-in du mod : le téléphone réagit aux
événements de la Galerie (appel caisse = plein écran + vibration
longue + flash, phases d'éclipse, messages interphone).

## Compiler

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
