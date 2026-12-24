# Guide de contribution — Khatam & Raml Asrars

Merci pour votre intérêt pour **Khatam & Raml Asrars** ! Toute contribution respectant l'exactitude terminologique, la rigueur documentaire et les bonnes pratiques Android est la bienvenue.

## 1. Workflow Git

1. Forkez le dépôt et créez une branche depuis `main` :
   ```bash
   git checkout -b feat/ma-fonctionnalite
   ```
2. Gardez des commits atomiques et ciblés.
3. Avant d'ouvrir une Pull Request, vérifiez :
   ```bash
   ./gradlew assembleDebug
   ./gradlew :app:testDebugUnitTest
   grep -rn "Ramal" --include="*.kt" --include="*.xml" --include="*.md" . | grep -v "Khatam-Ramal-Asrars"
   ```
   La commande `grep` ne doit renvoyer aucune occurrence hors URL du dépôt GitHub.

## 2. Convention de commits (Conventional Commits)

- `feat:` nouvelle fonctionnalité
- `fix:` correction de bug
- `refactor:` réorganisation / renommage sans changement de comportement
- `docs:` documentation uniquement
- `test:` ajout ou mise à jour de tests
- `chore:` maintenance, CI, dépendances

Exemples :
- `refactor: rename Ramal symbols and resources to Raml`
- `test: add invariant tests for MagicSquareVerifier and AbjadCalculator`
- `docs: add architecture guide and contributor covenant`

## 3. Règles de code & terminologie

- **Graphie obligatoire** : utilisez toujours **Raml** (رمل), jamais « Ramal », dans le code, les commentaires, les ressources et la documentation.
- **Code & commentaires techniques** : en anglais ou français cohérent avec le module touché (KDoc recommandé sur les moteurs métier).
- **Interface utilisateur** : Jetpack Compose + Material 3, cibles tactiles minimales de `48.dp`, `contentDescription` sur les icônes significatives et `Modifier.testTag(...)` sur les contrôles primaires.
- **Sécurité** : ne committez jamais `.env`, `local.properties`, `google-services.json` ni aucun keystore.
- **Éthique** : les modules comparatifs (*Al-Ghālib wa-l-Maghlūb*) doivent rester dédiés aux usages pacifiques (sport, concours loyaux, étude).

## 4. Tests requis

Toute modification des moteurs `geomancy/`, `khatam/` ou de `AiRepository` doit être accompagnée de tests unitaires JVM ou Robolectric (`@Config(sdk = [36])`).

## 5. Code de conduite

En participant à ce projet, vous vous engagez à respecter le [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md).
