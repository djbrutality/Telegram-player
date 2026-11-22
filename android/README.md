# Récit — livres audio (Android, Pixel 8 + Android Auto)

Application Android native et personnelle de livres audio, sur le modèle d'Audible.
Le code de la web app « Onde » (dossier racine du dépôt) n'est pas concerné.

## Avancement

| Étape | Contenu | État |
|---|---|---|
| 1 | Squelette, lecteur local, système de chapitres | ✅ |
| 2 | Connexion Telegram (TDLib) | à faire |
| 3 | Import depuis Telegram et streaming | à faire |
| 4 | Lecteur complet (vitesse, minuterie, signets, notification) | à faire |
| 5 | Voiture : Bluetooth et Android Auto | à faire |
| 6 | Hors connexion et finitions | à faire |

## Compiler et installer

1. Ouvrir le dossier `android/` dans Android Studio (version récente, SDK Android 17 / API 37 installé).
2. Sur le Pixel 8 : Options pour les développeurs → Débogage USB (ou sans fil).
3. Bouton ▶ « Run ».

Chaque envoi sur GitHub compile aussi l'APK (onglet **Actions** → « Application Android » →
artefact `recit-debug-apk`). Cet APK est signé avec une clé de debug propre à GitHub :
désinstallez la version installée depuis Android Studio avant de l'installer (et inversement).

## Tester l'étape 1

1. Copier un livre (un dossier de MP3, un fichier par chapitre) sur le téléphone,
   par exemple dans `Téléchargements/Livres/Mon livre`.
2. Bibliothèque → **+** → **Choisir un dossier** → autoriser l'accès.
3. Vérifier le titre, l'auteur, le narrateur et les noms de chapitres, puis **Valider**.
4. Toucher la couverture pour lancer la lecture.

À vérifier :
- passage d'un chapitre au suivant sans coupure, jusqu'à la fin du livre ;
- « Chapitre précédent » : début du chapitre si plus de 3 s écoulées, sinon chapitre précédent ;
- « −10 s » au tout début d'un chapitre : revient à la fin du chapitre précédent ;
- « Chapitre 12 sur 54 », temps écoulé/restant du chapitre, temps restant du livre ;
- liste des chapitres (bouton « Chapitres » ou glisser vers le haut sur la couverture),
  coche « écouté » à 95 % ;
- fin du livre : écran « Recommencer / Bibliothèque », livre marqué « Terminé » ;
- reprise à la bonne position après fermeture de l'application.

## Organisation du code

- `core/` : logique pure (calculs de chapitres, tri, noms, formats de durée), testée par `app/src/test`.
- `data/` : Room (livres, chapitres, progression, signets), DataStore, lecture d'un dossier local.
- `playback/` : service Media3 (`MediaLibraryService`), `ChapterPlayer` qui applique les règles de
  chapitres à toutes les commandes (application, notification, Bluetooth, Android Auto),
  suivi de la progression.
- `ui/` : écrans Compose (bibliothèque, import, lecteur, mini-lecteur, réglages).

Les clés Telegram (`api_id`, `api_hash`, étape 2) iront dans `android/local.properties`,
jamais dans le dépôt.
