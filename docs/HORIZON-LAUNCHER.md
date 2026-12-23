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
- **Code wasm sandboxé** : accueil interphone, cycle d'éclipse
  3 phases, commandes `/eklipse …`, génération Galerie/Réserve,
  clics clochette/article/porte/caisse, pingouin-client et annonces
  branchés sur les hooks documentés (v0.4.0) ; logique complète
  (porte, caisse, étiquettes, pingouins-clients, consentement, plan
  de la Réserve) en Rust pur testable dans `horizon/src/logic.rs`.
  Anti-bug (v0.5.0) : anti-doublon du magasin, étiquettes
  plafonnées à 5, plafond de clients. Aucune API inventée, rien
  d'expérimental branché avant le test en jeu d'Alexandre.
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
| Galerie/Réserve générées | implémentées | implémentées (`/eklipse galerie`, anti-doublon) |
| Pingouin-client | entité custom, modèle 3D dédié, IA observatrice | entité déclarative, modèle/comportement du template `wandering_trader` |
| Commandes `/eklipse` | implémentées | implémentées |
| Menu custom | écran titre/pause/mort habillés | impossible au pin wasm ; identité visuelle embarquée |
| Compagnons/fichiers | serveur local + dossier dédié, avec consentement | impossibles en wasm sandboxé ; compagnons Fabric |
| Build | `./gradlew build` (GitHub Actions, auto à chaque push) | `cargo horizon-mod build --wasm` (GitHub Actions, auto à chaque push) |

## Construire et installer

Voir [`horizon/README.md`](../horizon/README.md) : Rust 1.95+,
`cargo horizon-mod build --wasm` d'abord (récupère le SDK du build
épinglé dans `horizon/Cargo.toml` sous
`[package.metadata.horizon] sdk` : Nightly 2026-12-20, Minecraft
26.3, et écrit la table `[wasm]`), puis `cargo horizon-mod check`,
puis copier `project_eklipse.hmod` dans `horizon-mods/` du
dossier de jeu, ajouter `mod.project_eklipse:true` dans
`horizon-mods.txt`, et redémarrer le jeu.

## État réel au 22 décembre 2026

v0.6.0 : gameplay complet branché côté Horizon (v0.4.0), anti-bug
(v0.5.0), limites revérifiées dans la doc officielle (v0.6.0, voir
[`HORIZON-LIMITES.md`](HORIZON-LIMITES.md)). Les deux compilations
Fabric et Horizon se lancent automatiquement à chaque push sur
`main` ; derniers builds verts le 22 décembre 2026 : Fabric #39,
Horizon #31, Android #3. Reste le test en jeu d'Alexandre, Horizon
en premier : nouveau monde, `/eklipse galerie` deux fois
(anti-doublon), clochette jusqu'à l'éclipse totale, porte, 5
étiquettes sans 6e possible, caisse. Le pingouin visuellement
`wandering_trader` est la limite connue au pin, pas un bug.
