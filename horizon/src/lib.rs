//! PROJECT: EKLIPSE — La Galerie de l'Éclipse, portage Horizon
//! (WebAssembly). Code original d'Eklipse, aucun dépôt repris.
//!
//! Gameplay branché sur l'API Horizon (SDK épinglé Nightly
//! 2026-12-20) : dimension Réserve enregistrée en code
//! (`register_dimension`, générateur plat), cycle d'éclipse,
//! commandes `/eklipse …`, clics sur clochette / article / porte /
//! caisse / comptoir / étagère / plafonnier (BlockPart
//! `use_without_item` + `use_item_on`), génération de la Galerie et
//! de la Réserve par commandes serveur (`setblock`/`fill`/`summon`
//! via `host.commands().run_command`), pingouin-client déclaratif
//! (`data/project_eklipse/horizon/entity_type/client_penguin.json`,
//! template `minecraft:wandering_trader`).
//!
//! Limites honnêtes : `EntityPart` (goals custom) est natif
//! uniquement, absent en wasm — le pingouin Horizon garde donc le
//! comportement de son template, piloté par les événements du mod,
//! pas l'IA observatrice Fabric. En wasm sandboxé, pas de serveur
//! local ni d'écriture de fichiers : compagnons et dossier dédié
//! restent ceux de la version Fabric, avec consentement explicite.

pub mod logic;

use std::collections::{HashMap, HashSet};
use std::sync::Mutex;

use logic::{may_take_tag, whisper, CompanionEvent, Consent, EclipseCycle, Phase, MAX_CLIENTS, TAGS_REQUIRED};
use mod_api::{
    BlockPart, Command, DimensionSettings, FlatGenerator, FlatLayer, Flow, Hooks,
    InteractionResult, PlayerLoggedInEvent, RegisterCommandsEvent, Registrar, RegistrationContext,
    RunModCommandEvent, ServerHost, ServerTickEvent, ServerTickPhase, Text, UseItemOnEvent,
    UseWithoutItemEvent, FLAT_GENERATOR,
};

struct State {
    cycle: EclipseCycle,
    consent: Consent,
    tags: HashMap<u128, u32>,
    in_reserve: HashSet<u128>,
    store_origin: Option<[i32; 3]>,
    reserve_built: bool,
    clients_spawned: u32,
    screamer_enabled: bool,
    whisper_index: u64,
    tick: u64,
    // Cinématique d'approche de la fin pour la vidéo (26/12) : (joueur, tick de départ, étape).
    // Version Horizon honnête : textes interphone, sons et éclipse
    // par commandes serveur ; pas de fondu noir client ni de
    // pingouins suivis/supprimés, l'API wasm au pin ne les prouve pas.
    cinematic: Option<(u128, u64, u32)>,
    cinematic_cooldown_until: u64,
    last_event: Option<CompanionEvent>,
    // Mémoire de session v0.10 (Horizon : pas de persistance wasm
    // prouvée, compteurs de session seulement, honnête).
    bells: HashMap<u128, u32>,
    exits: HashMap<u128, u32>,
}

impl Default for State {
    fn default() -> Self {
        State {
            cycle: EclipseCycle::default(),
            consent: Consent::default(),
            tags: HashMap::new(),
            in_reserve: HashSet::new(),
            store_origin: None,
            reserve_built: false,
            clients_spawned: 0,
            screamer_enabled: false,
            whisper_index: 0,
            tick: 0,
            cinematic: None,
            cinematic_cooldown_until: 0,
            last_event: None,
            bells: HashMap::new(),
            exits: HashMap::new(),
        }
    }
}

static STATE: Mutex<Option<State>> = Mutex::new(None);

fn with_state<R>(f: impl FnOnce(&mut State) -> R) -> R {
    let mut guard = STATE.lock().expect("state mutex");
    f(guard.get_or_insert_with(State::default))
}

fn run(host: &mut dyn ServerHost, line: &str) {
    host.commands().run_command(line);
}

fn tell(host: &mut dyn ServerHost, player: mod_api::PlayerRef, line: String) {
    let _ = player.tell(host, Text::literal(line));
}

fn broadcast(host: &mut dyn ServerHost, line: &str) {
    let _ = host.messages().broadcast(Text::literal(line.to_owned()));
}

fn build_gallery(host: &mut dyn ServerHost, o: [i32; 3]) {
    let (x, y, z) = (o[0], o[1], o[2]);
    let cmds = [
        format!("fill {x} {y} {z} {} {y} {} project_eklipse:cold_floor", x + 20, z + 14),
        format!("fill {x} {} {z} {} {} {} project_eklipse:gallery_wall hollow", y + 1, x + 20, y + 6, z + 14),
        format!("fill {x} {} {z} {} {} {} project_eklipse:ceiling_panel", y + 7, x + 20, y + 7, z + 14),
        format!("fill {} {} {z} {} {} {z} minecraft:glass", x + 1, y + 2, x + 19, y + 4),
        format!("fill {} {} {z} {} {} {z} minecraft:air", x + 10, y + 1, x + 10, y + 3),
    ];
    for c in &cmds { run(host, c); }
    for row in 0..3 {
        let rz = z + 4 + row * 3;
        run(host, &format!("fill {} {} {rz} {} {} {rz} project_eklipse:aisle_shelf", x + 2, y + 1, x + 18, y + 3));
        for ax in (x + 2..=x + 18).step_by(5) {
            run(host, &format!("setblock {ax} {} {rz} project_eklipse:article", y + 2));
        }
    }
    run(host, &format!("fill {} {} {} {} {} {} project_eklipse:checkout_counter", x + 7, y + 1, z + 2, x + 13, y + 1, z + 2));
    run(host, &format!("setblock {} {} {} project_eklipse:service_bell", x + 10, y + 2, z + 2));
    run(host, &format!("setblock {} {} {} project_eklipse:reserve_door", x + 10, y + 1, z + 14));
    run(host, &format!("setblock {} {} {} project_eklipse:reserve_door", x + 10, y + 2, z + 14));
    for lx in (x + 2..=x + 18).step_by(4) {
        for lz in (z + 2..=z + 12).step_by(4) {
            run(host, &format!("setblock {lx} {} {lz} project_eklipse:eclipse_lamp", y + 7));
        }
    }
    for i in [-6, 6] {
        run(host, &format!(
            "summon project_eklipse:client_penguin {} {} {} {{NoAI:1b,PersistenceRequired:1b}}",
            x + 10 + i, y + 1, z + 1
        ));
    }
    with_state(|s| s.store_origin = Some(o));
}

fn build_reserve(host: &mut dyn ServerHost) {
    if with_state(|s| s.reserve_built) {
        return;
    }
    let pre = "execute in project_eklipse:reserve run ";
    let cmds = [
        format!("{pre}fill -24 70 -24 24 70 24 project_eklipse:ceiling_panel"),
        format!("{pre}fill -24 64 -24 24 69 -24 project_eklipse:gallery_wall"),
        format!("{pre}fill -24 64 24 24 69 24 project_eklipse:gallery_wall"),
        format!("{pre}fill -24 64 -24 -24 69 24 project_eklipse:gallery_wall"),
        format!("{pre}fill 24 64 -24 24 69 24 project_eklipse:gallery_wall"),
    ];
    for c in &cmds { run(host, c); }
    for rz in (-20..=20).step_by(4) {
        run(host, &format!("{pre}fill -20 65 {rz} 20 67 {rz} project_eklipse:aisle_shelf"));
        for ax in (-18..=18).step_by(6) {
            run(host, &format!("{pre}setblock {ax} 66 {rz} project_eklipse:article"));
        }
    }
    run(host, &format!("{pre}fill 5 65 3 11 65 3 project_eklipse:checkout_counter"));
    run(host, &format!("{pre}setblock 8 66 3 project_eklipse:exit_checkout"));
    run(host, &format!("{pre}setblock 8 65 12 project_eklipse:service_bell"));
    for lx in (-20..=20).step_by(8) {
        for lz in (-20..=20).step_by(8) {
            run(host, &format!("{pre}setblock {lx} 70 {lz} project_eklipse:eclipse_lamp"));
        }
    }
    for (px, pz) in [(-12, -8), (14, 6), (-6, 16), (18, -14)] {
        run(host, &format!("{pre}summon project_eklipse:client_penguin {px} 64 {pz} {{PersistenceRequired:1b}}"));
    }
    with_state(|s| s.reserve_built = true);
}

fn advance_eclipse(host: &mut dyn ServerHost) -> Phase {
    let phase = with_state(|s| {
        let p = s.cycle.advance();
        if s.consent.may_emit() {
            s.last_event = Some(CompanionEvent::Phase(p));
        }
        p
    });
    broadcast(host, phase.announcement());
    phase
}

#[derive(Clone, Copy)]
enum Kind { Bell, Article, Door, Checkout, Counter, Shelf, Lamp }

#[derive(Clone, Copy)]
struct GalleryBlock(Kind);

impl GalleryBlock {
    fn interact(&self, host: &mut dyn ServerHost, click: mod_api::BlockClick<'_>) -> Option<InteractionResult> {
        let player = host.player(click.player)?;
        let name = player.name(&*host).unwrap_or_else(|| "client".to_owned());
        let pos = click.pos;
        match self.0 {
            Kind::Bell => {
                run(host, &format!("playsound project_eklipse:intercom_chime block @a {} {} {} 1 1.6", pos[0], pos[1], pos[2]));
                let bells = with_state(|s| {
                    let b = s.bells.entry(click.player).or_insert(0);
                    *b += 1;
                    *b
                });
                tell(host, player, format!(
                    "Ding. Quelque part, un client lève la tête. Clochette n°{bells} : la Galerie compte."
                ));
                advance_eclipse(host);
            }
            Kind::Article => {
                if !with_state(|s| s.in_reserve.contains(&click.player)) {
                    tell(host, player, "Les étiquettes ne se prennent que dans la Réserve.".to_owned());
                    return Some(InteractionResult::SuccessServer);
                }
                if !may_take_tag(with_state(|s| *s.tags.get(&click.player).unwrap_or(&0))) {
                    tell(host, player, format!(
                        "Tu as déjà tes {TAGS_REQUIRED} étiquettes. La caisse t'attend, près de l'entrée."
                    ));
                    return Some(InteractionResult::SuccessServer);
                }
                let tags = with_state(|s| {
                    let t = s.tags.entry(click.player).or_insert(0);
                    *t += 1;
                    *t
                });
                run(host, &format!("give {name} project_eklipse:price_tag 1"));
                let dim = if with_state(|s| s.in_reserve.contains(&click.player)) {
                    "execute in project_eklipse:reserve run "
                } else { "" };
                run(host, &format!("{dim}setblock {} {} {} project_eklipse:aisle_shelf", pos[0], pos[1], pos[2]));
                tell(host, player, format!(
                    "Étiquette arrachée. {tags}/{TAGS_REQUIRED}{}",
                    if tags >= TAGS_REQUIRED { " — la caisse t'attend, près de l'entrée." } else { " — les clients ont entendu." }
                ));
            }
            Kind::Door => {
                if with_state(|s| s.in_reserve.contains(&click.player)) {
                    tell(host, player, "Tu es déjà dans la Réserve.".to_owned());
                    return Some(InteractionResult::SuccessServer);
                }
                let (phase, secs) = with_state(|s| (s.cycle.phase, s.cycle.seconds_left()));
                if phase != Phase::Totale {
                    tell(host, player, format!(
                        "La porte de la réserve est verrouillée. Elle ne s'ouvre que pendant l'éclipse totale (phase {}, encore ~{} s).",
                        phase.label(), secs
                    ));
                } else {
                    build_reserve(host);
                    with_state(|s| { s.in_reserve.insert(click.player); });
                    run(host, &format!("execute in project_eklipse:reserve run tp {name} 8.5 64 8.5"));
                    tell(host, player, format!(
                        "La Réserve. Trouve {TAGS_REQUIRED} étiquettes de prix, puis passe à la caisse (8, 3). Les clients n'aiment pas qu'on les regarde. Ni qu'on les ignore."
                    ));
                }
            }
            Kind::Checkout => {
                if !with_state(|s| s.in_reserve.contains(&click.player)) {
                    tell(host, player, "[Caisse] Cette caisse ne sert que dans la Réserve.".to_owned());
                    return Some(InteractionResult::SuccessServer);
                }
                let tags = with_state(|s| *s.tags.get(&click.player).unwrap_or(&0));
                if tags < TAGS_REQUIRED {
                    tell(host, player, format!("[Caisse] Il vous manque des articles : {tags}/{TAGS_REQUIRED} étiquettes. La sortie reste fermée."));
                } else {
                    let exits = with_state(|s| {
                        s.tags.insert(click.player, 0);
                        s.in_reserve.remove(&click.player);
                        let e = s.exits.entry(click.player).or_insert(0);
                        *e += 1;
                        *e
                    });
                    if exits >= 2 {
                        tell(host, player, "[Caisse] CLIENT ENREGISTRÉ : 6/5. Le sixième, c'est vous.".to_owned());
                    }
                    run(host, &format!("clear {name} project_eklipse:price_tag {TAGS_REQUIRED}"));
                    let origin = with_state(|s| s.store_origin);
                    let (tx, ty, tz) = match origin {
                        Some(o) => (o[0] + 10, o[1] + 1, o[2] + 1),
                        None => (0, 80, 0),
                    };
                    run(host, &format!("execute in minecraft:overworld run tp {name} {tx} {ty} {tz}"));
                    tell(host, player, "[Caisse] Merci de votre visite. La Galerie Éclipse reste ouverte. Pour toujours.".to_owned());
                }
            }
            Kind::Counter => {
                let (phase, secs, tags) = with_state(|s| (s.cycle.phase, s.cycle.seconds_left(), *s.tags.get(&click.player).unwrap_or(&0)));
                tell(host, player, format!(
                    "[Comptoir] Phase {} (~{} s) | Étiquettes : {tags}/{TAGS_REQUIRED} — la réserve ne s'ouvre qu'en éclipse totale.",
                    phase.label(), secs
                ));
            }
            Kind::Shelf => {
                tell(host, player, "Des boîtes. Toutes identiques. Toutes face au mur.".to_owned());
                run(host, &format!("playsound project_eklipse:penguin_murmur hostile @a {} {} {} 0.7 0.9", pos[0], pos[1], pos[2]));
            }
            Kind::Lamp => {
                let phase = with_state(|s| s.cycle.phase);
                tell(host, player, format!("Le plafonnier grésille. L'éclipse {} décide de la lumière.", phase.label()));
            }
        }
        Some(InteractionResult::SuccessServer)
    }
}

#[mod_api::horizon_part]
impl BlockPart for GalleryBlock {
    fn use_without_item(&self, host: &mut dyn ServerHost, event: &mut UseWithoutItemEvent<'_>) -> Option<InteractionResult> {
        self.interact(host, *event.click)
    }
    fn use_item_on(&self, host: &mut dyn ServerHost, event: &mut UseItemOnEvent<'_>) -> Option<InteractionResult> {
        self.interact(host, *event.click)
    }
}

#[derive(Default)]
struct Mod;

#[mod_api::horizon_mod]
impl Hooks for Mod {
    fn register(&self, r: &mut dyn Registrar, _: &RegistrationContext) {
        // La Réserve : dimension enregistrée en code (le format
        // Horizon), pas en JSON datapack — les anciens JSON
        // dimension/dimension_type/worldgen copiés de Fabric
        // faisaient échouer la création de monde
        // (« invalid world generation field: type »).
        r.register_dimension(
            "reserve",
            DimensionSettings {
                min_y: 0,
                height: 128,
                logical_height: 128,
                has_skylight: false,
                has_ceiling: true,
                generator: FLAT_GENERATOR.into(),
                biome: "minecraft:plains".into(),
                flat: FlatGenerator {
                    layers: vec![
                        FlatLayer::new("minecraft:bedrock", 1),
                        FlatLayer::new("project_eklipse:cold_floor", 63),
                    ],
                    ..Default::default()
                },
                ..Default::default()
            },
        );
        for (id, kind) in [
            ("project_eklipse:service_bell", Kind::Bell),
            ("project_eklipse:article", Kind::Article),
            ("project_eklipse:reserve_door", Kind::Door),
            ("project_eklipse:exit_checkout", Kind::Checkout),
            ("project_eklipse:checkout_counter", Kind::Counter),
            ("project_eklipse:aisle_shelf", Kind::Shelf),
            ("project_eklipse:eclipse_lamp", Kind::Lamp),
        ] {
            let key = r.block_key(id);
            r.block_part(key, GalleryBlock(kind));
        }
    }

    fn player_logged_in(&self, host: &mut dyn ServerHost, event: &mut PlayerLoggedInEvent<'_>) {
        let (label, seconds) = with_state(|s| (s.cycle.phase.label(), s.cycle.seconds_left()));
        let line = format!(
            "[Interphone] Bienvenue à la Galerie Éclipse, {}. Éclipse {} (~{} s). /eklipse aide pour les commandes, /eklipse galerie pour construire le magasin.",
            event.name, label, seconds
        );
        if let Some(player) = host.player(event.player) {
            tell(host, player, line);
        }
    }

    fn register_commands(&self, _: &mut dyn ServerHost, event: &mut RegisterCommandsEvent<'_>) {
        event.commands.extend([
            Command::new("eklipse"),
            Command::new("eklipse aide"),
            Command::new("eklipse phase"),
            Command::new("eklipse magasin"),
            Command::new("eklipse galerie"),
            Command::new("eklipse galerie force"),
            Command::new("eklipse reserve"),
            Command::new("eklipse clients"),
            Command::new("eklipse carte"),
            Command::new("eklipse consentement oui"),
            Command::new("eklipse consentement non"),
            Command::new("eklipse compagnons oui"),
            Command::new("eklipse compagnons non"),
            Command::new("eklipse screamer"),
            Command::new("eklipse screamer oui"),
            Command::new("eklipse screamer non"),
            Command::new("eklipse cinematique"),
            Command::new("eklipse fauxcrash"),
            Command::new("eklipse secours"),
        ]);
    }

    fn run_mod_command(&self, host: &mut dyn ServerHost, event: &mut RunModCommandEvent<'_>) -> Flow {
        if event.command.literals.first().map(String::as_str) != Some("eklipse") {
            return Flow::Continue;
        }
        let sub = event.command.literals.get(1).map(String::as_str).unwrap_or("aide").to_owned();
        let arg = event.command.literals.get(2).map(String::as_str).unwrap_or("").to_owned();
        let player = event.command.player();
        let name = player.and_then(|p| p.name(&*host));
        let pos = event.command.position;
        match sub.as_str() {
            "phase" => {
                let (label, secs) = with_state(|s| (s.cycle.phase.label(), s.cycle.seconds_left()));
                let _ = host.commands().feedback(Text::literal(format!(
                    "Éclipse {label} — encore ~{secs} s. La porte de la réserve ne s'ouvre qu'en phase Totale."
                )));
            }
            "magasin" => {
                let origin = with_state(|s| s.store_origin);
                let _ = host.commands().feedback(Text::literal(match origin {
                    Some(o) => format!("La Galerie Éclipse : {}, {}, {}", o[0], o[1], o[2]),
                    None => "La Galerie n'a pas encore ouvert... /eklipse galerie pour la construire ici.".to_owned(),
                }));
            }
            "galerie" => {
                // Anti-doublon : relancer la commande ne reconstruit pas
                // le magasin ni ne duplique les mannequins (stabilité,
                // petit PC). "force" reconstruit volontairement ici.
                let existing = with_state(|s| s.store_origin);
                if let Some(o) = existing.filter(|_| arg != "force") {
                    let _ = host.commands().feedback(Text::literal(format!(
                        "La Galerie Éclipse est déjà ouverte en {}, {}, {}. /eklipse galerie force pour la reconstruire ici.",
                        o[0], o[1], o[2]
                    )));
                } else {
                    let o = [pos[0] as i32 + 2, pos[1] as i32, pos[2] as i32 + 2];
                    build_gallery(host, o);
                    broadcast(host, &format!("La Galerie Éclipse a ouvert en {}, {}, {}. Ouverte 24h/24. Pour toujours.", o[0], o[1], o[2]));
                }
            }
            "reserve" => {
                if let (Some(p), Some(n)) = (player, name.clone()) {
                    if with_state(|s| player.map(|pl| s.in_reserve.contains(&pl.uuid())).unwrap_or(false)) {
                        tell(host, p, "Tu es déjà dans la Réserve.".to_owned());
                        return Flow::Cancel;
                    }
                    let phase = with_state(|s| s.cycle.phase);
                    if phase != Phase::Totale {
                        tell(host, p, "La réserve ne s'ouvre qu'en éclipse totale. Sonnez la clochette.".to_owned());
                    } else {
                        build_reserve(host);
                        with_state(|s| { if let Some(pl) = player { s.in_reserve.insert(pl.uuid()); } });
                        run(host, &format!("execute in project_eklipse:reserve run tp {n} 8.5 64 8.5"));
                    }
                }
            }
            "clients" => {
                let already = with_state(|s| s.clients_spawned);
                if already >= MAX_CLIENTS {
                    let _ = host.commands().feedback(Text::literal(
                        "La Galerie est pleine. Les clients déjà là suffisent.".to_owned(),
                    ));
                    return Flow::Cancel;
                }
                let count = 3.min(MAX_CLIENTS - already);
                with_state(|s| s.clients_spawned += count);
                for i in 0..count as i32 {
                    run(host, &format!(
                        "summon project_eklipse:client_penguin {} {} {} {{PersistenceRequired:1b}}",
                        pos[0] as i32 + (i - 1) * 4, pos[1] as i32, pos[2] as i32 + 6
                    ));
                }
                let _ = host.commands().feedback(Text::literal(
                    format!("{count} client(s) sont entrés. Ne les fixez pas. Ne les ignorez pas non plus."),
                ));
            }
            "carte" => {
                if let Some(n) = name {
                    run(host, &format!("give {n} project_eklipse:loyalty_card 1"));
                }
                let (label, secs) = with_state(|s| (s.cycle.phase.label(), s.cycle.seconds_left()));
                let _ = host.commands().feedback(Text::literal(format!(
                    "Carte de fidélité — Galerie Éclipse | Phase : {label} (~{secs} s)"
                )));
            }
            "consentement" => {
                let granted = arg == "oui";
                with_state(|s| {
                    s.consent.granted = granted;
                    if !granted { s.consent.companions_enabled = false; }
                });
                let _ = host.commands().feedback(Text::literal(if granted {
                    "Consentement accordé. En Horizon (wasm sandboxé), le mod n'écrit aucun fichier : le dossier dédié reste celui de la version Fabric.".to_owned()
                } else {
                    "Consentement retiré. Le mod ne touchera plus à ton ordinateur.".to_owned()
                }));
            }
            "compagnons" => {
                let enabled = arg == "oui";
                let ok = with_state(|s| {
                    if enabled && !s.consent.granted { false } else { s.consent.companions_enabled = enabled; true }
                });
                let _ = host.commands().feedback(Text::literal(if !ok {
                    "D'abord le consentement : /eklipse consentement oui".to_owned()
                } else if enabled {
                    "Compagnons notés. L'émission réelle (multi-écran/téléphone) passe par les programmes compagnons de la version Fabric.".to_owned()
                } else {
                    "Compagnons désactivés. Les autres écrans se taisent.".to_owned()
                }));
            }
            "fauxcrash" => {
                // Horizon wasm : pas d'écran client custom prouvé.
                // Le faux crash complet reste Fabric, honnête.
                let _ = host.commands().feedback(Text::literal(
                    "Faux crash : version complète Fabric uniquement (/eklipse fauxcrash oui). En Horizon, rien n'est simulé.".to_owned(),
                ));
            }
            "screamer" => {
                let enabled = match arg.as_str() {
                    "oui" => with_state(|s| { s.screamer_enabled = true; true }),
                    "non" => with_state(|s| { s.screamer_enabled = false; false }),
                    _ => with_state(|s| s.screamer_enabled),
                };
                let _ = host.commands().feedback(Text::literal(if enabled {
                    "Screamer automatique : activé (noté ; le plein écran reste Fabric). Couper : /eklipse screamer non".to_owned()
                } else {
                    "Screamer automatique : désactivé (version de test). Réactiver : /eklipse screamer oui".to_owned()
                }));
            }
            "cinematique" => {
                let (tick, busy, cooldown) = with_state(|s| (
                    s.tick, s.cinematic.is_some(), s.tick < s.cinematic_cooldown_until));
                if busy || cooldown || player.is_none() {
                    let _ = host.commands().feedback(Text::literal(
                        "Cinématique impossible : déjà en cours ou cooldown de 5 minutes.".to_owned(),
                    ));
                } else {
                    with_state(|s| {
                        s.cinematic = player.map(|p| (p.uuid(), tick, 0));
                        s.cinematic_cooldown_until = tick + 6000;
                    });
                    if let Some(p) = player {
                        tell(host, p, "[Interphone] La Galerie Éclipse va bientôt fermer. /eklipse secours annule.".to_owned());
                    }
                    run(host, &format!(
                        "playsound project_eklipse:intercom_chime hostile @a {} {} {} 0.9 0.6",
                        pos[0] as i32, pos[1] as i32, pos[2] as i32));
                }
            }
            "secours" => {
                let cancelled = with_state(|s| {
                    let mine = match (s.cinematic, player) {
                        (Some((uuid, _, _)), Some(p)) => uuid == p.uuid(),
                        _ => false,
                    };
                    if mine { s.cinematic = None; }
                    mine
                });
                let _ = host.commands().feedback(Text::literal(if cancelled {
                    "Secours. Cinématique annulée.".to_owned()
                } else {
                    "Secours indisponible : aucune cinématique en cours pour toi.".to_owned()
                }));
            }
            _ => {
                let _ = host.commands().feedback(Text::literal(
                    "PROJECT: EKLIPSE — /eklipse phase|magasin|galerie|reserve|clients|carte|consentement|compagnons|screamer|fauxcrash|cinematique|secours. Clic droit : clochette, comptoir, étagères, articles, plafonniers, porte, caisse.".to_owned(),
                ));
            }
        }
        Flow::Cancel
    }

    fn server_tick(&self, host: &mut dyn ServerHost, event: &mut ServerTickEvent<'_>) {
        if !matches!(event.phase, ServerTickPhase::ServerTickStart { world_running: true }) {
            return;
        }
        let (changed, tick) = with_state(|s| {
            s.tick += 1;
            (s.cycle.tick(), s.tick)
        });
        if let Some(phase) = changed {
            broadcast(host, phase.announcement());
            with_state(|s| {
                if s.consent.may_emit() {
                    s.last_event = Some(CompanionEvent::Phase(phase));
                }
            });
        }
        // Cinématique d'approche de la fin Horizon (vidéo) : mêmes étapes et textes que
        // Fabric, sans caméra détachée, fondu client ni pingouins suivis (wasm : les vrais plans sont Fabric).
        let cine_step = with_state(|s| {
            let Some((uuid, start, step)) = s.cinematic else { return None };
            let elapsed = s.tick.saturating_sub(start);
            let next = match step {
                0 if elapsed >= 70 => Some((1, "[Interphone] La Galerie a ouvert près du spawn. Impeccable. Éclairée. Ouverte 24h/24.")),
                1 if elapsed >= 130 => Some((2, "[Interphone] Les clients sont entrés. Mannequins en phase Claire. Observateurs ensuite.")),
                2 if elapsed >= 210 => Some((3, "[Notification] La Galerie t'a choisi. Ton jeu ne t'appartient plus. Derrière la porte, la Réserve : cinq étiquettes, puis la caisse.")),
                3 if elapsed >= 320 => Some((4, "[Interphone] L'éclipse avance. Elle approche. Ton jeu ne t'appartient plus.")),
                4 if elapsed >= 500 => Some((5, "[Interphone] Le pingouin était au milieu. Il n'y est plus. Ou il attend, juste hors champ.")),
                5 if elapsed >= 560 => Some((6, "PROJECT: EKLIPSE — vous êtes en rayon.")),
                6 if elapsed >= 640 => Some((7, "La Galerie te rend exactement où elle t'a pris. Fin de la cinématique.")),
                _ => None,
            };
            if let Some((new_step, _)) = next {
                if new_step >= 7 { s.cinematic = None; }
                else { s.cinematic = Some((uuid, start, new_step)); }
            }
            next.map(|(new_step, line)| (uuid, new_step, line))
        });
        if let Some((uuid, new_step, line)) = cine_step {
            if new_step == 4 { advance_eclipse(host); }
            if let Some(p) = host.player(uuid) {
                tell(host, p, line.to_owned());
            }
        }
        if tick % 900 == 0 {
            let line = with_state(|s| {
                if s.in_reserve.is_empty() {
                    None
                } else {
                    let line = whisper(s.whisper_index);
                    s.whisper_index += 1;
                    Some(line)
                }
            });
            if let Some(line) = line {
                broadcast(host, line);
            }
        }
    }
}
