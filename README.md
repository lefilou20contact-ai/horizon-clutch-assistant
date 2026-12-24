# Horizon Clutch Assistant

Assistant de clutch pour Horizon Nightly / Minecraft 26.3.

## Cible de compatibilité

- Horizon Nightly : `c666da0`
- Minecraft : `26.3`
- SDK : `c666da0ce8ba97d5542e9d321d40f9df10455e29`
- Langage : Rust
- Format visé : `.hmod`

## Fonctionnalités prévues

- Détection de chute et estimation du temps avant impact.
- Assistance activable/désactivable.
- Sélection et déclenchement contextualisés pour : eau, toile, bateau, totem et lave.
- Assistance de timing pour la masse (Mace), à valider séparément selon les événements client réellement exposés par le SDK.
- Mode entraînement : affichage de l'état, du clutch sélectionné et des raisons d'annulation.
- Garde-fous : ne pas agir si le joueur est dans un menu, spectateur, déjà au sol, ou si la cible n'est pas sûre.

## État du dépôt

Ceci est le socle initial du projet, pas encore un mod prêt à installer. Les points d'entrée et les API client nécessaires à la lecture des touches, au choix de la hotbar et à l'utilisation d'un objet doivent être confirmés sur le SDK épinglé avant d'implémenter l'automatisation. Aucun comportement de clutch n'est annoncé comme fonctionnel à ce stade.

## Build

Le SDK est récupéré par l'outil Horizon :

```sh
cargo install --locked --git https://github.com/horizon-rust/horizon --rev c666da0ce8ba97d5542e9d321d40f9df10455e29 cargo-horizon-mod
cargo horizon-mod check
cargo test
cargo horizon-mod build
cargo horizon-mod check target/horizon-mod/clutch_assistant.hmod
```

Le build exact doit être fait avec la version de Horizon épinglée ci-dessus.
