# Courses

Liste de courses intelligente pour le magasin (priorité Carrefour Génipa, Martinique).
Fonctionne hors ligne, données uniquement sur le téléphone.

## Import d’un fichier CSV

1. Ouvrez **Réglages**, puis **Importer un CSV**.
2. Choisissez un fichier UTF-8 dont la première ligne contient les entêtes :

`id;code_barres;nom_produit;marque;categorie;allee;rayon;position;prix;quantite_habituelle;ordre_de_passage;photo;notes`

Le séparateur peut être `;` ou `,`. Les décimales acceptent la virgule ou le point.
Les doublons sont reconnus par `id`, ou à défaut par `code_barres` + `marque`.
Un modèle vide (entêtes seulement) est fourni : `modele-produits.csv`.

Les photos se joignent ensuite dans l’appli, ou par import d’un ZIP / dossier dont les fichiers portent le nom indiqué dans la colonne `photo`.


## Analyse d’une photo de produit

Quand vous prenez une photo avec le bouton **Appareil photo** du formulaire, l’application enregistre d’abord la photo, puis essaie de remplir le nom, la marque, le code-barres (s’il est visible) et la catégorie. Les champs déjà saisis ne sont jamais écrasés ; un champ incertain reste vide.

Hors ligne : lecture du code-barres et du texte (ML Kit embarqué), puis heuristiques prudentes (marques courantes en Martinique et chez Carrefour, mots-clés de catégorie). En ligne, si un code-barres est connu : consultation d’Open Food Facts, puis Open Products Facts et Open Beauty Facts (API publiques, sans clé). Un bouton **Analyser la photo** permet de relancer l’analyse, y compris sur une photo choisie dans la galerie.

## Licence

Usage personnel. Aucune donnée personnelle n’est incluse dans ce dépôt.
