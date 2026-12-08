# We need JDK as some of the lessons needs to be able to compile Java code
FROM docker.io/eclipse-temurin:25-jdk-noble

LABEL name="WebGoat: A deliberately insecure Web Application"
LABEL maintainer="WebGoat team"

# Workshop 5 (durcissement) :
# - installe les mises à jour de sécurité disponibles pour les paquets Ubuntu ;
# - crée un utilisateur système sans shell de connexion pour faire tourner l'application.
RUN \
  apt-get update && \
  DEBIAN_FRONTEND=noninteractive apt-get upgrade -y && \
  rm -rf /var/lib/apt/lists/* && \
  useradd --system --create-home --home-dir /home/webgoat --shell /usr/sbin/nologin webgoat && \
  chgrp -R 0 /home/webgoat && \
  chmod -R g=u /home/webgoat

# Workshop 5 (durcissement) : l'application est copiée en dehors du dossier de l'utilisateur,
# avec root comme propriétaire. L'utilisateur webgoat peut la lire et l'exécuter,
# mais pas la modifier ni la remplacer.
COPY target/webgoat-*.jar /opt/webgoat/webgoat.jar

USER webgoat

EXPOSE 8080
EXPOSE 9090

ENV TZ=Europe/Amsterdam

WORKDIR /home/webgoat
ENTRYPOINT [ "java", \
   "-Duser.home=/home/webgoat", \
   "-Dfile.encoding=UTF-8", \
   "--add-opens", "java.base/java.lang=ALL-UNNAMED", \
   "--add-opens", "java.base/java.util=ALL-UNNAMED", \
   "--add-opens", "java.base/java.lang.reflect=ALL-UNNAMED", \
   "--add-opens", "java.base/java.text=ALL-UNNAMED", \
   "--add-opens", "java.desktop/java.beans=ALL-UNNAMED", \
   "--add-opens", "java.desktop/java.awt.font=ALL-UNNAMED", \
   "--add-opens", "java.base/sun.nio.ch=ALL-UNNAMED", \
   "--add-opens", "java.base/java.io=ALL-UNNAMED", \
   "-Drunning.in.docker=true", \
   "-jar", "/opt/webgoat/webgoat.jar", "--server.address=0.0.0.0" ]

# Workshop 5 : le HEALTHCHECK d'origine utilisait curl, absent de l'image de base
# ("curl: not found") : le conteneur était toujours déclaré "unhealthy".
# On interroge /actuator/health avec bash seul (/dev/tcp), sans ajouter de paquet.
# start-period laisse à WebGoat le temps de démarrer avant les premiers contrôles.
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /WebGoat/actuator/health HTTP/1.0\\r\\n\\r\\n' >&3 && grep -q UP <&3"]
