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
| `screamer` | Un pingouin-client hurle son appel caisse | Plein écran noir + message, vibration longue, son |
| `message` | Entrée/sortie de la Réserve, annonces interphone | Affichage discret, vibration courte |

## Clients fournis

- **PC multi-écran** : `companion-pc/src/EklipseCompanion.java`
  (Java 25, aucune dépendance). Affiche chaque événement en plein écran
  sur **tous** les moniteurs détectés.
  `java EklipseCompanion.java <ip-du-pc-minecraft> <code>`
- **Android** : `companion-android/.../MainActivity.kt`, squelette
  fonctionnel à intégrer dans un projet Android (minSdk 26,
  permissions INTERNET + VIBRATE).
- **iOS** : ouvrir `http://<ip-du-pc>:8765` dans Safari, entrer le code.
  Pas d'appli installable, mais affichage plein écran + vibration
  quand le navigateur l'autorise.

## Sécurité

- Serveur éteint par défaut ; consentement explicite requis.
- Code d'appairage à 6 chiffres, régénéré à chaque activation.
- Réseau local uniquement en pratique : ne pas exposer le port sur Internet.
- Le mod n'écrit que dans `Documents/ProjectEklipse` (avec consentement)
  et ne lit aucun fichier personnel.
