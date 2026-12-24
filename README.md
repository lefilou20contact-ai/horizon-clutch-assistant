# FallPortals — Paper 26.3

Plugin Paper 26.3 qui génère trois décors verticaux et deux faux portails horizontaux.

## Compatibilité

- Serveur : Paper 26.3
- Build API épinglé : \`26.3.build.273-stable\`
- Java : 25
- Sortie : \`FallPortals-1.0.0.jar\`

## Ce que fait le plugin

- Construit les décors Overworld (Noël), Nether (basalte/lave/quartz) et End (île flottante).
- Construit trois cadres horizontaux au sol, avec centre ouvert et effets de particules.
- Détecte le passage du joueur vers le bas dans le centre des portails.
- Téléporte Overworld → Nether puis Nether → End.
- Utilise les drapeaux Paper \`VELOCITY_X/Y/Z\` et \`VELOCITY_ROTATION\`, puis réapplique la vitesse sauvegardée au tick suivant.
- Précharge le chunk de départ et les chunks des zones construites.
- Fait apparaître un Ender Dragon dans l'arène de l'End (sans en créer un second à chaque reconstruction).
- Protège la zone d'atterrissage de l'End contre les dégâts de chute.
- Construit une zone finale dans l'Overworld avec des End Rods et déclenche la mort à son contact.
- Permet de personnaliser le message de mort avec `%player%` dans `config.yml`.
- Commandes pour reconstruire, activer/désactiver les portails et revenir au début de chaque prise.

**Limites honnêtes :** le transfert de vitesse et de rotation est pris en charge par l'API Paper 26.3, mais le rendu peut encore afficher la transition normale de changement de dimension. Le plugin ne peut pas garantir un écran de transition invisible. Les effets et la détection doivent être validés en jeu sur ton build exact de Paper.

## Coordonnées par défaut

Centre commun : \`X=12000, Z=12000\`.

| Étape | Dimension | Départ | Portail / arrivée |
|---|---|---:|---:|
| 1 | Overworld | \`12000 311 12000\` | portail horizontal à \`Y=80\` |
| 2 | Nether | \`12000 311 12000\` | portail horizontal à \`Y=70\` |
| 3 | End | \`12000 311 12000\` | plateforme slime à \`Y=60\` |
| Transfert | Nether et End | — | arrivée à \`Y=300\` |

Les coordonnées sont modifiables dans \`plugins/FallPortals/config.yml\`.

## Installation

1. Compile le projet avec Java 25 et Maven : \`mvn -B package\`.
2. Copie \`target/FallPortals-1.0.0.jar\` dans le dossier \`plugins/\` de Paper.
3. Redémarre le serveur.
4. En jeu, avec les permissions opérateur, exécute \`/fallset build\`.

La commande construit uniquement la zone réservée autour de X/Z 12000 dans chaque dimension. Elle ne modifie pas les zones déjà générées autour du spawn du serveur.

## Commandes

- \`/fallset build\` — construit les trois décors et active les portails.
- \`/fallset start 1\` — téléporte au départ Overworld.
- \`/fallset start 2\` — téléporte au départ Nether.
- \`/fallset start 3\` — téléporte au départ End.
- \`/fallset info\` — affiche coordonnées et état.
- \`/fallset disable\` — désactive les téléportations automatiques.
- \`/fallset enable\` — réactive les téléportations.

Les décors restent présents après \`disable\`. Aucun datapack n'est requis.
