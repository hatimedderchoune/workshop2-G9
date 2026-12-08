# Workshop 4 — Protection des cookies et headers de sécurité

**Groupe G9** — Partie réalisée par **Hatim** (branche `workshop4-hatim`)
**Application testée :** WebGoat (Spring Boot, Java 25)

## 1. Objectif

Ma tâche dans ce workshop est de vérifier ce qui manque au niveau de la **protection des cookies** et des **headers de sécurité HTTP**, puis de **corriger l'application** et de **tester les corrections directement dans l'application**.

Mon travail s'appuie sur le scan passif ZAP « before » réalisé par Abdelouahab (`reports/workshop4/zap/`). Le scan ZAP « after » sera réalisé par Mouad sur ma version corrigée.

## 2. Constat : ce qui manquait

### 2.1 D'après le rapport ZAP « before »

| Alerte ZAP | Élément concerné | Risque |
|---|---|---|
| Missing Anti-clickjacking Header | `X-Frame-Options` | Medium |
| Content Security Policy (CSP) Header Not Set | `Content-Security-Policy` | Medium |
| X-Content-Type-Options Header Missing | `X-Content-Type-Options` | Low |
| Permissions Policy Header Not Set | `Permissions-Policy` | Low |
| Cross-Origin-Opener-Policy Header Missing | `Cross-Origin-Opener-Policy` | Low |
| Cross-Origin-Embedder-Policy Header Missing | `Cross-Origin-Embedder-Policy` | Low |
| Cross-Origin-Resource-Policy Header Missing | `Cross-Origin-Resource-Policy` | Low |
| Cookie without SameSite Attribute | cookie `JSESSIONID` | Low |

### 2.2 Cause dans le code

Dans `src/main/java/org/owasp/webgoat/container/WebSecurityConfig.java`, la ligne suivante désactivait **tous** les headers de sécurité de Spring Security :

```java
.headers(headers -> headers.disable())
```

Côté cookie, aucun réglage n'était défini dans `application-webgoat.properties`.

### 2.3 Vérification directe dans l'application (avant correction)

WebGoat a été lancé localement (`java -jar`, port 8085), puis observé avec `curl` et les outils développeur du navigateur.

![Application WebGoat lancée](01-webgoat-login.png)

Headers de la réponse (`curl.exe -s -D - -o NUL http://localhost:8085/WebGoat/`) :

```
HTTP/1.1 302
Set-Cookie: JSESSIONID=...; Path=/WebGoat; HttpOnly
Location: http://localhost:8085/WebGoat/login
Content-Length: 0
```

Aucun header de sécurité n'est présent.

![Cookie JSESSIONID avant correction](02-cookie-avant.png)

| Attribut du cookie `JSESSIONID` | Avant |
|---|---|
| HttpOnly | ✓ (valeur par défaut de Tomcat) |
| Secure | absent |
| SameSite | absent |

**Remarque :** ZAP ne signale pas l'absence de `Secure`, car il ne contrôle cet attribut que sur un site en HTTPS. C'est la vérification manuelle qui l'a mis en évidence.

## 3. Corrections

### 3.1 Headers de sécurité (`WebSecurityConfig.java`)

La ligne `headers.disable()` a été remplacée par une configuration explicite :

```java
.headers(
    headers ->
        headers
            .cacheControl(cache -> cache.disable())
            .frameOptions(frame -> frame.sameOrigin())
            .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
            .addHeaderWriter(header("Permissions-Policy", PERMISSIONS_POLICY))
            .addHeaderWriter(header("Cross-Origin-Opener-Policy", "same-origin"))
            .addHeaderWriter(header("Cross-Origin-Embedder-Policy", "require-corp"))
            .addHeaderWriter(header("Cross-Origin-Resource-Policy", "same-origin")))
```

| Header | Valeur | Protection |
|---|---|---|
| `X-Content-Type-Options` | `nosniff` (défaut de Spring) | empêche le navigateur de deviner le type d'un fichier |
| `X-Frame-Options` | `SAMEORIGIN` | clickjacking : seul WebGoat peut s'afficher dans un cadre |
| `Content-Security-Policy` | `default-src 'self'; …` | limite les sources de scripts, styles et images (XSS) |
| `Permissions-Policy` | `camera=(), microphone=(), geolocation=(), payment=()` | bloque l'accès aux fonctions sensibles du navigateur |
| `Cross-Origin-Opener-Policy` | `same-origin` | isole la fenêtre des autres sites |
| `Cross-Origin-Embedder-Policy` | `require-corp` | n'autorise que les ressources externes qui l'acceptent |
| `Cross-Origin-Resource-Policy` | `same-origin` | empêche d'autres sites de charger nos ressources |

`cacheControl` est désactivé volontairement, pour ne pas modifier le comportement du cache de l'application, qui ne fait pas partie de cette tâche.

### 3.2 Cookie de session (`application-webgoat.properties`)

```properties
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=strict
server.servlet.session.cookie.secure=${server.ssl.enabled}
```

- **HttpOnly** : déjà actif par défaut, il est maintenant défini explicitement.
- **SameSite=Strict** : le cookie n'est jamais envoyé lors d'une requête venant d'un autre site (protection contre le CSRF).
- **Secure** : lié au réglage HTTPS de WebGoat (`WEBGOAT_SSLENABLED`). En HTTP local, `Secure=true` empêcherait le navigateur de renvoyer le cookie et bloquerait la connexion. L'attribut s'active donc automatiquement dès que l'application est servie en HTTPS.

### 3.3 Compilation

```powershell
.\mvnw.cmd clean package -DskipTests
```

Résultat : `BUILD SUCCESS`. Le projet compile sans erreur avec les corrections.

![Compilation réussie](03-build-success.png)

## 4. Tests des corrections dans l'application

### 4.1 Headers après correction

```
HTTP/1.1 302
Set-Cookie: JSESSIONID=...; Path=/WebGoat; HttpOnly; SameSite=Strict
X-Content-Type-Options: nosniff
X-XSS-Protection: 0
X-Frame-Options: SAMEORIGIN
Content-Security-Policy: default-src 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval'; style-src 'self' 'unsafe-inline' https://code.jquery.com; img-src 'self' data:; font-src 'self' data:; object-src 'none'; base-uri 'self'; frame-ancestors 'self'
Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=()
Cross-Origin-Opener-Policy: same-origin
Cross-Origin-Embedder-Policy: require-corp
Cross-Origin-Resource-Policy: same-origin
```

`X-XSS-Protection: 0` est ajouté par Spring. C'est la valeur recommandée aujourd'hui : l'ancien filtre XSS des navigateurs est désactivé, et c'est la CSP qui le remplace.

### 4.2 Cookie après correction

![Cookie JSESSIONID après correction](04-cookie-apres.png)

| Attribut du cookie `JSESSIONID` | Avant | Après |
|---|---|---|
| HttpOnly | ✓ | ✓ |
| Secure | absent | actif automatiquement en HTTPS |
| SameSite | absent | **Strict** |

### 4.3 L'application fonctionne toujours

Un compte de test a été créé, puis plusieurs leçons ont été ouvertes. L'application fonctionne normalement.

![Leçon ouverte après correction](05-webgoat-lecon.png)

La console du navigateur ne contient aucun message *« Refused to … Content Security Policy »*. Les seuls « Problèmes » affichés concernent le HTML existant de WebGoat (attributs `label` et `autocomplete`), sans lien avec les corrections.

![Problèmes du navigateur](06-console-problemes.png)

## 5. Synthèse avant / après

| Élément | Avant | Après |
|---|---|---|
| `X-Frame-Options` | ❌ | ✅ `SAMEORIGIN` |
| `Content-Security-Policy` | ❌ | ✅ |
| `X-Content-Type-Options` | ❌ | ✅ `nosniff` |
| `Permissions-Policy` | ❌ | ✅ |
| `Cross-Origin-Opener-Policy` | ❌ | ✅ `same-origin` |
| `Cross-Origin-Embedder-Policy` | ❌ | ✅ `require-corp` |
| `Cross-Origin-Resource-Policy` | ❌ | ✅ `same-origin` |
| Cookie `HttpOnly` | ✅ | ✅ |
| Cookie `SameSite` | ❌ | ✅ `Strict` |
| Cookie `Secure` | ❌ | ✅ en HTTPS |

## 6. Limites et risques restants

- **CSP avec `'unsafe-inline'` et `'unsafe-eval'`** : l'interface de WebGoat contient du JavaScript et du CSS écrits directement dans les pages. Une CSP stricte casserait l'application. La politique limite quand même l'origine des ressources (`'self'`), interdit les plugins (`object-src 'none'`) et le framing externe (`frame-ancestors 'self'`). Une CSP stricte, avec des *nonces*, demanderait de réécrire ces scripts.
- **Secure** : il n'est actif qu'en HTTPS. En production, l'application doit être servie en HTTPS.
- **`Cross-Origin-Embedder-Policy: require-corp`** : il peut bloquer des ressources externes qui ne l'autorisent pas, par exemple une feuille de style chargée depuis un CDN dans certaines leçons. À surveiller lors des tests complets.
- **Absence de jetons anti-CSRF** (alerte ZAP Medium) : hors de cette tâche. WebGoat désactive volontairement la protection CSRF pour ses leçons. `SameSite=Strict` réduit déjà fortement ce risque.

## 7. Méthode et environnement

- Java 25, Maven Wrapper (`mvnw.cmd`).
- Application lancée avec `java -jar target\webgoat-2026.6-SNAPSHOT.jar`, sur le port 8085 (`WEBGOAT_PORT=8085`), car le port 8080 était déjà utilisé sur le poste et Docker Desktop ne répondait pas.
- Vérifications avec `curl.exe` et les outils développeur du navigateur (onglets *Application* et *Problèmes*).

## 8. Conclusion

Les headers de sécurité manquants signalés par ZAP sont maintenant envoyés par l'application, et le cookie de session est protégé par `HttpOnly` et `SameSite=Strict`, ainsi que par `Secure` en HTTPS. Les corrections ont été testées directement dans l'application, sans casser son fonctionnement.

La prochaine étape de l'équipe est le scan ZAP « after » (Mouad), qui permettra de confirmer la disparition des alertes correspondantes.
