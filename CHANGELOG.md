# Changelog

## v0.10.1 — Storyboard teaser validé intégré (27 décembre 2026)

- Alexandre : « Valide ce storyboard, mets-le dans le mod »,
  d'après NationsGlory Trailer Officiel et Esports World Cup
  EWC26 Paris (style seulement, aucun asset repris).
- Storyboard 80 s en 8 temps intégré : docs/TEASER-v0.10.md
  remplacé, plans /eklipse plan 1-10 réalignés (éclipse dorée
  overlay noir, grand plan Galerie, mannequin tête, Réserve,
  climax contre-plongée, éclipse totale, téléphone noir
  « Ne te retourne pas », respiration mannequins, logo noir),
  voix minimales, titres système retirés, aucune date
  incrustée (2027 au montage), chute « vous êtes en rayon ».
- Versions resynchronisées 0.10.1. Aucune release GitHub.

## v0.10.0 — Retours IA appliqués (27 décembre 2026)

- Alexandre : « Applique tout », après retours Perplexity, Kimi,
  DeepSeek, ChatGPT, Claude (Mistral volontairement non demandé).
  Détail honnête fait/partiel/impossible : docs/V0.10-RETOURS-IA.md.
- Mémoire du jeu persistante entre sessions, ticket personnalisé,
  Client Zéro angles morts qui apprend, village pré-chaos et
  conséquences, menu qui se souvient/ment, faux crash propre
  désactivé par défaut, rapports et journal mutant dans le dossier
  dédié avec consentement, téléphone contextuel et différé,
  article vitrine « VENDU » version sûre, caisse 6/5, pièce
  impossible simple, objet poche « ??? » symbolique.
- Teaser par plans `/eklipse plan 1-10`, storyboard fusionné
  60-75 s docs/TEASER-v0.10.md, chute « vous êtes en rayon »,
  aucune date incrustée (2027 au montage).
- Horizon/Android : mémoire de session, types context/delayed,
  flashs bornés photosensibilité. Versions resynchronisées 0.10.0.
- Aucune release GitHub. Test en jeu Alexandre en attente.

## v0.9.0 — Vrais plans cinématographiques + village corrigé (26 décembre 2026)

- Retour d'Alexandre : « la cinématique c'est merdique »,
  « je m'attends genre a des plans cinématographiques de fou ».
  La séquence texte/statues/fondu est remplacée par une vraie
  caméra détachée Fabric (32 s, coupes nettes, FOV animé, HUD
  masqué puis restauré, letterbox) : plongée aérienne,
  travelling ras du sol, orbite 180°, push-in, travelling
  arrière grand angle, contre-plongée dolly-zoom, plongée
  tournante, orbite basse pendant le noir, travelling avant,
  pull-back logo sans date (2027 au montage). Cinq pingouins
  en arc, disparition pendant le noir, retour exact, annulation
  `/eklipse secours`, cooldown 5 min, aucun bloc détruit.
- Village corrigé selon la demande du 24 décembre : départ
  ~2 chunks (32 blocs) au lieu de 56, retour 24 blocs, chaos
  cosmétique sans bloc détruit, pingouin au milieu, noir
  clignotant à l'approche puis arrêt et pingouin disparu
  (suppression après la fin du noir, plus pendant), villageois
  qui fuient vers l'extérieur.
- Horizon : mêmes textes sur 32 s, limite honnête wasm, pas de
  caméra détachée/FOV/HUD, vrais plans Fabric uniquement.
- Versions Fabric / Horizon / Android resynchronisées en 0.9.0.

## v0.8.3 — Correctif build Fabric (26 décembre 2026)

- Build Fabric rouge #53, #54 et #55 (v0.8.0 à v0.8.2) réparé :
  dans `EklipseCommands`, la commande `/eklipse cinematique`
  enchaînait `.requires(EklipseCommands::canAdmin)` puis
  `executes(...)` sans point ni parenthèse fermante, erreur de
  syntaxe Java que les auto-tests statiques ne voyaient pas.
  Corrigé en `.requires(...).executes(...)`, compilation Java
  complète vérifiée localement contre le vrai client 26.3,
  auto-test anti-régression ajouté sur ce chaînage.
- Cinématique teaser inchangée : `/eklipse cinematique`,
  annulation `/eklipse secours`, cooldown 5 min, fondu noir
  clignotant seulement si screamer activé (désactivé par
  défaut en test).
- Versions Fabric / Horizon / Android resynchronisées en 0.8.3.

## v0.8.2 — Cinématique teaser (26 décembre 2026)

- Précision d'Alexandre : « La cinémathèque pour le treaser
  [teaser] ». La cinématique devient courte et filmable pour le
  teaser PROJECT: EKLIPSE d'avance (vacances) : ~26 s, plans
  courts — téléphone qui vibre si compagnon connecté, magasin,
  trois pingouins statues, notification poche, Réserve,
  5 étiquettes/caisse, éclipse qui approche, fondu noir
  village/pingouin (clignotant seulement si screamer activé),
  disparition, logo final « PROJECT: EKLIPSE — l'éclipse
  approche. » sans date incrustée : « 2027 » s'ajoutera au
  montage, comme décidé le 24 décembre. Annulable par
  `/eklipse secours`, cooldown 5 min, aucun bloc détruit,
  inventaire préservé, retour exact. Horizon : mêmes étapes et
  textes, limites wasm inchangées.
- Versions Fabric / Horizon / Android resynchronisées en 0.8.2.

## v0.8.1 — Approche de la fin, pour la vidéo (26 décembre 2026)

- Précision d'Alexandre : « L'approche de la fin pardon du mod
  pour la vidéo ». La cinématique n'annonce plus brutalement la
  fin des versions dans le jeu : montée filmable (magasin,
  pingouins, Réserve, éclipse qui approche, fondu, disparition),
  bascule finale ouverte « PROJECT: EKLIPSE — l'éclipse
  approche. La Galerie n'a pas encore fermé. Reviens quand elle
  sera totale. », retour exact, rejouable après cooldown pour
  refaire une prise. Textes Fabric et Horizon, README et docs
  alignés.
- Versions Fabric / Horizon / Android resynchronisées en 0.8.1.

## v0.8.0 — Cinématique de fin des versions (26 décembre 2026)

- **Nouvelle commande admin `/eklipse cinematique`** (demande
  d'Alexandre : « fait une commande pour qu'on crée la
  cinémathèque [cinématique] du mod (ce qui signifera la fin des
  versions de ton mod) ») : séquence scriptée d'environ 46 s —
  interphone, magasin, trois pingouins statues, Réserve et
  5 étiquettes, éclipse qui avance une dernière fois, fondu noir
  clignotant seulement si screamer activé (fondu simple sinon,
  désactivé par défaut en test), disparition des clients,
  « PROJECT: EKLIPSE — fin des versions », retour exact à
  l'origine. Aucun bloc détruit, inventaire préservé, cooldown
  5 min, annulable par `/eklipse secours`, nettoyage sans
  téléport forcé en cas de mort/changement de dimension.
- **Horizon** : même commande en version wasm honnête (textes,
  sons, éclipse, annulation ; pas de fondu client ni de
  pingouins suivis/supprimés au pin actuel).
- **Fin des versions** : v0.8.0 est la dernière version prévue.
  Aucune release GitHub publiée sans test en jeu validé par
  Alexandre. Android inchangé fonctionnellement, version
  resynchronisée.
- Versions Fabric / Horizon / Android resynchronisées en 0.8.0.

## v0.7.11 — Création de monde Fabric (25 décembre 2026)

- **Fabric** : `dimension_type/reserve.json` et
  `worldgen/biome/reserve.json` étaient au format d'avant
  1.21.11 (`ultrawarm`, `bed_works`, `effects`, `spawners`...),
  rejeté par Minecraft 26.3 au chargement des registres
  datapack, donc à la création d'un monde. Réécrits au format
  26.3 avec environment attributes, d'après les fichiers
  vanilla du vrai client.jar 26.3 (the_nether, the_void),
  mêmes réglages de Réserve : pas de ciel, plafond, lits et
  ancre de réapparition refusés, piglins sûrs, pas de raids,
  aucun spawn naturel. Auto-tests anti-régression ajoutés.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.11.

## v0.7.10 — Correctif build Fabric (24 décembre 2026)

- **Fabric** : `Screens.getButtons` n'existe pas dans l'API
  26.3, remplacé par `Screens.getWidgets`, vérifié par javap
  dans le vrai jar Fabric Screen API. Compilation Java locale
  complète contre le vrai client.jar 26.3 avant push.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.10.

## v0.7.9 — Ton jeu ne t'appartient plus (24 décembre 2026)

- **Fil rouge** : notifications, village transformé, chunk
  corrompu, téléphone qui vibre seul et poche forcée disent la
  même chose, ton jeu ne t'appartient plus. Consentement et
  opt-in inchangés, aucun effet hors jeu.
- **Glitch tous écrans** pendant les événements pingouin :
  écran principal Fabric, écrans secondaires et téléphone via
  le compagnon, 0,9 s, atténué si le screamer est désactivé,
  complet si activé.
- **Réglages de test** documentés dans le README : screamer
  désactivé par défaut et commandes de test sont temporaires,
  à revoir avant la release vidéo/publique.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.9.

## v0.7.8 — Monde de poche (24 décembre 2026)

- **Fabric** : événement rare, notification creepy interphone et
  téléphone, puis téléportation dans une poche fermée de la
  Réserve. Bloqué jusqu'à résolution : arracher 3 étiquettes
  cachées et passer à la caisse miniature, retour exact à la
  position et dimension d'origine, inventaire préservé.
  Anti-softlock : retour automatique après 8 min, commande
  `/eklipse secours` après 3 min, mort et reconnexion gérées.
  Premier passage après environ 10 min, cooldown 12 à 25 min,
  consentement requis, pas pendant un village ou une corruption.
  Test admin : `/eklipse evenement poche`. Horizon inchangé.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.8.

## v0.7.7 — Téléphone vivant, village, corruption (24 décembre 2026)

- **Fabric, téléphone** : événements aléatoires bornés sur le
  compagnon connecté, vibrations, messages interphone et flashs
  légers toutes les 90 à 240 s (60 à 150 s en Réserve ou éclipse
  totale), consentement requis, flash seulement si le screamer
  est activé. Android vibre pour de vrai, page iOS vibre et
  flashe quand le navigateur l'autorise.
- **Fabric, village** : visite d'un village, départ d'environ
  1 à 2 chunks, ordre de revenir par interphone et téléphone,
  retour en chaos cosmétique (fumée, braises, villageois en
  panique, aucun bloc détruit), pingouin immobile au milieu,
  écran noir qui clignote avec effet de lumière puis s'arrête
  net, pingouin disparu. Screamer désactivé : fondu noir simple
  sans clignotement. Cooldown 20 min, un même village une fois
  par session.
- **Fabric, corruption de chunk** : rare, premier passage après
  environ 5 min puis cooldown 15 à 30 min. Un chunk à 2-3 chunks
  du joueur, jamais le sien ni près du magasin ni dans la
  Réserve, au plus 48 blocs de surface remplacés par des blocs
  de la Galerie, sauvegardés et restaurés après 20 s, à la
  déconnexion ou à l'arrêt du serveur.
- Commandes de test admin : `/eklipse evenement telephone`,
  `/eklipse evenement village`, `/eklipse evenement corruption`.
- Horizon inchangé sur ces points : pas de menu custom, de
  compagnons ni de cinématique client en wasm.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.7.

## v0.7.6 — Recommandation téléphone (24 décembre 2026)

- **Fabric** : phrase visible sur l'écran de consentement au
  lancement et sur l'écran compagnons de la page d'accueil :
  « Pour une meilleure expérience, il est recommandé
  d'accepter et de connecter ton téléphone. » (et équivalent
  anglais). Sans pression : Refuser et Plus tard restent aussi
  faciles, aucun démarrage automatique. Mise en page compacte
  sur les petites hauteurs d'écran pour que tout tienne.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.6.

## v0.7.5 — Compagnons dès la page d'accueil (24 décembre 2026)

- **Fabric** : bouton « Compagnons (téléphone / écrans) » sur
  l'écran titre, sans entrer dans un monde ni taper de commande.
  Écran compagnon propre : état du serveur local,
  démarrer/arrêter, adresse IP locale et code d'appairage à
  6 chiffres affichés pour Android et la page iOS, nombre
  d'appareils connectés, rappel opt-in et local uniquement.
  Sans consentement, l'écran propose d'abord le consentement ;
  aucun démarrage automatique. Horizon inchangé : menu custom
  et compagnons impossibles en wasm.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.5.

## v0.7.4 — Consentement dès le lancement (24 décembre 2026)

- **Fabric** : le consentement fichiers/compagnons est proposé
  dès le lancement du jeu, à l'écran titre, avant tout monde :
  écran propre à l'identité de la Galerie expliquant le dossier
  dédié `Documents/ProjectEklipse`, les fichiers créés, les
  compagnons opt-in, l'absence d'accès complet silencieux au PC
  et le retrait par `/eklipse consentement non`. Boutons
  Accepter / Refuser (décision persistée, écran non réaffiché)
  et Plus tard (passe pour la session, rien n'est créé).
  Horizon inchangé : pas de menu custom en wasm.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.4.

## v0.7.3 — Correctif build Android (24 décembre 2026)

- **Android compagnon** : séquence d'échappement Kotlin invalide
  (`\-` dans la validation d'IP, introduite en v0.7.2) corrigée,
  le build Android compile de nouveau. Auto-test statique ajouté
  pour attraper les échappements Kotlin invalides.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.3.

## v0.7.2 — Audit bugs (24 décembre 2026)

- **Fabric, objets perdus** : étiquette/carte tombent aux pieds si
  l'inventaire est plein au lieu de disparaître ; plafond de
  5 étiquettes aussi côté Fabric (article non consommé au-delà).
- **Fabric, mannequins** : statut statue persisté en NBT, ils ne
  redeviennent plus des clients actifs après rechargement.
- **Fabric, magasin** : porte existante cherchée dans la colonne
  (hauteur de surface variable), réessais bornés si la génération
  échoue au lieu de ne plus jamais générer.
- **Fabric, Réserve** : cellule d'arrivée terminée si elle était en
  cours de construction ; retour après redémarrage sans rafale
  d'événements ; caisse/porte inutilisables hors de leur dimension.
- **Fabric, commandes** : consentement non accordé depuis la
  console, téléportation Galerie inter-dimension correcte,
  plafond de clients aussi pour /eklipse clients, clochette
  anti-spam (10 s entre avances manuelles), commandes sensibles
  réservées au propriétaire solo / gamemaster, /eklipse sans
  argument répond l'aide, compteur de clients mesuré dans le
  monde au lieu d'incrémenté (plus de plafond définitif après
  despawns), étiquettes farmables seulement dans la Réserve,
  screamer aussi en opt-in côté client.
- **Fabric, menu** : fond de menu seulement hors jeu (plus sur
  livre/panneau en partie), carillon titre sans répétition au
  redimensionnement.
- **Horizon** : étiquettes/caisse seulement dans la Réserve,
  plafond clients exact, commande /eklipse screamer (désactivé
  par défaut, parité Fabric).
- **Android compagnon** : pas de rejeu des anciens événements à
  l'appairage, un seul thread de polling, validation IP/code.
- **Divers** : licence Horizon alignée CC0, file d'écriture
  fichiers bornée, événements compagnons non accumulés éteints.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.2.

## v0.7.1 — Screamer désactivable (23 décembre 2026)

- **Screamer automatique désactivé par défaut** (version de test) :
  `/eklipse screamer oui` pour l'activer, `/eklipse screamer non`
  pour le couper, `/eklipse screamer` pour voir l'état. Réglage
  global, persisté dans la config du mod. L'appel caisse, le sting
  sonore, le journal et les compagnons continuent ; sans screamer,
  les compagnons reçoivent un message simple, pas le flash.
- Versions Fabric / Horizon / Android resynchronisées en 0.7.1.

## v0.7.0 — Audit du prompt : vraie interface, vrai screamer (23 décembre 2026)

Alexandre a testé l'interface Fabric et demandé de relire son prompt
d'origine : audit complet dans `docs/AUDIT-PROMPT.md`.

- **Interface propre, pour de vrai** : logo titre vanilla remplacé
  par PROJECT: EKLIPSE, édition « La Galerie de l'Éclipse », splashs
  propres, panorama Galerie, boutons sombres/or, fonds de menu,
  tous les écrans de menu habillés (avant : options/mondes vanilla),
  carillon interphone à l'écran titre, onglet créatif « Galerie »
  avec tous les blocs et objets (avant : aucun onglet).
- **Vrai screamer pingouin** : l'appel caisse envoie un payload au
  client, visage pingouin plein écran 0,7 s avec glitch, en plus du
  sting sonore et des compagnons.
- **Consentement visible** : à la connexion, carte de fidélité
  donnée si absente, accueil interphone, et effets PC expliqués
  avec bouton [Accepter] cliquable au lieu d'une commande cachée.
  Règle inchangée : consentement explicite, dossier dédié seul.
- **Horizon** : commande `/eklipse` sans argument enregistrée
  (avant, seules les sous-commandes existaient).
- Versions Fabric / Horizon / Android resynchronisées en 0.7.0.

## Non publié — Auto-tests renforcés, doc Horizon à jour (22 décembre 2026)

- **Auto-tests, structure Fabric** : classes entrypoints et configs
  mixins de `fabric.mod.json` présentes, icône présente, clés de
  langue utilisées en Java et sous-titres de `sounds.json` présents
  en fr/en, modèle de chaque blockstate présent. Suite locale :
  192 OK, 0 échec.
- **Doc Horizon resynchronisée** (`docs/HORIZON-LAUNCHER.md`) : le
  tableau Fabric/Horizon et l'état réel dataient d'avant la v0.4.0
  (gameplay « TODO », workflow « manuel ») ; état v0.6.0, builds
  automatiques et limites au pin documentés.

## Non publié — Auto-tests locaux (22 décembre 2026)

- **Auto-tests locaux** : `python3 tools/autotest.py` (commande
  unique, sans jeu ni réseau, voir `docs/AUTO-TESTS.md`). JSON, sons
  et textures référencés, parité fr/en et Fabric/Horizon, versions
  synchronisées, workflows et leurs copies, assets encodés, points
  fragiles connus (étiquettes = 5, anti-doublon galerie, reset entre
  mondes, anciens bugs wool et dimension Horizon), logique pure
  Horizon via `rustc --test` quand il est présent. Branchés en CI
  dans le workflow Fabric.

## v0.6.0 — Vrai pingouin 3D, CI Android, workflows Node 24 (22 décembre 2026)

Points restants après la v0.5.0, traités un par un. Stabilité
Fabric et anti-bug Horizon d'abord, comme demandé.

- **Fabric, modèle 3D du pingouin-client** : fini la silhouette de
  poulet texturée. Modèle dédié (`ClientPenguinModel`, 8 boîtes :
  corps, tête, bec, ailerons, pieds, queue, cravate-éclipse dorée),
  texture 64×64 originale, dandinement en marche, tête qui suit le
  regard, respiration de mannequin au repos. Léger pour petit PC.
  Compilé en local contre le vrai client.jar 26.3 avant push.
- **CI Android** : nouveau workflow `android.yml` (copie dans
  `docs/workflows-a-copier/`), APK debug du compagnon en artefact,
  Gradle 8.9 épinglé (AGP 8.7.3 / Kotlin 2.0.21), JDK 17.
- **Workflows modernisés** : checkout v7, setup-java v6,
  setup-gradle v6, upload-artifact v7 (Node 24, fin des
  avertissements Node 20). Copies à jour dans
  `docs/workflows-a-copier/` ; l'application GitHub Muse n'ayant
  pas la permission workflows, l'application sur GitHub se fait via
  le navigateur connecté au compte d'Alexandre.
- **Horizon, limites revérifiées** dans la doc et le code source
  officiels : modèle déclaratif impossible (template seulement),
  `EntityPart` natif uniquement, menu titre custom partiel sur
  `main` mais non prouvé au pin, fichiers `data_files` idem,
  compagnon réseau local impossible en wasm. Rien d'expérimental
  branché avant le test : preuves dans `docs/HORIZON-LIMITES.md`.
  Texture pingouin 64×64 embarquée côté Horizon, prête pour un
  futur renderer.
- **Release préparée, pas publiée** : notes prêtes dans
  `docs/RELEASE-v0.6.0.md`, publication après le test en jeu
  validé par Alexandre.
- `assets-encoded/` conservé : le push disponible ne transporte que
  du texte UTF-8, les binaires natifs exigeraient un `git push` ou
  un téléversement navigateur ; le contournement base64 reste donc
  nécessaire et les workflows en dépendent.
- Versions Fabric / Horizon / Android resynchronisées en 0.6.0.

## v0.5.0 — Stabilité et compagnons complets (22 décembre 2026)

Audit point par point contre le prompt d'origine d'Alexandre.
Fabric : ajouts poussés + stabilité en priorité. Horizon :
stabilité uniquement, aucun nouvel asset, parcours de test protégé.

- **Fabric, stabilité** : l'état statique (magasin, cellules de la
  Réserve, cycle d'éclipse, régisseur, serveur compagnon) est remis
  à zéro à l'arrêt du serveur — rouvrir un autre monde en solo ne
  donne plus une Réserve sans sol ni un magasin absent. Écritures
  du dossier dédié et génération d'image hors du thread serveur
  (plus d'à-coup FPS sur petit PC). Serveur compagnon durci : code
  d'appairage comparé exactement, timeouts, échappement JSON
  complet, anciens événements purgés au redémarrage. File de
  construction de la Réserve bornée, port compagnon validé,
  génération du magasin protégée contre les échecs, clients du
  régisseur renouvelés après leur mort (avant : 12 maximum, pour
  toujours).
- **Fabric, horreur** : 3 sons synthétisés (grésillement de
  plafonnier, pas juste derrière toi, déchirure d'éclipse sur
  appel caisse), 8 murmures interphone, ticket de caisse imprimé
  dans le dossier dédié avec le temps passé en Réserve, notes
  d'entrée variées, étiquettes annoncées aux écrans appairés,
  écran de mort habillé aux couleurs de la Galerie, commande
  `/eklipse test` pour vérifier ses écrans.
- **Compagnons** : PC multi-écran avec flash glitch et bip sur
  appel caisse, couleurs par type d'événement ; Android devient
  un projet complet compilable (manifest, Gradle, écran gardé
  allumé, IP/code mémorisés, bouton d'arrêt, flash) au lieu d'un
  squelette ; page iOS/navigateur avec plein écran, Wake Lock,
  son WebAudio et statut de connexion.
- **Horizon, robustesse** : `/eklipse galerie` ne reconstruit plus
  le magasin en double (`force` pour reconstruire), plafond de
  12 clients invoqués, étiquettes plafonnées à 5 (pas de farm),
  murmures interphone en rotation, versions Fabric/Horizon
  resynchronisées en 0.5.0, 7 tests de logique.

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
