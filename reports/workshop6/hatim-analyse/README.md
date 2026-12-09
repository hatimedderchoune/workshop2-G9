# Workshop 6 — Wazuh : agent, détection d'intrusions et analyse

**Groupe G9** — Partie réalisée par **Hatim** (branche `workshop6-hatim`)

## 1. Objectif et répartition

| Membre | Tâche |
|---|---|
| Abdelouahab | Déployer Wazuh avec Docker (`reports/workshop6/wazuh/`) |
| Mouad | Connecter un agent et vérifier les événements et les vulnérabilités |
| **Hatim** | Analyser les résultats du groupe : **2 alertes** et **1 faille** |

Mouad n'ayant pas pu réaliser sa partie, j'ai aussi pris en charge la **connexion d'un agent** et la **génération d'événements de sécurité**, afin d'avoir des résultats à analyser.

## 2. Point de départ : le Wazuh d'Abdelouahab

Le déploiement d'Abdelouahab ne comportait **aucun agent**. Ses 186 alertes viennent du Manager lui-même (agent `000`) :

- 185 alertes **SCA** (*Security Configuration Assessment*) : contrôle de la configuration du conteneur Manager selon le CIS Benchmark *Amazon Linux 2023* ;
- 1 alerte « Wazuh server started ».

![Alertes SCA du Manager (déploiement d'Abdelouahab)](04-alertes-sca-manager.png)

Ces alertes ne contiennent ni attaque ni CVE. Pour observer des intrusions, il fallait une machine surveillée par un agent, puis attaquée.

## 3. Méthode : un laboratoire Wazuh dans GitHub Actions

Docker Desktop n'est pas stable sur mon poste : il a planté au Workshop 5, et Wazuh demande 6 à 8 Go de RAM. Le laboratoire a donc été automatisé dans un workflow GitHub Actions : `.github/workflows/wazuh-agent-lab.yml`. La machine fournie par GitHub dispose de 16 Go de RAM.

Le workflow :

1. déploie Wazuh *single-node* en **v4.14.11**, la même version que le déploiement d'Abdelouahab ;
2. crée une **machine surveillée** : un conteneur Ubuntu 24.04 avec un serveur SSH, sudo et un utilisateur de test `stagiaire` ;
3. installe et **connecte l'agent Wazuh** `agent-ubuntu` (règle 501 « New wazuh agent connected ») ;
4. **attaque 1** : 12 tentatives de connexion SSH avec des utilisateurs inexistants (`pirate1` à `pirate12`) ;
5. **attaque 2** : 3 tentatives de `sudo` avec un mauvais mot de passe, puis une réussie ;
6. récupère les alertes et les vulnérabilités, puis publie un résumé et les fichiers.

![Run du laboratoire Wazuh](01-run-wazuh-success.png)

**Résultat :** 502 alertes, dont 316 pour l'agent `agent-ubuntu`.

![Alertes de l'agent (1/2)](02-alertes-agent-1.png)
![Alertes de l'agent (2/2)](03-alertes-agent-2.png)

| Règle | Niveau | Description | Nombre | MITRE ATT&CK |
|---|---|---|---|---|
| **5712** | **10** | sshd: brute force trying to get access to the system. Non existent user. | 1 | T1110 Brute Force |
| 5710 | 5 | sshd: Attempt to login using a non-existent user | 11 | T1110.001, T1021.004 |
| **5401** | 5 | Failed attempt to run sudo. | 3 | T1548.003 Sudo and Sudo Caching |
| 5403 | 4 | First time user executed sudo. | 1 | T1548.003 |
| 5503 | 5 | PAM: User login failed. | 3 | T1110.001 |
| 5301 | 5 | User missed the password to change UID (user id). | 4 | — |
| 19004 | 7 | SCA summary: CIS Ubuntu Linux 24.04 LTS Benchmark: Score less than 50% (48) | 1 | — |
| 19007 | 7 | Contrôles CIS échoués | 106 | — |

## 4. Alerte n°1 — Force brute SSH (règle 5712, niveau 10)

```json
"rule": { "id": "5712", "level": 10, "frequency": 8,
          "description": "sshd: brute force trying to get access to the system. Non existent user.",
          "mitre": { "id": ["T1110"], "tactic": ["Credential Access"], "technique": ["Brute Force"] },
          "groups": ["syslog", "sshd", "authentication_failures"] },
"agent": { "id": "001", "name": "agent-ubuntu" },
"data":  { "srcip": "172.18.0.1", "srcuser": "pirate8" },
"location": "/var/log/auth.log",
"full_log": "agent-ubuntu sshd[6752]: Invalid user pirate8 from 172.18.0.1 port 36906"
```

**Ce qui s'est passé.** L'attaquant (`172.18.0.1`) a enchaîné des connexions SSH avec des noms d'utilisateur inventés. Le serveur SSH a écrit chaque tentative dans `/var/log/auth.log` : « *Invalid user … from 172.18.0.1* ».

**Comment Wazuh l'a détecté.** L'agent lit `/var/log/auth.log` et transmet chaque ligne au Manager. La détection se fait en deux niveaux :

- chaque tentative isolée déclenche la règle **5710** (niveau 5) : « tentative avec un utilisateur inexistant » ;
- la règle **5712** est une règle de **corrélation** (`frequency: 8`). Dès que 8 tentatives de ce type viennent de la **même adresse IP** en peu de temps, Wazuh lève une alerte de **niveau 10**.

Wazuh ne se contente donc pas de compter des échecs : il reconnaît un schéma d'attaque.

**Interprétation.** C'est une attaque par **force brute / énumération d'utilisateurs** (MITRE **T1110**, tactique *Credential Access*) : l'attaquant cherche un compte valide et un mot de passe. Le niveau 10 justifie une réaction rapide.

**Risques.** Si un compte réel avec un mot de passe faible existe, l'attaquant peut finir par obtenir un accès à distance à la machine.

**Réponse recommandée :**
- bloquer automatiquement l'adresse source (*Active Response* de Wazuh avec `firewall-drop`, ou `fail2ban`) ;
- limiter les tentatives par connexion (`MaxAuthTries`, voir la faille ci-dessous) ;
- n'autoriser que l'authentification par clé SSH (`PasswordAuthentication no`) ;
- restreindre l'accès SSH aux adresses ou aux utilisateurs autorisés (`AllowUsers`, pare-feu).

## 5. Alerte n°2 — Tentatives d'élévation de privilèges avec sudo (règle 5401)

```json
"rule": { "id": "5401", "level": 5, "description": "Failed attempt to run sudo.",
          "mitre": { "id": ["T1548.003"], "tactic": ["Privilege Escalation", "Defense Evasion"],
                     "technique": ["Sudo and Sudo Caching"] } },
"agent": { "id": "001", "name": "agent-ubuntu" },
"data":  { "srcuser": "stagiaire", "dstuser": "root", "command": "/usr/bin/ls /root" },
"full_log": "agent-ubuntu sudo: stagiaire : 1 incorrect password attempt ; USER=root ; COMMAND=/usr/bin/ls /root"
```

**Ce qui s'est passé.** L'utilisateur normal `stagiaire` a tenté trois fois de lancer une commande **en tant que root** (`ls /root`) avec un mauvais mot de passe. Chaque échec a déclenché une alerte 5401. La quatrième tentative, avec le bon mot de passe, a réussi : la règle **5403** (« First time user executed sudo ») a signalé cette **première utilisation de sudo** par ce compte.

**Interprétation.** C'est le comportement typique d'une **tentative d'élévation de privilèges** (MITRE **T1548.003**, tactique *Privilege Escalation*). Un attaquant qui a obtenu un compte ordinaire essaie de devenir administrateur. Wazuh enregistre **qui** (`srcuser`), **vers quel compte** (`dstuser: root`) et **quelle commande**. Toutes les informations nécessaires à une enquête sont donc présentes.

Pris séparément, chaque échec reste au niveau 5 : une faute de frappe est possible. Ce qui doit alerter, c'est la **séquence** : plusieurs échecs, puis une réussite inédite (5403) sur un dossier sensible (`/root`). Dans un SOC, on corrélerait cette séquence avec l'alerte n°1 : un compte compromis par force brute, puis une tentative de passer root.

**Réponse recommandée :**
- vérifier auprès de l'utilisateur que les tentatives sont légitimes ;
- appliquer le **moindre privilège** : retirer `stagiaire` du groupe `sudo` s'il n'en a pas besoin, ou limiter les commandes autorisées dans `/etc/sudoers` ;
- verrouiller le compte après plusieurs échecs (`pam_faillock`) ;
- créer une règle Wazuh personnalisée qui monte le niveau quand plusieurs échecs sudo sont suivis d'une réussite.

### Remarque : un faux positif (règle 5301)

Quatre alertes 5301 (« User missed the password to change UID ») sont apparues pendant les tests. Le journal réel était :

```
su[6768]: pam_systemd(su-l:session): Failed to connect to system bus: No such file or directory
```

Ce n'est **pas** un échec de mot de passe : le conteneur n'a pas `systemd`, et le décodeur de Wazuh a mal interprété le message. Les alertes doivent toujours être **vérifiées** avant d'être traitées comme des incidents.

## 6. Faille — Configuration SSH : `MaxAuthTries` non configuré (contrôle CIS 5.1.16)

### Détection des CVE

La détection des vulnérabilités (CVE) de Wazuh a été activée, mais elle n'a donné **aucun résultat** dans le laboratoire :

- le module `vulnerability-scanner` a bien démarré, puis a terminé la mise à jour de sa base (« *Feed update process completed* », environ 30 minutes après le démarrage) ;
- l'index `wazuh-states-vulnerabilities` existe, mais il est resté **vide (0 document)**, même après avoir redémarré l'agent pour relancer l'inventaire de ses paquets.

![Journal du module de vulnérabilités](05-journal-cve-manager.png)
![Index des vulnérabilités vide](06-index-vulnerabilites-vide.png)

Faute de temps et de moyens (Docker instable sur mon poste, environ une heure par essai dans GitHub Actions), la cause n'a pas été identifiée.

La faille analysée vient donc de l'autre détecteur de failles de Wazuh : l'**évaluation de configuration (SCA)**. Une mauvaise configuration est aussi une vulnérabilité, et c'est souvent elle qui est exploitée en premier.

### La faille

Sur `agent-ubuntu`, l'évaluation CIS Ubuntu 24.04 donne un score de **48 %** (100 contrôles réussis, 106 échoués, 73 non applicables). Parmi les échecs, l'un est **directement lié à l'alerte n°1** :

```json
"rule":  { "id": "19007", "level": 7,
           "description": "CIS Ubuntu Linux 24.04 LTS Benchmark v1.0.0.: Ensure sshd MaxAuthTries is configured." },
"check": { "id": "35655", "result": "failed", "command": ["sshd -T"],
           "compliance": { "cis": "5.1.16", "mitre_techniques": "T1110,T1110.001,T1110.003",
                           "mitre_mitigations": "M1036", "pci_dss_v4": "10.2, ..." } }
```

**Description.** `MaxAuthTries` fixe le nombre maximal de tentatives d'authentification par connexion SSH. Il n'est pas configuré sur la machine, qui garde donc la valeur par défaut d'OpenSSH (6).

**Pourquoi c'est une faille.** Plus le serveur accepte de tentatives par connexion, plus une attaque par force brute est efficace. Le contrôle est lié aux techniques MITRE **T1110** (Brute Force), **T1110.001** (Password Guessing) et **T1110.003** (Password Spraying) : exactement l'attaque de l'**alerte n°1**. L'alerte montre l'attaque, et la faille montre ce qui la facilite.

**Gravité.** Niveau 7 dans Wazuh. La faille n'est pas exploitable seule, mais elle augmente fortement le risque si des comptes ont des mots de passe faibles.

**Correction** (recommandation CIS, dans `/etc/ssh/sshd_config`) :

```
MaxAuthTries 4
```

puis redémarrer le service SSH. À renforcer avec les autres contrôles SSH échoués du même rapport, eux aussi liés à cette attaque :

| Contrôle CIS échoué | Correction |
|---|---|
| Ensure sshd PermitRootLogin is disabled | `PermitRootLogin no` |
| Ensure sshd LoginGraceTime is configured | `LoginGraceTime 60` |
| Ensure sshd MaxStartups is configured | `MaxStartups 10:30:60` |
| Ensure password failed attempts lockout is configured | verrouillage du compte après plusieurs échecs (`pam_faillock`) |

**Vérification.** Après correction, la commande `sshd -T | grep maxauthtries` doit afficher `maxauthtries 4`, et le contrôle 35655 doit passer à `passed` au prochain scan SCA de Wazuh.

## 7. Conclusion

- Wazuh, avec un agent, a détecté les deux intrusions simulées : la **force brute SSH** (niveau 10, par corrélation) et les **tentatives d'élévation de privilèges** avec sudo. Pour chacune, il a fourni la source, l'utilisateur, la commande et la technique MITRE ATT&CK.
- L'évaluation de configuration (SCA) a mis en évidence des **failles de configuration**, dont `MaxAuthTries` non configuré, qui facilite justement l'attaque détectée.
- La **détection de CVE** n'a pas produit de résultat dans notre environnement. La limite est documentée (section 6), et son diagnostic reste à faire.
- Un SIEM ne se limite pas à afficher des alertes : il faut les **corréler** (force brute, puis compte compromis, puis tentative root), **éliminer les faux positifs** (règle 5301) et relier chaque alerte à une **correction concrète**.

## 8. Fichiers

| Fichier | Rôle |
|---|---|
| `.github/workflows/wazuh-agent-lab.yml` | laboratoire automatisé : Wazuh, agent, attaques, collecte des résultats |
| `reports/workshop6/hatim-analyse/README.md` | ce rapport et ses captures |
