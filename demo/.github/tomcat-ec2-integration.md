# Recommandations d’accès au Tomcat de l’application sur EC2

## Objectif

Définir une manière sûre et exploitable d’accéder au **Tomcat** d’une application Java déployée sur une **instance EC2** avec **Docker**, en distinguant deux usages :

1. **Accès à l’application** (utilisateurs, QA, intégration, tests manuels)
2. **Accès d’administration / debug Tomcat** (Manager, diagnostic, validation technique)

La bonne pratique n’est **pas** la même selon le besoin.

---

## Recommandation synthétique

### Cas 1 — Accès normal à l’application
**Bonne pratique recommandée :**
- exposer l’application en **HTTPS**
- placer un **Application Load Balancer (ALB)** ou un **reverse proxy** devant l’application
- **ne pas exposer Tomcat Manager** ni les interfaces d’admin publiquement
- limiter l’accès réseau à l’instance via les **Security Groups**

### Cas 2 — Accès admin / debug Tomcat
**Bonne pratique recommandée :**
- **ne pas exposer** l’interface d’administration Tomcat sur Internet
- publier le port d’admin **uniquement sur `127.0.0.1`** côté instance
- accéder à Tomcat via **AWS Systems Manager Session Manager** en **port forwarding**
- restreindre les applications `/manager` et `/host-manager`

---

## Architecture cible recommandée

### Variante A — Accès application propre et sécurisé

```text
Navigateur / outil de test
        |
      HTTPS
        |
       ALB
        |
   Security Group EC2
        |
   Port applicatif publié
        |
   Docker -> conteneur Tomcat
```

### Variante B — Accès admin Tomcat privé

```text
Poste admin
    |
AWS CLI + SSM
    |
Session Manager port forwarding
    |
EC2 localhost:18080
    |
Docker -> Tomcat Manager
```

---

## Ce qu’il faut éviter

- Exposer **Tomcat directement sur Internet** sur `8080`
- Ouvrir `8080` ou `8081` dans le Security Group vers `0.0.0.0/0`
- Exposer `/manager` ou `/host-manager` publiquement
- Utiliser un compte Tomcat admin générique partagé entre plusieurs personnes
- Publier un port Docker sans restriction alors qu’il sert uniquement à l’administration

---

## Stratégie recommandée

## 1. Pour accéder à l’application

### Option recommandée : ALB en HTTPS devant l’application

C’est l’approche la plus propre si ton Tomcat sert l’application web ou les API de test.

### Principe
- l’**ALB** expose le service en **443 / HTTPS**
- l’ALB envoie le trafic vers l’instance EC2 sur le port de l’application
- le **Security Group de l’EC2** n’autorise ce port **que depuis le Security Group de l’ALB**
- le port Tomcat n’est donc **pas accessible directement depuis Internet**

### Avantages
- terminaison TLS centralisée
- filtrage par Security Group
- health checks ALB
- URL plus propre pour les tests
- meilleure base si tu ajoutes plus tard d’autres instances

### Mise en œuvre

#### Docker Compose

Si l’ALB doit joindre l’application directement sur l’instance, il faut publier le port applicatif sur l’interface réseau de l’EC2.

Exemple :

```yaml
services:
  app:
    image: mon-app:latest
    container_name: mon-app
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: it
```

### Points de sécurité réseau

#### Security Group du Load Balancer
- **Entrée** : `443` depuis les IP autorisées, le VPN, ou éventuellement Internet selon ton contexte
- **Sortie** : vers l’instance cible sur le port de l’application

#### Security Group de l’instance EC2
- **Entrée** : `8080` **uniquement depuis le Security Group de l’ALB**
- **Pas d’ouverture publique** de `8080`

### Health check ALB
Prévois un endpoint de santé dédié, par exemple :

```text
/actuator/health
```

ou un endpoint applicatif simple.

### Quand choisir cette option
Choisis cette option si tu veux :
- accéder à l’application depuis un navigateur
- lancer des tests QA manuels
- exposer une API de test à une équipe ou à une CI externe
- avoir un accès stable et propre au service

---

## 2. Pour accéder à Tomcat en admin / debug

### Option recommandée : port local + Session Manager

Pour Tomcat Manager, Host Manager, ou un endpoint d’admin, il vaut mieux éviter toute exposition réseau publique.

### Principe
- Tomcat admin écoute dans le conteneur
- le port est publié sur **`127.0.0.1` uniquement** sur l’instance EC2
- l’administrateur ouvre un tunnel **Session Manager**
- il se connecte ensuite à `http://localhost:18080/...` depuis son poste

### Docker Compose

Exemple d’exposition locale uniquement :

```yaml
services:
  tomcat-admin:
    image: tomcat:9-jdk17
    container_name: tomcat-admin
    ports:
      - "127.0.0.1:18080:8080"
```

### Commande d’accès via AWS SSM

```bash
aws ssm start-session \
  --target i-xxxxxxxxxxxxxxxxx \
  --document-name AWS-StartPortForwardingSession \
  --parameters '{"portNumber":["18080"],"localPortNumber":["18080"]}'
```

Ensuite, depuis ton poste :

```text
http://localhost:18080
```

Si Tomcat Manager est activé :

```text
http://localhost:18080/manager/html
```

### Pré-requis AWS
- l’instance EC2 doit être gérée par **Systems Manager**
- le rôle IAM de l’instance doit inclure **AmazonSSMManagedInstanceCore**
- l’instance doit pouvoir sortir en **HTTPS 443** vers les endpoints SSM
- le **SSM Agent** doit être installé et à jour

### Quand choisir cette option
Choisis cette option si tu veux :
- consulter Tomcat Manager ponctuellement
- faire du diagnostic sur l’instance
- vérifier un déploiement sans exposer l’admin au réseau
- garder un accès réservé aux admins

---

## 3. Protection spécifique de Tomcat Manager

Même si l’accès réseau est restreint, il faut aussi sécuriser Tomcat lui-même.

### Recommandations
- ne pas déployer `manager` / `host-manager` si tu n’en as pas besoin
- créer un compte dédié d’administration
- attribuer uniquement les rôles Tomcat nécessaires
- éviter les comptes partagés
- restreindre les IP autorisées sur les applications d’admin

### Exemples de rôles Tomcat
Selon le besoin, Tomcat utilise des rôles comme :
- `manager-gui`
- `manager-script`
- `manager-jmx`
- `manager-status`

### Restriction par IP
Tomcat permet de restreindre l’accès aux applications d’admin via une **Valve** de type `RemoteAddrValve`.

Exemple de principe :

```xml
<Valve className="org.apache.catalina.valves.RemoteAddrValve"
       allow="127\.\d+\.\d+\.\d+|::1|0:0:0:0:0:0:0:1" />
```

Dans une architecture avec tunnel SSM, limiter l’accès à `localhost` est cohérent.

---

## 4. Recommandation finale par scénario

### Scénario A — Tu veux accéder à l’application web
**Recommandation :**
- expose l’application via **ALB + HTTPS**
- publie le port applicatif sur l’EC2
- autorise ce port seulement depuis le **Security Group de l’ALB**
- ne rends pas Tomcat Manager public

### Scénario B — Tu veux accéder au Tomcat d’admin
**Recommandation :**
- publie le port admin sur `127.0.0.1`
- utilise **Session Manager** pour y accéder
- protège `/manager` et `/host-manager`
- supprime ces apps si elles ne sont pas nécessaires

### Scénario C — Tu veux simplement vérifier que l’appli répond
**Recommandation minimale :**
- expose uniquement le point d’entrée applicatif utile
- mets du **HTTPS** devant
- évite d’exposer Tomcat brut si un reverse proxy ou un ALB peut jouer ce rôle

---

## 5. Exemple de séparation claire application / admin

```yaml
services:
  app:
    image: mon-app:latest
    container_name: mon-app
    ports:
      - "8080:8080"

  tomcat-admin:
    image: tomcat:9-jdk17
    container_name: tomcat-admin
    ports:
      - "127.0.0.1:18080:8080"
```

### Interprétation
- `8080:8080` : port applicatif joignable par l’ALB
- `127.0.0.1:18080:8080` : port admin joignable uniquement localement sur l’EC2

---

## 6. Variante plus simple sans ALB

Si ton environnement de test est petit et temporaire, tu peux aussi :
- mettre un **reverse proxy** sur l’EC2 (Nginx, Apache HTTPD, Caddy)
- exposer seulement `443`
- laisser Tomcat derrière en local ou sur un réseau Docker privé

Dans ce cas :
- le reverse proxy gère TLS
- Tomcat n’est pas directement exposé
- l’admin Tomcat reste accessible seulement via localhost + SSM

Cette approche est acceptable si tu n’as qu’une seule instance et pas besoin des fonctions ALB.

---

## 7. Check-list de mise en œuvre

### Réseau
- [ ] ne pas ouvrir `8080` publiquement
- [ ] ne pas ouvrir `18080` publiquement
- [ ] créer un Security Group ALB si l’application doit être exposée
- [ ] autoriser le port applicatif EC2 seulement depuis l’ALB

### Docker
- [ ] publier le port applicatif seulement si nécessaire
- [ ] publier le port admin sur `127.0.0.1` uniquement
- [ ] vérifier les mappings de ports après déploiement

### AWS
- [ ] attacher le rôle IAM avec `AmazonSSMManagedInstanceCore`
- [ ] vérifier que SSM Agent fonctionne
- [ ] autoriser les sorties HTTPS `443` vers les services SSM
- [ ] tester le port forwarding Session Manager

### Tomcat
- [ ] désactiver `manager` / `host-manager` si inutiles
- [ ] créer un compte admin dédié
- [ ] attribuer le minimum de rôles
- [ ] restreindre l’accès par IP via Valve si nécessaire

---

## 8. Conclusion

La meilleure pratique est la suivante :

- **pour l’application** : exposer un point d’entrée propre en **HTTPS**, idéalement via **ALB** ou **reverse proxy**, sans ouvrir Tomcat directement au monde
- **pour l’administration Tomcat** : garder l’accès **privé**, publié seulement sur **localhost**, puis utiliser **AWS Systems Manager Session Manager** pour y accéder ponctuellement

En une phrase :

> **Tomcat applicatif derrière un frontal HTTPS, Tomcat d’admin en privé via SSM.**

---

## Références

- Docker Docs — Port publishing and mapping  
  https://docs.docker.com/engine/network/port-publishing/

- AWS Systems Manager — Session Manager  
  https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager.html

- AWS Systems Manager — Start a port forwarding session  
  https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-sessions-start.html

- AWS Systems Manager — Session Manager prerequisites  
  https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-prerequisites.html

- AWS Elastic Load Balancing — Application Load Balancer  
  https://docs.aws.amazon.com/elasticloadbalancing/latest/application/introduction.html

- AWS Elastic Load Balancing — Security groups for your Application Load Balancer  
  https://docs.aws.amazon.com/elasticloadbalancing/latest/application/load-balancer-update-security-groups.html

- AWS Elastic Load Balancing — Target groups for Application Load Balancers  
  https://docs.aws.amazon.com/elasticloadbalancing/latest/application/load-balancer-target-groups.html

- AWS Elastic Load Balancing — Health checks for target groups  
  https://docs.aws.amazon.com/elasticloadbalancing/latest/application/target-group-health-checks.html

- Apache Tomcat — Manager App How-To  
  https://tomcat.apache.org/tomcat-9.0-doc/manager-howto.html

- Apache Tomcat — Valve configuration reference  
  https://tomcat.apache.org/tomcat-9.0-doc/config/valve.html
