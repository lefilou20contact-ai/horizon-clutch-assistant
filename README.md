# Horizon Clutch Assistant

Prototype jouable pour **Horizon Nightly / Minecraft 26.3**.

## Compatibilité

- Horizon Nightly : `c666da0`
- Minecraft : `26.3`
- SDK épinglé : `c666da0ce8ba97d5542e9d321d40f9df10455e29`
- Langage : Rust
- Paquet : `.hmod` natif client

## Fonctionnement actuel

- Appuie sur **G** pour activer ou désactiver l'assistance.
- En chute, le mod surveille l'objet tenu dans la main principale.
- Si l'objet tenu est un seau d'eau, une toile ou un bateau, il incline la vue vers le bas et envoie un seul clic d'utilisation via le contrôle vanilla de Horizon.
- La vue revient à son inclinaison précédente quand la chute se termine.
- Le mod ne donne aucun objet et ne modifie pas le serveur.

## Limites à connaître

- **Prototype initial** : il déclenche l'objet déjà tenu en main. Il ne parcourt pas encore la hotbar pour choisir automatiquement un objet.
- Le déclenchement utilise un seuil de vitesse verticale fixe ; il devra être ajusté après un essai réel sur ton parcours.
- La réussite dépend du bloc visé, de la distance au sol, du type d'objet et des règles du serveur.
- Le totem est passif : il doit déjà être dans la main secondaire.
- L'automatisation de la masse n'est pas incluse.

Ce dépôt contient maintenant du code client qui utilise les hooks d'entrée Horizon ; ce n'est pas encore une version dont la réussite de chaque clutch a été validée en jeu.

## Compilation locale

```sh
cargo install --locked --git https://github.com/horizon-rust/horizon --rev c666da0ce8ba97d5542e9d321d40f9df10455e29 cargo-horizon-mod
cargo horizon-mod check
cargo test
cargo horizon-mod build
cargo horizon-mod check target/horizon-mod/clutch_assistant.hmod
```

Le fichier produit est `target/horizon-mod/clutch_assistant.hmod`.
