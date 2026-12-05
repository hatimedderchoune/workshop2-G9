# Workshop 2 — Analyse SAST avec Semgrep

## 1. Objectif

Analyser le code source de WebGoat avec Semgrep afin d'identifier les vulnérabilités potentielles avant correction.

## 2. Exécution de l'analyse

- Outil : Semgrep 1.182.0
- Environnement : Ubuntu (WSL)
- Projet : OWASP WebGoat

Commande utilisée :

```bash
semgrep scan --config p/security-audit --config p/java .
```

## 3. Résultats avant correction

|              Indicateur               |       Résultat |
|---------------------------------------|---------------:|
| Vulnérabilités potentielles détectées |             45 |
| Règles exécutées                      |            117 |
| Fichiers analysés                     |           1179 |
| Lignes analysables                    | Environ 99,9 % |

![Résultats Semgrep](semgrep-before.png)

Le rapport détaillé est disponible dans le fichier [semgrep-before.json](semgrep-before.json).

## 4. Analyse des problèmes sélectionnés

Deux problèmes de type **Unrestricted Request Mapping** ont été identifiés dans le fichier `LabelDebugService.java`, aux lignes 35 et 48.

Les annotations `@RequestMapping` ne précisent pas les méthodes HTTP autorisées.

![Problèmes identifiés](vulnerabilities-before.png)

### Corrections proposées

- Ligne 35 : utiliser la méthode GET pour consulter l'état du débogage.
- Ligne 48 : utiliser la méthode POST pour modifier l'état du débogage.

La protection CSRF et la compatibilité avec l'application devront également être vérifiées.

## 5. Analyse après correction

Une deuxième analyse Semgrep sera réalisée après l'intégration des corrections afin de comparer les résultats.
