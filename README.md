# Khatam & Raml Asrars

Application Android native dédiée à l'étude et à la pratique de la géomancie traditionnelle **‘Ilm al-Raml (علم الرمل)**, des carrés magiques **Khatam Souleyman (خاتم سليمان / Awfāq)**, de l'interprétation assistée par IA et de la lecture intégrale de manuscrits classiques et ouest-africains.

> Dépôt GitHub : [`https://github.com/aesoltec/Khatam-Ramal-Asrars`](https://github.com/aesoltec/Khatam-Ramal-Asrars) *(le nom du dépôt conserve son slug historique ; toute la terminologie interne de l'application utilise la graphie exacte **Raml**, رمل = « sable »).*

---

## Philosophie & public cible

**Khatam & Raml Asrars** combine la rigueur algorithmique des calculs traditionnels (dérivation XOR des 16 maisons, convergence du *Ḍamīr*, constantes magiques des *Awfāq*, calcul *Abjad Kabīr*) avec le respect scrupuleux des sources documentaires (*Bulūgh al-Amal*, *Al-Falk al-Mashḥūn*, *Ma‘dan al-Raml*, *Kitāb fī ‘Ilm al-Raml*, *Al-Qawl al-Jāmi‘*, *Kassibo*).

L'application s'adresse :
- aux **étudiants et chercheurs** en géomancie classique (maghrébine, orientale et sahélienne),
- aux **praticiens** souhaitant tracer, comparer et archiver leurs thèmes (*Takht*) hors-ligne,
- aux **curieux** désireux de comprendre l'arithmétique des carrés magiques et les correspondances élémentaires et lettristes (*‘Ilm al-Ḥurūf*).

### Engagement éthique et pacifique
Le module **Al-Ghālib wa-l-Maghlūb** (traditionnellement utilisé pour comparer deux camps) est adapté aux **compétitions sportives pacifiques (football, concours loyaux)** : un garde-fou automatique détecte toute intention violente ou guerrière et la réoriente vers un cadre sportif et pacifique.

---

## Écrans principaux

| Écran | Rôle principal |
| :--- | :--- |
| **`ManuscriptCourseScreen`** | Bibliothèque de manuscrits (10 ouvrages JSON embarqués), sommaire filtrable, lecteur page par page avec mémorisation de la position de lecture et du scroll, taille de police réglable et marquage des pages assimilées. |
| **`RamlScreen`** | Espace de tirage des 16 maisons (M1–M4 Mères, M5–M8 Filles, M9–M12 Nièces, M13–M14 Témoins, M15 Juge, M16 Conclave), rituel des 16 frappes sur le sable, mode Étude, calculateur interactif du *Ḍamīr*, historique local, export PDF/TXT et interprétation IA en streaming. |
| **`OracleScreen`** | Consultation guidée « façon maître géomancien » avec sélection du *Taskīn* (9 référentiels dont Sahel/Kassibo), choix des 4 Mères, révélation du *Ḍamīr*, mode **Matchs & Équipes (Sport)** et verdict IA structuré. |
| **`GeomanticThemeScreen`** | Visualisation interactive du *Takht* complet, des tables de correspondances et des thèmes étudiés issus des manuscrits. |
| **`KhatamScreen`** | Générateur de carrés magiques **3×3 (*Muthallath*)**, **4×4 (*Murabba‘*)** et **5×5 (*Mukhammas*)** avec calcul *Abjad Kabīr*, lettre *Fawātiḥ* du jour, vérification mathématique automatique des lignes/colonnes/diagonales et Zikr quotidien. |
| **`ChatScreen` (Assistant IA)** | Dialogue spirituel guidé avec sélection de persona (Maître Raml, Khatam, Fātiḥa, Abjad, Manuscrits) et injection optionnelle du tirage actif dans le contexte. |
| **`DamirGuideScreen`** | Tutoriel interactif pas à pas pour déterminer le *Ḍamīr* (Voie du Point / *Sayr al-Nuqṭa*, méthode du Sahel, convergences). |
| **`SettingsScreen`** | Thème clair/sombre/système, style visuel des figures, modèle de notation dynamique (**Sahel**, **Al-Qawl**, **Bulūgh / Taskīn**), gestion de l'historique local et export complet. |

---

## Fonctionnalités détaillées

### 1. Géomancie ‘Ilm al-Raml (`geomancy/`)
- Modélisation des 16 figures canoniques (binaires, éléments, qualités *Sa‘d / Mumtazij / Naḥs*, mouvements *Dākhil / Khārij / Thābit / Munqalib*, planètes, signes, parties du corps).
- Dérivation canonique des 16 maisons à partir des 4 Mères (*M1–M4*).
- Moteur **`DamirEngine`** : Voie du Point (*Sayr al-Nuqṭa*), détection d'obstacles (*Al-Jamā‘a*), classement par convergence.
- Moteur **`OracleConsultationEngine`** : 9 *Taskīn* sélectionnables, maisons au repos, siège du cœur du consultant, analyse comparative pacifique « Matchs & Équipes » en 4 méthodes canoniques (*M1 vs M7*, *Iltiqā’ al-Jayshayn*, reste modulo 9 *Al-Ghālib wa-l-Maghlūb*, synthèse tactique *M4/M10/M11/M12*) avec citations documentaires.
- Résolution dynamique des notations multi-écoles (`NotationModelResolver`).

### 2. Carrés magiques Khatam Souleyman (`khatam/`)
- Support des ordres **3×3 (base 15)**, **4×4 (base 34)** et **5×5 (base 65)**.
- Calculateur **`AbjadCalculator`** (arabe complet + approximation latine).
- Vérificateur **`MagicSquareVerifier`** contrôlant toutes les sommes (lignes, colonnes, deux diagonales) et l'unicité des cases.
- Conversion en chiffres arabes orientaux (`toArabicIndic`).
- Parser strict **`parseKhatamSquareJson`** avec validation du nombre exact de cases.

### 3. Cours sur manuscrits & persistance locale (`data/`)
- 10 fichiers JSON embarqués dans `app/src/main/assets/courses/`.
- Stockage local hors-ligne via `SharedPreferences` (`LocalRamlStore` et `CourseProgressStore`) : historique jusqu'à 60 tirages, préférences d'affichage, notation et avancement de lecture.
- Aucune dépendance obligatoire à un serveur distant pour consulter les cours, calculer les thèmes ou exporter en PDF/TXT.

### 4. Export PDF & Texte (`export/`)
- `GeomancyExportManager` génère des rapports structurés au format **TXT** ou **PDF** imprimable (tirage unique, historique complet, rapport du *Ḍamīr*, verdict Oracle).

### 5. IA générative sécurisée (`data/AiService.kt`, `data/AiRepository.kt`)
- Abstraction **`AiService`** implémentée par **`FirebaseAiService`** s'appuyant sur **Firebase AI Logic** (modèles Gemini avec bascule automatique primaire/secours et gestion des délais).
- **Firebase App Check** (provider *Debug* en développement, *reCAPTCHA Enterprise* hors debug).
- Sortie JSON structurée et vérifiée mathématiquement pour la génération de carrés Khatam.

---

## Stack technique

| Couche | Technologie | Justification |
| :--- | :--- | :--- |
| Langage | **Kotlin 2.4.21** | Sécurité de typage, coroutines natives, null-safety. |
| UI | **Jetpack Compose + Material 3** (BOM `2026.06.01`) | UI déclarative, réactive, support natif RTL et thèmes dynamiques clair/sombre. |
| Build | **Gradle Kotlin DSL + AGP 9.1.1 + KSP 2.3.14** | Version Catalog (`gradle/libs.versions.toml`), builds incrémentaux reproductibles. |
| Asynchronisme | **Kotlin Coroutines & Flow `1.10.2`** | Streaming temps réel des réponses IA et isolation des E/S. |
| IA & Sécurité | **Firebase BoM `35.1.0` (`firebase-ai`, `firebase-appcheck`)** | Accès serveur sécurisé à Gemini sans embarquer de clé API privée dans l'APK. |
| Sérialisation | **org.json**, **Moshi `1.15.2`**, **Retrofit `2.12.0`** | Parsing léger et structuré des manuscrits JSON et schémas de données. |
| Stockage local | **SharedPreferences** (+ dépendances Room `2.7.0` prêtes) | Persistance locale rapide des tirages, réglages et positions de lecture. |
| Tests | **JUnit 4, Robolectric `4.16.1`, Compose UI Test, Coroutines Test** | Exécution rapide sur JVM locale sans émulateur. |

---

## Architecture des packages

```mermaid
graph TD
    UI[ui/ — Screens, Components, Courses, Theme, AiViewModel]
    EXPORT[export/ — GeomancyExportManager]
    DATA[data/ — AiService, FirebaseAiService, AiRepository, LocalRamlStore, CourseProgressStore, CourseAssetRepository]
    GEOM[geomancy/ — GeomancyEngine, DamirEngine, OracleConsultationEngine, NotationModel, books/*]
    KHATAM[khatam/ — KhatamModels, MagicSquareVerifier, AbjadCalculator, parseKhatamSquareJson]
    ASSETS[(assets/courses/*.json)]
    FB[(Firebase AI Logic & App Check)]

    UI --> DATA
    UI --> GEOM
    UI --> KHATAM
    UI --> EXPORT
    DATA --> GEOM
    DATA --> KHATAM
    DATA --> ASSETS
    DATA --> FB
    EXPORT --> DATA
    EXPORT --> GEOM
```

---

## Prérequis

- **Android Studio** : version récente compatible **AGP 9.1.1** et **compileSdk 37**.
- **JDK** : Java 11+ (17 recommandé pour exécuter Gradle et Robolectric).
- **SDK Android** : `minSdk 24` / `targetSdk 37` / `compileSdk 37`.
- **Compte Firebase** : projet avec **Firebase AI Logic** et **Firebase App Check** activés (pour les fonctions IA en direct).

---

## Installation pas à pas

1. **Cloner le dépôt**
   ```bash
   git clone https://github.com/aesoltec/Khatam-Ramal-Asrars.git
   cd Khatam-Ramal-Asrars
   ```

2. **Configurer les secrets locaux (`.env`)**
   ```bash
   cp .env.example .env
   ```
   Renseignez les variables nécessaires dans `.env` (ne jamais committer ce fichier).

3. **Configurer Firebase**
   Placez votre fichier `google-services.json` (téléchargé depuis la console Firebase) dans `app/google-services.json`. Vérifiez que `package_name` correspond à l'`applicationId` configuré dans `app/build.gradle.kts`.

4. **Compiler l'APK de debug**
   ```bash
   ./gradlew assembleDebug
   ```
   L'APK est généré dans :
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

5. **Lancer les tests unitaires et Robolectric**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

6. **Exécuter dans Android Studio**
   Ouvrez le dossier racine, laissez Gradle synchroniser les dépendances, puis lancez la configuration `app` en mode **Debug**.

---

## Avertissement sécurité

- **Ne committez jamais** : `.env`, `local.properties`, `google-services.json`, `debug.keystore` ou tout keystore privé (`*.jks`, `*.keystore`).
- Les clés côté client doivent rester gérées via le **Secrets Gradle Plugin** (`.env` / variables d'environnement) et **Firebase App Check**.
- En environnement **Debug**, fournissez un jeton de test App Check via l'extra d'Intent `FIREBASE_APPCHECK_DEBUG_TOKEN` ou le journal Logcat lors du premier lancement.

---

## Structure du dépôt

```text
.
├── .github/workflows/ci.yml        # CI GitHub Actions (build debug + tests)
├── .env.example                    # Modèle de configuration des secrets
├── app/
│   ├── build.gradle.kts            # Configuration du module Android
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/courses/     # 10 manuscrits JSON embarqués
│       │   ├── java/com/aesoltec/khatamraml/
│       │   │   ├── data/           # Persistance, cours, AiService & AiRepository
│       │   │   ├── export/         # Export PDF / TXT
│       │   │   ├── geomancy/       # Moteurs Raml, Damīr, Oracle & données livres
│       │   │   ├── khatam/         # Carrés magiques, Abjad, parser JSON
│       │   │   ├── ui/             # Écrans Compose, composants, thème & AiViewModel
│       │   │   ├── AppCheck.kt
│       │   │   └── MainActivity.kt
│       │   └── res/                # Ressources XML, chaînes, icônes adaptatives
│       └── test/                   # Tests unitaires JVM & Robolectric
├── docs/
│   └── ARCHITECTURE.md             # Documentation détaillée d'architecture
├── gradle/libs.versions.toml       # Version Catalog Gradle
├── CHANGELOG.md
├── CODE_OF_CONDUCT.md
├── CONTRIBUTING.md
└── README.md
```

---

## Feuille de route

- [x] Migration du namespace et de l'`applicationId` vers `com.aesoltec.khatamraml` (pensez à remplacer `app/google-services.json` par celui enregistré pour `com.aesoltec.khatamraml` dans Firebase Console).
- [ ] Extension de la couverture de tests unitaires sur les parsers de manuscrits et l'export PDF.
- [ ] Internationalisation complète (`values-en`, `values-ar` avec RTL natif).
- [ ] Intégration continue GitHub Actions (`ci.yml`) pour chaque PR (build debug + tests + `grep` anti-régression `Ramal`).
- [ ] Migration progressive de `SharedPreferences` vers Room / DataStore pour les grands historiques de consultations.

---

## Contribution

Consultez [`CONTRIBUTING.md`](CONTRIBUTING.md) et [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md).
1. Forkez le dépôt.
2. Créez une branche descriptive (`feat/...`, `fix/...`, `refactor/...`, `docs/...`).
3. Exécutez `./gradlew assembleDebug` et `./gradlew :app:testDebugUnitTest`.
4. Ouvrez une Pull Request claire et documentée.

---

## Licence

Licence **MIT** recommandée pour ce projet (à valider par le mainteneur via l'ajout d'un fichier `LICENSE`).

---

## Crédits & sources documentaires

Travaux basés sur les traités classiques et traditions ouest-africaines de géomancie et d'arithmologie :
- *Bulūgh al-Amal fī ‘Ilm al-Raml* — Sheikh ‘Abd al-Fattāḥ al-Ṭūkhī
- *Al-Falk al-Mashḥūn fī ‘Ilm al-Raml al-Maṣūn* — Sheikh Muḥammad al-Baḥrī al-Suwayqī
- *Risāla Ma‘dan al-Raml* — Sayyid Abul Hasan (éd. Lucknow)
- *Kitāb fī ‘Ilm al-Raml* & *Khatam Souleyman AS*
- *Al-Qawl al-Jāmi‘*, *Kassibo* (planche p. 13) et tradition d'Ali Kaïtina
