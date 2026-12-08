# Workshop 4 - Analyse ZAP AFTER

## 1. Résultat du scan

- Outil : OWASP ZAP Baseline Scan
- Cible : http://webgoat-w4:8080/WebGoat/
- Contrôles PASS : 60
- FAIL : 0
- WARN : 1
- Code retour : 2 (avertissements uniquement)

## 2. Comparaison BEFORE / AFTER

| Indicateur | BEFORE | AFTER |
|---|---:|---:|
| Types d'alertes | 15 | 1 |
| Alertes FAIL | À documenter depuis le rapport | 0 |
| Contrôles PASS | À documenter depuis le rapport | 60 |

Le nombre de types d'alertes a diminué de 15 à 1, soit une réduction de 93,3 %.

## 3. Alerte résiduelle

Alerte : Content Security Policy (CSP) Header Not Set.

ZAP a identifié cette alerte sur les URL suivantes :

- /
- /robots.txt
- /sitemap.xml

Ces trois URL renvoient HTTP 404 sur la racine du serveur.

## 4. Vérification manuelle de la CSP

Les vérifications avec curl confirment :

- /WebGoat/ : HTTP 302, CSP présente.
- /WebGoat/login : HTTP 200, CSP présente.
- / : HTTP 404, CSP absente.
- /robots.txt : HTTP 404, CSP absente.
- /sitemap.xml : HTTP 404, CSP absente.

La politique CSP est donc bien appliquée aux pages principales de WebGoat.

L'alerte résiduelle concerne les réponses 404 à la racine du serveur et non les pages principales de l'application.

## 5. Conclusion

Les corrections de sécurité HTTP et des cookies ont considérablement réduit les alertes détectées par ZAP.

Les protections vérifiées comprennent notamment :

- Content-Security-Policy
- X-Frame-Options
- X-Content-Type-Options
- HttpOnly
- SameSite=Strict

Le résultat AFTER est satisfaisant : aucune alerte FAIL, 60 contrôles PASS et une alerte WARN résiduelle explicitement analysée.
