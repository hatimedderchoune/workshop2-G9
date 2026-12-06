# Workshop 3 — Analyse SCA avec Dependabot

## 1. Objectif

L'objectif de cette partie est de configurer Dependabot afin d'automatiser la recherche de mises à jour des dépendances Maven du projet WebGoat.

## 2. Configuration de Dependabot

Le projet contient déjà un fichier `.github/dependabot.yml` permettant de surveiller les dépendances Maven, Docker et GitHub Actions.

Nous avons modifié la fréquence de recherche des mises à jour Maven de `weekly` à `daily`. Les autres configurations restent inchangées.

![Configuration de Dependabot](dependabot-config.png)

## 3. Observation du fonctionnement

Dependabot a automatiquement créé la Pull Request #9 pour proposer la mise à jour de la bibliothèque `org.jruby:jruby`.

![Pull Request automatique](dependabot-pr.png)

- Ancienne version : 10.1.2.0
- Nouvelle version proposée : 10.1.3.0
- Fichier modifié : `pom.xml`

![Modification du fichier pom.xml](dependabot-diff.png)

La vérification Pre-commit a échoué et le build a été ignoré. La mise à jour doit donc être vérifiée avant son intégration.

## 4. Résultats

La Pull Request observée confirme que Dependabot est déjà fonctionnel dans le dépôt.

La nouvelle fréquence de recherche quotidienne reste à activer sur la branche principale `main`.

## 5. Conclusion

Dependabot facilite la maintenance des dépendances en proposant automatiquement des mises à jour. Ces propositions doivent être examinées et testées avant leur intégration dans le projet.
