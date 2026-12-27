# Changements par rapport à la version officielle

Version modifiée par YoannFM en décembre 2026, non officielle et sans lien avec BG Software.

Base : [SuperiorSkyblock2](https://github.com/BG-Software-LLC/SuperiorSkyblock2), commit `b8e38da`. Licence GPL-3.0, comme l'original.

## Banque

- Ajout de paliers configurables : capacité, taux et plafond d'intérêts, prix, permissions requises, objets, durée des travaux.
- Les intérêts dépendent du palier, avec un message configurable. Ils sont versés seulement si un membre ayant accès à la banque s'est connecté récemment.
- Choix de l'économie : Vault, PlayerPoints, TokenManager, CoinsEngine, ExcellentEconomy, EcoBits.
- Les logs enregistrent aussi les refus (visibles par les admins seulement), les intérêts et les achats de paliers. Leur durée de conservation est réglable.
- Menus banque et logs refaits en français, nouveaux menus de dépôt et de retrait.

## Améliorations de l'île

- Nouveau menu, qui inclut la banque.
- Les améliorations peuvent coûter de l'argent et des objets, et exiger des permissions.
- Ajout de travaux avec une durée, et d'un clic de confirmation avant de payer.
- Nombre de chantiers simultanés limité : 1 par défaut, plus avec une permission.
- `/is upgrades` et `/is rankup` désactivés par défaut pour les joueurs. Le menu s'ouvre par un PNJ.
- Éditeur en jeu des prix, objets, durées et permissions.

## Profils (NovaProfil)

- Chaque profil a sa propre île, ses membres, ses invitations et ses missions.
- Affichage des noms sous la forme `Joueur (Profil)`.
- Un ban d'île s'applique à tous les profils du compte.
- L'accès aux îles de ses autres profils est bloqué.
- La suppression d'un profil dissout son île pour tous ses membres, sans remboursement de la banque. Une archive est conservée.
- Tout est configurable, sauf la séparation des îles par profil.

## Commandes admin ajoutées

- `/is admin setbanktier`
- `/is admin banklogs`
- `/is admin openupgrades`
- `/is admin upgradeseditor`
- `/is admin cancelupgrade`
- `/is admin speedupgrade`
- `/is admin profile`

## Autres

- Nouveaux messages dans les 13 fichiers de langue.
- Nouvelles permissions pour ces commandes, plus `superior.admin.upgrades.bypass` et `superior.island.upgrades.slots.<nombre>`.
