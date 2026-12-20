//! PROJECT: EKLIPSE — La Galerie de l'Éclipse, portage Horizon
//! (WebAssembly). Code original d'Eklipse, aucun dépôt repris.
//!
//! Ce qui est branché sur l'API documentée (`mod_api`, crate
//! `horizon-mod-api`) : l'accueil du joueur et le cycle d'éclipse
//! piloté par `server_tick`. Le reste de la logique vit dans
//! [`logic`], en Rust pur testable, avec des TODO explicites là où
//! la documentation lue ne donne pas la signature exacte (commandes,
//! identification du bloc cliqué, entité pingouin, génération de la
//! Galerie/Réserve, sons, compagnons). Aucune API n'est inventée.

pub mod logic;

use std::sync::Mutex;

use logic::{CompanionEvent, Consent, EclipseCycle};
use mod_api::{self, Hooks, PlayerLoggedInEvent, ServerHost, ServerTickEvent, ServerTickPhase, Text};

/// État partagé du mod. Les hooks prennent `&self` et peuvent tourner
/// sur plusieurs threads : mutabilité intérieure, verrous courts, et
/// jamais de verrou tenu pendant un appel à l'Host.
#[derive(Default)]
struct Mod {
    cycle: Mutex<EclipseCycle>,
    consent: Mutex<Consent>,
    /// Dernier événement compagnon décidé (émission réelle : TODO api,
    /// le wasm sandboxé n'ouvre ni serveur ni fichiers).
    last_event: Mutex<Option<CompanionEvent>>,
}

#[mod_api::horizon_mod]
impl Hooks for Mod {
    /// Un joueur rejoint : l'interphone l'accueille et lui dit la phase.
    fn player_logged_in(&self, host: &mut dyn ServerHost, event: &mut PlayerLoggedInEvent<'_>) {
        let (label, seconds) = {
            let cycle = self.cycle.lock().expect("cycle mutex");
            (cycle.phase.label(), cycle.seconds_left())
        };
        let line = format!(
            "[Interphone] Bienvenue à la Galerie Éclipse, {}. Éclipse {} (~{} s). \
             La porte de la réserve ne s'ouvre qu'en phase Totale.",
            event.name, label, seconds
        );
        if let Some(player) = host.player(event.player) {
            let _ = player.tell(host, Text::literal(line));
        }
    }

    /// Le cycle d'éclipse avance au rythme du serveur. On ne compte
    /// qu'une phase de tick sur deux (début, monde en marche) pour
    /// garder les durées Fabric : Claire 3600, Partielle 2400,
    /// Totale 1800 ticks.
    fn server_tick(&self, _host: &mut dyn ServerHost, event: &mut ServerTickEvent<'_>) {
        let running = matches!(
            event.phase,
            ServerTickPhase::ServerTickStart { world_running: true }
        );
        if !running {
            return;
        }
        let changed = {
            let mut cycle = self.cycle.lock().expect("cycle mutex");
            cycle.tick()
        };
        if let Some(phase) = changed {
            // TODO(api) : diffuser l'annonce interphone à tous les
            // joueurs et jouer le carillon. La doc lue montre
            // `host.player(id)` + `player.tell(...)` pour un joueur ;
            // l'énumération des joueurs et les sons restent à vérifier
            // dans le SDK épinglé (`cargo horizon-mod hooks`).
            let _announcement = phase.announcement();
            let consent = *self.consent.lock().expect("consent mutex");
            if consent.may_emit() {
                *self.last_event.lock().expect("event mutex") =
                    Some(CompanionEvent::Phase(phase));
            }
        }
    }

    // TODO(api) — commandes `/eklipse phase|consentement|compagnons|carte|magasin` :
    // le hook `register_commands` reçoit un `RegisterCommandsEvent`
    // avec `commands: &mut Vec<Command>`, et `run_mod_command` exécute.
    // Le constructeur exact de `Command` n'est pas lisible dans la doc
    // consultée : à vérifier dans le SDK épinglé avant d'écrire l'appel,
    // plutôt que d'inventer une signature.
    //
    // TODO(api) — clics clochette / article / porte / caisse :
    // le hook `right_click_block` reçoit un `RightClickBlockEvent`
    // (`click.pos`, `click.player`, …) mais identifier le bloc cliqué
    // demande une lecture du monde via l'Host dont la signature exacte
    // reste à vérifier dans le SDK. La décision est déjà dans
    // `logic::interact` ; il ne manque que le branchement.
    //
    // TODO(api) — pingouin-client : pas de déclaration d'entité dans le
    // contenu tant que le format `data/project_eklipse/horizon/entity_type/`
    // n'est pas confirmé par la doc/le SDK. Le comportement est dans
    // `logic::penguin_action`. La texture originale est déjà dans
    // `assets/project_eklipse/textures/entity/client_penguin.png`.
    //
    // TODO(api) — Galerie générée près du spawn et Réserve procédurale :
    // brancher `logic::reserve_aisle_plan` sur les structures du
    // content mod (template pools / structure sets) ou l'édition de
    // blocs de l'Host, selon le SDK épinglé. Les JSON de dimension
    // copiés dans `data/` sont à valider : Horizon ne charge peut-être
    // pas de dimensions custom depuis un content mod.
    //
    // TODO(api) — compagnons et fichiers : en wasm sandboxé, pas de
    // serveur local ni d'écriture disque. Les effets multi-écran /
    // téléphone et le dossier dédié restent ceux des programmes
    // compagnons opt-in de la version Fabric, avec consentement.
}
