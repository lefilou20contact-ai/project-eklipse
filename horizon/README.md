# PROJECT: EKLIPSE — version Horizon

Portage Horizon de « La Galerie de l'Éclipse » (v0.6.0), le mod
horreur d'Eklipse. Code, textures et sons originaux ; aucun dépôt
repris de Mistral ou de ChatGPT.

## Horizon, c'est quoi ?

Horizon (playhorizon.dev) est une réécriture indépendante de
Minecraft Java en Rust. Horizon Launcher installe et lance le moteur
Horizon, pas Minecraft vanilla : **les jars Fabric/Forge/NeoForge ne
fonctionnent pas dedans** (pas de Java). Un mod Horizon est une
archive `.hmod` (zip) avec un manifeste `horizon-mod.toml`, des
`assets/`, des `data/`, et selon le type du code Rust ou un
`mod.wasm`.

## Type choisi : WebAssembly + contenu

- **Contenu** (`data/project_eklipse/horizon/block|item/*.json`) :
  les 10 blocs de la Galerie/Réserve et les 2 objets (étiquette,
  carte de fidélité), déclarés en copiant un bloc/objet vanilla
  (template) comme l'exige le format content, avec nos modèles,
  textures, noms fr/en, sons et loot tables originaux.
- **Code WebAssembly** (`src/lib.rs` + `src/logic.rs`) : sandboxé,
  portable, aucun accès au PC du joueur. C'est le choix cohérent
  avec la règle du mod : rien sans consentement, jamais d'accès
  silencieux. Un mod natif, non sandboxé, a été écarté pour cette
  raison.
- Branché sur l'API Horizon : dimension Réserve enregistrée en code
  (`register_dimension`, générateur plat — les anciens JSON datapack
  copiés de Fabric faisaient échouer la création de monde,
  « invalid world generation field: type », ils ont été retirés),
  cycle d'éclipse, commandes `/eklipse …`, clics
  clochette/article/porte/caisse/comptoir/étagère/plafonnier,
  génération Galerie (`/eklipse galerie`) et Réserve, pingouin-client
  déclaratif, annonces interphone.
- Limites honnêtes, revérifiées le 22 décembre 2026 dans la doc et
  le code source officiels (preuves : `../docs/HORIZON-LIMITES.md`) :
  modèle d'entité déclaratif impossible (le pingouin garde le modèle
  du template wandering_trader ; un renderer en code existe sur
  `main`, non prouvé au pin, non branché avant le test) ;
  `EntityPart` (IA observatrice custom) natif uniquement, absent en
  wasm ; menu titre custom partiel sur `main`, non prouvé au pin ;
  fichiers bornés au mod (`data_files`) idem ; compagnon réseau
  local impossible en wasm (HTTP/WebSocket = hôtes publics
  uniquement). Compagnons et dossier dédié restent ceux de la
  version Fabric, avec consentement.

## Construire le `.hmod`

Prérequis : Rust 1.95 ou plus récent, et l'outil officiel
`cargo horizon-mod` (voir la doc Horizon « Make a mod »).

```sh
cd horizon
cargo horizon-mod build --wasm   # récupère le SDK épinglé, écrit [wasm] + mod.wasm et le .hmod
cargo test                       # tests de la logique pure
cargo horizon-mod check          # après le build seulement (voir ci-dessous)
cargo horizon-mod check target/horizon-mod/project_eklipse.hmod
```

Le build est épinglé sur un build Horizon exact : le pin vit dans
`Cargo.toml` sous `[package.metadata.horizon] sdk`
(`c666da0ce8ba97d5542e9d321d40f9df10455e29`, Nightly 2026-12-20,
Minecraft 26.3) et la table `[wasm]` du manifeste est écrite par
l'outil au build. Attention à l'ordre des commandes : `cargo horizon-mod check` dans
le dossier lit le package et refuse un projet avec `Cargo.toml` +
`src/` mais sans table `[wasm]` ni `mod.wasm` (« inconsistent code
declaration ([native] or [wasm]) and source », condition lue dans
`crates/horizon-mod-package/src/manifest.rs` : `has_cargo`/`src`
doivent correspondre à une déclaration `[native]` ou `[wasm]`).
C'est `build --wasm` qui écrit `[wasm]` et `mod.wasm` : il doit donc
passer AVANT `check`. C'était l'échec des deux premiers runs GitHub
Actions du 21 décembre 2026 (le workflow lançait `check` d'abord). `cargo horizon-mod update` déplace ensuite le pin
en listant ce qu'un build plus récent casse.

Un workflow GitHub Actions automatique est fourni dans
`.github/workflows/horizon.yml` (à chaque push sur `main`, comme
Fabric) : il installe Rust et l'outil, lance `build --wasm`, les tests,
`check`, puis publie le `.hmod` en artefact.

## Installer dans Horizon Launcher

1. Construire `project_eklipse.hmod` (ci-dessus).
2. Copier le fichier dans le dossier `horizon-mods/` du dossier de
   jeu de l'instance (celui qui contient `options.txt`).
3. L'activer : ajouter la ligne `mod.project_eklipse:true` dans
   `horizon-mods.txt`, à côté de `options.txt` (un mod installé
   depuis la page Mods du launcher est actif d'emblée).
4. Redémarrer le jeu : un mod qui ajoute blocs, objets ou génération
   se charge au démarrage.

## État réel

- ✅ Structure `.hmod` complète : manifeste, contenu, assets, code.
- ✅ Logique de jeu portée en Rust pur avec tests.
- ✅ Compilé en GitHub Actions à chaque push (build wasm, tests,
  checks, artefact `.hmod` publié).
- ⚠️ Gameplay Horizon à retester en jeu après le correctif dimension.
