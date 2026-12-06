# Workshop 4 — Analyse DAST avec OWASP ZAP

## 1. Objectif

L'objectif de cette partie est de réaliser une analyse dynamique de la sécurité de l'application WebGoat à l'aide d'OWASP ZAP dans un environnement Docker local.

## 2. Préparation de l'environnement

Les outils utilisés sont :

- Java 25.
- Maven 3.9.9.
- Docker Desktop.
- WebGoat.
- OWASP ZAP 2.17.1.

Le projet WebGoat a été compilé avec Maven :

`.\mvnw.cmd clean package -DskipTests`

L'image Docker a ensuite été construite :

`docker build -t webgoat:workshop4 .`

Un réseau Docker nommé `workshop4-net` a été créé pour permettre la communication entre WebGoat et OWASP ZAP.

L'application WebGoat a été démarrée dans le conteneur `webgoat-w4` et rendue accessible localement sur le port 8080.

![Application WebGoat](webgoat-running.png)

## 3. Exécution du Baseline Scan

L'image officielle d'OWASP ZAP a été téléchargée :

`docker pull ghcr.io/zaproxy/zaproxy:stable`

Une analyse Baseline Scan a été exécutée sur l'application :

`http://webgoat-w4:8080/WebGoat/`

Cette analyse utilise des règles passives, sans authentification et sans Active Scan.

![Exécution du scan](zap-scan.png)

## 4. Résultats de l'analyse

Le scan a exploré 28 URLs.

Les résultats affichés dans le terminal sont :

- PASS : 57.
- WARN : 11.
- FAIL : 0.

Le rapport HTML présente 15 types d'alertes répartis selon leur niveau de risque :

| Niveau de risque | Nombre d'alertes |
|------------------|-----------------:|
| High             |                0 |
| Medium           |                3 |
| Low              |                6 |
| Informational    |                6 |
| Total            |               15 |

![Résumé des alertes](zap-summary.png)

La liste des alertes détectées est présentée ci-dessous.

![Liste des alertes](zap-alerts.png)

Les compteurs du terminal correspondent aux résultats des règles du Baseline Scan, tandis que le rapport HTML présente les différents types d'alertes.

## 5. Limites de l'analyse

L'analyse a été réalisée sans authentification et sans scan actif. Les résultats sont donc limités aux ressources accessibles pendant le Baseline Scan.

Un avertissement HTTP 404 a été signalé lors de l'accès à la racine du serveur, sans empêcher la génération des rapports.

## 6. Rapports générés

- [Rapport HTML](zap-before.html)
- [Rapport JSON](zap-before.json)
- [Configuration du scan](zap.yaml)

## 7. Conclusion

L'analyse DAST avec OWASP ZAP a permis d'identifier plusieurs problèmes de sécurité potentiels dans l'application WebGoat en cours d'exécution.

Les résultats obtenus constituent une référence initiale pour les prochaines étapes de correction et de comparaison.
