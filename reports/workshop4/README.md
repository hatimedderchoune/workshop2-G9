# Workshop 4 — Sécurisation HTTP et analyse DAST avec OWASP ZAP

**Groupe G9 — WebGoat**

## 1. Objectifs

Ce workshop vise à renforcer la sécurité HTTP de WebGoat et à vérifier les protections mises en place avec OWASP ZAP.

Les objectifs sont :
- Configurer les en-têtes HTTP de sécurité.
- Renforcer la protection des cookies de session.
- Effectuer un scan ZAP Baseline avant et après les corrections.
- Comparer les résultats et analyser les alertes résiduelles.
- Automatiser le scan avec GitHub Actions.

## 2. Répartition du travail

| Membre | Contribution |
|---|---|
| Hatim | Configuration des en-têtes HTTP et protection des cookies |
| Abdelouahab | Scan ZAP BEFORE et collecte des résultats initiaux |
| Mouad | Scan ZAP AFTER, comparaison, analyse des alertes et pipeline GitHub Actions |

## 3. Environnement technique

- WebGoat
- Java 25
- Maven 3.9.9
- Docker Desktop
- OWASP ZAP Baseline
- GitHub Actions
- Ubuntu 24.04 sous WSL2

L'application WebGoat est exécutée dans Docker et accessible localement sur le port 8080.

## 4. Sécurisation HTTP et des cookies

Les protections vérifiées après les modifications comprennent :

| Protection | Résultat |
|---|---|
| Content-Security-Policy | Présente sur les pages WebGoat vérifiées |
| X-Content-Type-Options | `nosniff` |
| X-Frame-Options | `SAMEORIGIN` |
| Cookie de session HttpOnly | Activé |
| Cookie SameSite | `Strict` |

La politique CSP limite notamment les sources de contenu autorisées et interdit les objets intégrés avec `object-src 'none'`.

La configuration SameSite Strict renforce la protection du cookie de session contre certains scénarios de requêtes intersites.

## 5. Analyse ZAP BEFORE

Le premier scan a été réalisé avant les corrections HTTP.

Résultats relevés :
- 57 contrôles PASS
- 11 contrôles WARN
- 0 contrôle FAIL
- 15 types d'alertes identifiés dans le rapport HTML
- 28 URLs explorées

Les alertes concernaient notamment :
- L'absence de Content Security Policy.
- L'absence de protection anti-clickjacking.
- L'absence de l'attribut SameSite sur le cookie.
- Des en-têtes de sécurité manquants.

Les preuves et rapports initiaux sont disponibles dans le dossier [`zap/`](zap/).

Documents principaux :
- [Rapport HTML BEFORE](zap/zap-before.html)
- [Rapport JSON BEFORE](zap/zap-before.json)
- [Configuration ZAP](zap/zap.yaml)
- [README du scan initial](zap/README.md)

## 6. Analyse ZAP AFTER — Mouad

Après les modifications, WebGoat a été reconstruit et démarré dans Docker.

Le scan Baseline a été exécuté sur :

`http://webgoat-w4:8080/WebGoat/`

Résultats :
- 60 contrôles PASS
- 0 contrôle FAIL
- 1 contrôle WARN
- Code retour ZAP : 2 (avertissements uniquement)

### Comparaison BEFORE / AFTER

| Indicateur | BEFORE | AFTER |
|---|---:|---:|
| Types d'alertes | 15 | 1 |
| Contrôles PASS | 57 | 60 |
| Contrôles WARN | 11 | 1 |
| Contrôles FAIL | 0 | 0 |

La réduction des types d'alertes est de :

`(15 - 1) / 15 × 100 = 93,3 %`

Cette valeur compare les types d'alertes identifiés dans les rapports ; elle ne représente pas une réduction de 93,3 % du nombre total d'occurrences.

### Alerte résiduelle : CSP Header Not Set

ZAP a conservé une alerte concernant l'absence de CSP sur trois URL :

- `/`
- `/robots.txt`
- `/sitemap.xml`

Ces URL renvoient une réponse HTTP 404 à la racine du serveur.

Des vérifications manuelles avec `curl` ont confirmé :

| URL | Réponse HTTP | CSP |
|---|---:|---|
| `/WebGoat/` | 302 | Présente |
| `/WebGoat/login` | 200 | Présente |
| `/` | 404 | Absente |
| `/robots.txt` | 404 | Absente |
| `/sitemap.xml` | 404 | Absente |

L'alerte résiduelle est donc documentée : elle concerne les réponses 404 à la racine du serveur, et non les deux pages principales de WebGoat vérifiées.

### Rapports AFTER

- [Rapport HTML AFTER](mouad-zap-after/zap-after.html)
- [Rapport JSON AFTER](mouad-zap-after/zap-after.json)
- [Analyse détaillée](mouad-zap-after/analysis.md)
- [Configuration du scan](mouad-zap-after/zap.yaml)

## 7. Automatisation avec GitHub Actions

Le workflow `.github/workflows/zap-baseline.yml` automatise les étapes suivantes :

1. Récupération du dépôt.
2. Installation de Java 25.
3. Construction de WebGoat avec Maven.
4. Construction de l'image Docker.
5. Démarrage du conteneur WebGoat.
6. Attente de l'état `healthy`.
7. Exécution du scan OWASP ZAP Baseline.
8. Publication des rapports HTML et JSON comme artefacts GitHub Actions.
9. Nettoyage des ressources Docker.

### Déclencheurs

- Push sur `workshop4-mouad`.
- Pull Request vers `workshop4`.
- Déclenchement manuel avec `workflow_dispatch`.

### Gestion du résultat ZAP

Le workflow accepte :
- Code 0 : scan terminé sans avertissement bloquant.
- Code 2 : scan terminé avec avertissements, conservés pour analyse.

Le workflow échoue en cas de code 1 (FAIL) ou de code 3 ou supérieur (erreur).

La construction Maven utilise actuellement `-DskipTests` : cette pipeline se concentre sur le build Docker et l'analyse DAST.

Les rapports CI sont publiés sous l'artefact `workshop4-zap-after`.

## 8. Reproduction locale

Après avoir construit et démarré WebGoat dans le réseau Docker `workshop4-net`, le scan peut être reproduit avec :

```bash
docker run --rm -t --network workshop4-net \
  -v "$PWD/reports/workshop4/mouad-zap-after:/zap/wrk/:rw" \
  ghcr.io/zaproxy/zaproxy:stable \
  zap-baseline.py \
  -t http://webgoat-w4:8080/WebGoat/ \
  --autooff \
  -P 8080 \
  -T 10 \
  -m 1 \
  -z "-silent" \
  -r zap-after.html \
  -J zap-after.json
```

## 9. Conclusion

Les modifications de sécurité HTTP et des cookies ont permis d'améliorer les protections de WebGoat.

La comparaison des analyses ZAP montre une diminution de 15 à 1 types d'alertes. Les pages principales vérifiées disposent des en-têtes de sécurité attendus, et le cookie de session utilise les attributs HttpOnly et SameSite Strict.

L'alerte CSP restante a été examinée et documentée : elle concerne trois réponses HTTP 404 à la racine du serveur.

Le workshop met ainsi en pratique la sécurisation HTTP, l'analyse dynamique DAST et l'intégration d'un contrôle de sécurité dans une pipeline CI.

## 10. Captures d'écran et preuves visuelles

Cette section regroupe les preuves visuelles des protections HTTP, des résultats de l'analyse OWASP ZAP et de l'automatisation CI/CD avec GitHub Actions.

### 10.1. Vérification des protections et résultats ZAP

**Figure 01 — Résumé du scan OWASP ZAP après les corrections.**

![Figure 01 - Résumé ZAP AFTER](screenshots/01-zap-after-summary.png)

**Figure 02 — Alerte CSP résiduelle identifiée par OWASP ZAP.**

![Figure 02 - Alerte CSP](screenshots/02-zap-after-csp-alert.png)

**Figure 03 — Vérification des en-têtes HTTP de sécurité.**

![Figure 03 - En-têtes HTTP](screenshots/03-security-headers.png)

**Figure 04 — Vérification des attributs de sécurité du cookie de session.**

![Figure 04 - Cookie sécurisé](screenshots/04-secure-cookie.png)

### 10.2. Exécution du pipeline GitHub Actions

**Figure 05-1 — Vue d'ensemble de l'exécution réussie du workflow DAST, avec les étapes du job.**

![Figure 05-1 - Vue globale GitHub Actions](screenshots/figure05-1.png)

**Figure 05-2 — Compilation et empaquetage de WebGoat avec Maven, avec le résultat BUILD SUCCESS.**

![Figure 05-2 - Build Maven](screenshots/figure05-2.png)

**Figure 05-3 — Construction de l'image Docker de WebGoat dans le pipeline CI.**

![Figure 05-3 - Build Docker](screenshots/figure05-3.png)

**Figure 05-4 — Exécution de l'analyse dynamique OWASP ZAP Baseline dans GitHub Actions.**

![Figure 05-4 - Scan OWASP ZAP](screenshots/figure05-4.png)

**Figure 05-5 — Publication et archivage du rapport ZAP comme artefact GitHub Actions.**

![Figure 05-5 - Archivage du rapport](screenshots/figure05-5.png)
