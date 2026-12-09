# Workshop 5 — Analyse de sécurité d'une image Docker avec Trivy

## 1. Objectif

L'objectif de ce workshop est d'analyser l'image Docker de WebGoat avec Trivy afin d'identifier les vulnérabilités, les secrets potentiellement exposés et les mauvaises configurations.

## 2. Environnement de travail

- Application : OWASP WebGoat
- Système : Windows 11
- Docker Desktop
- Trivy : version 0.77.0
- Branche : workshop5-abdelouahab
- Image analysée : webgoat:workshop5-before
- Image ID : 7358e016e758
- Système de l'image : Ubuntu 24.04

## 3. Préparation de l'image Docker

L'image créée pendant le Workshop 4 a été réutilisée après vérification de l'absence de modifications dans le Dockerfile, le fichier pom.xml et le dossier src.

```bash
git diff origin/workshop4 origin/workshop5 -- Dockerfile pom.xml src/
docker tag webgoat:workshop4 webgoat:workshop5-before
```

## 4. Installation de Trivy

Trivy est exécuté dans un conteneur Docker.

```bash
docker pull aquasec/trivy:latest
docker run --rm aquasec/trivy:latest --version
```

![Version de Trivy](trivy-version.png)

## 5. Analyse des vulnérabilités

Le scan est réalisé en ciblant les vulnérabilités de sévérité HIGH et CRITICAL.

```bash
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock -v trivy-cache:/root/.cache/trivy aquasec/trivy:latest image --image-src docker --scanners vuln --severity HIGH,CRITICAL webgoat:workshop5-before
```

### Résultats

| Sévérité | Nombre |
|----------|-------:|
| CRITICAL |      1 |
| HIGH     |     22 |
| Total    |     23 |

Aucune vulnérabilité HIGH ou CRITICAL n'a été détectée dans les paquets Ubuntu. Les 23 vulnérabilités détectées concernent les dépendances Java de WebGoat.

![Résultats du scan Trivy](trivy-summary.png)

Le rapport complet est disponible au format JSON :

[Rapport Trivy avant correction](trivy-before.json)

## 6. Exemple de vulnérabilité critique

|         Information          |        Valeur         |
|------------------------------|-----------------------|
| Bibliothèque                 | XStream               |
| CVE                          | CVE-2013-7285         |
| Sévérité                     | CRITICAL              |
| Version installée            | 1.4.5                 |
| Versions corrigées indiquées | 1.4.7, 1.4.11         |
| Type                         | Remote Code Execution |

Cette vulnérabilité est liée à la désérialisation non sécurisée de données XML et peut permettre l'exécution de code à distance.

![Vulnérabilité critique XStream](trivy-critical.png)

## 7. Analyse des secrets et des mauvaises configurations

```bash
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock -v trivy-cache:/root/.cache/trivy aquasec/trivy:latest image --image-src docker --scanners secret,misconfig --image-config-scanners misconfig,secret webgoat:workshop5-before
```

Résultats :

- Mauvaises configurations détectées : 0.
- Aucun secret signalé dans les résultats affichés.

L'absence de résultat concernant les secrets ne garantit pas leur absence totale dans l'image.

![Analyse des secrets et des configurations](trivy-secrets-misconfig.png)

## 8. Conclusion

L'analyse avec Trivy a permis d'identifier 23 vulnérabilités de sévérité HIGH et CRITICAL dans les dépendances Java de WebGoat.

Ces résultats constituent une référence avant l'amélioration de l'image Docker. Aucune correction n'a été appliquée pendant cette étape.

---

## 9. Intégration de Trivy dans GitHub Actions — Contribution de Mouad

### 9.1 Objectif

Un workflow GitHub Actions a été créé afin d'automatiser la construction de l'image Docker WebGoat et son analyse de sécurité avec Trivy.

Fichier du workflow :

`.github/workflows/trivy-image-scan.yml`

Le workflow est déclenché lors :
- d'une Pull Request vers `workshop5` ;
- d'un push sur `workshop5` ou `workshop5-mouad` ;
- d'un déclenchement manuel (`workflow_dispatch`).

### 9.2 Étapes du pipeline

Le workflow exécute les opérations suivantes :

1. Récupération du code source.
2. Configuration de Java 25.
3. Compilation et packaging de WebGoat avec Maven.
4. Construction de l'image Docker `webgoat:ci`.
5. Analyse des vulnérabilités HIGH et CRITICAL avec Trivy 0.77.0.
6. Génération d'un rapport JSON.
7. Publication du rapport comme artefact GitHub Actions.
8. Application d'une règle de blocage si des vulnérabilités HIGH ou CRITICAL sont détectées.

Le rapport JSON est publié même si l'étape finale de sécurité échoue.

### 9.3 Résultats du scan CI

Exécution GitHub Actions : `48211810795`

| Élément analysé | Résultat |
|---|---:|
| Ubuntu 24.04 | 0 vulnérabilité |
| Dépendances Java | 23 vulnérabilités |
| CRITICAL | 1 |
| HIGH | 22 |
| MEDIUM | 0 |
| LOW | 0 |
| Total | 23 |

Les vulnérabilités détectées concernent les dépendances Java intégrées dans `webgoat.jar`, notamment XStream 1.4.5 (CVE-2013-7285).

### 9.4 Politique de sécurité

Le workflow utilise deux analyses :

- Une première analyse avec `--exit-code 0` pour générer le rapport JSON sans interrompre le pipeline.
- Une seconde analyse avec `--exit-code 1` pour faire échouer le job lorsqu'une vulnérabilité HIGH ou CRITICAL est détectée.

L'échec de la dernière étape est donc volontaire : il démontre que la politique de sécurité bloque une image contenant des vulnérabilités de sévérité élevée.

Les étapes de compilation Maven, de construction Docker, d'analyse et de publication du rapport ont toutes réussi.

### 9.5 Rapport CI

Le rapport complet généré par GitHub Actions est archivé ici :

[Rapport Trivy — exécution CI 48211810795](trivy-ci-run-48211810795.json)

Il complète le rapport initial `trivy-before.json` fourni lors de l'analyse avant correction.

### 9.6 Conclusion de la contribution

L'intégration de Trivy dans GitHub Actions permet d'automatiser le contrôle de sécurité de l'image WebGoat à chaque événement configuré.

Le pipeline distingue les vulnérabilités de l'OS et celles des dépendances Java, conserve un rapport JSON exploitable et applique une règle de blocage sur les vulnérabilités HIGH et CRITICAL.

Le résultat obtenu confirme le fonctionnement de la chaîne CI/CD et de sa politique de sécurité.

### 9.7 Preuves visuelles de l'intégration CI/CD

Les captures suivantes documentent les différentes étapes de l'exécution GitHub Actions
48211810795.

#### 9.7.1 Compilation de WebGoat avec Maven

La compilation et le packaging de l'application WebGoat ont été réalisés avec succès
dans l'environnement Java 25.

![Build WebGoat avec Maven](screenshots/06-github-actions-success-steps1.png)

#### 9.7.2 Construction de l'image Docker

Après la compilation, l'image Docker WebGoat a été construite avec succès.
Cette étape garantit que l'image analysée correspond à l'application produite par le build CI.

![Construction de l'image Docker](screenshots/06-github-actions-success-steps2.png)

#### 9.7.3 Génération du rapport JSON Trivy

Trivy a analysé l'image construite et généré un rapport au format JSON.
Le rapport permet de conserver les résultats détaillés et de les exploiter ultérieurement.

![Génération du rapport JSON](screenshots/06-github-actions-success-steps3.png)

#### 9.7.4 Publication de l'artefact

Le rapport JSON a été publié comme artefact GitHub Actions.
Cette étape permet de récupérer les résultats de l'analyse indépendamment du statut final
du contrôle de sécurité.

![Publication du rapport Trivy](screenshots/06-github-actions-success-steps4.png)

#### 9.7.5 Blocage déclenché par la politique de sécurité

La dernière étape a détecté des vulnérabilités de sévérité HIGH et CRITICAL.
Conformément à la configuration `--exit-code 1`, Trivy a retourné un code de sortie non nul
et GitHub Actions a marqué cette étape comme échouée.

Cet échec est attendu : il démontre le fonctionnement du contrôle de sécurité.

![Blocage de sécurité Trivy](screenshots/07-trivy-security-gate.png)

---

## 10. Analyse et interprétation des résultats

### 10.1 Répartition des vulnérabilités

L'exécution CI 48211810795 a identifié 23 vulnérabilités dans les dépendances Java
de l'application WebGoat.

| Sévérité | Nombre | Interprétation |
|---|---:|---|
| CRITICAL | 1 | Risque très élevé nécessitant une investigation prioritaire |
| HIGH | 22 | Risque élevé nécessitant une analyse et une correction prioritaires |
| MEDIUM | 0 | Aucune vulnérabilité de cette catégorie dans le résultat CI présenté |
| LOW | 0 | Aucune vulnérabilité de cette catégorie dans le résultat CI présenté |
| UNKNOWN | 0 | Aucun résultat de sévérité inconnue dans le bilan présenté |
| **Total** | **23** | **Vulnérabilités détectées** |

Le scan du système Ubuntu 24.04 n'a rapporté aucune vulnérabilité HIGH ou CRITICAL.
Les résultats concernent les composants Java présents dans `webgoat.jar`.

### 10.2 Étude de la dépendance XStream

L'une des vulnérabilités identifiées concerne la bibliothèque XStream.

| Élément | Information |
|---|---|
| Composant | `com.thoughtworks.xstream:xstream` |
| Version détectée | `1.4.5` |
| CVE critique documentée | `CVE-2013-7285` |
| Sévérité | CRITICAL |
| Versions correctives indiquées par le résultat Trivy | `1.4.7`, `1.4.11` |

Cette vulnérabilité est associée à des risques liés au traitement de données XML
et à la désérialisation. L'exploitation dépend notamment de la configuration de
l'application et des données traitées.

La présence d'une CVE dans un composant ne signifie pas automatiquement que
l'application est exploitable dans toutes les configurations. Elle indique toutefois
la nécessité d'évaluer le risque et de mettre à jour la dépendance vers une version
corrigée compatible avec l'application.

### 10.3 Différence entre vulnérabilités système et dépendances applicatives

Le rapport Trivy distingue plusieurs catégories de composants.

Dans notre exécution :

- Les paquets du système Ubuntu 24.04 ne présentent aucune vulnérabilité HIGH ou CRITICAL
  dans le résultat obtenu.
- Les dépendances Java intégrées à `webgoat.jar` présentent 23 vulnérabilités.
- Le problème principal identifié concerne donc les bibliothèques applicatives
  plutôt que les paquets du système de base.

Cette distinction est importante : une image Docker peut utiliser une image de base
relativement à jour tout en embarquant des bibliothèques applicatives vulnérables.

### 10.4 Interprétation de l'échec du pipeline

Le statut global FAILED ne signifie pas que toutes les étapes techniques ont échoué.

Il faut distinguer deux types de résultats :

- **Réussite technique :** Maven, Docker, génération du rapport et publication de l'artefact.
- **Échec du contrôle de sécurité :** présence de vulnérabilités HIGH ou CRITICAL.

Le pipeline a donc correctement exécuté ses opérations techniques avant de bloquer
l'image selon la politique définie.

Ce comportement correspond à une approche DevSecOps appelée Security Gate :
la sécurité devient une condition de validation du processus d'intégration continue.

---

## 11. Limites et recommandations

### 11.1 Limites de l'analyse

Les résultats Trivy représentent l'état des composants identifiés au moment du scan.
Ils ne constituent pas une garantie absolue d'absence de vulnérabilités.

Certaines limites doivent être prises en compte :

- Les résultats dépendent des bases de vulnérabilités utilisées par Trivy.
- Une vulnérabilité détectée nécessite une analyse du contexte d'exploitation.
- L'absence de secret signalé ne garantit pas l'absence de tout secret dans l'image.
- L'analyse des vulnérabilités ne remplace pas les tests de sécurité dynamiques.
- Un scan doit être renouvelé après chaque mise à jour importante des dépendances
  ou de l'image de base.

### 11.2 Recommandations techniques

Les améliorations suivantes sont recommandées :

1. Mettre à jour les dépendances Java vulnérables, notamment XStream.
2. Vérifier la compatibilité des nouvelles versions avec les fonctionnalités de WebGoat.
3. Reconstruire l'image Docker après les corrections.
4. Exécuter un nouveau scan Trivy pour vérifier les résultats après correction.
5. Maintenir les images de base et les outils de sécurité à jour.
6. Conserver les rapports JSON comme preuves d'audit.
7. Maintenir le blocage automatique des vulnérabilités HIGH et CRITICAL.
8. Ajouter une surveillance régulière des nouvelles CVE.

### 11.3 Perspectives d'amélioration

Le processus pourrait être renforcé par :

- La génération de rapports comparatifs avant et après correction.
- L'intégration de SBOM pour inventorier les composants logiciels.
- La conservation historique des résultats de scan.
- L'ajout de contrôles complémentaires sur les configurations Docker.
- L'automatisation de la mise à jour des dépendances.

---

## 12. Conclusion générale du Workshop 5

Ce workshop a permis de mettre en œuvre une démarche de sécurité des conteneurs
Docker autour de l'application OWASP WebGoat.

L'analyse initiale avec Trivy a identifié 23 vulnérabilités HIGH et CRITICAL dans
les dépendances Java, dont une vulnérabilité de sévérité CRITICAL concernant XStream.

Le travail collectif a porté sur l'analyse initiale de l'image, l'amélioration de
l'environnement Docker et l'automatisation des contrôles de sécurité dans GitHub Actions.

La contribution CI/CD a permis de construire automatiquement l'application avec Maven,
de générer une image Docker, de l'analyser avec Trivy et de publier un rapport JSON
récupérable comme artefact.

Enfin, la mise en place d'une règle de blocage sur les vulnérabilités HIGH et CRITICAL
a démontré qu'un contrôle de sécurité peut empêcher la validation d'une image présentant
des risques identifiés.

Le résultat obtenu illustre un principe fondamental du DevSecOps :
intégrer les contrôles de sécurité directement dans le cycle de développement et
d'intégration continue, plutôt que de les réserver à une vérification finale.
