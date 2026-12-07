# Workshop 3 — OWASP Dependency-Check

## 1. Objectif

Analyser les dépendances de WebGoat, examiner les vulnérabilités détectées et appliquer les corrections ou justifications nécessaires.

## 2. Modifications réalisées

| Dépendance | Ancienne version | Nouvelle version | Action |
|---|---|---|---|
| XStream | 1.4.5 | 1.4.21 | Mise à jour |
| JRuby | 10.1.2.0 | 10.1.3.1 | Mise à jour |
| WireMock Standalone | 3.13.2 | 3.13.2 | Scope test |

## 3. Compatibilité XStream

La mise à jour de XStream a introduit une restriction sur les types désérialisés. Une autorisation explicite limitée à ContactImpl a été ajoutée dans la leçon et son test.

## 4. Rapport

Le rapport HTML complet est disponible dans dependency-check-report.html.

## 5. Faux positifs et suppressions ciblées

Des suppressions précises ont été documentées dans config/dependency-check/project-suppression.xml :
- JLine 2.14.6 : CVE-2026-56740 et CVE-2026-56741.
- JRuby-OpenSSL 0.19.4 : CVE-2016-2108, CVE-2016-2109 et CVE-2010-4252.
- Prism Parser API et Prism Parser WASM 0.0.6 : détection erronée comme interpréteur Ruby.
Ces suppressions sont limitées aux packages et CVE identifiés. Elles ne corrigent pas des vulnérabilités réelles.

## 6. Risque jQuery conservé

Le scan signale jquery-2.1.4.min.js avec les identifiants jquery issue 11974 et jquery issue 162.
Cette ancienne version est volontairement utilisée par la leçon Vulnerable Components de WebGoat. Elle est conservée pour préserver le fonctionnement pédagogique de cet exercice. Le risque est documenté et les alertes ne sont pas supprimées.

## 7. Résultats des tests

- Tests exécutés : 427.
- Échecs : 0.
- Erreurs : 0.
- Tests ignorés : 1.
- Résultat : BUILD SUCCESS.

## 8. Résultat Dependency-Check

- Analyse terminée et rapport HTML généré.
- Résultat Maven : BUILD SUCCESS.
- Le signalement jQuery 2.1.4 reste présent.
- Avertissements : runtime .NET absent et fichiers npm lock absents.

Le résultat BUILD SUCCESS ne signifie pas que toutes les vulnérabilités ont disparu.

## 9. Captures d'écran et preuves

Les captures suivantes document les résultats de l'analyse, les mises à jour réalisées, les tests et les suppressions ciblées.

### 9.1. Résumé général Dependency-Check

![Résumé Dependency-Check](screenshots/01-dependency-check-summary.png)

### 9.2. Alerte jQuery 2.1.4 conservée volontairement

![Alerte jQuery](screenshots/02-jquery-intentional-risk.png)

### 9.3. Résultats des tests Maven

![Tests Maven](screenshots/03-tests-maven-success.png)

### 9.4. Mise à jour des dépendances

**XStream : version 1.4.21**

![Mise à jour XStream](screenshots/04-digdig-1.png)

**JRuby : version 10.1.3.1**

![Mise à jour JRuby](screenshots/04-digdig-2.png)

### 9.5. Suppressions ciblées des faux positifs

**JLine 2.14.6**

![Suppression JLine](screenshots/05-suppression-jline.png)

**JRuby-OpenSSL 0.19.4**

![Suppression JRuby OpenSSL](screenshots/06-suppression-jruby-openssl.png)

**Prism Parser API 0.0.6**

![Suppression Prism API](screenshots/07-suppression-prism-api.png)

**Prism Parser WASM 0.0.6**

![Suppression Prism WASM](screenshots/08-suppression-prism-wasm.png)
