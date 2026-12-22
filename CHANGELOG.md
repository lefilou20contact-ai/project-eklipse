# Changelog

## v0.4.1 — Optimisation petit PC (22 décembre 2026)

Ciblé sur le PC de test d'Alexandre : Celeron N3350, ~4 Go de RAM,
Intel HD Graphics 500. Gameplay et identité inchangés.

- **Pingouins-clients** : l'IA réfléchit 5 fois/seconde au lieu de 20
  (décalée par entité) ; le pathfinding n'est relancé que si le joueur
  a bougé de plus de 2 blocs ou chaque seconde, au lieu d'un
  `moveTo()` à chaque tick ; test « regardé » sans allocation, raycast
  seulement si le regard est déjà dans la bonne direction ; portée de
  suivi 64 -> 40 blocs, tracking client 64 -> 10 chunks.
- **Réserve** : les cellules sont construites par tranches
  (2 colonnes/tick, ~224 blocs max) au lieu de jusqu'à 3 cellules
  (~5 400 blocs) dans un seul tick à chaque frontière ; on ne pose un
  bloc que s'il diffère de l'existant. Cellule d'arrivée immédiate.
- **Plafonniers** : bascules d'éclairage beaucoup plus rares (chaque
  bascule force recalcul d'éclairage + remaillage de chunk).
- **HUD/menu** : suppression des voiles plein écran (overdraw GPU
  intégré), textes et identifiants mis en cache au lieu d'être recréés
  à chaque frame.
- **Régisseur** : ambiance/annonces vérifiées 4 fois/seconde au lieu
  de 20 ; génération de la Galerie sans poses redondantes.

## v0.4.0 — Tout le gameplay, partout (21 décembre 2026)

- **Correctif Horizon prioritaire** : la création de monde plantait
  (« Failed to access world — invalid world generation field: type »).
  Cause : les JSON de dimension copiés de Fabric
  (`data/project_eklipse/dimension|dimension_type|worldgen`) — Horizon
  n'enregistre pas une dimension comme ça. Retirés ; la Réserve est
  désormais enregistrée en code (`register_dimension`, générateur plat).
- **Horizon, gameplay branché** : commandes `/eklipse`
  (aide/phase/magasin/galerie/reserve/clients/carte/consentement/
  compagnons), clics clochette/article/porte/caisse/comptoir/étagère/
  plafonnier, génération de la Galerie (`/eklipse galerie`) et de la
  Réserve (allées, articles, caisse, clients), pingouin-client
  déclaratif (template wandering_trader), annonces interphone diffusées.
  Limite : l'IA observatrice custom (`EntityPart`) est native
  uniquement, absente en wasm.
- **Fabric, plus d'interactions** : comptoir et étagères fouillables,
  plafonnier tactile, article lisible accroupi, clochette sonnée deux
  fois, carte de fidélité-boussole accroupi, pingouin qui lâche une
  étiquette à sa mort, commandes `/eklipse aide|galerie|reserve|clients`,
  interphone et musique d'ascenseur dans la Galerie, murmures en Réserve.

## v0.3.0 — Le menu de la Galerie (21 décembre 2026)

- Interface propre au mod, comme demandé dans le prompt d'origine
  (« le jeu aura sa propre interface : logo, texture, son, etc. »).
- Fabric : écran titre et écran de pause habillés aux couleurs de
  la Galerie — fond allée froide sous éclipse dorée, logo
  PROJECT: EKLIPSE redessiné, accroche traduite fr/en, barres
  glitch animées, liserés dorés. Le menu vanilla reste intact.
- HUD de la Réserve assorti : liserés dorés et logo.
- Horizon : mêmes logo, fond de menu, icône et textes traduits
  embarqués dans le `.hmod` ; le format Horizon ne permet pas
  encore de menu custom, l'identité visuelle voyage avec le mod.
- Compilation automatique des deux versions à chaque push.

## v0.2.0 — La Galerie de l'Éclipse (20 décembre 2026)

- Concept original : magasin impeccable ouvert 24h/24 généré près
  du spawn, cycle d'éclipse en 3 phases (Claire, Partielle,
  Totale), clochette du comptoir, porte de la réserve ouverte en
  éclipse totale.
- La Réserve : arrière-boutique procédurale, 5 étiquettes de prix
  à arracher, caisse de sortie.
- Pingouins-clients observateurs : figés quand regardés en phase
  Partielle, appel caisse à moins de 5 blocs sans être regardé.
- Consentement explicite pour le dossier dédié
  `Documents/ProjectEklipse`, compagnons PC multi-écran et
  téléphone opt-in.
- Version Horizon Launcher (`.hmod` WebAssembly + contenu, Rust).
- 21 décembre 2026 : les deux versions compilent en GitHub
  Actions, jar Fabric et `.hmod` Horizon publiés en artefacts.

## v0.1.0 (19 décembre 2026)

- Première version : magasin généré, dimension Niveau 0,
  pingouin screameur, directeur d'horreur, compagnons.
