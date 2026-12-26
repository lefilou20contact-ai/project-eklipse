# Horizon — limites vérifiées (22 décembre 2026)

Vérification refaite le 22 décembre 2026 dans la documentation
officielle (playhorizon.dev) et le code source officiel
(horizon-rust/horizon), pour les points restants après la v0.5.0.

⚠️ **Pin ≠ main** : notre build est épinglé sur le Nightly
2026-12-20 (`c666da0`, Minecraft 26.3, voir `horizon/Cargo.toml`).
La doc du book suit `main`, qui bouge très vite (déjà Minecraft
26.4.1 par endroits). Une fonctionnalité documentée sur `main`
n'existe pas forcément au pin : seul un contrôle de compilation
contre le SDK épinglé le prouve. Priorité d'Alexandre pour Horizon :
**éviter les bugs pendant son test**, donc rien d'expérimental n'est
branché sans preuve au pin.

## 1. Modèle 3D du pingouin

- **Déclaratif : non.** `data/<id>/horizon/entity_type/*.json` ne
  connaît que `template`, `attributes`, `width`/`height`,
  `allowed_in_peaceful`, `sounds.*`, `shadow_radius/strength`,
  `passenger_attachments`. Aucun champ `model`, `texture` ou
  `renderer` : le type garde modèle, texture et comportement du
  template (`minecraft:wandering_trader` pour nous).
  Source : docs/modding/src/how-to/content-mods.md (horizon-rust/horizon).
- **Par code : oui sur `main`** — trait `EntityRenderer`, hook client
  `register_entity_renderers`, dessin en cubes (`draw.cube`,
  `CubeFace`), natif et wasm de la même façon ; si le renderer
  échoue, le jeu logge une fois et retombe sur le dessin du template
  (filet de sécurité). Existence au pin `c666da0` à confirmer par
  compilation SDK avant branchement.
  Source : docs/modding/src/how-to/client/entity-renderers.md.
- En attendant, la texture 64×64 du nouveau modèle Fabric est aussi
  embarquée côté Horizon (`textures/entity/client_penguin.png`),
  prête pour le jour où le renderer sera branché.

## 2. IA observatrice custom

- **Goals custom : natif uniquement.** Citation officielle :
  « `r.entity_part` is absent from wasm builds. » `EntityPart` +
  `register_goals` (MOVE/LOOK/JUMP/TARGET, `move_to`, `look_at`…)
  n'existent pas en wasm.
  Source : docs/modding/src/concepts/parts/entity-parts-and-mob-goals.md.
- En wasm, seule une approximation par `server_tick` + commandes
  serait possible (pas d'API regard/ligne de vue établie, pas
  d'écriture navigation prouvée hors Part) : comportement bancal,
  risque de bug pendant le test. **Non branché** : le pingouin
  Horizon garde le comportement de son template, l'IA observatrice
  reste propre à Fabric.
- Passer en natif donnerait les vrais goals mais perdrait la sandbox
  (compilation par le launcher, confiance explicite, droits du
  joueur) : écarté, contraire à la règle « rien sans consentement ».

## 3. Menu / écran titre custom

- **Contenu seul : non** pour un écran titre. Le menu déclaratif
  (`data/<id>/horizon/menu/*.json`) est un menu de conteneur ; sans
  écran en code, il se referme.
- **Code client : partiel sur `main`** — boutons ajoutés aux écrans
  vanilla/titre (`screen_widgets`), remplacement d'écran
  (`screen_opening`, gouverné par l'option joueur « Allow Mod Screen
  Replacement »), splash titre (`host.title_splash()`, natif + wasm).
  `world_control` et `request_client_quit` sont natifs. Les notes du
  Nightly 2026-12-20 mentionnent boutons titre et remplacement
  d'écran, mais la disponibilité wasm exacte au pin reste à prouver
  par compilation.
  Sources : docs/modding/src/how-to/client/screens.md,
  docs/modding/src/reference/manifest.md, playhorizon.dev/releases.
- **Non branché** : un titre custom qui casse la navigation
  (Jouer/Options/Quitter) serait le pire bug de test possible.
  L'identité visuelle (logo, fond, textes fr/en) reste embarquée.

## 4. Compagnons et dossier dédié

- **Fichiers : oui sur `main`, à confirmer au pin.** `Host::data_files()`
  (racine `<jeu>/horizon-mod-data/<mod id>/`) et
  `ServerHost::world_data_files()` existent sur natif **et** wasm,
  bornés au dossier du mod, écritures atomiques, quotas. C'est
  compatible avec notre règle (consentement + dossier dédié), mais
  l'existence au pin `c666da0` n'est pas prouvée : à vérifier par
  compilation SDK avant de promettre quoi que ce soit.
  Source : docs/modding/src/how-to/mod-settings.md.
- **Compagnon réseau local : non en wasm.** HTTP (`http = true`,
  natif) et WebSocket sont limités aux hôtes publics, aucune API
  d'écoute socket locale / serveur entrant / localhost dans la doc
  officielle. Le natif le permettrait techniquement, hors sandbox :
  écarté.
  Sources : docs/modding/src/how-to/world/http-requests.md,
  docs/modding/src/how-to/world/websockets.md,
  docs/modding/src/how-to/wasm-mods.md.
- Donc : compagnons PC/Android/iOS et dossier dédié restent ceux de
  la version Fabric, avec consentement explicite.

## Conclusion

Rester en wasm sandboxé pour le test d'Alexandre. Prochaine étape
possible, après son test validé : contrôle de compilation contre le
SDK épinglé pour `EntityRenderer`, `screen_opening` et `data_files`,
puis branchement un par un, chacun avec son filet de sécurité.

## Cinématique d'approche de la fin, pour la vidéo (v0.8.0/v0.8.1, 26 décembre 2026)

`/eklipse cinematique` existe aussi en Horizon : étapes et textes
interphone identiques à Fabric, sons et avance d'éclipse par
commandes serveur, annulation `/eklipse secours`, cooldown 5 min.
Non prouvé au pin wasm, donc non branché : caméra détachée et vrais plans (Fabric uniquement), FOV/HUD client, fondu noir client,
pingouins suivis puis supprimés proprement, contrôle de
permission admin sur la commande. Le joueur Horizon n'est jamais
déplacé par la séquence, donc aucun retour téléporté n'est promis.
