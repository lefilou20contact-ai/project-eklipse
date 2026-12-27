# Teaser PROJECT: EKLIPSE — storyboard validé 80 s (v0.10.1)

Validé par Alexandre le 27 décembre 2026 : « Valide ce
storyboard, mets-le dans le mod », d'après ses deux exemples
regardés le même jour (style seulement, aucun asset repris) :

1. NationsGlory — Trailer Officiel (YouTube, 2 min 03) :
   ouverture planète/éclipse, grands plans shaders bandes
   cinéma sans HUD, montée en échelle, climax sombre
   rouge/cyan en contre-plongées, fondu noir, respiration
   paisible, logo seul sur fond noir, aucun titre explicatif.
2. Esports World Cup EWC26 Paris (Facebook, 1 min 26) : CGI
   sombre noir/bronze/or, statues héroïques, matière abstraite,
   montée vers révélation géante, carton final logo + dates,
   aucun titre intermédiaire.

Ce qu'on reprend : image avant texte, presque aucun titre
pendant le trailer, noir/or éclipse, contrastes forts,
contre-plongées qui rendent le pingouin imposant, montée en
échelle d'un lieu parfait à un monde contaminé, respiration
avant logo, carton final noir. Durée cible 80 s, version
courte 30 s ensuite. La vraie vidéo se monte hors jeu
(DaVinci Resolve ou équivalent) : cuts sur les temps forts,
ralentis réservés mannequin/étiquette/téléphone, aucune date
incrustée dans le mod, « 2027 » ajouté au montage seulement.

## Storyboard 80 secondes, 8 temps, 10 plans à filmer

`/eklipse plan <1-10>` joue un seul plan caméra détachée à
filmer dans la Galerie (espace libre devant le joueur),
pingouins statues en arc, HUD masqué, letterbox, libellé de
tournage en chat (pas incrusté). `/eklipse cinematique`
enchaîne les 10 plans (32 s de matière). `/eklipse secours`
annule. Aucun bloc détruit, inventaire jamais touché, retour
exact à l'origine, cooldown 5 min pour l'enchaîné.

| Plan | Temps montage | Image | Son / voix |
|---|---|---|---|
| 1 | 0:00-0:08 | Noir, éclipse dorée qui se forme lentement (overlay client), push très lent | Basse profonde au montage, clochette lointaine, aucun texte |
| 2 | 0:08-0:18 | Grand plan aérien shaders, travelling lent vers la Galerie impeccable | Musique d'ascenseur propre, voix interphone chaleureuse : « Nous sommes ouverts. » |
| 3 | 0:18-0:28 | Travelling rayons ras du sol, mannequins parfaits, le central tourne la tête vers la caméra à mi-plan (ralenti au montage) | Musique qui ralentit, fausse note |
| 4 | 0:28-0:40 | Réserve : push-in lent allées froides, étiquette au ralenti au montage, plafonniers qui meurent | Néons, percussions qui montent |
| 5 | 0:28-0:40 | Coupe nette, travelling arrière rapide porte de la Réserve, plans de plus en plus courts | Souffle, néons |
| 6 | 0:40-0:52 | Climax sombre rouge/cyan : contre-plongée pingouin central, dolly-zoom | Voix : « Vous n'êtes pas un client. » |
| 7 | 0:40-0:52 | Plongée tournante éclipse totale, clients qui avancent, village désert à filmer en conditions réelles si possible | Montée musicale |
| 8 | 0:52-1:02 | Noir presque total (overlay client), vrai téléphone qui vibre sur une table au montage, écran « Ne te retourne pas », compagnon émis si connecté | Silence, vibration seule, bip interphone |
| 9 | 1:02-1:12 | Respiration trompeuse : travelling avant Galerie paisible, puis tous les mannequins tournent la tête d'un cran vers la caméra | Calme, puis silence |
| 10 | 1:12-1:20 | Noir, logo PROJECT: EKLIPSE doré (overlay client), glitch léger au montage | Carillon distordu, voix : « …vous êtes en rayon. » Puis « 2027 » au montage seulement |

## Comment filmer

1. Dans la Galerie, espace libre devant toi, shaders si ton PC
   suit pour les plans 2 et 7, sinon plans tels quels.
2. `/eklipse plan 1` à `/eklipse plan 10`, une prise par plan,
   enregistre l'écran, `/eklipse secours` si une prise rate.
3. Plan 8 : filme aussi un vrai téléphone sur une table qui
   vibre, écran « Ne te retourne pas », c'est le plan réel du
   montage ; l'overlay noir en jeu sert de matière de secours.
4. Monte dans DaVinci Resolve : 80 s, cuts sur les kicks,
   aucun titre intermédiaire sauf téléphone et logo final,
   bandes cinéma, aucun HUD, « 2027 » à la fin seulement.
5. Version courte 30 s ensuite : plans 1, 3, 6, 8, 10.

## Garde-fous

Flashs/screamer désactivables et désactivés par défaut en
test, aucun flash rapide dans les plans, jamais plus de
3 flashs par seconde au montage, avertissement
photosensibilité si flashs ajoutés. Petit PC : plans courts,
aucun bloc touché. Horizon : limite wasm honnête, pas de
caméra détachée, d'overlay ni de plans séparés, seuls les
textes/sons de la cinématique enchaînée existent là-bas ;
les vrais plans sont Fabric uniquement.

« La Galerie n'est pas hantée. Elle est occupée. »
« Vous n'êtes pas un client… vous êtes en rayon. »
