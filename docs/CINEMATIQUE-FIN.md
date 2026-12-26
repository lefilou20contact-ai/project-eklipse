# Cinématique teaser — approche de la fin — PROJECT: EKLIPSE

Demandée par Alexandre le 26 décembre 2026, précisée le même jour :
« L'approche de la fin pardon du mod pour la vidéo », puis
« La cinémathèque pour le treaser [teaser] ». Cinématique courte
pour le teaser PROJECT: EKLIPSE d'avance pour ses vacances, plan
décidé le 24 décembre : tourner maintenant, date ajoutée à la fin
au montage, Eklipse premier teaser avec « 2027 », précision
croissante ensuite ChatGPT, Mistral, Claude. Aucune date n'est
incrustée dans le jeu. À lancer par la commande quand il tourne ;
rejouable après cooldown pour refaire une prise.

## Commande

- `/eklipse cinematique` — Fabric : admin (propriétaire solo ou
  gamemaster). Horizon : même commande, sans contrôle de
  permission prouvé dans l'API wasm au pin actuel.
- `/eklipse secours` — annule la cinématique en cours (Fabric :
  retour exact à l'origine ; Horizon : arrêt de la séquence).
  Sert aussi, comme avant, à sortir du monde de poche après 3 min.

## Déroulé Fabric teaser (~26 s, 520 ticks, plans courts)

1. Téléphone qui vibre si un compagnon est connecté + interphone : « La Galerie Éclipse va bientôt fermer. »
2. Magasin : la Galerie ouverte près du spawn, musique d'ascenseur.
3. Trois pingouins-clients statues en arc devant le joueur,
   qui le regardent. Cosmétique, aucun bloc touché.
4. Notification poche « La Galerie t'a choisi », Réserve, cinq étiquettes puis caisse. Glitch tous écrans
   (atténué si screamer désactivé).
5. L'éclipse avance, elle approche ; compagnons appairés :
   vibration, seulement s'ils sont démarrés avec consentement.
6. Fondu noir : clignotant avec effet de lumière seulement si le
   screamer est activé des deux côtés, fondu simple sinon
   (désactivé par défaut en version de test, réglage temporaire).
7. Fondu type village/pingouin : les pingouins disparaissent pendant le noir.
8. Logo final en texte : « PROJECT: EKLIPSE — l'éclipse
   approche. » Place libre au montage pour ajouter « 2027 ».
9. Retour exact position/orientation/dimension d'origine.

Garde-fous : cooldown 5 minutes par joueur, refus si déjà en
cours ou dans le monde de poche, aucun bloc détruit, inventaire
jamais touché, mort/déconnexion/changement de dimension =
nettoyage des pingouins sans téléport forcé, journal dédié
seulement avec consentement (comme le reste du mod).

## Horizon

Mêmes étapes et textes via `server_tick`, sons et avance
d'éclipse par commandes serveur, annulation par
`/eklipse secours`, cooldown 5 minutes. Limites honnêtes wasm :
pas de fondu noir client, pas de pingouins suivis puis supprimés,
pas de retour téléporté (le joueur n'est jamais déplacé), pas de
contrôle admin prouvé au pin. Voir docs/HORIZON-LIMITES.md.

## Usage teaser

Ce n'est pas une annonce de fin des versions dans le jeu :
c'est l'approche de la fin du mod en format teaser, filmable,
à fin ouverte. Tourner dans la Galerie, caméra en place, lancer
`/eklipse cinematique`, garder le plan logo final pour ajouter
« 2027 » au montage.
Aucune release GitHub
n'est publiée sans test en jeu validé par Alexandre : retest de
création de monde (bug v0.7.10 corrigé en v0.7.11), puis
`/eklipse cinematique` dans la Galerie, annulation par
`/eklipse secours`, et relance après cooldown.
