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
`cargo horizon-mod check` (récupère le SDK et le pin du build exact,
à cibler sur Minecraft 26.3 si identifiable — la page d'accueil
parle de 26.3, le README GitHub aussi de 26.4.1, incertitude
documentée), `cargo horizon-mod build --wasm`, puis copier
`project_eklipse.hmod` dans `horizon-mods/` du dossier de jeu,
ajouter `mod.project_eklipse:true` dans `horizon-mods.txt`, et
redémarrer le jeu.

## État réel au 20 décembre 2026

Structure `.hmod` complète et logique portée avec tests, mais
**non compilée** dans l'environnement de préparation (ni Rust/cargo
ni SDK Horizon disponibles) et non testée en jeu. Le workflow
`.github/workflows/horizon.yml`, en déclenchement manuel, est prêt
pour la première vérification complète.
