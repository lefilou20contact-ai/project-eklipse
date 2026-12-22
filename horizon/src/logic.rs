//! Logique pure de « La Galerie de l'Éclipse », sans dépendance à
//! l'API Horizon : testable avec `cargo test` dès que le SDK est présent,
//! et portée depuis la conception Fabric v0.2.0 (code original Eklipse).
//!
//! Règle de sécurité inchangée : aucun accès au PC du joueur depuis ce
//! mod. Le type WebAssembly est sandboxé ; les effets « compagnons »
//! (multi-écran, téléphone) et les fichiers du dossier dédié restent
//! du ressort des programmes compagnons opt-in de la version Fabric,
//! jamais d'un accès silencieux.

/// Les trois phases du cycle d'éclipse, comme en Fabric :
/// Claire 3600 ticks, Partielle 2400, Totale 1800.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Phase {
    Claire,
    Partielle,
    Totale,
}

impl Phase {
    pub fn label(self) -> &'static str {
        match self {
            Phase::Claire => "Claire",
            Phase::Partielle => "Partielle",
            Phase::Totale => "Totale",
        }
    }

    pub fn duration_ticks(self) -> u32 {
        match self {
            Phase::Claire => 3600,
            Phase::Partielle => 2400,
            Phase::Totale => 1800,
        }
    }

    pub fn next(self) -> Phase {
        match self {
            Phase::Claire => Phase::Partielle,
            Phase::Partielle => Phase::Totale,
            Phase::Totale => Phase::Claire,
        }
    }

    /// Annonce interphone à l'entrée dans la phase (textes Fabric).
    pub fn announcement(self) -> &'static str {
        match self {
            Phase::Claire => {
                "[Interphone] La Galerie Éclipse vous souhaite une excellente visite."
            }
            Phase::Partielle => {
                "[Interphone] Éclipse partielle. Veuillez ne pas fixer les autres clients."
            }
            Phase::Totale => {
                "[Interphone] Éclipse totale. La réserve est ouverte. Bonne chance."
            }
        }
    }
}

/// État du cycle. `tick()` renvoie `Some(nouvelle_phase)` au changement.
#[derive(Debug, Clone)]
pub struct EclipseCycle {
    pub phase: Phase,
    pub ticks_left: u32,
}

impl Default for EclipseCycle {
    fn default() -> Self {
        EclipseCycle {
            phase: Phase::Claire,
            ticks_left: Phase::Claire.duration_ticks(),
        }
    }
}

impl EclipseCycle {
    pub fn seconds_left(&self) -> u32 {
        self.ticks_left / 20
    }

    pub fn tick(&mut self) -> Option<Phase> {
        if self.ticks_left <= 1 {
            Some(self.advance())
        } else {
            self.ticks_left -= 1;
            None
        }
    }

    /// Clochette sonnée, appel caisse ou temps écoulé : phase suivante.
    pub fn advance(&mut self) -> Phase {
        self.phase = self.phase.next();
        self.ticks_left = self.phase.duration_ticks();
        self.phase
    }

    pub fn reserve_open(&self) -> bool {
        self.phase == Phase::Totale
    }
}

/// Nombre d'étiquettes exigées par la caisse de sortie.
pub const TAGS_REQUIRED: u32 = 5;

/// Plafond de pingouins-clients invoqués par commande : stabilité
/// d'abord (petit PC), jamais de foule qui fait chuter les FPS.
pub const MAX_CLIENTS: u32 = 12;

/// Murmures interphone de la Réserve, en rotation déterministe
/// (mêmes textes que Fabric, aucun nouvel asset Horizon).
pub const WHISPERS: [&str; 4] = [
    "[Interphone] Votre carte de fidélité a été lue. Par quelqu'un d'autre.",
    "[Interphone] Les clients vous remercient de ne pas courir.",
    "[Interphone] Le client derrière vous n'existe pas. Ne vérifiez pas.",
    "[Interphone] Fermeture dans : jamais.",
];

pub fn whisper(index: u64) -> &'static str {
    WHISPERS[(index % WHISPERS.len() as u64) as usize]
}

/// Une étiquette de plus seulement si la caisse n'est pas déjà
/// satisfaite : pas de farm infini d'étiquettes dans la Réserve.
pub fn may_take_tag(tags_held: u32) -> bool {
    tags_held < TAGS_REQUIRED
}

/// Résultat d'un clic droit sur un bloc interactif de la Galerie.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Interaction {
    /// Clochette : l'éclipse avance d'une phase.
    RingBell,
    /// Article : une étiquette est arrachée, l'article devient étagère.
    TakePriceTag,
    /// Porte de la réserve : ouverte seulement en phase Totale.
    EnterReserve { allowed: bool },
    /// Caisse de sortie : paiement en étiquettes ou refus poli.
    ExitCheckout { allowed: bool },
    None,
}

pub fn interact(block_id: &str, phase: Phase, tags_held: u32) -> Interaction {
    match block_id {
        "project_eklipse:service_bell" => Interaction::RingBell,
        "project_eklipse:article" => Interaction::TakePriceTag,
        "project_eklipse:reserve_door" => Interaction::EnterReserve {
            allowed: phase == Phase::Totale,
        },
        "project_eklipse:exit_checkout" => Interaction::ExitCheckout {
            allowed: tags_held >= TAGS_REQUIRED,
        },
        _ => Interaction::None,
    }
}

/// Décision d'un pingouin-client pour un tick, selon la phase.
/// Mêmes règles que Fabric : mannequin en Claire, figé si regardé en
/// Partielle, avance même regardé en Totale, appel caisse à < 5 blocs
/// sans être regardé (hors Claire).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum PenguinAction {
    Statue,
    FreezeAndStare,
    FollowAtDistance,
    Advance,
    CheckoutCall,
}

pub fn penguin_action(phase: Phase, distance: f64, observed: bool) -> PenguinAction {
    if distance < 5.0 && !observed && phase != Phase::Claire {
        return PenguinAction::CheckoutCall;
    }
    match phase {
        Phase::Claire => PenguinAction::Statue,
        Phase::Partielle => {
            if observed {
                PenguinAction::FreezeAndStare
            } else if distance > 9.0 {
                PenguinAction::FollowAtDistance
            } else {
                PenguinAction::FreezeAndStare
            }
        }
        Phase::Totale => {
            if distance > 2.5 {
                PenguinAction::Advance
            } else {
                PenguinAction::FreezeAndStare
            }
        }
    }
}

/// Événements émis vers les compagnons (mêmes noms que le protocole
/// Fabric, voir docs/PROTOCOLE-COMPAGNONS.md). En wasm sandboxé, le mod
/// ne peut ni ouvrir de serveur ni écrire de fichiers : l'émission
/// réelle passe par les compagnons Fabric, la décision est ici.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum CompanionEvent {
    Phase(Phase),
    CheckoutCall,
    Message,
}

/// Porte de consentement : sans accord explicite du joueur, aucun
/// événement compagnon et aucun fichier. En Horizon wasm, même avec
/// consentement, ce mod n'écrit rien sur le disque (sandbox) ; seuls
/// les programmes compagnons opt-in le peuvent, dans le dossier dédié.
#[derive(Debug, Default, Clone, Copy)]
pub struct Consent {
    pub granted: bool,
    pub companions_enabled: bool,
}

impl Consent {
    pub fn may_emit(&self) -> bool {
        self.granted && self.companions_enabled
    }
}

/// Plan déterministe d'une allée de la Réserve autour d'un centre :
/// positions (x, z) relatives des étagères et articles. La génération
/// Horizon actuelle construit la Réserve par commandes serveur
/// (`fill`/`setblock` dans `lib.rs`) ; ce plan reste la référence
/// testable de la disposition froide des allées.
pub fn reserve_aisle_plan(seed: u64, radius: i32) -> Vec<(i32, i32, &'static str)> {
    let mut cells = Vec::new();
    let mut state = seed ^ 0x9E37_79B9_7F4A_7C15;
    let mut next = move || {
        // xorshift64* : déterministe, sans dépendance externe.
        state ^= state >> 12;
        state ^= state << 25;
        state ^= state >> 27;
        state.wrapping_mul(0x2545_F491_4F6C_DD1D)
    };
    for x in -radius..=radius {
        for z in -radius..=radius {
            if x % 4 == 0 && z % 2 == 0 {
                let block = if next() % 5 == 0 {
                    "project_eklipse:article"
                } else {
                    "project_eklipse:aisle_shelf"
                };
                cells.push((x, z, block));
            }
        }
    }
    cells
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn cycle_advances_through_three_phases() {
        let mut cycle = EclipseCycle::default();
        assert_eq!(cycle.phase, Phase::Claire);
        assert_eq!(cycle.advance(), Phase::Partielle);
        assert_eq!(cycle.advance(), Phase::Totale);
        assert!(cycle.reserve_open());
        assert_eq!(cycle.advance(), Phase::Claire);
    }

    #[test]
    fn cycle_ticks_down_and_changes_phase() {
        let mut cycle = EclipseCycle {
            phase: Phase::Totale,
            ticks_left: 2,
        };
        assert_eq!(cycle.tick(), None);
        assert_eq!(cycle.tick(), Some(Phase::Claire));
    }

    #[test]
    fn door_and_checkout_rules() {
        assert_eq!(
            interact("project_eklipse:reserve_door", Phase::Partielle, 0),
            Interaction::EnterReserve { allowed: false }
        );
        assert_eq!(
            interact("project_eklipse:reserve_door", Phase::Totale, 0),
            Interaction::EnterReserve { allowed: true }
        );
        assert_eq!(
            interact("project_eklipse:exit_checkout", Phase::Totale, 4),
            Interaction::ExitCheckout { allowed: false }
        );
        assert_eq!(
            interact("project_eklipse:exit_checkout", Phase::Totale, 5),
            Interaction::ExitCheckout { allowed: true }
        );
    }

    #[test]
    fn penguin_observer_rules() {
        assert_eq!(
            penguin_action(Phase::Claire, 3.0, false),
            PenguinAction::Statue
        );
        assert_eq!(
            penguin_action(Phase::Partielle, 12.0, true),
            PenguinAction::FreezeAndStare
        );
        assert_eq!(
            penguin_action(Phase::Partielle, 12.0, false),
            PenguinAction::FollowAtDistance
        );
        assert_eq!(
            penguin_action(Phase::Partielle, 4.0, false),
            PenguinAction::CheckoutCall
        );
        assert_eq!(
            penguin_action(Phase::Totale, 6.0, true),
            PenguinAction::Advance
        );
    }

    #[test]
    fn consent_gates_companion_events() {
        assert!(!Consent::default().may_emit());
        assert!(!Consent {
            granted: true,
            companions_enabled: false
        }
        .may_emit());
        assert!(Consent {
            granted: true,
            companions_enabled: true
        }
        .may_emit());
    }

    #[test]
    fn whispers_rotate_and_tags_are_capped() {
        assert_eq!(whisper(0), WHISPERS[0]);
        assert_eq!(whisper(4), WHISPERS[0]);
        assert_ne!(whisper(1), whisper(2));
        assert!(may_take_tag(0));
        assert!(may_take_tag(TAGS_REQUIRED - 1));
        assert!(!may_take_tag(TAGS_REQUIRED));
        assert!(!may_take_tag(TAGS_REQUIRED + 10));
    }

    #[test]
    fn reserve_plan_is_deterministic() {
        assert_eq!(reserve_aisle_plan(42, 8), reserve_aisle_plan(42, 8));
        assert!(!reserve_aisle_plan(42, 8).is_empty());
    }
}
