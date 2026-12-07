# Workshop 3 — OWASP Dependency-Check & vérification de Dependabot

**Groupe G9** — Partie réalisée par **Hatim** (branche `workshop3-hatim`)
**Projet analysé :** WebGoat (Maven, Java 25), application volontairement vulnérable (OWASP)

## 1. Objectif

Le SCA (*Software Composition Analysis*) vérifie les bibliothèques tierces utilisées par un projet. Il les compare aux bases de failles connues (CVE).

Ma partie du workshop comprend deux tâches :

1. Intégrer un scan **OWASP Dependency-Check** dans un pipeline **GitHub Actions**.
2. Vérifier que **Dependabot**, dont la configuration est intégrée à `main`, propose bien des mises à jour des dépendances.

## 2. Mise en place

### 2.1 Branche de travail

Tout mon travail est sur la branche `workshop3-hatim`, créée à partir de `main`. Aucune modification n'a été faite directement sur `main`.

```powershell
git switch main
git pull origin main
git switch -c workshop3-hatim
git push -u origin workshop3-hatim
```

### 2.2 Clé API NVD (secret GitHub)

Dependency-Check télécharge la base **NVD** (*National Vulnerability Database*). Sans clé API, ce téléchargement est très lent.

J'ai obtenu une clé gratuite sur le site de la NVD. Je l'ai enregistrée comme secret du dépôt, sous le nom `NVD_API_KEY` (*Settings → Secrets and variables → Actions*). La clé n'apparaît dans aucun fichier du dépôt, et GitHub la masque dans les logs.

![Secret NVD_API_KEY](01-secret-nvd.png)

### 2.3 Workflow GitHub Actions

Fichier : `.github/workflows/dependency-check.yml`

Le workflow se déclenche à chaque `push` sur `workshop3-hatim` et sur les pull requests vers `main`.

| Étape | Rôle |
|---|---|
| Récupérer le code | `actions/checkout` |
| Installer Java 25 | action du projet `.github/actions/java-setup` |
| Cache de la base NVD | évite de retélécharger la base à chaque run |
| Scan OWASP Dependency-Check | plugin `dependency-check-maven` 12.2.2, rapports HTML, JSON et SARIF |
| Résumé des vulnérabilités | tableau par sévérité affiché dans le *Summary* du run |
| Publier les rapports | artefact `dependency-check-report` téléchargeable |
| Publier le SARIF | résultats envoyés dans l'onglet *Security* de GitHub |
| Security Gate | fait échouer le pipeline si le nombre de CVE critiques dépasse le seuil `MAX_CRITICAL` |

![Workflow déclenché automatiquement](02-actions-run-declenche.png)

## 3. Résultats du scan

| Indicateur | Valeur |
|---|---|
| Dépendances analysées (directes et transitives) | **318** |
| Dépendances vulnérables | **8** |
| CVE trouvées | **136** |

| Sévérité | Nombre |
|---|---|
| CRITICAL | 11 |
| HIGH | 51 |
| MEDIUM | 69 |
| LOW | 5 |

![Rapport HTML de Dependency-Check](04-rapport-html.png)

### Analyse des principales dépendances

- **`xstream-1.4.5`** : 36 CVE, sévérité **CRITICAL\***. L'astérisque signifie que la faille est déjà exploitée par de vrais attaquants. C'est la priorité de correction.
- **`prism-parser-api-0.0.4`** : 37 CVE, CRITICAL. Il s'agit d'un **faux positif**. Le paquet est `org.ruby-lang/prism-parser-api`, mais l'outil l'a identifié comme le langage Ruby lui-même (CPE `ruby-lang:ruby:0.0.4`). Il lui a donc attribué les anciennes failles de Ruby. Ce cas montre qu'il faut toujours vérifier les résultats d'un outil SCA.
- **`jline-2.14.6`** (dans `jruby-stdlib`) : 3 CVE, HIGH.
- **`swagger-ui-bundle.js`** (dans `wiremock-standalone`) : 24 CVE, HIGH, liées à la bibliothèque DOMPurify embarquée.
- **`jquery-2.1.4`** et **`jquery-ui-1.10.4`** : fichiers JavaScript du projet, sévérité MEDIUM.
- **`commons-lang3-3.14.0`** : 1 CVE, MEDIUM.

## 4. Security Gate

### Premier run : seuil à 0

Le premier run a échoué avec le message `GATE FAILED : 11 CVE critiques (> 0)`.

Le scan lui-même a réussi et les rapports ont bien été publiés. C'est le contrôle de sécurité qui a volontairement bloqué le pipeline.

![Run 1 — Security Gate bloquant](03-run1-gate-failed.png)

### Deuxième run : ligne de base à 11

WebGoat est volontairement vulnérable, donc un seuil à 0 rendrait le pipeline toujours rouge. Il ne permettrait plus de repérer l'arrivée d'une nouvelle faille.

Comme pour le Security Gate SonarQube du workshop 2, nous avons fixé une **ligne de base** : `MAX_CRITICAL: "11"`.

- Le pipeline passe tant que le nombre de CVE critiques ne dépasse pas 11.
- Il redevient rouge si une nouvelle faille critique apparaît.
- Les failles restent visibles dans le rapport. Le seuil pourra être baissé au fur et à mesure des corrections.

![Run 2 — pipeline vert](05-run2-success.png)

## 5. Vérification de Dependabot

La configuration `.github/dependabot.yml` est intégrée à `main`. Dependabot ne lit sa configuration que sur la branche par défaut du dépôt.

### Dependabot est actif

L'onglet *Insights → Dependency graph → Dependabot* montre les trois fichiers surveillés :

- `pom.xml` (Maven) ;
- `.github/workflows/build.yml` (GitHub Actions) ;
- `Dockerfile` (Docker).

![Dependabot actif](06-dependabot-graph.png)

### Mises à jour proposées

GitHub a créé automatiquement **16 pull requests** (auteur `dependabot[bot]`). Elles concernent les bibliothèques Maven (étiquette `java`) et les actions GitHub (étiquette `github_actions`).

![Pull requests Dependabot](07-dependabot-prs.png)

### Lien avec Dependency-Check : la PR #22 (xstream)

Dependabot propose de passer `xstream` de **1.4.5** à **1.4.21**. C'est exactement la bibliothèque classée CRITICAL\* par Dependency-Check. La modification porte sur une seule ligne du `pom.xml`.

![PR #22 — mise à jour de xstream](08-dependabot-xstream-diff.png)

Les deux outils se complètent :

> **Dependency-Check détecte** la faille → **Dependabot propose** la version corrigée → **l'équipe vérifie** avant de fusionner.

**Point d'attention :** dans le `pom.xml`, la ligne suivante est commentée `<!-- do not update necessary for lesson -->`. WebGoat garde volontairement xstream 1.4.5 pour sa leçon « Vulnerable Components ». Fusionner cette PR casserait la leçon. Une mise à jour proposée automatiquement doit donc toujours être analysée avant d'être acceptée. Nous n'avons fusionné aucune PR Dependabot.

## 6. Conclusion

- Le scan **OWASP Dependency-Check** est intégré dans GitHub Actions. Il s'exécute automatiquement à chaque push, publie un rapport et applique un Security Gate.
- **Dependabot** est actif sur `main` et propose régulièrement des mises à jour sous forme de pull requests.
- Les deux outils sont complémentaires : l'un **détecte**, l'autre **propose la correction**. La décision finale reste humaine, car il peut y avoir des faux positifs (prism-parser-api) et des contraintes métier (la leçon xstream).

**Améliorations possibles :**

- traiter le faux positif `prism-parser-api` dans un fichier de suppression documenté ;
- mettre à jour les actions GitHub signalées comme obsolètes (Node.js 20, CodeQL v3).
