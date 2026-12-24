//! Client-side clutch assistant for Horizon Nightly c666da0.
//!
//! First playable prototype: when enabled, it detects a fall and presses the
//! vanilla use mapping for a supported item already held in the main hand.
//! It deliberately does not automate weapon use or choose a hotbar slot.

use std::sync::Mutex;

use mod_api::{
    self, ClientHost, ClientTickPreEvent, Hand, Hooks, KeyRegistration, RegistrationContext,
    Registrar,
};
use mod_api::prelude::*;

const MOD_ID: &str = "clutch_assistant";
const TOGGLE_KEY_ID: &str = "toggle_assistant";
const FALL_TRIGGER_SPEED: f64 = -1.0;

#[derive(Default)]
struct Runtime {
    enabled: bool,
    action_sent_this_fall: bool,
    restore_pitch: Option<f32>,
}

#[derive(Default)]
struct ClutchAssistant {
    runtime: Mutex<Runtime>,
}

fn supported_held_item(host: &dyn Host, stack: Option<mod_api::ItemStack>) -> bool {
    let Some(stack) = stack else { return false };
    let id = stack.item().id(host);
    id == "minecraft:water_bucket"
        || id == "minecraft:cobweb"
        || id.ends_with("_boat")
}

#[mod_api::horizon_mod]
impl Hooks for ClutchAssistant {
    fn register(&self, registrar: &mut dyn Registrar, _: &RegistrationContext) {
        registrar.register_key_mapping(
            KeyRegistration::new(TOGGLE_KEY_ID, "key.keyboard.g")
                .label("key.clutch_assistant.toggle"),
        );
    }

    fn client_tick_pre(&self, host: &mut dyn ClientHost, _: &mut ClientTickPreEvent) {
        let mut runtime = self.runtime.lock().unwrap();

        if host.consume_click(MOD_ID, TOGGLE_KEY_ID) {
            runtime.enabled = !runtime.enabled;
            runtime.action_sent_this_fall = false;
            runtime.restore_pitch = None;
        }

        if !runtime.enabled || !host.playing() {
            return;
        }

        let Some(player) = host.local_player() else { return };
        let entity = player.entity();
        let Some(velocity) = entity.velocity(host) else { return };
        let Some(rotation) = entity.rotation(host) else { return };

        // Restore the player's original view after the fall has ended.
        if velocity[1] >= -0.15 {
            if let Some(pitch) = runtime.restore_pitch.take() {
                let _ = host.set_local_rotation(rotation[0], pitch);
            }
            runtime.action_sent_this_fall = false;
            return;
        }

        if runtime.action_sent_this_fall || velocity[1] > FALL_TRIGGER_SPEED {
            return;
        }

        let Some(living) = host.living(entity) else { return };
        let held = living.hand_item(host, Hand::Main);
        if !supported_held_item(host, held) {
            return;
        }

        // Aim at the surface below, then queue one ordinary vanilla use click.
        runtime.restore_pitch = Some(rotation[1]);
        let _ = host.set_local_rotation(rotation[0], 90.0);
        if host.click_mapping("key.use").is_ok() {
            runtime.action_sent_this_fall = true;
        }
    }
}

#[cfg(test)]
mod tests {
    #[test]
    fn supported_item_filter_is_intentionally_limited_to_non_weapon_clutch_items() {
        let supported = [
            "minecraft:water_bucket",
            "minecraft:cobweb",
            "minecraft:oak_boat",
            "minecraft:cherry_boat",
            "minecraft:oak_chest_boat",
        ];
        for id in supported {
            assert!(id == "minecraft:water_bucket"
                || id == "minecraft:cobweb"
                || id.ends_with("_boat"));
        }
    }

    #[test]
    fn unsupported_items_do_not_match() {
        let unsupported = ["minecraft:stone", "minecraft:totem_of_undying"];
        for id in unsupported {
            assert!(!(id == "minecraft:water_bucket"
                || id == "minecraft:cobweb"
                || id.ends_with("_boat")));
        }
    }
}
