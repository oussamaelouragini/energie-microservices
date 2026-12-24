# Energie Microservices — Gestion de la consommation d'energie

Mini-projet microservices (5eme GL, EPI Sousse) — Spring Boot 4.2.0, Spring Cloud 2026.0.1, Java 17.

## Services disponibles

| Service | Port | Role |
|---|---|---|
| `config-server` | 8888 | Configuration centralisee (profil `native`, depot `classpath:/config/`) |
| `discovery-server` | 8761 | Annuaire Eureka (`@EnableEurekaServer`) |
| `api-gateway` | 8080 | Passerelle Spring Cloud Gateway WebFlux, routage dynamique `lb://nom-service` |
| `security-service` | 8085 | Inscription, connexion par email, JWT et profil |
| `meter-service` | 8081 | Compteurs d'energie (electricite, eau, gaz), seuil et email client |
| `reading-service` | 8082 | Releves de consommation, OpenFeign vers `meter-service`, publication RabbitMQ |
| `billing-service` | 8083 | Factures calculees par tranches, paiement, OpenFeign vers `reading-service` et `meter-service` |
| `notification-service` | 8084 | Consommation RabbitMQ, email MailHog, historique des notifications |

Le simulateur (`meter-simulator`, 8086) sera ajoute a l'etape suivante.

## Infrastructure Docker

Le fichier `docker-compose.yml` lance MySQL 8.4, RabbitMQ et MailHog :

| Conteneur | Ports hotes | Usage |
|---|---|---|
| `energie-mysql` | `3307` -> `3306` | 5 bases : `db_security`, `db_meter`, `db_reading`, `db_billing`, `db_notification` |
| `energie-rabbitmq` | `5672`, `15672` | AMQP et interface de gestion (`guest` / `guest`) |
| `energie-mailhog` | `1025`, `8025` | SMTP et interface web (`http://localhost:8025`) |

```powershell
# Demarrer Docker Desktop puis, depuis energie-microservices/ :
docker compose up -d
docker compose ps

# Verifier MySQL et les 5 bases
docker exec energie-mysql mysql -uroot -proot -e "SHOW DATABASES;"
```

Arret : `docker compose down` (ajouter `-v` pour supprimer aussi les volumes et repartir de zero).

## Prerequis

- Java 17
- Docker Desktop demarre (MySQL sur le port 3307)
- Maven Wrapper inclus (`mvnw.cmd` sous Windows, `./mvnw` sous Linux/macOS)
- Ports libres : 8888, 8761, 8080, 8081, 8082, 8083, 8084, 8085

## Compiler

Depuis `energie-microservices/` :

```powershell
.\mvnw.cmd -DskipTests package
```

## Ordre de demarrage (obligatoire)

`config-server` d'abord, puis `discovery-server`, puis les services metier et `api-gateway` (tous importent leur configuration depuis `http://localhost:8888`).

Dans sept terminaux separes, depuis `energie-microservices/` :

```powershell
# Terminal 1 — configuration centralisee (8888)
java -jar config-server\target\config-server-1.0.0-SNAPSHOT.jar

# Terminal 2 — annuaire Eureka (8761)
java -jar discovery-server\target\discovery-server-1.0.0-SNAPSHOT.jar

# Terminal 3 — securite (8085)
java -jar security-service\target\security-service-1.0.0-SNAPSHOT.jar

# Terminal 4 — compteurs (8081)
java -jar meter-service\target\meter-service-1.0.0-SNAPSHOT.jar

# Terminal 5 — releves (8082)
java -jar reading-service\target\reading-service-1.0.0-SNAPSHOT.jar

# Terminal 6 — factures (8083)
java -jar billing-service\target\billing-service-1.0.0-SNAPSHOT.jar

# Terminal 7 — notifications (8084)
java -jar notification-service\target\notification-service-1.0.0-SNAPSHOT.jar

# Terminal 8 — passerelle (8080)
java -jar api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar
```

Alternative Maven (sans construire les jars) : `.\mvnw.cmd -pl <nom-service> spring-boot:run` pour chaque module.

## Verifier les services techniques

```powershell
# Config Server : sante + configuration d'un service
curl.exe http://localhost:8888/actuator/health
curl.exe http://localhost:8888/security-service/default
curl.exe http://localhost:8888/api-gateway/default

# Eureka : sante, tableau de bord et applications enregistrees
curl.exe -H "Accept: application/json" http://localhost:8761/eureka/apps
# Ouvrir http://localhost:8761 : API-GATEWAY, SECURITY-SERVICE, METER-SERVICE,
# READING-SERVICE, BILLING-SERVICE et NOTIFICATION-SERVICE doivent etre UP

# Gateway : sante et routes dynamiques (JWT requis depuis la securisation)
$admin = (Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/signin' `
  -ContentType 'application/json' -Body '{"email":"admin@energie.tn","password":"Admin@12345"}').token
Invoke-RestMethod -Uri 'http://localhost:8080/actuator/gateway/routes' -Headers @{ Authorization = "Bearer $admin" }
```

> Comme dans le TP6, `discovery-server` ne s'enregistre pas lui-meme (`register-with-eureka=false`) et `config-server` n'est pas un client Eureka.

## Securite : security-service (8085)

Le service expose **uniquement** trois endpoints sous `/api/auth` :

| Methode | Chemin | Acces | Description |
|---|---|---|---|
| POST | `/api/auth/signup` | Public | Cree un compte client (`ROLE_CLIENT`) — corps `{email, password}` |
| POST | `/api/auth/signin` | Public | Connexion par email + mot de passe, retourne un JWT (`Bearer`) |
| GET | `/api/auth/profile` | JWT obligatoire | Profil de l'utilisateur connecte (deduit du JWT) |

Caracteristiques :

- Connexion par **email uniquement** (pas de `username`), email normalise en minuscules.
- Mots de passe hashes avec BCrypt ; jamais exposes dans les reponses.
- JWT signe en HS512 (cle secrete de 64+ octets dans le Config Server), claims : `sub` = email, `email`, `roles`, `iat`, `exp` (1 heure par defaut).
- Un compte administrateur initial est cree au premier demarrage s'il n'existe pas : `admin@energie.tn` / `Admin@12345` (configurable dans `config-server/src/main/resources/config/security-service.properties`). Aucun endpoint de gestion des utilisateurs ou des roles n'est expose.
- Flyway cree les tables `users`, `roles`, `user_roles` et insere `ROLE_ADMIN`, `ROLE_CLIENT`.
- Swagger : `http://localhost:8085/swagger-ui.html`.

### Tester security-service

```powershell
# 1. Inscription d'un client (201)
$signup = Invoke-RestMethod -Method Post -Uri 'http://localhost:8085/api/auth/signup' `
  -ContentType 'application/json' -Body '{"email":"client@energie.tn","password":"Client@12345"}'
$signup

# 2. Connexion client via la Gateway (200) et recuperation du token
$auth = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/signin' `
  -ContentType 'application/json' -Body '{"email":"client@energie.tn","password":"Client@12345"}'
$auth

# 3. Profil avec le JWT (200)
Invoke-RestMethod -Uri 'http://localhost:8080/api/auth/profile' `
  -Headers @{ Authorization = "Bearer $($auth.token)" }
```

Resultats attendus :

| Cas | Code HTTP |
|---|---|
| `signup` valide | 201 (profil sans mot de passe, role `ROLE_CLIENT`) |
| `signup` avec email deja utilise | 409 |
| `signup` avec email ou mot de passe invalide | 400 |
| `signin` correct (client ou admin) | 200 + JWT |
| `signin` mauvais mot de passe | 401 |
| `profile` avec JWT valide | 200 |
| `profile` sans JWT ou JWT invalide | 401 |

Compte admin de test : `admin@energie.tn` / `Admin@12345` (role `ROLE_ADMIN`).

## Securite reactive de la Gateway (8080)

Depuis l'etape 3, `api-gateway` valide elle-meme le JWT emis par `security-service` :

- `SecurityConfig` (WebFlux + Resource Server) verifie la signature HS512 et l'expiration avec la meme cle que `security-service` (`app.security.jwt-secret`), convertit le claim `roles` en autorites Spring Security et renvoie des erreurs JSON `401`/`403`.
- Acces publics : `POST /api/auth/signup`, `POST /api/auth/signin`, `/actuator/health`, `/actuator/info`.
- Actions d'administration (`ROLE_ADMIN`) : ecriture sur `/api/compteurs/**` (POST/PUT/DELETE), creation de releves (`POST /api/releves/**`), generation de facture (`POST /api/factures/generer`).
- `ROLE_ADMIN` ou `ROLE_CLIENT` : paiement `PATCH /api/factures/{id}/payer`, marquage `PATCH /api/notifications/{id}/lue`.
- Tout le reste exige un JWT valide. `/internal/**` n'est pas route (404 via la Gateway).
- `UserHeadersFilter` supprime toujours les en-tetes `X-User-Email` et `X-User-Roles` fournis par le client, puis les reinjecte depuis le JWT (`email`/`sub` et `roles`). Les controleurs metier s'appuient sur ces en-tetes pour reserver les donnees d'un client a son proprietaire (403 sinon).

## Services metier (8081 a 8084)

Chaque service suit le meme schema : entite JPA, repository, DTO Request/Response + mapper, service metier, controleur REST, `GlobalExceptionHandler`, migrations Flyway `V1` (schema) et `V2` (donnees de demonstration), `ddl-auto=validate`, Swagger (`/swagger-ui.html`), Eureka et configuration centralisee.

### meter-service (8081) — compteurs

- Entite `Compteur` : `reference` unique, `type` (`ELECTRICITE`, `EAU`, `GAZ`), `seuilMensuel` (> 0), `emailClient`.
- Endpoints via la Gateway :
  - `GET /api/compteurs` : liste paginee (`page`, `size`, `type`, `emailClient` reserve admin) — un client ne voit que ses compteurs.
  - `GET /api/compteurs/{id}` : admin ou proprietaire.
  - `POST /api/compteurs`, `PUT /api/compteurs/{id}`, `DELETE /api/compteurs/{id}` : `ROLE_ADMIN` (409 si reference en double, 404 si absent).
- Endpoint interne non route par la Gateway (appele par `reading-service` et `billing-service` en OpenFeign) : `GET http://localhost:8081/internal/compteurs/{id}`.
- Donnees de demo : `CPT-ELEC-001` (client@energie.tn, seuil 300), `CPT-EAU-002` (client@energie.tn, seuil 50), `CPT-GAZ-003` (client2@energie.tn, seuil 120).

### reading-service (8082) — releves

- Entite `Releve` : `compteurId` (reference logique), `referenceCompteur`, `emailClient`, `valeur`, `seuilApplique`, `depassement`, `dateReleve`.
- A la creation (`POST /api/releves`, admin), le service appelle `meter-service` via OpenFeign (`CompteurClient`) pour verifier l'existence du compteur et recuperer seuil + email. Compteur inconnu -> 404, service indisponible -> 503.
- Si `valeur > seuil`, le releve est marque `depassement=true` et `SeuilDepasseEvent` est publie sur RabbitMQ (`energie.exchange`, routing key `seuil.depasse`, queue `alerte.seuil.queue`).
- Endpoints via la Gateway : `POST /api/releves` (admin), `GET /api/releves` (filtres `compteurId`, `depassement`, `page`, `size`), `GET /api/releves/{id}`, `GET /api/releves/compteur/{compteurId}`, `GET /api/releves/compteur/{compteurId}/dernier` ; un client ne voit que ses releves.
- Endpoint interne : `GET http://localhost:8082/internal/releves/compteur/{compteurId}/periode?debut=AAAA-MM-JJ&fin=AAAA-MM-JJ` (utilise par `billing-service`).

### billing-service (8083) — factures

- Entite `Facture` : `numero` unique, `compteurId`, `referenceCompteur`, `emailClient`, `periodeDebut`, `periodeFin`, `consommationTotale`, `montant`, `statut` (`PAYEE`, `IMPAYEE`), `dateEmission`, `datePaiement`.
- Calcul par tranches : jusqu'a 200 unites a 0,35 / unite, au-dela a 0,50 / unite (valeurs configurables via `app.facturation.*`), arrondi 2 decimales.
- `POST /api/factures/generer` (admin) : appelle `meter-service` (compteur) puis `reading-service` (consommation de la periode). Aucun releve sur la periode -> 400 ; periode inversee -> 400 ; compteur inconnu -> 404. La facture est creee `IMPAYEE`.
- `GET /api/factures` (filtre `statut`, pagination), `GET /api/factures/{id}`, `GET /api/factures/compteur/{compteurId}` : admin ou client proprietaire.
- `PATCH /api/factures/{id}/payer` : passe la facture a `PAYEE` et renseigne `datePaiement` ; facture deja payee -> 400.
- Donnees de demo : facture 1 (250 unites -> 95,00 PAYEE), facture 2 (270,5 -> 105,25 IMPAYEE), facture 3 (65 -> 22,75 IMPAYEE).

### notification-service (8084) — alertes

- Entite `Notification` : `compteurId`, `releveId`, `referenceCompteur`, `destinataire`, `sujet`, `message`, `valeurReleve`, `seuil`, `statutEnvoi` (`ENVOYEE`, `ECHEC`), `lue`, `dateEnvoi`.
- `SeuilNotificationListener` ecoute `alerte.seuil.queue` (`@RabbitListener`) : convertit le message JSON en `SeuilDepasseEvent`, construit la `Notification` via `NotificationMapper`, envoie l'email via `JavaMailSender` (MailHog `localhost:1025`), puis sauvegarde la notification avec le statut d'envoi.
- Endpoints via la Gateway : `GET /api/notifications` (filtre `lue`, pagination), `GET /api/notifications/{id}`, `GET /api/notifications/compteur/{compteurId}`, `PATCH /api/notifications/{id}/lue` (admin ou client destinataire).
- Emails consultables sur `http://localhost:8025` (MailHog).

### Tester les services metier via la Gateway

```powershell
# Jetons admin et client
$admin = (Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/signin' `
  -ContentType 'application/json' -Body '{"email":"admin@energie.tn","password":"Admin@12345"}').token
$client = (Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/signin' `
  -ContentType 'application/json' -Body '{"email":"client@energie.tn","password":"Client@12345"}').token
$hAdmin = @{ Authorization = "Bearer $admin" }
$hClient = @{ Authorization = "Bearer $client" }

# Compteurs
Invoke-RestMethod -Uri 'http://localhost:8080/api/compteurs?page=0&size=10' -Headers $hClient
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/compteurs' -Headers $hAdmin `
  -ContentType 'application/json' `
  -Body '{"reference":"CPT-ELEC-010","type":"ELECTRICITE","seuilMensuel":250,"emailClient":"client@energie.tn"}'

# Releve sous seuil puis depassement (declenche RabbitMQ -> email MailHog + notification)
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/releves' -Headers $hAdmin `
  -ContentType 'application/json' -Body '{"compteurId":1,"valeur":120}'
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/releves' -Headers $hAdmin `
  -ContentType 'application/json' -Body '{"compteurId":1,"valeur":350}'

# Notifications (attendre 2-3 s) et MailHog
Invoke-RestMethod -Uri 'http://localhost:8080/api/notifications?page=0&size=10' -Headers $hClient
Start-Process 'http://localhost:8025'

# Facture par tranches et paiement
$facture = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/factures/generer' -Headers $hAdmin `
  -ContentType 'application/json' `
  -Body '{"compteurId":1,"periodeDebut":"2026-12-01","periodeFin":"2026-12-31"}'
$facture
Invoke-RestMethod -Method Patch -Uri "http://localhost:8080/api/factures/$($facture.id)/payer" -Headers $hClient
```

Resultats attendus :

| Cas | Code HTTP |
|---|---|
| Requete sans JWT / JWT invalide | 401 |
| Client sur action admin ou donnee d'un autre client | 403 |
| Corps invalide (`@Valid`) ou regle metier (periode vide, facture deja payee) | 400 |
| Ressource ou compteur inexistant | 404 |
| Reference de compteur en double | 409 |
| Creation / lecture / mise a jour / suppression (204) | 201 / 200 / 200 / 204 |

## Routage dynamique

Les routes sont declarees dans `api-gateway/src/main/java/tn/epi/energie/gateway/config/GatewayConfig.java` :

| Prefixe d'URL Gateway | Destination |
|---|---|
| `/api/auth/**` | `lb://security-service` |
| `/api/compteurs/**` | `lb://meter-service` |
| `/api/releves/**` | `lb://reading-service` |
| `/api/factures/**` | `lb://billing-service` |
| `/api/notifications/**` | `lb://notification-service` |
| `/api/simulateur/**` | `lb://meter-simulator` |

Le prefixe `lb://` demande a Spring Cloud LoadBalancer de resoudre le nom du service aupres d'Eureka. Les chemins `/internal/**` ne sont pas routes par la Gateway. Les routes des services non encore developpes renvoient `503`.

> Note : conformement a la demande (connexion par email uniquement, uniquement signup/signin/profile), la route `/api/auth/**` ne couvre plus `/api/utilisateurs/**` ni `/api/roles/**`.

## Configuration centralisee

Le depot de configuration se trouve dans `config-server/src/main/resources/config/` :

- `application.properties` : configuration commune (Eureka, Actuator)
- `discovery-server.properties` : port 8761, mode autonome
- `api-gateway.properties` : port 8080, Actuator Gateway en lecture seule, secret JWT
- `security-service.properties` : port 8085, datasource MySQL, Flyway, secret JWT, compte admin initial
- `meter-service.properties` : port 8081, datasource `db_meter`, Flyway
- `reading-service.properties` : port 8082, datasource `db_reading`, Flyway, RabbitMQ (`app.rabbit.*`)
- `billing-service.properties` : port 8083, datasource `db_billing`, Flyway, tarifs par tranches (`app.facturation.*`)
- `notification-service.properties` : port 8084, datasource `db_notification`, Flyway, RabbitMQ, SMTP MailHog, expediteur (`app.mail.expediteur`)

Chaque client definit localement son nom et l'import du Config Server :

```properties
spring.application.name=security-service
spring.config.import=configserver:http://localhost:8888
```

## Etat d'avancement

Voir `../Checklist.md` et `../docs/AVANCEMENT.md`.

Prochaines etapes : `meter-simulator` (8086), puis tests de bout en bout, rapport et depot GitHub.
