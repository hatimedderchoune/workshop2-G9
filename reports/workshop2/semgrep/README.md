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

## Analyse après correction

Après l'intégration des corrections Java réalisées par Mouad,
nous avons relancé Semgrep avec la même version (1.182.0)
et les mêmes configurations.

```bash
semgrep scan --config p/security-audit --config p/java .
```

![Résultats après correction](semgrep-after-abdelouahab.png)

Le rapport JSON est disponible ici :
[Rapport Semgrep après correction](semgrep-after-abdelouahab.json).

## Comparaison avant et après correction

|                 Indicateur                  |   Avant |   Après |
|---------------------------------------------|--------:|--------:|
| Version Semgrep                             | 1.182.0 | 1.182.0 |
| Nombre de règles                            |     117 |     117 |
| Fichiers analysés                           |    1179 |    1186 |
| Total des findings                          |      45 |      43 |
| Alertes ciblées dans LabelDebugService.java |       2 |       0 |

Les deux alertes Unrestricted Request Mapping ciblées
ne sont plus présentes après la correction.

Le nombre total de findings a diminué de 45 à 43,
soit une réduction de 4,44 %.

Le nombre de fichiers analysés a légèrement augmenté.
Les règles du registre peuvent également évoluer.

## Conclusion

L'analyse Semgrep avant et après correction a permis
de confirmer la disparition des deux alertes ciblées.

Les autres findings restent à analyser.
WebGoat étant une application volontairement vulnérable,
ces corrections ne garantissent pas la sécurité de toute
l'application.

