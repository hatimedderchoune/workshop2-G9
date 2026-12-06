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
