# Cinématique teaser — vrais plans caméra style trailer Paladium/NG — PROJECT: EKLIPSE

Refaite le 26 décembre 2026 après le retour d'Alexandre :
« la cinématique c'est merdique », « je m'attends genre a des
plans cinématographiques de fou ». La v0.8.3 texte/statues/fondu
est remplacée par une vraie caméra détachée Fabric.

## Commande

- `/eklipse cinematique` — admin Fabric, 32 s, cooldown 5 min,
  rejouable pour refaire une prise.
- `/eklipse secours` — annule : caméra rendue au joueur, FOV et
  HUD restaurés, retour exact à l'origine.

## Plans Fabric (caméra détachée, coupes nettes, FOV animé)

Le joueur reste sur place, cinq pingouins-clients statues en arc
devant lui. HUD masqué, bandes letterbox haut/bas.

1. **Plongée aérienne** (3,5 s) : très haut derrière, descente
   en arc vers le magasin/joueur, FOV 85→70.
2. **Travelling ras du sol** (3 s) : latéral à 35 cm du sol,
   contre-plongée sur les pingouins, FOV 78→72.
3. **Orbite 180°** (4 s) : arc complet autour du joueur et des
   clients, FOV 70→64.
4. **Push-in** (3 s) : avance lente sur le joueur, FOV 82→42.
5. **Coupe nette, travelling arrière rapide** (2,5 s) :
   grand angle FOV 95→88, notification poche + glitch.
6. **Contre-plongée dolly-zoom** (3 s) : caméra avance vers le
   pingouin central pendant que le FOV s'ouvre 48→92, éclipse
   qui approche, téléphone qui vibre si compagnon connecté.
7. **Plongée verticale tournante** (3 s) : arc en hauteur,
   FOV 76→68.
8. **Orbite basse** (3 s) : fondu noir (clignotant seulement si
   screamer activé, fondu simple sinon, désactivé par défaut),
   les pingouins disparaissent pendant le noir.
9. **Travelling avant lent** (3 s) dans le vide laissé,
   FOV 66→58.
10. **Pull-back logo** (4 s) : recul et montée, logo
    « PROJECT: EKLIPSE — l'éclipse approche » en surimpression,
    sans date : « 2027 » s'ajoute au montage du teaser.

Garde-fous : aucun bloc détruit, inventaire jamais touché,
retour exact position/orientation, FOV/HUD restaurés même en
annulation, mort ou changement de dimension = arrêt propre sans
téléport forcé, compagnons seulement déjà démarrés avec
consentement. À tourner idéalement dans la Galerie, face aux
rayons, avec de l'espace libre autour (les plans traversent les
blocs, caméra détachée : éviter un mur collé derrière).

## Village corrigé (demande du 24 décembre)

Ce qui différait : départ détecté à plus de 56 blocs (~3,5
chunks) au lieu de 1 à 2 chunks, retour à 28 blocs, noir dès
14 blocs, pingouin supprimé 0,75 s après le début du noir donc
avant la fin du clignotement, villageois qui sautaient au hasard.

Corrigé : visite détectée à moins de 24 blocs du centre,
départ à plus de 32 blocs (~2 chunks) = ordre de revenir +
vibration téléphone, retour à moins de 24 blocs = chaos
cosmétique (fumée, braises, étincelles, villageois qui fuient
vers l'extérieur, aucun bloc détruit), pingouin statue au
milieu, approche à moins de 10 blocs = écran noir qui clignote
avec effet de lumière (fondu simple si screamer désactivé),
puis arrêt du noir et le pingouin n'est plus là. Cooldown
20 min, un même village une fois par session.

## Horizon

Même commande et mêmes textes/sons/éclipse sur 32 s, annulation
`/eklipse secours`, cooldown 5 min. Limite honnête wasm : pas de
caméra détachée, pas de FOV/HUD client, pas de fondu, pas de
pingouins suivis/supprimés, pas de contrôle admin prouvé. Les
vrais plans cinématographiques sont Fabric uniquement.

Aucune release GitHub sans test en jeu validé par Alexandre.
