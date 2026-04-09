# Recommandations d'accès à MySQL sur une EC2 AWS

## Contexte

Une instance EC2 AWS héberge des tests d'intégration pour une application Java.
La machine exécute deux conteneurs Docker :

- un conteneur pour l'application
- un conteneur pour MySQL

Le besoin est de pouvoir accéder au serveur MySQL de manière sécurisée pour l'administration, le diagnostic ou le débogage.

---

## Recommandation principale

La meilleure pratique consiste à **ne pas exposer MySQL publiquement sur Internet**.

L'approche recommandée est la suivante :

1. MySQL reste accessible sur le réseau Docker interne pour l'application.
2. Le port MySQL est éventuellement publié **uniquement sur `127.0.0.1` de l'instance EC2**.
3. L'accès distant se fait via **AWS Systems Manager Session Manager** avec **port forwarding**.

Cette approche permet :

- d'éviter l'ouverture du port `3306` dans le Security Group vers Internet
- d'éviter l'usage d'un bastion SSH
- de limiter la surface d'attaque
- de conserver un accès administrateur ponctuel et contrôlé

---

## Ce qu'il faut éviter

### À éviter absolument

- exposer MySQL sur `0.0.0.0:3306`
- ouvrir le port `3306` dans le Security Group à `0.0.0.0/0`
- utiliser la base comme un service directement accessible depuis l'extérieur
- se connecter à l'adresse IP interne du conteneur Docker

### Pourquoi

MySQL n'a pas vocation à être exposé publiquement pour des usages de test ou d'administration ponctuelle. Même avec des mots de passe forts, cela augmente inutilement les risques :

- scans automatiques
- tentatives de brute force
- erreurs de configuration réseau
- fuite d'identifiants

---

## Architecture cible

### Flux applicatif normal

- l'application Java parle à MySQL via le réseau Docker interne
- le service MySQL est joint par son nom de service Docker, par exemple `mysql`

### Flux d'administration ponctuel

- un administrateur ouvre une session SSM avec port forwarding
- le port local de sa machine est redirigé vers le port MySQL de l'instance EC2
- le client SQL se connecte ensuite à `localhost:3307`

---

## Mise en oeuvre recommandée

## 1. Configuration Docker Compose

Exemple de configuration :

```yaml
services:
  db:
    ports:
      - "127.0.0.1:3306:3306"
```

### Point important

La ligne suivante est essentielle :

```yaml
ports:
  - "127.0.0.1:3306:3306"
```

Elle signifie que MySQL est accessible :

- depuis l'instance EC2 elle-même
- mais pas directement depuis l'extérieur

---

## 2. Vérifier que l'application utilise bien le réseau Docker interne

Dans la configuration de l'application Java, il faut viser le nom du service Docker et non `localhost`.

Exemple Spring Boot :

```properties
spring.datasource.url=jdbc:mysql://mysql:3306/ma_base
spring.datasource.username=app_user
spring.datasource.password=app_password
```

Pourquoi :

- `localhost` dans le conteneur de l'application désigne le conteneur lui-même
- pour joindre MySQL, il faut utiliser le nom du service Docker, ici `mysql`

---

## 3. Préparer l'instance EC2 pour AWS Systems Manager

Pour utiliser Session Manager, l'instance doit être gérée par AWS Systems Manager.

### Pré-requis

- l'instance EC2 doit avoir un rôle IAM
- ce rôle doit inclure la politique managée `AmazonSSMManagedInstanceCore`
- l'agent SSM doit être installé et démarré
- l'instance doit pouvoir joindre les endpoints SSM AWS

### Vérifications utiles

Sur l'instance :

```bash
sudo systemctl status amazon-ssm-agent
```

Si nécessaire :

```bash
sudo systemctl enable amazon-ssm-agent
sudo systemctl start amazon-ssm-agent
```

Dans la console AWS Systems Manager, l'instance doit apparaître comme **Managed node**.

---

## 4. Ouvrir un tunnel vers MySQL avec Session Manager

Depuis ton poste local, avec AWS CLI configuré :

```bash
aws ssm start-session \
  --target i-xxxxxxxxxxxxxxxxx \
  --document-name AWS-StartPortForwardingSession \
  --parameters '{"portNumber":["3306"],"localPortNumber":["3307"]}'
```

### Résultat

Une fois la session établie :

- `localhost:3307` sur ta machine redirige vers le port `3306` de l'instance EC2
- tu peux alors utiliser ton client SQL habituel

Exemple :

- DBeaver
- MySQL Workbench
- client `mysql`

Paramètres de connexion côté poste local :

- Host : `127.0.0.1`
- Port : `3307`
- Database : `azurcarpark`
- User : azurcarpark
- Password : azurcarpark

---

## 5. Alternative ponctuelle : accès direct depuis l'EC2

Pour un besoin de debug rapide, tu peux aussi accéder à MySQL directement sur l'instance sans exposer de port externe.

### Avec Docker Compose

```bash
docker compose exec mysql mysql -u root -p
```

### Ou avec docker exec

```bash
docker exec -it mysql mysql -u root -p
```

Cette méthode est très pratique pour :

- vérifier les schémas
- lancer une requête rapide
- inspecter les données
- diagnostiquer un problème de démarrage

C'est souvent la solution la plus simple pour les interventions locales sur la machine.

---

## Security Group AWS

### Recommandation

Aucune règle entrante ne doit être ajoutée pour le port `3306` si tu utilises SSM port forwarding.

### Pourquoi

Le tunnel SSM passe par les services AWS Systems Manager et ne nécessite pas d'ouverture du port MySQL dans le Security Group.

### Cas exceptionnel

Si un jour tu dois vraiment exposer MySQL à un autre service AWS ou à une IP précise, alors :

- restreins la règle à une IP source précise ou à un autre Security Group
- n'ouvre jamais à `0.0.0.0/0`
- garde cette exposition temporaire et documentée

---

## Recommandation d'exploitation

### Pour le fonctionnement normal

- application Java -> MySQL via réseau Docker interne

### Pour l'administration ponctuelle

- Session Manager avec port forwarding

### Pour le debug local sur l'instance

- `docker compose exec mysql mysql -u ... -p`

---

## Exemple de procédure opérationnelle

## Cas 1 : accès depuis un poste développeur

1. Vérifier que l'instance EC2 est visible dans Systems Manager.
2. Vérifier que MySQL est démarré dans Docker.
3. Lancer la commande `aws ssm start-session ...`.
4. Ouvrir DBeaver ou un autre client SQL.
5. Se connecter à `127.0.0.1:3307`.
6. Fermer la session SSM après usage.

## Cas 2 : diagnostic rapide sur l'EC2

1. Se connecter à l'instance.
2. Exécuter :

```bash
docker compose ps
```

3. Vérifier les logs MySQL si besoin :

```bash
docker compose logs mysql
```

4. Entrer dans MySQL :

```bash
docker compose exec mysql mysql -u root -p
```

---

## Conclusion

La meilleure pratique est :

- **ne pas exposer MySQL publiquement**
- **utiliser le réseau Docker interne pour l'application**
- **publier MySQL seulement sur `127.0.0.1` si nécessaire**
- **utiliser AWS Session Manager pour l'accès distant sécurisé**

C'est le meilleur compromis entre :

- sécurité
- simplicité d'exploitation
- confort pour le debug ponctuel
- bonne séparation entre usage applicatif et usage d'administration

---

## Recommandation finale synthétique

### Option à retenir

**MySQL privé + bind sur `127.0.0.1` + tunnel AWS SSM**

### Option secondaire

**Accès via `docker compose exec` pour les diagnostics locaux**

### Option déconseillée

**Exposition directe de `3306` sur Internet**
