# PROJECT: EKLIPSE — version Horizon

Portage Horizon de « La Galerie de l'Éclipse » (v0.2.0), le mod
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
- Branché sur l'API documentée : accueil interphone à la connexion
  (`player_logged_in`) et cycle d'éclipse 3 phases piloté par
  `server_tick` (Claire 3600 / Partielle 2400 / Totale 1800 ticks).
- Logique pure testable dans `src/logic.rs` : phases, règles
  porte/caisse/étiquettes, décisions des pingouins-clients,
  consentement compagnons, plan déterministe des allées de la
  Réserve, avec tests unitaires.
- **TODO explicites** (signatures à vérifier dans le SDK épinglé,
  aucune API inventée) : commandes `/eklipse …`, clics
  clochette/article/porte/caisse, entité pingouin-client, génération
  de la Galerie et de la Réserve, diffusion des annonces et sons,
  émission réelle des événements compagnons. En wasm sandboxé, pas
  de serveur local ni d'écriture de fichiers : multi-écran,
  téléphone et dossier dédié restent du ressort des programmes
  compagnons opt-in de la version Fabric.
- Les JSON de dimension copiés dans `data/` sont **à valider** :
  Horizon ne charge peut-être pas de dimensions custom depuis un
  content mod.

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

Un workflow GitHub Actions manuel est fourni dans
`.github/workflows/horizon.yml` (déclenchement `workflow_dispatch`
uniquement) : il installe Rust et l'outil, lance `build --wasm`, les tests,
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
- ⚠️ **Non compilé ici** : ni Rust/cargo ni le SDK Horizon n'étaient
  disponibles dans l'environnement de préparation ; `cargo check`,
  `cargo test` et `build --wasm` restent à lancer (localement ou via
  le workflow manuel). Le code n'utilise que les hooks et types
  lus dans la documentation officielle et la rustdoc `mod_api`.
- ⚠️ Non testé en jeu dans Horizon.
