#!/usr/bin/env python3
"""Auto-tests locaux PROJECT: EKLIPSE — sans jeu, sans réseau, stdlib only.

Commande unique :  python3 tools/autotest.py   (ou sh tools/run-autotests.sh)
Prérequis : assets restaurés d'abord (sh tools/decode-assets.sh) — les
sons/textures vérifiés sont les fichiers restaurés, pas les .b64. En CI,
l'étape de restauration doit précéder celle des auto-tests (Fabric #37).
Couvre : JSON, sons/textures référencés, parité fr/en, parité Fabric/Horizon,
versions synchronisées, workflows et leurs copies, assets encodés (base64),
points fragiles connus (étiquettes = 5, anti-doublon galerie, reset entre
mondes, sons Horizon valides), et la logique pure Horizon via rustc --test
si rustc est présent (sinon SKIP explicite, jamais un faux vert).
Code de sortie 0 si tout passe, 1 sinon.
"""
import base64, binascii, json, re, shutil, subprocess, sys, tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
passed = failed = skipped = 0
failures = []

def check(name, ok, detail=""):
    global passed, failed
    if ok:
        passed += 1
    else:
        failed += 1
        failures.append(f"{name} {detail}".strip())
        print(f"  FAIL {name} {detail}")

def skip(name, why):
    global skipped
    skipped += 1
    print(f"  SKIP {name} ({why})")

def read(p): return (ROOT / p).read_text(encoding="utf-8")

print("== JSON ==")
json_files = [p for p in ROOT.rglob("*.json") if ".horizon" not in p.parts]
parsed = {}
for p in json_files:
    try:
        parsed[p] = json.loads(p.read_text(encoding="utf-8"))
    except Exception as e:
        check(f"json {p.relative_to(ROOT)}", False, str(e))
check(f"{len(json_files)} fichiers JSON valides", len(parsed) == len(json_files))

print("== Sons référencés existent ==")
for base in ["src/main/resources/assets/project_eklipse",
             "horizon/assets/project_eklipse"]:
    sj = ROOT / base / "sounds.json"
    data = json.loads(sj.read_text(encoding="utf-8"))
    for event, spec in data.items():
        for s in spec.get("sounds", []):
            name = s["name"] if isinstance(s, dict) else s
            rel = name.split(":", 1)[-1]
            check(f"son {base}/{rel}.ogg", (ROOT / base / "sounds" / f"{rel}.ogg").exists())

print("== Textures référencées par les modèles ==")
for model in ROOT.rglob("models/**/*.json"):
    if ".horizon" in model.parts: continue
    data = parsed.get(model, {})
    for tex in (data.get("textures") or {}).values():
        if isinstance(tex, str) and tex.startswith("project_eklipse:"):
            rel = tex.split(":", 1)[1]
            # assets/.../models/block/x.json -> assets/.../textures/<rel>.png
            assets_dir = model
            while assets_dir.name != "assets" and assets_dir != ROOT:
                assets_dir = assets_dir.parent
            cand = assets_dir / "project_eklipse" / "textures" / f"{rel}.png"
            check(f"texture {tex} ({model.relative_to(ROOT)})", cand.exists())

print("== Parité langues fr/en ==")
for base in ["src/main/resources/assets/project_eklipse/lang",
             "horizon/assets/project_eklipse/lang"]:
    fr = json.loads(read(f"{base}/fr_fr.json")); en = json.loads(read(f"{base}/en_us.json"))
    check(f"clés fr==en {base}", set(fr) == set(en),
          f"fr-only={sorted(set(fr)-set(en))} en-only={sorted(set(en)-set(fr))}")
    check(f"valeurs non vides {base}", all(fr.values()) and all(en.values()))

print("== Parité blocs/items Fabric <-> Horizon ==")
def names(pattern):
    return {p.stem for p in ROOT.glob(pattern)}
fab_blocks = names("src/main/resources/assets/project_eklipse/blockstates/*.json")
hor_blocks = names("horizon/data/project_eklipse/horizon/block/*.json")
check("blocs Fabric == blocs Horizon", fab_blocks == hor_blocks,
      f"{sorted(fab_blocks ^ hor_blocks)}")
for b in sorted(hor_blocks):
    d = json.loads(read(f"horizon/data/project_eklipse/horizon/block/{b}.json"))
    snd = str(d.get("sounds", ""))
    # Bug historique 21/12 : "minecraft:wool is not a block"
    check(f"sounds bloc Horizon {b} != minecraft:wool", snd != "minecraft:wool", snd)
    check(f"loot table Horizon {b}",
          (ROOT / f"horizon/data/project_eklipse/loot_table/blocks/{b}.json").exists())
    check(f"loot table Fabric {b}",
          (ROOT / f"src/main/resources/data/project_eklipse/loot_table/blocks/{b}.json").exists())

print("== Versions synchronisées ==")
ver = re.search(r"^version=(.+)$", read("gradle.properties"), re.M).group(1).strip()
sources = {
    "horizon/horizon-mod.toml": r'^version = "([^"]+)"',
    "horizon/Cargo.toml": r'^version = "([^"]+)"',
    "companion-android/app/build.gradle": r'versionName "([^"]+)"',
    "src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java":
        r'PROJECT: EKLIPSE v([0-9.]+)',
}
for path, pat in sources.items():
    m = re.search(pat, read(path), re.M)
    check(f"version {path} == {ver}", bool(m) and m.group(1) == ver,
          m.group(1) if m else "introuvable")

print("== Workflows et copies docs/workflows-a-copier ==")
for name in ["android", "build", "horizon"]:
    wf = ROOT / f".github/workflows/{name}.yml"
    copy = ROOT / f"docs/workflows-a-copier/{name}.yml.txt"
    check(f"workflow {name} présent", wf.exists())
    check(f"copie {name} identique", wf.exists() and copy.exists()
          and wf.read_bytes() == copy.read_bytes())
    if wf.exists():
        txt = wf.read_text(encoding="utf-8")
        check(f"{name}: pas d'actions Node 20 (v4)",
              not re.search(r"actions/(checkout|setup-java|upload-artifact)@v4\b", txt))
        check(f"{name}: nom entre guillemets (bug YAML ':')",
              bool(re.match(r'name: "', txt)))
android = read(".github/workflows/android.yml")
for needle in ["project-eklipse-companion-debug-apk", "gradle-version: '8.9'",
               "java-version: '17'", "platforms;android-35",
               "actions/checkout@v7", "actions/setup-java@v6",
               "gradle/actions/setup-gradle@v6", "cache-provider: basic",
               "actions/upload-artifact@v7"]:
    check(f"android.yml contient {needle}", needle in android)
horizon_wf = read(".github/workflows/horizon.yml")
check("horizon.yml déclenchement push main",
      "push:" in horizon_wf and "branches: [ main ]" in horizon_wf.replace("  ", " ")
      or "branches: [main]" in horizon_wf or "- main" in horizon_wf)

print("== Assets encodés base64 ==")
b64s = sorted((ROOT / "assets-encoded").rglob("*.b64"))
for f in b64s:
    try:
        raw = base64.b64decode(re.sub(r"\s", "", f.read_text()), validate=True)
        ok = len(raw) > 0
    except (binascii.Error, ValueError) as e:
        check(f"b64 {f.relative_to(ROOT)}", False, str(e)); continue
    dest = ROOT / str(f.relative_to(ROOT / "assets-encoded"))[:-4]
    if dest.exists():
        check(f"b64 == fichier {dest.relative_to(ROOT)}", raw == dest.read_bytes())
    else:
        check(f"b64 décodable {f.relative_to(ROOT)}", ok)
parts = [ROOT / f"assets-encoded/gradle/wrapper/gradle-wrapper.jar.b64.part{i}" for i in (1, 2)]
if all(p.exists() for p in parts):
    raw = base64.b64decode("".join(p.read_text() for p in parts))
    check("gradle-wrapper.jar (parts) est un zip/jar", raw[:2] == b"PK")

print("== Structure Fabric (entrypoints, mixins, langues, modèles) ==")
fab = json.loads(read("src/main/resources/fabric.mod.json"))
for kind, classes in fab.get("entrypoints", {}).items():
    for cls in classes:
        rel = cls.replace(".", "/") + ".java"
        check(f"entrypoint {kind} {cls}",
              (ROOT / "src/main/java" / rel).exists()
              or (ROOT / "src/client/java" / rel).exists())
for mix in fab.get("mixins", []):
    cfg = mix["config"] if isinstance(mix, dict) else mix
    check(f"config mixins {cfg}",
          (ROOT / "src/main/resources" / cfg).exists()
          or (ROOT / "src/client/resources" / cfg).exists())
check("icône fabric.mod.json existe",
      (ROOT / "src/main/resources" / fab["icon"]).exists())
fr = json.loads(read("src/main/resources/assets/project_eklipse/lang/fr_fr.json"))
en = json.loads(read("src/main/resources/assets/project_eklipse/lang/en_us.json"))
java_src = "\n".join(p.read_text(encoding="utf-8")
                     for p in (ROOT / "src").rglob("*.java"))
for key in sorted(set(re.findall(r'Component\.translatable\("([^"]+)"\)', java_src))):
    check(f"clé langue Java {key} fr+en", key in fr and key in en)
sj = json.loads(read("src/main/resources/assets/project_eklipse/sounds.json"))
for event, spec in sj.items():
    sub = spec.get("subtitle")
    if sub:
        check(f"sous-titre {event} fr+en", sub in fr and sub in en)
for bs in sorted((ROOT / "src/main/resources/assets/project_eklipse/blockstates").glob("*.json")):
    for variant in json.loads(bs.read_text(encoding="utf-8")).get("variants", {}).values():
        model = variant.get("model", "")
        if model.startswith("project_eklipse:"):
            rel = model.split(":", 1)[1]
            check(f"modèle blockstate {bs.stem}",
                  (ROOT / f"src/main/resources/assets/project_eklipse/models/{rel}.json").exists())

print("== Points fragiles connus ==")
check("Fabric TAGS_REQUIRED = 5",
      "TAGS_REQUIRED = 5" in read("src/main/java/com/lefilou/projecteklipse/world/ReserveDimension.java"))
check("Horizon TAGS_REQUIRED = 5",
      "TAGS_REQUIRED: u32 = 5" in read("horizon/src/logic.rs"))
check("Horizon may_take_tag plafonne",
      "tags_held < TAGS_REQUIRED" in read("horizon/src/logic.rs"))
lib = read("horizon/src/lib.rs")
check("Horizon anti-doublon galerie + force",
      "galerie force" in lib and "déjà ouverte" in lib)
check("Horizon plafond clients", "MAX_CLIENTS" in lib)
main_java = read("src/main/java/com/lefilou/projecteklipse/ProjectEklipse.java")
for reset in ["StoreGenerator.reset()", "ReserveBuilder.reset()",
              "EclipseCycle.reset()", "HorrorDirector.reset()"]:
    check(f"reset entre mondes {reset}", reset in main_java)
check("SERVER_STOPPING branché", "SERVER_STOPPING" in main_java)
# Pas de JSON de dimension Fabric copiés dans Horizon (bug création de monde 21/12)
check("pas de dimension datapack dans horizon/data",
      not list((ROOT / "horizon/data").rglob("dimension/*.json"))
      and not list((ROOT / "horizon/data").rglob("worldgen/**/*.json")))
# Création de monde Fabric (25/12) : dimension_type et biome au
# format 26.3 (environment attributes, depuis 1.21.11). L'ancien
# format (ultrawarm, bed_works, effects, spawners...) est rejeté
# au chargement des registres datapack, donc à la création du monde.
_dim_type = json.loads(read("src/main/resources/data/project_eklipse/dimension_type/reserve.json"))
check("dimension_type 26.3 attributes",
      isinstance(_dim_type.get("attributes"), dict)
      and "minecraft:gameplay/bed_rule" in _dim_type["attributes"]
      and _dim_type.get("skybox") == "none"
      and _dim_type.get("has_ender_dragon_fight") is False)
check("dimension_type sans champs pré-1.21.11",
      not ({"ultrawarm", "natural", "piglin_safe", "bed_works",
            "respawn_anchor_works", "has_raids", "effects"} & set(_dim_type)))
_biome = json.loads(read("src/main/resources/data/project_eklipse/worldgen/biome/reserve.json"))
check("biome Réserve 26.3 attributes",
      isinstance(_biome.get("attributes"), dict)
      and "minecraft:gameplay/natural_mob_spawns" in _biome["attributes"]
      and isinstance(_biome.get("carvers"), list))
check("biome Réserve sans champs pré-1.21.11",
      "spawners" not in _biome and "spawn_costs" not in _biome
      and set(_biome.get("effects", {})) <= {"water_color", "grass_color",
                                             "foliage_color", "dry_foliage_color"})
cmds_fab = read("src/main/java/com/lefilou/projecteklipse/command/EklipseCommands.java")
for c in ["phase", "magasin", "galerie", "reserve", "clients",
          "consentement", "compagnons", "test"]:
    check(f"commande Fabric /eklipse {c}", f'literal("{c}")' in cmds_fab)
for c in ["eklipse phase", "eklipse galerie", "eklipse reserve",
          "eklipse clients", "eklipse carte"]:
    check(f"commande Horizon /{c}", c in lib)
# Audit prompt 23/12 : interface propre, screamer, consentement visible
check("commande Horizon /eklipse sans argument", 'Command::new("eklipse")' in lib)
for rel in ["assets/minecraft/textures/gui/title/minecraft.png",
            "assets/minecraft/textures/gui/title/edition.png",
            "assets/minecraft/texts/splashes.txt",
            "assets/minecraft/textures/gui/sprites/widget/button.png",
            "assets/project_eklipse/textures/gui/screamer.png"]:
    check(f"interface {rel}", (ROOT / "src/main/resources" / rel).exists())
check("screamer payload enregistré",
      "ScreamerPayload" in main_java and "clientboundPlay" in main_java)
check("onglet créatif Galerie", "modifyOutputEvent" in main_java)
check("consentement cliquable à la connexion",
      "ClickEvent.RunCommand" in main_java)
# Screamer désactivable (23/12, version de test : désactivé par défaut)
check("commande Fabric /eklipse screamer", 'literal("screamer")' in cmds_fab)
config_java = read("src/main/java/com/lefilou/projecteklipse/horror/EklipseConfig.java")
check("screamer désactivé par défaut",
      'getProperty("screamer_actif", "false")' in config_java)
director_java = read("src/main/java/com/lefilou/projecteklipse/horror/HorrorDirector.java")
check("payload screamer conditionné au réglage",
      "EklipseConfig.screamerEnabled()" in director_java
      and 'screamer ? "screamer" : "message"' in director_java)

# Audit bugs 24/12 (v0.7.2)
check("giveOrDrop inventaire plein", "giveOrDrop" in read("src/main/java/com/lefilou/projecteklipse/item/ModItems.java"))
check("article plafonné Fabric", "Tu as déjà tes" in read("src/main/java/com/lefilou/projecteklipse/block/ArticleBlock.java"))
check("statue persistée NBT", "EklipseStatue" in read("src/main/java/com/lefilou/projecteklipse/entity/ClientPenguin.java"))
check("clochette anti-spam", "tryAdvanceManual" in read("src/main/java/com/lefilou/projecteklipse/world/EclipseCycle.java"))
check("caisse seulement Réserve Fabric", "Cette caisse ne sert que dans la Réserve" in read("src/main/java/com/lefilou/projecteklipse/world/ReserveDimension.java"))
check("commande Horizon screamer", 'Command::new("eklipse screamer")' in lib)
check("Horizon article seulement Réserve", "Les étiquettes ne se prennent que dans la Réserve" in lib)
check("Android pas de rejeu événements", "Long.MAX_VALUE" in read("companion-android/app/src/main/java/com/lefilou/projecteklipse/companion/MainActivity.kt"))
# Échappements Kotlin valides uniquement (\- a cassé le build Android #7)
_kt_bad = []
for _kt in ROOT.glob("companion-android/**/*.kt"):
    for _m in re.finditer(r"\\(.)", _kt.read_text(encoding="utf-8"), re.S):
        if _m.group(1) not in "tbnr'\"\\$u":
            _kt_bad.append(f"{_kt.name}: \\{_m.group(1)}")
check("échappements Kotlin Android valides", not _kt_bad, ", ".join(_kt_bad))
check("licence Horizon CC0", 'license = "CC0-1.0"' in read("horizon/horizon-mod.toml"))
check("commandes sensibles protégées", "canAdmin" in cmds_fab and "isSingleplayerOwner" in cmds_fab)
check("clients mesurés pas comptés", "clientsPresent" in director_java)
check("compagnons éteints = pas d'accumulation", "if (!RUNNING.get())" in read("src/main/java/com/lefilou/projecteklipse/companion/CompanionServer.java"))

# Consentement dès le lancement (24/12, demande d'Alexandre)
_consent_screen = read("src/client/java/com/lefilou/projecteklipse/client/ConsentScreen.java")
check("écran consentement au lancement", "class ConsentScreen extends Screen" in _consent_screen
      and "consent.accept" in _consent_screen and "consent.refuse" in _consent_screen
      and "consent.later" in _consent_screen)
check("consentement proposé à l'écran titre", "ConsentScreen.shouldShow()" in read(
    "src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java"))
check("décision consentement persistée", "consentement_decision" in read(
    "src/main/java/com/lefilou/projecteklipse/horror/EklipseConfig.java")
    and "consentDecided" in read("src/main/java/com/lefilou/projecteklipse/horror/EklipseConfig.java"))
check("plus tard = session seulement", "shownThisSession" in _consent_screen)

# Compagnons dès la page d'accueil (24/12, demande d'Alexandre)
_comp_screen = read("src/client/java/com/lefilou/projecteklipse/client/CompanionScreen.java")
check("écran compagnon titre", "class CompanionScreen extends Screen" in _comp_screen
      and "companion.start" in _comp_screen and "companion.stop" in _comp_screen
      and "pairingCode" in _comp_screen and "connectedDevices" in _comp_screen)
check("bouton compagnons écran titre", "Screens.getWidgets" in read(
    "src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java")
    and "new CompanionScreen(screen)" in read(
    "src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java"))
check("compagnon sans consentement = consentement d'abord",
      "need_consent" in _comp_screen and "new ConsentScreen(this)" in _comp_screen)
check("appareils connectés suivis", "connectedDevices" in read(
    "src/main/java/com/lefilou/projecteklipse/companion/CompanionServer.java")
    and "localAddress" in read(
    "src/main/java/com/lefilou/projecteklipse/companion/CompanionServer.java"))

# Recommandation téléphone (24/12, demande d'Alexandre)
_fr_lang = read("src/main/resources/assets/project_eklipse/lang/fr_fr.json")
_en_lang = read("src/main/resources/assets/project_eklipse/lang/en_us.json")
check("recommandation téléphone FR", "Pour une meilleure expérience, il est recommandé" in _fr_lang
      and "d'accepter et de connecter ton téléphone." in _fr_lang)
check("recommandation téléphone EN", "For the best experience, we recommend" in _en_lang
      and "accepting and connecting your phone." in _en_lang)
check("recommandation sur consentement et compagnons",
      "drawRecommended" in _consent_screen and "drawRecommended" in _comp_screen
      and "recommend.line1" in _consent_screen and "recommend.line1" in _comp_screen)

# Téléphone vivant, village, corruption (24/12, demandes d'Alexandre)
_director = read("src/main/java/com/lefilou/projecteklipse/horror/HorrorDirector.java")
check("événements téléphone bornés", "tickPhoneEvents" in _director
      and "connectedDevices() == 0" in _director and "nextPhoneAt" in _director)
check("flash téléphone seulement si screamer", 'emit("flash"' in _director
      and "screamerEnabled" in _director)
check("cinématique village complète", "villageCenterNear" in _director
      and "startVillageChaos" in _director and "BlackoutPayload" in _director
      and "24000" in _director)
check("écran noir clignotant client", "blackout_hud" in read(
    "src/client/java/com/lefilou/projecteklipse/client/ProjectEklipseClient.java")
    and "blackoutFlicker" in read(
    "src/client/java/com/lefilou/projecteklipse/client/ProjectEklipseClient.java"))
check("corruption chunk restaurée", "restoreCorruption" in _director
      and "SavedBlock" in _director and "corruptible" in _director)
check("commandes événement admin", "evenement" in read(
    "src/main/java/com/lefilou/projecteklipse/command/EklipseCommands.java"))
check("compagnons vibrate/flash", '"vibrate"' in read(
    "companion-android/app/src/main/java/com/lefilou/projecteklipse/companion/MainActivity.kt")
    and "e.type==='flash'" in read(
    "src/main/java/com/lefilou/projecteklipse/companion/CompanionPage.java"))

# Monde de poche (24/12, demande d'Alexandre)
check("poche notification et blocage", "startPocket" in _director
      and "enterPocket" in _director and "POCKET_TAGS" in _director)
check("poche résolution et retour exact", "tryPocketExit" in _director
      and "originPos" in _director and "originDimension" in _director)
check("poche anti-softlock", "rescuePocket" in _director
      and "onJoinPocketCheck" in _director and "9600" in _director)
check("caisse poche interceptée", "tryPocketExit" in read(
    "src/main/java/com/lefilou/projecteklipse/block/ExitCheckoutBlock.java"))

# Fil rouge + glitch tous écrans (24/12)
check("thème ton jeu ne t'appartient plus",
      _director.count("Ton jeu ne t'appartient plus") >= 4)
check("glitch tous écrans", "glitchAllScreens" in _director
      and "GlitchPayload" in _director and "glitch_hud" in read(
    "src/client/java/com/lefilou/projecteklipse/client/ProjectEklipseClient.java"))
check("réglages test documentés", "Réglages de test temporaires" in read("README.md"))

# Cinématique d'approche de la fin pour la vidéo (26/12, Alexandre)
check("commande Fabric /eklipse cinematique admin",
      'literal("cinematique")' in cmds_fab and "startCinematic" in cmds_fab)
# Régression v0.8.0-v0.8.2 : .requires(...) suivi de executes sans
# point ni parenthèse fermante, build Fabric rouge #53-#55 alors
# que les auto-tests passaient. Le chaînage doit être .executes.
check("cinematique chaînée .requires().executes()",
      ".requires(EklipseCommands::canAdmin)\n\t\t\t\t\t\t\t.executes(" in cmds_fab)
check("cinématique Fabric complète et bornée",
      "startCinematic" in _director and "tickCinematic" in _director
      and "cancelCinematic" in _director
      and "CINEMATIC_DURATION_TICKS = 640" in _director
      and "CINEMATIC_COOLDOWN_TICKS = 6000" in _director
      and "approche de la fin" in _director
      and "fin des versions" not in _director)
check("cinématique fondu conditionné screamer",
      "new BlackoutPayload(\n\t\t\t\t\t\t\t\t\tEklipseConfig.screamerEnabled())" in _director
      or _director.count("BlackoutPayload") >= 3)
check("secours annule la cinématique", "cancelCinematic" in cmds_fab)
_cam = read("src/client/java/com/lefilou/projecteklipse/client/CinematicCamera.java")
check("vrais plans caméra détachée", "setCameraEntity" in _cam and "ArmorStand" in _cam
      and "SHOTS" in _cam and "orbit" in _cam and "fov()" in _cam
      and "hud.toggle" in _cam and "DURATION_TICKS = 640" in _cam)
check("payload cinématique enregistré", "CinematicPayload" in read(
    "src/main/java/com/lefilou/projecteklipse/ProjectEklipse.java")
      and "CinematicPayload" in _director)
check("village seuils demande Alexandre", "dist > 32" in _director
      and "dist < 24" in _director and "dist < 10" in _director
      and "stageTick >= 32" in _director)
check("commande Horizon /eklipse cinematique",
      'Command::new("eklipse cinematique")' in lib
      and 'Command::new("eklipse secours")' in lib
      and "cine_step" in lib and "approche" in lib
      and "fin des versions" not in lib)
check("approche de la fin pour la vidéo documentée",
      "approche de la fin" in read("README.md")
      and "approche de la fin" in read("CHANGELOG.md")
      and (ROOT / "docs/CINEMATIQUE-FIN.md").exists())

check("API Screens 26.3 valide", "getButtons" not in read(
    "src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java"))

# v0.10 retours IA (27/12)
_memory = read("src/main/java/com/lefilou/projecteklipse/horror/PlayerMemory.java")
check("mémoire du jeu persistante", "ticketLines" in _memory
      and "leastLookedYaw" in _memory and "Vous êtes déjà venu ici" in _memory)
check("client zéro angles morts", "tickClientZero" in _director
      and "Le responsable est arrivé" in _director
      and "forceClientZero" in _director)
check("faux crash propre désactivé par défaut",
      'getProperty("faux_crash_actif", "false")' in config_java
      and "FakeCrashPayload" in main_java
      and "il sait où tu habites" not in _director
      and "user.name" not in _director)
check("menu qui se souvient et ment", "PROGRESS_SPLASHES" in read(
    "src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java")
    and "Rester" in read("src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java")
    and "CONTINUER ?" in read("src/client/java/com/lefilou/projecteklipse/client/EclipseMenu.java"))
check("rapports et journal mutant dossier dédié",
      "mutateJournal" in read("src/main/java/com/lefilou/projecteklipse/horror/HorrorFiles.java")
      and "Le sujet" in read("src/main/java/com/lefilou/projecteklipse/horror/HorrorFiles.java"))
check("téléphone contextuel et différé", "phoneContext" in _director
      and "phoneDelayed" in _director
      and "e.type==='context'" in read("src/main/java/com/lefilou/projecteklipse/companion/CompanionPage.java")
      and '"delayed"' in read("companion-android/app/src/main/java/com/lefilou/projecteklipse/companion/MainActivity.kt"))
check("caisse 6/5 et vitrine vendu", "CLIENT ENREGISTRÉ : 6/5" in read(
    "src/main/java/com/lefilou/projecteklipse/world/ReserveDimension.java")
    and "tickVitrine" in _director)
check("teaser par plans", "startPlan" in _director
      and 'literal("plan")' in cmds_fab
      and (ROOT / "docs/TEASER-v0.10.md").exists()
      and "vous êtes en rayon" in read("docs/TEASER-v0.10.md"))
check("storyboard 80 s validé intégré",
      "storyboard validé 80 s" in read("docs/TEASER-v0.10.md")
      and "Ne te retourne pas" in _director
      and "Nous sommes ouverts" in _director
      and "effectiveShot" in read(
          "src/client/java/com/lefilou/projecteklipse/client/CinematicCamera.java")
      and "0x0001" not in _director
      and "v0.10.1" in read("CHANGELOG.md"))
check("v0.10 documentée", (ROOT / "docs/V0.10-RETOURS-IA.md").exists()
      and "v0.10.0" in read("CHANGELOG.md"))
check("flashs compagnon bornés", "},110);" not in read(
    "src/main/java/com/lefilou/projecteklipse/companion/CompanionPage.java"))

print("== Logique pure Horizon (rustc --test) ==")
if shutil.which("rustc"):
    with tempfile.TemporaryDirectory() as td:
        exe = Path(td) / "logic_test"
        r = subprocess.run(["rustc", "--edition", "2024", "--test",
                            str(ROOT / "horizon/src/logic.rs"), "-o", str(exe)],
                           capture_output=True, text=True)
        if r.returncode != 0:
            check("compilation tests logic.rs", False, r.stderr[-500:])
        else:
            r2 = subprocess.run([str(exe)], capture_output=True, text=True)
            m = re.search(r"(\d+) passed", r2.stdout)
            check(f"tests logic.rs ({m.group(1) if m else '?'} tests)",
                  r2.returncode == 0, r2.stdout[-500:])
else:
    skip("tests logic.rs", "rustc absent ; ils tournent en CI Horizon via cargo test")

print(f"\nRésultat : {passed} OK, {failed} échec(s), {skipped} skip(s)")
if failures:
    print("Échecs :"); [print(" -", f) for f in failures]
sys.exit(1 if failed else 0)
