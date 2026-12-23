# Auto-tests locaux

Commande unique, sans jeu et sans réseau (Python 3, bibliothèque
standard uniquement) :

```sh
python3 tools/autotest.py
# ou
sh tools/run-autotests.sh
```

Code de sortie 0 si tout passe, 1 sinon, avec la liste des échecs.

## Prérequis : assets restaurés d'abord

Les auto-tests vérifient les sons et textures **restaurés** sur le
disque, pas les copies base64 de `assets-encoded/`. Sur un clone
frais (ou en CI, où seuls les fichiers texte du dépôt existent), il
faut donc restaurer les assets **avant** de lancer les tests :

```sh
sh tools/decode-assets.sh
python3 tools/autotest.py
```

C'est l'ordre des étapes dans `.github/workflows/build.yml`
(« Restore binary assets (base64) » puis « Auto-tests locaux »).
L'ordre inverse a fait échouer Fabric #37 en CI (132 OK, 35 échecs
sons/textures) alors que tout passait en local, où les assets
restaurés existaient déjà. Même règle pour tout workflow qui
brancherait les auto-tests plus tard (Horizon restaure déjà les
assets en première étape).

## Ce qui est couvert

- Tous les fichiers JSON du dépôt sont valides.
- Chaque son référencé dans `sounds.json` (Fabric et Horizon) existe.
- Chaque texture référencée par un modèle existe.
- Parité des clés de langue fr/en, valeurs non vides.
- Parité des blocs Fabric / Horizon, loot tables des deux côtés.
- Bug historique du 21 décembre 2026 : aucun bloc Horizon avec
  `sounds: minecraft:wool` (« is not a block »).
- Versions synchronisées : `gradle.properties`, `horizon-mod.toml`,
  `horizon/Cargo.toml`, Android `versionName`, menu Fabric.
- Workflows `.github/workflows/*.yml` identiques à leurs copies
  `docs/workflows-a-copier/*.yml.txt`, pas d'actions Node 20 (v4),
  nom de workflow entre guillemets (bug YAML du `:`), contenu clé du
  workflow Android (APK debug, Gradle 8.9, JDK 17, API 35) et
  déclenchement push sur `main` du workflow Horizon.
- Assets encodés : chaque `.b64` se décode et correspond au fichier
  restauré quand il existe ; le `gradle-wrapper.jar` en deux parties
  est un vrai jar.
- Structure Fabric : classes entrypoints de `fabric.mod.json`
  présentes, configs mixins référencées présentes, icône présente,
  clés de langue utilisées en Java (`Component.translatable`) et
  sous-titres de `sounds.json` présents en fr et en en, modèle de
  chaque blockstate présent.
- Points fragiles connus : étiquettes plafonnées à 5 des deux côtés,
  anti-doublon `/eklipse galerie` + `force`, plafond de clients
  Horizon, reset complet entre mondes côté Fabric
  (`SERVER_STOPPING`), aucun JSON de dimension datapack copié dans
  Horizon (bug de création de monde du 21 décembre 2026), commandes
  `/eklipse …` présentes des deux côtés.
- Logique pure Horizon : si `rustc` est présent, `horizon/src/logic.rs`
  est compilé en mode test et ses tests unitaires sont lancés. Sinon,
  SKIP explicite (jamais un faux vert) ; ces tests tournent aussi en
  CI Horizon via `cargo test`.

## Ce qui n'est pas couvert

Le jeu lui-même : rendu, gameplay en conditions réelles, FPS sur
petit PC. Ça reste le test en jeu, Horizon en premier, puis Fabric.
