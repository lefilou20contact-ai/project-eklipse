# PROJECT: EKLIPSE — version Horizon Launcher

Alexandre a demandé une version Fabric **et** une version pour
Horizon Launcher. La version Horizon vit dans
[`horizon/`](../horizon/README.md) ; ce document résume ce qu'est
Horizon et comment les deux versions diffèrent.

## Horizon, c'est quoi ?

Horizon (playhorizon.dev, github.com/horizon-rust/horizon) est une
réécriture indépendante de Minecraft Java en Rust. Horizon Launcher
installe et lance le moteur Horizon, pas Minecraft vanilla : **les
jars Fabric/Forge/NeoForge ne fonctionnent pas dedans** (pas de
Java). Un mod Horizon est une archive `.hmod` (zip) contenant
`horizon-mod.toml`, `assets/`, `data/`, et selon le type du code
Rust ou un `mod.wasm`. Trois types existent : content (aucun code),
native (Rust compilé par le launcher, non sandboxé) et WebAssembly
(Rust compilé en `mod.wasm`, sandboxé, portable). Le SDK est l'outil
`cargo horizon-mod`, avec la crate `horizon-mod-api` (`mod_api`),
le trait `mod_api::Hooks`, `ServerHost`/`ClientHost`, et Rust 1.95+
pour les mods de code.

## Notre portage : WebAssembly + contenu

- **Contenu** : les 10 blocs et 2 objets de la Galerie/Réserve
  déclarés dans `horizon/data/project_eklipse/horizon/`, avec nos
  assets originaux (modèles, textures, sons, noms fr/en, loot).
- **Code wasm sandboxé** : accueil interphone et cycle d'éclipse
  3 phases branchés sur les hooks documentés ; logique complète
  (porte, caisse, étiquettes, pingouins-clients, consentement, plan
  de la Réserve) en Rust pur testable dans `horizon/src/logic.rs`.
- **TODO explicites** là où la signature exacte reste à vérifier
  dans le SDK épinglé : commandes, clics sur les blocs interactifs,
  entité pingouin, génération Galerie/Réserve, annonces/sons,
  émission compagnons. Aucune API inventée.
- Sécurité inchangée : le wasm est sandboxé, aucun accès silencieux
  au PC ; multi-écran, téléphone et dossier dédié restent du ressort
  des programmes compagnons opt-in de la version Fabric.

## Différences Fabric vs Horizon

| | Fabric (`src/`, jar) | Horizon (`horizon/`, `.hmod`) |
|---|---|---|
| Moteur | Minecraft Java 26.3 + Fabric Loader | Horizon (Rust), build Nightly épinglé |
| Langage | Java 25 | Rust, compilé en WebAssembly |
| Blocs/objets | enregistrés en code | déclarés en JSON (content) |
| Cycle d'éclipse | implémenté en jeu | implémenté (hook `server_tick`) |
| Galerie/Réserve générées | implémentées | plan porté, branchement TODO |
| Pingouin-client | entité custom | décisions portées, entité TODO |
| Commandes `/eklipse` | implémentées | TODO (signature à vérifier) |
| Compagnons/fichiers | serveur local + dossier dédié, avec consentement | impossibles en wasm sandboxé ; compagnons Fabric |
| Build | `./gradlew build` (GitHub Actions) | `cargo horizon-mod build --wasm` (workflow manuel) |

## Construire et installer

Voir [`horizon/README.md`](../horizon/README.md) : Rust 1.95+,
`cargo horizon-mod check` (récupère le SDK du build épinglé dans
`horizon/Cargo.toml` sous `[package.metadata.horizon] sdk` :
Nightly 2026-12-20, Minecraft 26.3), `cargo horizon-mod build
--wasm`, puis copier `project_eklipse.hmod` dans `horizon-mods/` du
dossier de jeu, ajouter `mod.project_eklipse:true` dans
`horizon-mods.txt`, et redémarrer le jeu.

## État réel au 21 décembre 2026

Structure `.hmod` complète et logique portée avec tests, mais non
testée en jeu. Premier run du workflow manuel
`.github/workflows/horizon.yml` le 21 décembre 2026 : échec à
`cargo horizon-mod check`, « inconsistent code declaration
([native] or [wasm]) and source », parce que le pin SDK manquait
dans `horizon/Cargo.toml`. Pin ajouté depuis ; le run suivant doit
valider la compilation complète.
