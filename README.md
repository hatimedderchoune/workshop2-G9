# Workshop 2 – Analyse SAST avec SonarQube et Semgrep (WebGoat)

**Groupe G9** – Hatim, Abdelouahab et Mouad Jemali

**Projet analysé :** [WebGoat](https://github.com/WebGoat/WebGoat), application volontairement vulnérable de l'OWASP.

## 1. Objectif

Le SAST (Static Application Security Testing) permet d'analyser le code source sans exécuter l'application afin de détecter les problèmes de sécurité et de qualité le plus tôt possible dans le cycle de développement (Shift Left).

Dans ce workshop, nous utilisons deux outils complémentaires :
- **SonarQube** : analyse de la qualité et de la sécurité du code.
- **Semgrep** : détection de problèmes de sécurité à partir de règles statiques.

Nous réalisons les analyses, comparons les résultats et corrigeons notamment une utilisation non restrictive des mappings Spring.

## 2. Répartition du travail

| Membre | Mission |
|---|---|
| Hatim | SonarQube avec Docker et pipeline GitHub Actions |
| Abdelouahab | Analyses Semgrep avant/après et étude des résultats |
| Mouad Jemali | Correction Java, vérification et tests Maven |

## 3. Environnement

- Ubuntu 24.04 sous WSL2
- Java 25
- Maven Wrapper
- Docker
- SonarQube Community 9.9.8
- Semgrep 1.182.0 et 1.188.0
- Git et GitHub Actions

## 4. SonarQube : analyse du code

SonarQube a été exécuté localement avec Docker sur le port 9000.

L'analyse Maven a été réalisée sur le projet WebGoat. Les résultats ont ensuite été récupérés à partir de l'API SonarQube et enregistrés au format JSON.

### 4.1 Résultats de l'analyse locale

| Mesure | Résultat |
|---|---:|
| Total des issues | 573 |
| Code Smells | 529 |
| Bugs | 36 |
| Vulnerabilities | 8 |
| Security Hotspots | 75 |
| Hotspots revus | 0 % |
| Coverage | 0,0 % |
| Duplications | 1,2 % |
| Quality Gate | Passed |

Répartition des sévérités de l'ensemble des issues :

| Sévérité | Nombre |
|---|---:|
| BLOCKER | 23 |
| CRITICAL | 86 |
| MAJOR | 152 |
| MINOR | 166 |
| INFO | 146 |

Le Quality Gate affiché comme Passed ne signifie pas que le projet ne contient aucune vulnérabilité. Il faut examiner les issues et les Security Hotspots séparément.

### 4.2 Captures SonarQube

![Dashboard SonarQube](screenshots/workshop2/01-sonarqube-dashboard.png)

![Issues SonarQube](screenshots/workshop2/02-sonarqube-issues.png)

![Security Hotspots](screenshots/workshop2/03-sonarqube-hotspots.png)

### 4.3 Rapports exportés

Les résultats de l'analyse sont conservés dans :

- `reports/workshop2/sonarqube/sonar-issues.json`
- `reports/workshop2/sonarqube/sonar-hotspots.json`
- `reports/workshop2/sonarqube/sonar-measures.json`

Les 573 issues ont été récupérées et vérifiées à partir de l'API SonarQube. Les 75 hotspots sont présents dans le rapport.

## 5. Pipeline CI avec GitHub Actions

Le workflow `.github/workflows/sonarqube.yml` automatise les principales étapes de l'analyse :

1. Récupération du code source.
2. Installation de Java.
3. Démarrage de SonarQube avec Docker.
4. Génération du token d'analyse.
5. Compilation et analyse Maven.
6. Export des résultats.
7. Application d'une Security Gate.
8. Publication des rapports comme artifact.

Le workflow contient également une règle de contrôle des vulnérabilités critiques et bloquantes avec un seuil configuré à 36.

Les résultats de l'analyse locale présentés dans ce README ne doivent pas être confondus avec ceux d'une exécution GitHub Actions : les environnements et versions peuvent produire des résultats différents.

## 6. Analyse Semgrep

Semgrep a été utilisé pour analyser le code avec les configurations de sécurité Java.

### 6.1 Avant correction

- Version : 1.182.0
- Findings : 45
- Règles : 117
- Targets : 1179

Deux alertes concernant `unrestricted-request-mapping` ont notamment été détectées dans le fichier `LabelDebugService.java`.

![Semgrep avant correction](screenshots/workshop2/04-semgrep-before.png)

### 6.2 Après correction

- Version : 1.188.0
- Findings : 43
- Règles : 117
- Targets : 1180

Les deux alertes concernant `LabelDebugService.java` ne sont plus présentes après la correction.

![Semgrep après correction](screenshots/workshop2/05-semgrep-after.png)

**Remarque :** les versions de Semgrep et le nombre de targets diffèrent entre les deux analyses. La différence globale de findings ne peut donc pas être attribuée uniquement à la correction Java. En revanche, la disparition des deux alertes ciblées dans le fichier corrigé a été vérifiée.

### 6.3 Rapports Semgrep

- `reports/workshop2/semgrep/semgrep-before.json`
- `reports/workshop2/semgrep/semgrep-after.json`

## 7. Correction du code Java

Le fichier corrigé est :

`src/main/java/org/owasp/webgoat/container/service/LabelDebugService.java`

Le problème concernait l'utilisation de `@RequestMapping` sans restriction explicite de la méthode HTTP.

La correction consiste à utiliser des annotations spécifiques :

| Avant | Après |
|---|---|
| `@RequestMapping` pour la lecture | `@GetMapping` |
| `@RequestMapping` pour l'envoi | `@PostMapping` |

Cette modification rend les méthodes HTTP attendues plus explicites et répond à l'alerte Semgrep sur les mappings non restreints.

![Correction du code Java](screenshots/workshop2/06-code-correction.png)

## 8. Vérification et tests Maven

Après la correction, la compilation a été vérifiée avec succès.

Commande de tests :

```bash
bash ./mvnw -B -ntp test
```

Résultat final :

| Indicateur | Résultat |
|---|---:|
| Tests exécutés | 427 |
| Échecs | 0 |
| Erreurs | 0 |
| Tests ignorés | 1 |
| Résultat Maven | BUILD SUCCESS |

Durée de la dernière exécution : 1 min 32 s.

![Résultats des tests Maven](screenshots/workshop2/07-tests-maven1.png)

## 9. Comparaison SonarQube et Semgrep

| Critère | SonarQube | Semgrep |
|---|---|---|
| Type d'outil | Plateforme d'analyse de qualité et de sécurité | Outil d'analyse statique basé sur des règles |
| Exécution | Serveur, ici avec Docker | CLI |
| Résultats | Bugs, vulnérabilités, code smells et hotspots | Findings associés aux règles |
| Rapports | Tableau de bord et API | Résultats JSON |
| Règles personnalisées | Profils de qualité | Règles personnalisées |
| Utilisation | Suivi de la qualité et de la sécurité | Détection ciblée de motifs dans le code |

Les deux outils sont complémentaires : SonarQube offre une vue globale de la qualité du projet, tandis que Semgrep facilite la détection de problèmes ciblés à l'aide de règles.

## 10. Conclusion

Ce workshop nous a permis de mettre en pratique l'analyse statique de sécurité dans une démarche DevSecOps.

Nous avons :
- Configuré et utilisé SonarQube avec Docker.
- Réalisé des analyses de sécurité avec Semgrep.
- Exporté les résultats des analyses au format JSON.
- Identifié et corrigé une utilisation non restrictive des mappings Spring.
- Vérifié la compilation et exécuté les tests Maven.

La dernière exécution Maven confirme 427 tests exécutés, sans échec ni erreur. L'utilisation conjointe de SonarQube et Semgrep permet d'améliorer la détection des problèmes de sécurité et la qualité du code.
