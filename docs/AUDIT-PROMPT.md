# Audit du prompt d'origine (23 décembre 2026)

Alexandre a testé l'interface Fabric v0.6.1 et demandé de relire son
prompt du 19 décembre 2026 point par point. Verdict honnête :

1. **Backrooms plus poussées/mystérieuses/horrifiques** — partiel :
   Galerie + Réserve procédurale, cycle d'éclipse, interphone,
   murmures, pas derrière. Manquait un vrai screamer plein écran :
   ajouté en v0.7.0 (payload serveur -> visage pingouin 0,7 s).
2. **Structure générée, pas un monde pré-créé, passage dedans** —
   fait : magasin 21x15 généré près du spawn, porte de la réserve
   au fond, ouverte en éclipse totale. Limite : forme fixe, pas de
   variantes procédurales du magasin lui-même.
3. **Screameurs pingouins** — partiel avant v0.7.0 : pingouins-
   clients observateurs, appel caisse, sting sonore, mais aucun
   visage plein écran. Corrigé en v0.7.0.
4. **Accès à l'ordinateur COMPLET (concept FuzeIII)** — volontairement
   limité, règle posée dès le départ : consentement explicite,
   dossier dédié `Documents/ProjectEklipse`, jamais d'accès silencieux.
   Défaut corrigé en v0.7.0 : le consentement était caché dans une
   commande ; il est maintenant expliqué à la connexion avec un
   bouton [Accepter] cliquable, et la carte de fidélité est donnée.
5. **Interface propre (logo, texture, son, etc.)** — c'était le plus
   gros oubli visible : simple habillage par-dessus le menu vanilla
   (logo Minecraft central, splash jaune, boutons et panorama
   vanilla, écrans options/mondes 100 % vanilla, aucun onglet
   créatif). Corrigé en v0.7.0 : logo titre remplacé
   (`assets/minecraft/textures/gui/title/minecraft.png`), édition,
   splashs propres, panorama Galerie, boutons sombres/or, fonds de
   menu, tous les écrans de menu habillés, carillon interphone à
   l'écran titre, onglet créatif « Galerie ». Restent vanilla :
   inventaire/conteneurs, chat, cœurs/faim, écran de chargement.
6. **Créer des fichiers** — fait, avec consentement, dossier dédié
   uniquement (notes, journal, images, ticket de caisse).
7. **Multi-écran** — fait côté Fabric via le compagnon PC opt-in
   (flash glitch sur tous les écrans), mais programme séparé à
   lancer à la main, pas intégré au jar.
8. **Android / iOS** — compagnon Android complet + CI APK, page web
   iOS plein écran ; appairage manuel par IP + code, pas d'APK dans
   le jar ni de découverte automatique.
9. **Compilable sur GitHub Actions** — fait : Fabric, Horizon et
   Android automatiques à chaque push sur `main`.

## Horizon, commandes /eklipse muettes (23 décembre 2026)

Constat : seules les sous-commandes (`eklipse aide`, `eklipse
galerie`...) étaient enregistrées, pas `eklipse` seul : taper
`/eklipse` ne correspondait à rien. Ajouté en v0.7.0. Si même
`/eklipse aide` reste muet et que le message de bienvenue
interphone n'apparaît pas à la connexion, le code wasm ne tourne
pas : vérifier dans Options > Mods que le mod est activé sans
erreur rouge, et que le `.hmod` est bien la dernière version.
