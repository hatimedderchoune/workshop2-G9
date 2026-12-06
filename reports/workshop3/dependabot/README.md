# Workshop 3 — Analyse SCA avec Dependabot

## 1. Objectif

L'objectif de cette partie est de configurer Dependabot afin d'automatiser la recherche de mises à jour des dépendances Maven du projet WebGoat.

## 2. Configuration initiale de Dependabot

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

## 4. Activation sur la branche principale

La configuration a été intégrée dans la branche `workshop3` via la Pull Request #12, puis dans la branche `main` via la Pull Request #13.

Cette intégration permet à Dependabot d'utiliser la nouvelle fréquence de recherche des mises à jour Maven.

## 5. Problème rencontré

Lors de la vérification du fonctionnement de Dependabot, le message suivant est apparu :

`Dependabot cannot open any more pull requests`

![Erreur de limite](dependabot-limit-error.png)

Dependabot avait atteint la limite par défaut de cinq Pull Requests ouvertes pour les mises à jour de versions Maven.

## 6. Solution apportée

Nous avons augmenté la limite de cinq à dix Pull Requests en ajoutant le paramètre `open-pull-requests-limit: 10` dans la configuration Maven.

![Configuration finale](dependabot-final-config.png)

Cette modification a été intégrée dans la branche `main` via la Pull Request #16.

## 7. Résultats après modification

Après l'augmentation de la limite, Dependabot a automatiquement créé cinq nouvelles Pull Requests :

- PR #18 : Bootstrap Icons.
- PR #19 : Spotless Maven Plugin.
- PR #20 : Spring Boot.
- PR #21 : Maven Enforcer Plugin.
- PR #22 : XStream.

![Nouvelles Pull Requests](dependabot-new-prs.png)

La création de ces cinq Pull Requests supplémentaires confirme le fonctionnement de la nouvelle configuration.

Le message de limite est réapparu après avoir atteint le nouveau seuil de dix Pull Requests. Les mises à jour proposées doivent être examinées et testées avant leur intégration.

La configuration finale a également été récupérée dans la branche personnelle pour synchronisation avec la branche `workshop3`.

## 8. Conclusion

Dependabot facilite la maintenance des dépendances en proposant automatiquement des mises à jour.

Nous avons configuré une recherche quotidienne des mises à jour Maven, augmenté la limite des Pull Requests et vérifié le fonctionnement de cette configuration à travers la création de cinq nouvelles propositions de mise à jour.
