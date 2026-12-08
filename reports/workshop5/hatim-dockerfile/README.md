# Workshop 5 — Durcissement du Dockerfile et nouveau scan Trivy

**Groupe G9** — Partie réalisée par **Hatim** (branche `workshop5-hatim`)
**Image analysée :** WebGoat, image de base `eclipse-temurin:25-jdk-noble` (Ubuntu 24.04)

## 1. Objectif

Abdelouahab a scanné l'image Docker d'origine avec Trivy (`reports/workshop5/trivy/`). Ma tâche consistait à :

1. améliorer (durcir) le `Dockerfile` ;
2. mettre à jour l'image de base ;
3. refaire le scan pour mesurer ce qui s'est amélioré.

L'intégration de Trivy avec un seuil de blocage dans le pipeline CI/CD est la partie de Mouad.

## 2. Méthode : scans dans GitHub Actions

Docker Desktop a planté sur mon poste pendant le scan (`service containerd failed: signal: bus error`).

![Plantage de Docker Desktop](01-docker-crash.png)

La construction des images et les scans ont donc été placés dans un workflow GitHub Actions : `.github/workflows/trivy-dockerfile-compare.yml`. Cette méthode est aussi plus reproductible.

À chaque push sur `workshop5-hatim`, le workflow :

1. récupère le **Dockerfile d'origine** (branche `workshop5`) pour l'image `before`, et le **Dockerfile durci** de ma branche pour l'image `after` ;
2. compile WebGoat (`mvnw clean package -DskipTests`) ;
3. construit les deux images (`docker build --pull`) ;
4. démarre l'image `after` avec des options durcies (`--cap-drop ALL --security-opt no-new-privileges`) et vérifie que WebGoat répond ;
5. vérifie le durcissement : utilisateur, shell, droits sur l'application et état du HEALTHCHECK ;
6. scanne les deux images (`trivy image`, toutes sévérités) et les deux Dockerfile (`trivy config`) ;
7. affiche un tableau de comparaison dans le *Summary* du run et publie les rapports JSON en artefact.

Ce workflow ne bloque pas selon la sévérité : il sert à mesurer les améliorations.

## 3. Point de référence (avant)

Le premier run a été exécuté avec le Dockerfile d'origine (`before` = `after`).

![Run de référence](02-run1-reference.png)

| Mesure | Valeur |
|---|---|
| Système | Ubuntu 24.04 |
| Taille de l'image | 304 Mo |
| CVE du système (toutes sévérités) | 159 (0 CRITICAL, 0 HIGH, 154 MEDIUM, 5 LOW) |
| CVE des bibliothèques Java | 37 (1 CRITICAL, 22 HIGH, 14 MEDIUM) |
| Problèmes Trivy dans le Dockerfile | 0 |

Les **1 CRITICAL et 22 HIGH** correspondent exactement au scan d'Abdelouahab. Elles se trouvent toutes dans `com.thoughtworks.xstream:xstream 1.4.5`, une dépendance de WebGoat incluse dans `webgoat.jar`.

## 4. Analyse du Dockerfile d'origine

Trivy ne signale aucun problème dans le Dockerfile : il respecte déjà les contrôles de base (utilisateur non-root, pas de tag `latest`, présence d'un `HEALTHCHECK`). Une revue manuelle a toutefois mis en évidence les points suivants :

| # | Constat | Risque |
|---|---|---|
| 1 | Aucune mise à jour de sécurité des paquets Ubuntu n'est appliquée à la construction | des correctifs publiés depuis la création de l'image de base sont absents |
| 2 | `webgoat.jar` est copié dans `/home/webgoat` avec `--chown=webgoat` | l'utilisateur qui exécute l'application peut modifier ou remplacer son propre code |
| 3 | L'utilisateur `webgoat` a un shell de connexion (`/bin/bash`) | un compte de service n'a pas besoin de shell de connexion |
| 4 | Le `HEALTHCHECK` utilise `curl` | `curl` est absent de l'image (voir section 6) |
| 5 | Trois options `--add-opens` sont écrites deux fois dans l'`ENTRYPOINT` | doublons inutiles |

Le passage à une image de base Alpine a été envisagé pour réduire le nombre de paquets. J'ai choisi de rester sur Ubuntu, une base connue et stable avec WebGoat, et de la durcir.

## 5. Corrections apportées au Dockerfile

```dockerfile
RUN \
  apt-get update && \
  DEBIAN_FRONTEND=noninteractive apt-get upgrade -y && \
  rm -rf /var/lib/apt/lists/* && \
  useradd --system --create-home --home-dir /home/webgoat --shell /usr/sbin/nologin webgoat && \
  chgrp -R 0 /home/webgoat && \
  chmod -R g=u /home/webgoat

COPY target/webgoat-*.jar /opt/webgoat/webgoat.jar

USER webgoat
...
   "-jar", "/opt/webgoat/webgoat.jar", "--server.address=0.0.0.0" ]

HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /WebGoat/actuator/health HTTP/1.0\\r\\n\\r\\n' >&3 && grep -q UP <&3"]
```

| # | Correction | Effet |
|---|---|---|
| 1 | `apt-get upgrade -y`, puis suppression des listes `apt` | applique les correctifs de sécurité Ubuntu disponibles |
| 2 | `webgoat.jar` copié dans `/opt/webgoat`, avant `USER webgoat` (propriétaire `root`) | l'application est en lecture seule pour l'utilisateur qui l'exécute |
| 3 | `useradd --system ... --shell /usr/sbin/nologin` | compte de service sans shell de connexion |
| 4 | Nouveau `HEALTHCHECK` sans `curl`, avec `--start-period=60s` | contrôle de santé fonctionnel, sans paquet ajouté |
| 5 | Suppression des `--add-opens` en double | `ENTRYPOINT` plus lisible |

![Run après durcissement](03-run2-success.png)

## 6. Découverte : le HEALTHCHECK d'origine ne fonctionnait pas

En vérifiant l'état du conteneur, Docker indiquait `unhealthy` avec le message :

```
/bin/sh: 1: curl: not found
```

![HEALTHCHECK en échec : curl absent](06-healthcheck-curl-not-found.png)

`curl` n'est pas présent dans l'image de base. Le HEALTHCHECK d'origine ne pouvait donc jamais réussir : le conteneur était toujours déclaré « unhealthy », alors que l'application fonctionnait. Un orchestrateur, Kubernetes ou Docker Swarm par exemple, pourrait redémarrer un tel conteneur en boucle.

Plutôt que d'installer `curl`, ce qui ajouterait des paquets et donc potentiellement de nouvelles CVE, le contrôle utilise uniquement `bash` et `grep`, déjà présents dans l'image. `bash` ouvre une connexion vers `/actuator/health` grâce à `/dev/tcp`, puis `grep` vérifie que la réponse contient `UP`.

## 7. Vérification du durcissement

Résultat de l'étape « Vérifier le durcissement de l'image after » :

```
uid=999(webgoat) gid=999(webgoat) groups=999(webgoat)
webgoat:x:999:999::/home/webgoat:/usr/sbin/nologin
-rw-r--r-- 1 root root 176056166 ... webgoat.jar
sh: 1: cannot create /opt/webgoat/webgoat.jar: Permission denied
OK : modification refusée
état : healthy
Dernier contrôle du HEALTHCHECK : ... 'ExitCode': 0
```

![Durcissement vérifié et HEALTHCHECK healthy](07-durcissement-healthy.png)

- le conteneur tourne avec un utilisateur système non-root ;
- cet utilisateur n'a pas de shell de connexion ;
- l'application appartient à `root` et toute tentative de modification est refusée ;
- le conteneur est déclaré `healthy`.

L'application fonctionne également avec `--cap-drop ALL` et `--security-opt no-new-privileges`.

## 8. Résultats du nouveau scan : avant / après

![Comparaison avant / après](04-comparaison-avant-apres.png)

| Mesure | Avant | Après | Évolution |
|---|---|---|---|
| CVE système MEDIUM | 154 | 136 | −18 |
| CVE système LOW | 5 | 5 | = |
| **CVE système (total)** | **159** | **141** | **−18 (−11 %)** |
| CVE bibliothèques (1 CRITICAL, 22 HIGH, 14 MEDIUM) | 37 | 37 | = |
| Problèmes Trivy dans le Dockerfile | 0 | 0 | = |
| Taille de l'image | 304 Mo | 321 Mo | +17 Mo |
| HEALTHCHECK | unhealthy (`curl: not found`) | **healthy** | corrigé |

### Correctifs disponibles

![Correctifs disponibles](05-correctifs-disponibles.png)

| Partie | Image | Avec correctif disponible | Sans correctif disponible |
|---|---|---|---|
| Système | avant | 18 | 141 |
| Système | après | **0** | 141 |
| Bibliothèques | avant | 37 | 0 |
| Bibliothèques | après | 37 | 0 |

## 9. Interprétation

1. **La mise à jour des paquets a corrigé toutes les CVE système corrigeables** (18 → 0). Les 141 CVE restantes n'ont pas encore de correctif publié par Ubuntu. Il faut donc **reconstruire l'image régulièrement** pour intégrer les correctifs dès leur publication.
2. **Les vulnérabilités HIGH et CRITICAL ne changent pas.** Elles se trouvent dans une dépendance de l'application (`xstream 1.4.5`), pas dans l'image de base. Elles ont toutes un correctif (`xstream 1.4.21`, proposé par Dependabot dans la PR #22), mais cette correction se fait dans le `pom.xml`. WebGoat conserve volontairement cette version pour sa leçon « Vulnerable Components ». **Durcir l'image ne remplace pas la mise à jour des dépendances de l'application.**
3. **L'image grossit de 17 Mo.** Les paquets mis à jour sont écrits dans une nouvelle couche, tandis que les anciennes versions restent dans la couche de l'image de base. C'est un compromis entre sécurité et taille.
4. **Les outils ne remplacent pas la revue manuelle.** Trivy ne signalait aucun problème dans le Dockerfile, alors que la revue manuelle et les tests ont révélé des faiblesses, dont un HEALTHCHECK non fonctionnel.

## 10. Recommandations

- Reconstruire l'image régulièrement, par exemple chaque semaine, avec `docker build --pull`.
- Fixer l'image de base par son *digest* (`eclipse-temurin:25-jdk-noble@sha256:...`) pour des constructions reproductibles. Dependabot, déjà configuré pour l'écosystème Docker, peut ensuite proposer les mises à jour.
- Lancer le conteneur avec `--cap-drop ALL` et `--security-opt no-new-privileges`.
- Corriger les dépendances vulnérables dans le code (`pom.xml`) en dehors du contexte pédagogique de WebGoat.
- Bloquer le pipeline sur les vulnérabilités HIGH et CRITICAL (partie de Mouad).

## 11. Fichiers modifiés

| Fichier | Modification |
|---|---|
| `Dockerfile` | durcissement (sections 5 et 6) |
| `.github/workflows/trivy-dockerfile-compare.yml` | construction, vérification et comparaison Trivy avant / après |
| `reports/workshop5/hatim-dockerfile/` | ce rapport et les captures |
