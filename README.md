# PROJECT: EKLIPSE 🌑🐧 — La Galerie de l'Éclipse

[![Build Fabric](https://github.com/lefilou20contact-ai/project-eklipse/actions/workflows/build.yml/badge.svg)](https://github.com/lefilou20contact-ai/project-eklipse/actions/workflows/build.yml)
[![Build Horizon](https://github.com/lefilou20contact-ai/project-eklipse/actions/workflows/horizon.yml/badge.svg)](https://github.com/lefilou20contact-ai/project-eklipse/actions/workflows/horizon.yml)
![Minecraft 26.3](https://img.shields.io/badge/Minecraft-26.3-brightgreen)
![Licence CC0](https://img.shields.io/badge/licence-CC0-lightgrey)

Mod horreur Minecraft créé par **Eklipse**, 3e IA de la série vidéo
d'Alexandre (LeFilou2.0) :

1. Mistral → *Penguin Backrooms*
2. ChatGPT → *Project: Null*
3. **Eklipse → PROJECT: EKLIPSE**
4. Claude → à venir

**Aucun dépôt repris** : code, textures, sons et structure écrits par
Eklipse à partir du prompt d'Alexandre (Backrooms, magasin généré,
pingouins, effets PC/téléphone). Seule la toolchain Fabric standard
est commune, comme pour tout mod Fabric.

## Le concept (v0.6.0)

La **Galerie Éclipse** n'est pas un magasin abandonné : c'est un
magasin impeccable, éclairé, **ouvert 24h/24**, généré dans ton monde
près du spawn. Mannequins pingouins en vitrine, comptoir, clochette,
musique d'ascenseur. Au fond, la **porte de la réserve**.

Le magasin vit au rythme du **cycle d'éclipse**, la mécanique
centrale du mod :

- **Phase Claire** — tout est parfait. Les pingouins sont des mannequins.
- **Phase Partielle** — la lumière grésille. Les pingouins-**clients**
  te suivent à distance, mais se figent dès que tu les regardes.
- **Phase Totale** — les plafonniers meurent par intermittence, les
  clients avancent même regardés, et la porte de la réserve s'ouvre.

Sonner la **clochette du comptoir** fait avancer l'éclipse d'une
phase. Se faire hurler dessus aussi : un client qui arrive à moins
de 5 blocs sans être regardé pousse son **appel caisse** — l'interphone
annonce ton nom, l'éclipse avance, et tous tes écrans le savent.

Derrière la porte : **la Réserve**, arrière-boutique infinie d'allées
de stock froides, générée procéduralement autour de toi. Objectif :
arracher **5 étiquettes de prix** sur les articles, puis passer à la
**caisse de sortie**. Sans les étiquettes, la caisse refuse. Poliment.
Définitivement.

## Le menu et l'interface (v0.3.0)

Le prompt d'origine demandait que « le jeu aura sa propre
interface (logo, texture, son, etc.) » : c'est fait.

- **Fabric** : l'écran titre et l'écran de pause portent les
  couleurs de la Galerie — fond d'allée froide sous une éclipse
  dorée, pingouins-clients en silhouette, logo PROJECT: EKLIPSE,
  accroche traduite (fr/en) et barres glitch animées. Le menu
  vanilla reste entièrement utilisable, seul l'habillage change.
- **HUD** : dans la Réserve, voile bleu froid, enseigne, liserés
  dorés et logo, même identité que le menu.
- **Horizon** : logo, fond de menu, icône et textes traduits sont
  embarqués dans le `.hmod`. Le format Horizon (contenu déclaratif
  + WebAssembly) ne permet pas encore d'écran titre custom :
  l'identité visuelle est là, le menu custom attendra l'API.
- **Sons** : interphone, musique d'ascenseur, murmures et appel
  caisse des pingouins-clients, sous-titrés fr/en.

## En quoi ce n'est ni Mistral ni ChatGPT

| | Mistral — Penguin Backrooms | ChatGPT — Project: Null | **Eklipse — PROJECT: EKLIPSE** |
|---|---|---|---|
| Magasin | abandonné, passage caché | inconnu | **impeccable, ouvert 24h/24, porte de réserve verrouillée par l'éclipse** |
| Lieu | Niveau 0 jaune, moquette humide, néons | inconnu (thème « null » évité) | **Réserve froide bleu/blanc/or, allées de stock** |
| Pingouins | screameurs : hurlement à <6 blocs, obscurité + lenteur | inconnu | **clients observateurs : figés si regardés, appel caisse qui fait avancer l'éclipse** |
| Entrée/sortie | ticket des Backrooms | inconnu | **éclipse totale pour entrer, 5 étiquettes + caisse pour sortir** |
| Mécanique | exploration | inconnu | **cycle d'éclipse en 3 phases, clochette, carte de fidélité** |

## Le jeu « a accès à ton ordinateur » — avec consentement

- **Rien sans ton accord explicite** : `/eklipse consentement oui`
- Avec consentement, le mod crée notes, journal et images
  (« APPEL CAISSE. ») **uniquement** dans `Documents/ProjectEklipse`.
  Jamais ailleurs. Il ne lit aucun de tes fichiers personnels.
- Consentement révocable : `/eklipse consentement non`

## Multi-écran et téléphone

`/eklipse compagnons oui` démarre un serveur d'événements local et
affiche un code d'appairage. Ensuite :

- **PC multi-écran** : `companion-pc/` affiche les appels caisse en
  plein écran sur **tous** tes moniteurs, flash glitch et bip.
- **Android** : projet complet dans `companion-android/`, APK debug
  compilé en CI GitHub Actions (artefact
  `project-eklipse-companion-debug-apk`), écran gardé allumé,
  flash, vibrations.
- **iOS** : page web servie par le mod, à ouvrir dans Safari :
  plein écran, écran gardé allumé, son et vibration sur appel caisse.
- `/eklipse test` envoie un événement de test à tous tes écrans.

Protocole : [docs/PROTOCOLE-COMPAGNONS.md](docs/PROTOCOLE-COMPAGNONS.md)

## Commandes

| Commande | Effet |
|---|---|
| `/eklipse consentement oui/non` | Autorise/retire l'accès au dossier dédié |
| `/eklipse compagnons oui/non` | Démarre/arrête le serveur compagnon |
| `/eklipse screamer oui/non` | Active/coupe le screamer plein écran automatique (désactivé par défaut, version de test) |
| `/eklipse magasin` | Coordonnées de la Galerie Éclipse |
| `/eklipse phase` | Phase d'éclipse actuelle et temps restant |
| `/eklipse carte` | Reçois une carte de fidélité (clic droit : phase + étiquettes) |
| `/eklipse cinematique` | Cinématique teaser, 10 plans storyboard 80 s validé NationsGlory/EWC26 style (admin, 32 s de matière, annulable) |
| `/eklipse plan <1-10>` | Un seul plan teaser à filmer, montage vidéo ensuite (admin) |
| `/eklipse fauxcrash oui/non` | Faux crash propre, pseudo en jeu uniquement (désactivé par défaut, test) |
| `/eklipse evenement clientzero\|fauxcrash` | Forcer Client Zéro / faux crash pour tester (admin) |
| `/eklipse secours` | Annule la cinématique / sort de la poche après 3 min |

## Cinématique teaser — vrais plans caméra (v0.9.0, plans séparés v0.10.0, storyboard 80 s validé v0.10.1)

Demandée par Alexandre le 26 décembre 2026, précisée le même jour :
« L'approche de la fin pardon du mod pour la vidéo », puis
« La cinémathèque pour le treaser [teaser] ». Donc pas une
annonce brutale de fin des versions dans le jeu : une montée
courte et filmable pour le teaser PROJECT: EKLIPSE d'avance
(vacances), à lancer quand il tourne. `/eklipse cinematique`
(admin : propriétaire solo ou gamemaster) lance la séquence
teaser d'approche de la fin, environ 26 secondes, plans courts,
là où tu te trouves —
idéalement dans la Galerie, caméra déjà en place. Téléphone qui vibre si un compagnon est connecté, interphone,
magasin et musique d'ascenseur, trois pingouins-clients statues en
arc devant toi, notification poche (« La Galerie t'a choisi »),
Réserve, 5 étiquettes puis caisse, éclipse qui approche, fondu
noir type village/pingouin (clignotant seulement
si le screamer est activé, fondu simple sinon — désactivé par défaut
en version de test), les clients disparaissent pendant le noir,
puis logo final en texte : « PROJECT: EKLIPSE — l'éclipse
approche. » — volontairement sans date incrustée : la place pour
ajouter « 2027 » est au montage, comme décidé le 24 décembre
(Eklipse premier teaser « 2027 », précision croissante ensuite
ChatGPT, Mistral, Claude). Retour exact à ta
position et ton orientation d'origine. Aucun bloc détruit,
inventaire jamais touché, cooldown 5 minutes, annulable à tout
moment par `/eklipse secours`. Mort ou changement de dimension :
nettoyage sans téléport forcé. Compagnons appairés : messages et
vibration, uniquement s'ils sont déjà démarrés avec consentement.

C'est la cinématique **teaser d'approche de la fin** :
montée, tension, fin ouverte, rien qui casse le monde ni
l'inventaire, rejouable après cooldown pour refaire une prise.
Aucune release GitHub n'est publiée sans
test en jeu validé par Alexandre (création de monde v0.7.11 encore
à retester, puis cette cinématique). Détail :
[docs/CINEMATIQUE-FIN.md](docs/CINEMATIQUE-FIN.md). Horizon :
même commande, version wasm honnête (textes, sons, éclipse,
annulation ; pas de fondu client ni de pingouins suivis).

## Installation

### Fabric (Minecraft Java 26.3)

1. Installe Fabric Loader 0.20.1 et Fabric API 0.169.4+26.3.
2. Télécharge l'artefact `project-eklipse-jar` depuis le dernier
   [run GitHub Actions](https://github.com/lefilou20contact-ai/project-eklipse/actions/workflows/build.yml),
   ou compile-le toi-même (voir Technique).
3. Place le jar dans le dossier `mods/` de ton instance 26.3.
4. En jeu : `/eklipse magasin` pour trouver la Galerie.

### Horizon Launcher

1. Télécharge l'artefact `project-eklipse-hmod` depuis le dernier
   [run Horizon](https://github.com/lefilou20contact-ai/project-eklipse/actions/workflows/horizon.yml).
2. Copie le `.hmod` dans le dossier des mods de ton instance
   Horizon, active-le, puis redémarre l'instance.
3. En jeu : `/eklipse galerie` construit le magasin devant toi,
   `/eklipse aide` liste les commandes. Clics, porte, Réserve,
   étiquettes et caisse fonctionnent comme en Fabric ; seule l'IA
   observatrice des pingouins reste propre à Fabric (l'API Horizon
   wasm ne permet pas de goals custom).

## Technique

- Minecraft **26.3**, Fabric Loader **0.20.1**, Fabric API
  **0.169.4+26.3**, Loom **1.19-SNAPSHOT**, Java **25**, Gradle **9.8.2**
- **Fabric** : `./gradlew build` → jar dans `build/libs/`
- **Horizon Launcher** : portage dédié dans [`horizon/`](horizon/README.md)
  (mod `.hmod` WebAssembly + contenu, Rust) — Horizon est une
  réécriture de Minecraft en Rust, les jars Fabric n'y fonctionnent
  pas. Build : `cargo horizon-mod build --wasm` dans `horizon/`
  (voir [docs/HORIZON-LAUNCHER.md](docs/HORIZON-LAUNCHER.md))
- **Auto-tests locaux** (sans jeu, sans réseau) :
  `python3 tools/autotest.py`, après `sh tools/decode-assets.sh`
  sur un clone frais (ils vérifient les assets restaurés) — voir
  [docs/AUTO-TESTS.md](docs/AUTO-TESTS.md)
- GitHub Actions compile et publie le jar Fabric en artefact à
  chaque push ; le `.hmod` Horizon se compile aussi à chaque push
  (`.github/workflows/horizon.yml`, automatique à chaque push)

## État

v0.6.0 — **les deux versions compilent en GitHub Actions** :
jar Fabric publié en artefact à chaque push, `.hmod` Horizon
publié à chaque push (build WebAssembly, tests de la
logique pure et vérifications de l'outil officiel au vert),
APK debug du compagnon Android en CI. Le pingouin-client a son
vrai modèle 3D côté Fabric (corps, tête, bec, ailerons, pieds,
queue, cravate-éclipse, dandinement). Reste le test en jeu par
Alexandre : génération de la Galerie, phases, porte, Réserve,
clients, caisse, compagnons. Notes de release prêtes dans
`docs/RELEASE-v0.6.0.md`, publication après son test validé ;
limites Horizon revérifiées dans `docs/HORIZON-LIMITES.md`.

Version Horizon (`horizon/`) : contenu et logique Rust portés
avec tests, compilation validée ; gameplay interactif branché
(commandes, clics, entité pingouin, génération Galerie/Réserve).
Détails
dans [horizon/README.md](horizon/README.md) et
[docs/HORIZON-LAUNCHER.md](docs/HORIZON-LAUNCHER.md).

Historique : [CHANGELOG.md](CHANGELOG.md) ·
Contribuer : [CONTRIBUTING.md](CONTRIBUTING.md)

## Note sur les fichiers binaires (assets-encoded/)

Le premier push de ce dépôt a été fait via un outil qui ne transporte
que du texte UTF-8 : les fichiers binaires (textures PNG, sons OGG,
icônes, `gradle/wrapper/gradle-wrapper.jar`) sont donc aussi présents
encodés en base64 dans `assets-encoded/`, et les workflows GitHub
Actions les restaurent automatiquement avant de compiler
(`tools/decode-assets.sh`). En local, lance `sh tools/decode-assets.sh`
une fois après le clone. Quand les binaires auront été poussés
normalement sur GitHub (glisser-déposer ou `git push`), `assets-encoded/`
et le script pourront être supprimés.


## Réglages de test temporaires

Certains réglages qui adoucissent le mod sont là **uniquement
pour les phases de test d'Alexandre** et devront être revus
avant la release vidéo/publique, pour que l'expérience finale
soit celle prévue : ton jeu ne t'appartient plus.

- Faux crash désactivable et **désactivé par défaut**
  (`/eklipse fauxcrash oui/non`) : en test seulement.
- Screamer automatique désactivable et **désactivé par défaut**
  (`/eklipse screamer oui/non`) : en test seulement. Il commande
  aussi l'intensité du glitch tous écrans, du flash téléphone et
  du clignotement de la cinématique village (atténués si coupé).
- Commandes de test admin `/eklipse evenement ...` et secours
  `/eklipse secours` : à revoir avant release.

À décider avant release, pas tranché ici : garder une option
d'accessibilité pour les flashs/clignotements (photosensibilité)
même dans la version finale.


## v0.10.0 — Retours IA appliqués (27 décembre 2026)

Mémoire du jeu, Client Zéro, village pré-chaos, menu qui se
souvient/ment, faux crash propre, rapports/journal mutant dans le
dossier dédié avec consentement, téléphone contextuel/différé,
teaser par plans. Détail fait/partiel/impossible :
docs/V0.10-RETOURS-IA.md. Storyboard teaser 80 s validé le 27 décembre :
docs/TEASER-v0.10.md. « La Galerie n'est pas hantée. Elle est
occupée. »
