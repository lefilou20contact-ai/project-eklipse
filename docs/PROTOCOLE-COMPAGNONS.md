# Protocole compagnons — PROJECT: EKLIPSE

Les effets « hors du jeu » (multi-écran, téléphone) passent par un petit
serveur d'événements intégré au mod. Rien ne démarre sans consentement.

## Activation (en jeu)

```
/eklipse consentement oui    # autorise le dossier dédié Documents/ProjectEklipse
/eklipse compagnons oui      # démarre le serveur, affiche le code d'appairage
/eklipse compagnons non      # arrête le serveur
/eklipse consentement non    # retire tout consentement, arrête le serveur
```

## Transport

HTTP minimal sur le réseau local, port **8765** par défaut
(configurable : `compagnons_port` dans `config/project_eklipse.properties`).

| Route | Description |
|---|---|
| `GET /` | Page web compagnon (iOS / navigateur) : saisie du code, affichage plein écran, vibration si autorisée |
| `GET /events?code=XXXXXX&since=N` | Événements JSON d'index > N. Code d'appairage obligatoire (6 chiffres, régénéré à chaque démarrage) |

Réponse `/events` :

```json
{"events":[{"index":3,"type":"screamer","message":"APPEL CAISSE : Alexandre","time":1766170000000}],"last":3}
```

## Types d'événements

| Type | Quand | Réaction conseillée |
|---|---|---|
| `screamer` | Un pingouin-client hurle son appel caisse, ou `/eklipse test` | Plein écran noir + flash glitch, vibration longue, son |
| `message` | Entrée/sortie de la Réserve, étiquette arrachée, annonces | Affichage discret, vibration courte |
| `vibrate` | Événement téléphone aléatoire, ordre de revenir au village, corruption sans screamer | Vibration marquée, affichage du message |
| `flash` | Événement téléphone ou cinématique, seulement screamer activé | Flash léger bref + vibration |
| `glitch` | Événement pingouin, village, corruption, poche | Flash glitch bref + vibration, tous écrans |
| `phase` | Changement de phase d'éclipse | Affichage bleu froid, double vibration courte |

## Clients fournis

- **PC multi-écran** : `companion-pc/src/EklipseCompanion.java`
  (Java 25, aucune dépendance). Affiche chaque événement en plein écran
  sur **tous** les moniteurs détectés.
  `java EklipseCompanion.java <ip-du-pc-minecraft> <code>`
- **Android** : projet complet dans `companion-android/`
  (Android Studio ou `./gradlew assembleDebug`, minSdk 26,
  permissions INTERNET + VIBRATE + WAKE_LOCK, aucune dépendance).
- **iOS** : ouvrir `http://<ip-du-pc>:8765` dans Safari, entrer le code.
  Pas d'appli installable, mais plein écran, écran gardé allumé,
  son WebAudio et vibration quand le navigateur l'autorise.

## Sécurité

- Serveur éteint par défaut ; consentement explicite requis.
- Code d'appairage à 6 chiffres, régénéré à chaque activation.
- Réseau local uniquement en pratique : ne pas exposer le port sur Internet.
- Le mod n'écrit que dans `Documents/ProjectEklipse` (avec consentement)
  et ne lit aucun fichier personnel.
