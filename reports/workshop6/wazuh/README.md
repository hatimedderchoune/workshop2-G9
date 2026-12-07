# Workshop 6 — Déploiement de Wazuh avec Docker

## 1. Objectif

Déployer Wazuh dans un environnement local avec Docker Compose et vérifier
le fonctionnement de ses trois composants principaux.

## 2. Environnement de travail

- Windows 11
- Docker Desktop
- Docker Compose
- WSL 2
- Wazuh 4.14.11
- 12 processeurs logiques
- 10 Go de mémoire maximale configurée pour WSL

La valeur du paramètre Linux `vm.max_map_count` a été vérifiée (262144).

![Configuration de l'environnement](wazuh-environment.png)

## 3. Téléchargement de Wazuh

Le dépôt officiel de Wazuh a été cloné avec la commande suivante :

```powershell
git clone --depth 1 -b v4.14.11 https://github.com/wazuh/wazuh-docker.git wazuh-docker-w6
cd wazuh-docker-w6/single-node
```

Nous avons choisi une architecture Single-node.

## 4. Génération des certificats

```powershell
docker compose -f generate-indexer-certs.yml run --rm generator
```

Cette étape permet de générer les certificats nécessaires à la sécurisation
des communications entre les composants de Wazuh.

Les fichiers générés ont été vérifiés malgré un avertissement du script
concernant la commande `find`.

![Génération des certificats](wazuh-certificates.png)

## 5. Déploiement avec Docker Compose

Les ports publiés ont été limités à l'adresse locale `127.0.0.1`
afin de limiter l'exposition des services sur le réseau.

```powershell
docker compose config --quiet
docker compose up -d
docker compose ps
docker stats --no-stream
```

Les trois composants ont été démarrés avec succès :

- Wazuh Manager : analyse des événements de sécurité.
- Wazuh Indexer : stockage et indexation des alertes.
- Wazuh Dashboard : visualisation des résultats.

![Déploiement des containers](wazuh-containers.png)

## 6. Vérification du Dashboard

Le Dashboard est accessible à l'adresse suivante :

https://localhost

Les résultats observés lors de la première connexion sont :

| Niveau de sévérité | Nombre d'alertes |
|--------------------|------------------|
| Critical           | 0                |
| High               | 0                |
| Medium             | 46               |
| Low                | 140              |
| Total              | 186              |

![Wazuh Dashboard](wazuh-dashboard.png)

Aucun agent externe n'a encore été enregistré.
L'analyse détaillée des alertes ne fait pas partie de cette étape.

## 7. Arrêt de l'environnement

```powershell
docker compose stop
```

Cette commande permet d'arrêter les containers tout en conservant
les données et les configurations.

## 8. Conclusion

Le déploiement de Wazuh avec Docker Compose a été réalisé avec succès.
Les trois composants sont opérationnels et le Dashboard est accessible.

L'environnement est prêt pour la configuration des agents et
l'analyse des événements de sécurité.
