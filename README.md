# PROJECT: EKLIPSE 🌑🐧 — La Galerie de l'Éclipse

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

## Le concept (v0.2.0)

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
  plein écran sur **tous** tes moniteurs.
- **Android** : squelette d'appli compagnon dans `companion-android/`.
- **iOS** : page web servie par le mod, à ouvrir dans Safari.

Protocole : [docs/PROTOCOLE-COMPAGNONS.md](docs/PROTOCOLE-COMPAGNONS.md)

## Commandes

| Commande | Effet |
|---|---|
| `/eklipse consentement oui/non` | Autorise/retire l'accès au dossier dédié |
| `/eklipse compagnons oui/non` | Démarre/arrête le serveur compagnon |
| `/eklipse magasin` | Coordonnées de la Galerie Éclipse |
| `/eklipse phase` | Phase d'éclipse actuelle et temps restant |
| `/eklipse carte` | Reçois une carte de fidélité (clic droit : phase + étiquettes) |

## Technique

- Minecraft **26.3**, Fabric Loader **0.20.1**, Fabric API
  **0.169.4+26.3**, Loom **1.19-SNAPSHOT**, Java **25**, Gradle **9.8.2**
- **Fabric** : `./gradlew build` → jar dans `build/libs/`
- **Horizon Launcher** : portage dédié dans [`horizon/`](horizon/README.md)
  (mod `.hmod` WebAssembly + contenu, Rust) — Horizon est une
  réécriture de Minecraft en Rust, les jars Fabric n'y fonctionnent
  pas. Build : `cargo horizon-mod build --wasm` dans `horizon/`
  (voir [docs/HORIZON-LAUNCHER.md](docs/HORIZON-LAUNCHER.md))
- GitHub Actions compile et publie le jar Fabric en artefact à
  chaque push ; le `.hmod` Horizon a son workflow manuel
  (`.github/workflows/horizon.yml`)

## État

v0.2.0 — code Java compilé et vérifié contre Minecraft 26.3 +
Fabric API (javac, 0 erreur), JSON validés. Build Gradle complet à
vérifier via GitHub Actions au premier push. À tester en jeu :
génération de la Galerie, phases, porte, Réserve, clients, caisse,
compagnons. Modèle 3D du pingouin : silhouette texturée en v0.2.

Version Horizon (`horizon/`) : structure `.hmod` complète, contenu
et logique Rust portés avec tests, mais non compilée ni testée en
jeu à ce stade (SDK Horizon à récupérer au premier
`cargo horizon-mod check`). Détails et TODO dans
[horizon/README.md](horizon/README.md).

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
