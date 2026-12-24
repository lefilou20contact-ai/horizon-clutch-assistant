//! Horizon Clutch Assistant.
//!
//! This first commit establishes the pinned SDK project and its safety-oriented
//! state model. Client input and item-use hooks are intentionally not guessed:
//! they must be implemented against the exact SDK API before this mod can
//! perform actions in-game.

use std::time::Duration;

/// Supported clutch training modes.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ClutchKind {
    Water,
    Cobweb,
    Boat,
    Totem,
    Lava,
    Mace,
}

/// Runtime state for the assistant.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AssistantState {
    Disabled,
    Armed,
    Falling(ClutchKind),
    WaitingForLanding,
}

/// Conservative conditions required before any future automated action.
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct PlayerSnapshot {
    pub enabled: bool,
    pub in_game: bool,
    pub in_menu: bool,
    pub on_ground: bool,
    pub fall_distance: f32,
    pub estimated_time_to_impact: Option<Duration>,
}

impl PlayerSnapshot {
    /// Returns true only when the player is in-world, enabled, and falling.
    pub fn may_assist(&self) -> bool {
        self.enabled
            && self.in_game
            && !self.in_menu
            && !self.on_ground
            && self.fall_distance > 0.0
            && self.estimated_time_to_impact.is_some()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn snapshot() -> PlayerSnapshot {
        PlayerSnapshot {
            enabled: true,
            in_game: true,
            in_menu: false,
            on_ground: false,
            fall_distance: 2.0,
            estimated_time_to_impact: Some(Duration::from_millis(500)),
        }
    }

    #[test]
    fn assistant_only_arms_during_a_real_fall() {
        assert!(snapshot().may_assist());
    }

    #[test]
    fn assistant_never_acts_while_disabled() {
        let mut state = snapshot();
        state.enabled = false;
        assert!(!state.may_assist());
    }

    #[test]
    fn assistant_never_acts_in_a_menu() {
        let mut state = snapshot();
        state.in_menu = true;
        assert!(!state.may_assist());
    }

    #[test]
    fn assistant_never_acts_when_grounded() {
        let mut state = snapshot();
        state.on_ground = true;
        assert!(!state.may_assist());
    }
}
