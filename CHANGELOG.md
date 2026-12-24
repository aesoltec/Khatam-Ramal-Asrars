# Changelog

Toutes les modifications notables de **Khatam & Raml Asrars** sont documentées dans ce fichier.

Le format suit [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) et le projet adhère à [Semantic Versioning](https://semver.org/lang/fr/).

## [Unreleased]

### Refactor
- Renommage massif de la terminologie **Ramal → Raml** (رمل) dans les fichiers Kotlin, classes, fonctions, propriétés, ressources XML (`strings.xml`), tests et métadonnées :
  - `LocalRamalStore.kt` → `LocalRamlStore.kt` (`SavedRamalReading` → `SavedRamlReading`)
  - `RamalScreen.kt` → `RamlScreen.kt`
  - `RamalCastingComponents.kt` → `RamlCastingComponents.kt`
  - `RamalDamirCalculatorCard.kt` → `RamlDamirCalculatorCard.kt`
  - `RamalHistorySheet.kt` → `RamlHistorySheet.kt`
  - `RamalInterpretationState` → `RamlInterpretationState`
  - `MainDestination.RAMAL` → `MainDestination.RAML`
  - Clés de préférences `khatam_ramal_prefs` → `khatam_raml_prefs` et `saved_ramal_readings` → `saved_raml_readings`
- Extraction de l'interface **`AiService`** et de son implémentation **`FirebaseAiService`** afin de découpler `AiRepository` de Firebase AI Logic et faciliter les tests unitaires.
- Migration complète du `namespace`, de l'`applicationId` et des répertoires sources (`main`, `test`, `androidTest`) vers `com.aesoltec.khatamraml` (66 fichiers mis à jour). Pensez à remplacer `app/google-services.json` depuis Firebase Console pour `com.aesoltec.khatamraml`.

### Added
- Documentation complète du dépôt : `README.md`, `docs/ARCHITECTURE.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `CODE_OF_CONDUCT.md`.
- Workflow d'intégration continue GitHub Actions `.github/workflows/ci.yml` (build debug + tests unitaires + vérification terminologique `Raml`).
- Nouvelles suites de tests unitaires : `RamlEngineTest`, `KhatamParserAndVerifierTest`, `AiRepositoryTest` et `AiViewModelTest`.

### Changed
- Mise à jour du nom affiché de l'application (`app_name`, `metadata.json`, `settings.gradle.kts`) vers **« Khatam & Raml Asrars »**.

## [1.0.0] — Initial

### Added
- Bibliothèque de 10 manuscrits classiques et ouest-africains embarqués en JSON.
- Espace de tirage géomantique des 16 maisons avec rituel des 16 frappes et mode Étude.
- Guide interactif et calculateur du *Ḍamīr* (*Sayr al-Nuqṭa*, convergence, Sahel).
- Module **Oracle** avec choix du *Taskīn* et mode pacifique **Matchs & Équipes (Sport)** ancré sur *Al-Falk* (pp. 152–162) et *Kitāb fī ‘Ilm al-Raml* (p. 66).
- Générateur de carrés magiques **Khatam Souleyman** (3×3, 4×4, 5×5) avec *Abjad Kabīr* et vérification mathématique automatique.
- Export asynchrone PDF / TXT et historique local hors-ligne.
- Assistant IA sécurisé par Firebase AI Logic et Firebase App Check.
