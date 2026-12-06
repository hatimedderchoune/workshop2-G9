# Workshop 2 – Analyse SAST avec SonarQube et Semgrep (WebGoat)

**Groupe G9** – Hatim, Abdelouahab, Mouad
**Projet analysé :** [WebGoat](https://github.com/WebGoat/WebGoat), application volontairement vulnérable (OWASP)

## 1. Objectif

Le SAST (Static Application Security Testing) analyse le code source sans l'exécuter, afin de détecter des failles avant le build et le déploiement (principe du *Shift Left*). Dans ce workshop, nous analysons WebGoat avec **SonarQube** (via Docker, intégré à un pipeline GitHub Actions) et **Semgrep**, puis nous comparons les deux outils et corrigeons une partie des vulnérabilités.

## 2. Répartition du travail

| Membre | Mission |
|---|---|
| Hatim | SonarQube avec Docker, pipeline GitHub Actions, comparaison avec Semgrep |
| Abdelouahab | Scan Semgrep avant et après correction, résultats sur GitHub, explication d'une vulnérabilité |
| Mouad | Correction des problèmes détectés, tests Maven |

## 3. Environnement

Java 25 (Temurin), Maven (wrapper `mvnw`), Docker Desktop, SonarQube Community (image `sonarqube:community`), Semgrep, GitHub Actions.

## 4. Mise en place

### 4.1 Dépôt GitHub
Le dépôt `workshop2-G9` contient le code de WebGoat.

![Dépôt](../../../docs/images/workshop2/capture1-depot.png)

### 4.2 Compilation
La commande `./mvnw clean install -DskipTests` a échoué à l'étape `process-exec` (`start-jar`) : ce plugin démarre l'application pour des tests d'intégration, et elle n'a pas démarré à temps. Le code, lui, compilait correctement. Nous utilisons donc `package`, qui compile et construit le jar sans lancer l'application :

```
.\mvnw.cmd clean package -DskipTests
```

Résultat : `BUILD SUCCESS`.

![Build](../../../docs/images/workshop2/capture2-build.png)

### 4.3 SonarQube avec Docker

```
docker run -d --name sonarqube -p 9000:9000 sonarqube:community
```

![Docker](../../../docs/images/workshop2/capture3-docker.png)

Création du projet `webgoat` et d'un token d'analyse (non versionné dans le dépôt).

![Projet SonarQube](../../../docs/images/workshop2/capture4-projet-sonar.png)

## 5. Résultats SonarQube avant correction (serveur local)

Analyse lancée avec :

```
.\mvnw.cmd clean package -DskipTests org.sonarsource.scanner.maven:sonar-maven-plugin:sonar "-Dsonar.projectKey=webgoat" "-Dsonar.host.url=http://localhost:9000" "-Dsonar.token=$env:SONAR_TOKEN"
```

| Mesure | Valeur |
|---|---|
| Bugs | 36 (note E) |
| Vulnérabilités | 8 (note E) |
| Security Hotspots | 77 (0 % revus) |
| Code smells | 604 (dette 6 j 5 h, note A) |
| Duplications | 1,2 % |
| Couverture | 0 % (tests sautés) |
| Quality Gate | Passed |

![Dashboard SonarQube](../../../docs/images/workshop2/capture5-dashboard.png)

**Remarque sur le Quality Gate « Passed » :** malgré 8 vulnérabilités, la gate par défaut (« Sonar way ») ne juge que le *New Code*. Lors d'une première analyse, il n'y a pas de nouveau code à évaluer, donc tout passe. Une gate mal configurée peut ainsi laisser passer un projet très vulnérable, d'où l'intérêt d'une gate personnalisée dans le pipeline.

## 6. Pipeline CI (GitHub Actions)

Le workflow `.github/workflows/sonarqube.yml` se déclenche sur les push vers `main`, sur les pull requests et manuellement. Comme GitHub ne peut pas joindre le `localhost` d'un poste, le pipeline démarre son propre SonarQube dans Docker.

| Étape du workflow | Étape du pipeline SAST du cours |
|---|---|
| Récupération du code, installation de Java | Préparation du code |
| Démarrage de SonarQube, génération d'un token, analyse Maven | Lancement de l'outil SAST |
| Export des résultats en JSON (issues, hotspots, mesures) | Génération des rapports |
| Security Gate | Application des règles de gating |

Les résultats sont publiés comme artifact `sonarqube-results`.

### Security Gate
La gate interroge l'API SonarQube et compte les vulnérabilités de sévérité Blocker ou Critical.

- **Premier essai, seuil 0** (règle du cours : échec dès 1 vulnérabilité critique) : le pipeline échoue avec 36 vulnérabilités critiques/bloquantes. C'est normal sur une application volontairement vulnérable.
- **Version finale, seuil 36** (état actuel de WebGoat) : `GATE PASSED`. Le pipeline échouerait si de nouvelles vulnérabilités critiques étaient introduites. Le seuil peut être abaissé au fil des corrections.

![Pipeline vert](../../../docs/images/workshop2/capture9-ci-vert.png)

### Différence entre SonarQube local et SonarQube en CI
Le serveur de la CI (version `26.12.0.136340`) donne des chiffres différents du serveur local :

| Mesure | Local | CI |
|---|---|---|
| Vulnérabilités | 8 | 93 (dont 36 Blocker/Critical) |
| Hotspots | 77 | 0 |
| Bugs | 36 | 20 |
| Code smells | 604 | 11 |

Les deux serveurs n'utilisent probablement pas la même version (le local affichait un avertissement de version non supportée), donc pas les mêmes règles ni la même classification. Cette explication n'a pas été vérifiée formellement. Pour comparer l'avant et l'après, nous utilisons les chiffres de la CI comme référence unique.

## 7. Résultats Semgrep (Abdelouahab)

> À COMPLÉTER : commande utilisée (`--config ...`), nombre total de findings, tableau fichier / ligne / règle / sévérité, capture d'écran. Résultats JSON dans le dossier `semgrep-results/`.

### Explication d'une vulnérabilité détectée
> À COMPLÉTER : nature de la faille, emplacement dans le code, correction proposée.

## 8. Corrections apportées (Mouad)

> À COMPLÉTER : tableau faille / fichier / correctif, et résultat de `./mvnw clean package -DskipTests` après correction (`BUILD SUCCESS`).

| Faille | Fichier | Correctif |
|---|---|---|
| | | |

## 9. Résultats après correction

> À COMPLÉTER : résultats SonarQube (CI) et Semgrep après correction.

| Mesure | Avant | Après |
|---|---|---|
| Vulnérabilités (CI) | 93 | |
| Vulnérabilités critiques/bloquantes (CI) | 36 | |
| Findings Semgrep | | |

## 10. Comparaison SonarQube vs Semgrep

| Critère | SonarQube | Semgrep |
|---|---|---|
| Installation | Serveur (Docker), plus lourd | Léger (CLI ou Docker) |
| Failles détectées chez nous | À COMPLÉTER | À COMPLÉTER |
| Faux positifs / négatifs | À COMPLÉTER | À COMPLÉTER |
| Qualité de code (code smells, bugs) | Oui | Orienté sécurité |
| Tableau de bord et historique | Oui | Limité en local |
| Règles personnalisées | Possible, moins direct | Très simple à écrire |
| Cas d'usage | Suivi continu qualité + sécurité | Détection rapide de motifs précis, PR |

## 11. Conclusion

> À COMPLÉTER ensemble : limites observées, complémentarité des deux outils, apports du workshop.

