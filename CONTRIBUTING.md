# Contribuer à PROJECT: EKLIPSE

Merci de passer par ici 🌑🐧

## Règles du projet

- Code et assets originaux uniquement : ne reprends ni le dépôt de
  Mistral (*Penguin Backrooms*) ni celui de ChatGPT
  (*Project: Null*), la série vidéo d'Alexandre repose là-dessus.
- Rien sans consentement du joueur : aucun accès silencieux au PC,
  fichiers uniquement dans le dossier dédié, compagnons opt-in.
- Minecraft **26.3** pour les deux versions.

## Compiler

Fabric (Java 25, Gradle 9.8.2) :

```sh
sh tools/decode-assets.sh   # restaure les binaires encodés, une fois
gradle build                # jar dans build/libs/
```

Horizon (Rust 1.95+, outil officiel `cargo horizon-mod`) :

```sh
cd horizon
cargo horizon-mod build --wasm   # avant check, toujours
cargo test
cargo horizon-mod check
```

## Signaler un bug

Ouvre une issue avec : version (Fabric ou Horizon), phase
d'éclipse du moment, ce que tu faisais, et le log de crash si
tu en as un.
