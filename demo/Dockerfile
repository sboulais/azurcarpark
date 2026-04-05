# =============================================================
# Image de runtime — JAR pré-compilé par CodeBuild
#
# Le build Maven est effectué une seule fois dans CodeBuild
# (buildspec.yml : ./mvnw clean package -DskipITs).
# Ce Dockerfile copie simplement le JAR produit — pas de
# recompilation Maven ici. Build Docker : quelques secondes.
# =============================================================
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Utilisateur non-root pour la sécurité
RUN addgroup -S azurcarpark && adduser -S azurcarpark -G azurcarpark
USER azurcarpark

# Copier le JAR produit par CodeBuild (azurcarpark-boot/target/)
COPY azurcarpark-boot/target/azurcarpark-boot-*.jar app.jar

EXPOSE 8080

# Le profil Spring est injecté via la variable d'environnement SPRING_PROFILES_ACTIVE
ENTRYPOINT ["java", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]

