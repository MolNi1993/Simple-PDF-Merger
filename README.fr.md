<p align="center"><img src="docs/icon.png" width="128" alt="PDF Merger"></p>

<h1 align="center">Simple PDF Merger</h1>

<p align="center"><b>Fusionner des fichiers PDF sur Android – triés, avec signets, entièrement hors ligne</b><br>Choix d’un dossier ou de fichiers · signets à partir des noms de fichiers · traitement en arrière-plan · 11 langues d’interface</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue" alt="License Apache-2.0">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84" alt="Android 10+">
  <img src="https://img.shields.io/badge/Version-5.0-brightgreen" alt="Version 5.0">
  <img src="https://img.shields.io/badge/Offline-100%25-087F83" alt="Offline">
</p>

<p align="center"><a href="README.md">English</a> · <a href="README.de.md">Deutsch</a> · <b>Français</b> · <a href="README.ru.md">Русский</a> · <a href="README.zh.md">中文</a> · <a href="README.hi.md">हिन्दी</a></p>

---

Simple PDF Merger réunit plusieurs fichiers PDF en un seul PDF sur votre téléphone Android. Les fichiers sont triés par ordre alphabétique de leur nom, et chacun peut recevoir dans le nouveau document son propre signet portant le nom du fichier d’origine. Tout se passe sur l’appareil : l’application n’a pas d’autorisation Internet et n’envoie rien.

Sur le téléphone, l’application s’appelle **PDF Merger**.

<p align="center">
  <img src="docs/screenshots/fr/1-language.png" width="190" alt="Choix de la langue au premier démarrage">
  <img src="docs/screenshots/fr/2-main.png" width="190" alt="Écran principal">
  <img src="docs/screenshots/fr/3-progress.png" width="190" alt="Progression">
  <img src="docs/screenshots/fr/4-settings.png" width="190" alt="Paramètres">
</p>
<p align="center"><sub>Choix de la langue au premier démarrage · Écran principal · Progression · Paramètres</sub></p>

## Fonctionnalités

- **Dossier ou fichiers :** choisir un dossier (sous-dossiers compris) ou des PDF individuels. Les sélections suivantes s’ajoutent à la liste ; les doublons sont ignorés.
- **Ordre alphabétique** selon le nom de fichier.
- **Signets à partir des noms de fichiers** (activé par défaut) : les lettres et les chiffres sont conservés, les caractères spéciaux supprimés. Désactivée, l’option produit un fichier sans aucun signet.
- **Dossier de sortie** au choix, conservé pour la prochaine fois ; sinon le fichier va dans Downloads.
- **Progression** en pourcentage avec temps écoulé et temps restant estimé, également dans la notification.
- **Traitement en arrière-plan** sous forme de service au premier plan. Android 15 limite ce type de service à environ 6 heures par jour ; l’application s’arrête alors proprement et l’indique.
- Boutons pour **réinitialiser, annuler et quitter**.
- **11 langues d’interface :** anglais, allemand, chinois mandarin (simplifié), hindi, espagnol, français, arabe, bengali, portugais, russe et ourdou. L’arabe et l’ourdou s’affichent de droite à gauche.
- **Journal de débogage** qui se désactive tout seul (voir plus bas).

## Téléchargement et installation

1. Ouvrir la [dernière version](../../releases/latest) et télécharger `PDF-Merger-v5.0.apk`.
2. Si vous le souhaitez, comparer le fichier avec `SHA256SUMS.txt` de la même version.
3. Ouvrir l’APK sur le téléphone et autoriser l’installation depuis cette source lorsque Android le demande.
4. Au premier démarrage, choisir la langue. Elle peut être modifiée plus tard dans **Paramètres**.

Nécessite Android 10 ou une version plus récente.

## Utilisation

1. Toucher **Choisir un dossier** ou **Choisir des PDF**.
2. Si besoin, définir un dossier de sortie et activer ou désactiver les signets.
3. Toucher **Fusionner les PDF maintenant**. Vous pouvez quitter l’application pendant le traitement ; la progression reste visible dans la notification.
4. Une fois terminé, toucher **Ouvrir le dernier PDF**. Le fichier s’appelle `fusionne_<date>_<heure>.pdf`.

## Journal de débogage

- Actif pendant les 24 premières heures après l’installation, ensuite seulement pendant une durée choisie après chaque démarrage (1 minute par défaut, jusqu’à « en permanence »).
- Peut être activé immédiatement depuis le menu ⋮ ou dans les paramètres ; il reste alors actif jusqu’à ce que vous le désactiviez.
- Une fusion lancée pendant que le journal est actif est journalisée jusqu’à la fin.
- Un fichier texte UTF-8 par démarrage et par fusion, consultable, exportable et partageable dans l’application. Les fichiers de plus de 30 jours sont supprimés automatiquement, 100 au maximum sont conservés.
- Les journaux sont rédigés en anglais, afin que les rapports d’erreur soient identiques dans toutes les langues.

## Confidentialité

- Aucune autorisation Internet, aucune publicité, aucun pistage, aucun compte.
- Les PDF sont ouverts via le sélecteur de fichiers d’Android et traités uniquement sur l’appareil.
- Les journaux contiennent des noms de fichiers, des étapes, des horodatages, le modèle de l’appareil et des erreurs – jamais le contenu des PDF – et restent sur l’appareil tant que vous ne les partagez pas.

## Compiler depuis les sources

Prérequis : JDK 17 ou plus récent, Android SDK Platform 35 et Build Tools 35.0.0. Le projet utilise Gradle 8.7 (wrapper), Android Gradle Plugin 8.6.1 et PDFBox-Android 2.0.27.0.

```sh
./gradlew assembleRelease
```

Cela produit un APK non signé dans `app/build/outputs/apk/release/`. Pour le signer, indiquer avec `-PsigningDir=/chemin/du/dossier` un dossier contenant `github-signing.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) et le keystore. Les clés ne font pas partie de ce dépôt.

## Traductions

Tous les textes de l’interface se trouvent dans `tools/strings_data.py`. Après une modification, `python3 tools/gen_strings.py app/src/main/res` réécrit tous les `values*/strings.xml` et vérifie la concordance des variables.

## Licence

Apache License 2.0 – voir [LICENSE](LICENSE) et [NOTICE](NOTICE). L’application utilise PDFBox-Android (Apache License 2.0).

---

<sub>Cette page et les traductions de l’application ont été réalisées avec l’aide de l’IA. Les corrections sont les bienvenues.</sub>
