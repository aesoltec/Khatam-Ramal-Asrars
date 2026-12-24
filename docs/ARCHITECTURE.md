# Architecture — Khatam & Raml Asrars

Ce document décrit l'organisation des modules, les responsabilités de chaque package et les principaux flux de données de l'application Android **Khatam & Raml Asrars**.

> Note : la migration physique du namespace et de l'`applicationId` vers `com.aesoltec.khatamraml` est documentée dans le plan de refactorisation ; tant que `app/google-services.json` est lié au projet Firebase AI Studio existant (`com.aistudio.geministudio.kxmpzq`), le code source conserve le répertoire actuel `com/example/`.

---

## 1. Vue d'ensemble des couches

L'application suit une architecture **MVVM pragmatique** sous Jetpack Compose avec injection par constructeur sur la couche IA et état unidirectionnel (`StateFlow` + `collectAsStateWithLifecycle`).

```text
┌──────────────────────────────────────────────────────────┐
│                 Couche Présentation (ui/)                │
│  MainActivity • Screens • Components • Courses • Theme   │
│                     AiViewModel                          │
└───────────────┬───────────────────────┬──────────────────┘
                │                       │
        ┌───────▼────────┐      ┌───────▼────────┐
        │  data/         │      │  export/       │
        │  AiService     │      │  Geomancy-     │
        │  FirebaseAi-   │      │  ExportManager │
        │    Service     │      └───────┬────────┘
        │  AiRepository  │              │
        │  LocalRamlStore│              │
        │  CourseProgress│              │
        │  CourseAsset-  │              │
        │    Repository  │              │
        └───┬────────┬───┘              │
            │        │                  │
     ┌──────▼───┐  ┌─▼──────────┐       │
     │ Firebase │  │ geomancy/  │◄──────┘
     │ AI Logic │  │ & khatam/  │
     │ AppCheck │  │ (pur JVM)  │
     └──────────┘  └────────────┘
```

---

## 2. Responsabilités par package

### `geomancy/` (Logique métier pure Raml)
- **`GeometryEngine.kt` (`GeomancyEngine`)** : Référentiel des 16 figures canoniques, des 16 maisons (*M1–M16*), dérivation XOR des Filles/Nièces/Témoins/Juge/Conclave, et définitions des *Taskīn*.
- **`DamirEngine.kt`** : Calculs de la question cachée (*Ḍamīr*) selon la Voie du Point (*Sayr al-Nuqṭa*), détection d'*Al-Jamā‘a* et agrégation par convergence.
- **`OracleConsultationEngine.kt`** : Orchestration de la consultation façon maître géomancien sur 9 *Taskīn*, maisons au repos, prononcé structuré, et module **Al-Ghālib wa-l-Maghlūb** adapté de façon éthique et pacifique aux compétitions sportives (4 méthodes canoniques + garde-fou anti-violence).
- **`NotationModel.kt`** : Résolution dynamique des noms et attributs entre écoles (**Sahel**, **Al-Qawl**, **Bulūgh**).
- **`books/*`** : Données vérifiées issues des manuscrits (`al_fulk`, `al_qawl`, `bulugh`, `kassibo`, `madaan`).

### `khatam/` (Logique métier pure Khatam)
- **`KhatamModels.kt`** :
  - `KhatamOrder` (`3×3`, `4×4`, `5×5` et constantes de base `15 / 34 / 65`).
  - `khatamWeekSpecs` (correspondances jour / lettre *Fawātiḥ* / Nom Divin / planète / ange).
  - `AbjadCalculator` (calcul *Abjad Kabīr* arabe + approximation latine).
  - `MagicSquareVerifier` (vérification exacte des lignes, colonnes, diagonales et unicité des cases).
  - `parseKhatamSquareJson` (désérialisation et validation stricte des réponses structurées JSON de l'IA).

### `data/` (Accès données, cours & IA)
- **`AiService.kt`** : Interface d'abstraction du fournisseur LLM (`generateText`, `streamText`, `generateKhatamJson`).
- **`FirebaseAiService.kt`** : Implémentation concrète basée sur **Firebase AI Logic** avec modèle primaire (`gemini-4-hydrogen`), modèle de secours (`gemini-3.5-flash-lite`), timeouts stricts et détection des erreurs transitoires (429/503/504).
- **`AiRepository.kt`** : Construction des prompts métier (Khatam JSON, interprétation Raml, consultation Oracle, dialogue) et parsing des résultats via `AiService` injecté par constructeur.
- **`LocalRamlStore.kt`** : Persistance `SharedPreferences` du thème, des préférences de notation et de l'historique des tirages (60 entrées max).
- **`CourseProgressStore.kt`** : Sauvegarde du dernier manuscrit ouvert, dernière page, pages assimilées, position de scroll et échelle de police.
- **`CourseAssetRepository.kt` & `*CourseData.kt`** : Chargement asynchrone et indexation des 10 ouvrages JSON situés dans `assets/courses/`.

### `export/`
- **`GeomancyExportManager.kt`** : Génération asynchrone de rapports **TXT** et **PDF** (`android.graphics.pdf.PdfDocument`) sans bloquer le thread principal.

### `ui/`
- **`AiViewModel.kt`** : État central de navigation, tirage actif, mode Étude, consultation Oracle, assistant IA, préférences et historique.
- **`screens/`** :
  - `ManuscriptCourseScreen.kt`, `RamlScreen.kt`, `OracleScreen.kt`, `GeomanticThemeScreen.kt`, `KhatamScreen.kt`, `ChatScreen.kt`, `DamirGuideScreen.kt`, `MoreMenuScreen.kt`, `SettingsScreen.kt`.
- **`components/`** : Composants réutilisables (`RamlCastingComponents.kt`, `RamlDamirCalculatorCard.kt`, `RamlHistorySheet.kt`, `OracleComponents.kt`, `KhatamSquareBoard.kt`, `GeomanticShieldComponents.kt`, `ExportFormatSheet.kt`, etc.).
- **`courses/`** : Vues bibliothèque, sommaire et lecteur de manuscrits.
- **`theme/`** : Palette, typographie et formes Material 3.

---

## 3. Flux de données clés

### A. Tirage Raml → Interprétation IA
1. L'utilisateur génère ou choisit 4 Mères dans `RamlScreen` (ou via le rituel de 16 frappes).
2. `GeomancyEngine.buildShieldFromMothers` calcule les 12 autres maisons (Filles, Nièces, Témoins, Juge, Conclave).
3. `AiViewModel.interpretActiveCast` appelle `AiRepository.streamRamlInterpretation`.
4. `AiRepository` construit le prompt structuré et consomme `AiService.streamText`, qui streame les chunks dans `ramal/ramlInterpretationState` (`RamlInterpretationState`).
5. En fin de streaming, le tirage et son interprétation sont enregistrés localement via `LocalRamlStore`.

### B. Génération d'un carré magique Khatam
1. L'utilisateur saisit une intention, un nom optionnel et choisit l'ordre (`3×3`, `4×4`, `5×5`) et le jour.
2. `AbjadCalculator.compute` fournit l'indice numérique initial.
3. `AiRepository.generateKhatamSquare` demande un JSON contraint par schéma à `AiService.generateKhatamJson`.
4. `parseKhatamSquareJson` valide le format et la taille `N×N`, puis `MagicSquareVerifier.verify` contrôle les propriétés mathématiques du carré avant affichage dans `KhatamSquareBoard`.

### C. Consultation Oracle & Matchs pacifiques
1. `OracleScreen` transmet les 4 Mères, le *Taskīn*, l'intention et (en mode sport) les deux équipes à `OracleConsultationEngine.analyze`.
2. Si des mots-clés violents sont détectés, le garde-fou éthique insère une bannière de réorientation vers un match sportif pacifique.
3. Le verdict des 4 méthodes canoniques (avec citations des sources PDF) est affiché et exportable en PDF/TXT.

---

## 4. Stratégie de test

- **Tests JVM purs** : `GeomancyEngine`, `DamirEngine`, `OracleConsultationEngine`, `AbjadCalculator`, `MagicSquareVerifier`, `parseKhatamSquareJson`, `AiRepository` (avec fake `AiService`) et `AiViewModel` (avec `kotlinx-coroutines-test`).
- **Tests Robolectric (`@Config(sdk = [36])`)** : Composables Compose, navigation entre onglets, calculatrices interactives, persistance `SharedPreferences` et export PDF/TXT sans émulateur Android.
