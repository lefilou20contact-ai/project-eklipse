# PROJECT: EKLIPSE v0.6.0 — notes de release (BROUILLON, ne pas publier avant le test en jeu d'Alexandre)

> Statut : préparé le 22 décembre 2026. La première release GitHub
> ne sera publiée qu'après le test en jeu validé par Alexandre
> (Horizon nouveau monde + parcours complet, puis Fabric).
> Artefacts à attacher le jour J : `project-eklipse-jar` (Fabric),
> `project-eklipse-hmod` (Horizon), APK debug compagnon Android.

## La Galerie de l'Éclipse

Un magasin impeccable, ouvert 24h/24, généré près du spawn. Au fond,
la porte de la réserve. Le magasin vit au rythme du cycle d'éclipse
(Claire → Partielle → Totale) : sonne la clochette du comptoir pour
faire avancer l'éclipse, entre dans la Réserve en éclipse totale,
arrache 5 étiquettes de prix et passe à la caisse de sortie. Les
pingouins-clients te suivent à distance, se figent quand tu les
regardes, et avancent même regardés en éclipse totale. S'ils arrivent
à moins de 5 blocs sans être regardés : appel caisse, l'interphone
annonce ton nom, l'éclipse avance.

## Nouveautés v0.6.0

- **Vrai modèle 3D du pingouin-client** (Fabric) : corps, tête, bec,
  ailerons, pieds, queue, cravate-éclipse dorée, texture 64×64
  originale, dandinement en marche, tête qui suit le regard,
  respiration de mannequin au repos. 8 boîtes : léger pour petit PC.
- **CI Android** : le compagnon Android compile en GitHub Actions
  (APK debug en artefact, Gradle 8.9 épinglé pour AGP 8.7.3).
- **Workflows modernisés** : actions GitHub en Node 24
  (checkout v7, setup-java v6, setup-gradle v6, upload-artifact v7),
  fin des avertissements Node 20.
- Versions Fabric / Horizon / Android resynchronisées en 0.6.0.

## Rappel v0.5.0

Stabilité Fabric (reset complet entre mondes, écritures du dossier
dédié en arrière-plan, serveur compagnon durci), 3 nouveaux sons,
ticket de caisse dans le dossier dédié, compagnons PC/Android/iOS
complets, Horizon anti-doublon et plafonds anti-farm.

## Installation

- **Fabric** (Minecraft Java 26.3) : Fabric Loader 0.20.1 + Fabric
  API 0.169.4+26.3, jar dans `mods/`, `/eklipse magasin` en jeu.
- **Horizon Launcher** : `.hmod` dans `horizon-mods/`, activer,
  redémarrer, `/eklipse galerie` en jeu.
- **Compagnon Android** (optionnel, Fabric) : APK debug, puis en jeu
  `/eklipse consentement oui` et `/eklipse compagnons oui`, saisir
  l'IP locale du PC et le code d'appairage dans l'appli.

## Consentement, toujours

Rien sans accord explicite : fichiers uniquement dans
`Documents/ProjectEklipse` après `/eklipse consentement oui`,
compagnons PC/Android/iOS uniquement après `/eklipse compagnons oui`,
révocables à tout moment. Aucun accès silencieux au PC, jamais.

## Limites connues

- Horizon (wasm sandboxé) : IA observatrice custom et menu titre
  custom impossibles avec l'API du build épinglé ; pingouin sur
  template wandering_trader ; pas de compagnon réseau local.
  Détail et preuves : `docs/HORIZON-LIMITES.md`.
- APK Android debug : signé avec la clé debug du runner, installable
  en sideload, pas publiable sur le Play Store ; désinstaller avant
  de réinstaller une nouvelle version.

## Checklist de test avant publication

- [ ] Horizon : nouveau monde, `/eklipse galerie` (x2, anti-doublon),
      clochette → éclipse totale, porte, 5 étiquettes (pas de 6e),
      caisse.
- [ ] Fabric : deux mondes à la suite (reset), parcours complet,
      nouveau modèle pingouin en jeu (marche, mannequin, regard),
      sons Réserve, ticket de caisse, `/eklipse test`, FPS petit PC.
- [ ] Android : APK installé, appairage, `/eklipse test` reçu.
