# candidature : communication synchrone avec Eureka et OpenFeign

Microservice **candidature** (port **8085**, nom Eureka **CANDIDATURE**) : un candidat postule à une offre.
Une candidature relie un candidat (service **CANDIDAT**, H2) et un job (service **JOB**, MySQL) qu'elle ne possède pas :
elle les demande par HTTP avec **OpenFeign**, en retrouvant les services par leur **nom Eureka** (aucune URL ni aucun port en dur).

> Le nom Eureka est `CANDIDATURE` (et non `CANDITATURE` comme dans l'énoncé) : la faute de frappe a été corrigée
> dès l'atelier Eureka et la Gateway route déjà `/mic3/**` vers `lb://candidature`.

## Versions

Spring Boot **3.2.5** et Spring Cloud **2023.0.4**, comme candidat et job (le projet généré au départ était en Boot 4.0.2).

## Structure

```
canditature/src/main/java/esprit/canditature/
├── CanditatureApplication.java     @EnableDiscoveryClient + @EnableFeignClients
├── feignClient/
│   ├── CandidatClient.java         @FeignClient(name = "CANDIDAT")  GET /mic1/candidates/{id}
│   └── JobClient.java              @FeignClient(name = "JOB")       GET /api/jobs/{id}
├── dto/
│   ├── Candidate.java, Address.java   DTO distants (mêmes clés que le JSON de candidat)
│   ├── JobDto.java                    DTO distant (id, name, description, available, date)
│   ├── ApplicationRequest.java        corps du POST
│   ├── ApplicationUpdateRequest.java  corps du PUT (motivation, date)
│   ├── ApplicationResponse.java       candidature (identifiants seulement)
│   └── ApplicationDetails.java        candidature enrichie (candidat + job)
├── entity/Application.java         candidateId, jobId (pas de @ManyToOne) + unicité (candidateId, jobId)
├── repository/ApplicationRepository.java
├── service/ApplicationService.java règles métier 1 à 5
├── controller/
│   ├── CandidatureRestApi.java     /hello, démo /candidat/{id} et /job/{id}
│   └── ApplicationController.java  /mic3/candidature/applications
└── exception/RemoteErrorHandler.java  404 / 409 / 400 / 502 / 503 (ProblemDetail)
```

## Trajet d'un appel Feign

1. Le service appelle `candidatClient.findById(1)`.
2. Feign construit `GET http://CANDIDAT/mic1/candidates/1`.
3. Spring Cloud LoadBalancer lit le cache local du registre Eureka et remplace `CANDIDAT` par l'adresse d'une instance.
4. La requête part directement vers l'instance (Eureka n'est pas sur le chemin) ; le JSON devient un `Candidate`.

Avec `logger-level=basic`, la console de candidature affiche :

```
[CandidatClient#findById] ---> GET http://CANDIDAT/mic1/candidates/1 HTTP/1.1
[CandidatClient#findById] <--- HTTP/1.1 200 (38ms)
```

## Règles métier (POST /applications)

Les règles locales, peu coûteuses, sont vérifiées **avant** les appels réseau.

| Règle | Contrôle | Où | Échec | Ordre de vérification |
|---|---|---|---|---|
| 1 | le candidat existe | `CandidatClient` | 404 Not Found | 3e (si 404, job n'est pas contacté) |
| 2 | le job existe | `JobClient` | 404 Not Found | 4e |
| 3 | le job est disponible (`available = true`) | `JobClient` | 409 Conflict | 5e |
| 4 | une seule candidature par (candidateId, jobId) | local + contrainte d'unicité | 409 Conflict | 2e |
| 5 | `applicationDate` non future (date du jour par défaut) | local | 400 Bad Request | 1er |

Tous les contrôles passent : enregistrement puis **201 Created** (en-tête `Location`).

## API REST

| Méthode | URL | Description |
|---|---|---|
| GET | `/mic3/candidature/applications?candidateId=&jobId=` | Liste (identifiants seulement, aucun appel Feign) |
| GET | `/mic3/candidature/applications/{id}` | Candidature enrichie : candidat + job (2 appels Feign) |
| POST | `/mic3/candidature/applications` | Postuler (règles 1 à 5) → 201 |
| PUT | `/mic3/candidature/applications/{id}` | Modifier la motivation ou la date → 200 |
| DELETE | `/mic3/candidature/applications/{id}` | Retirer une candidature → 204 |
| GET | `/mic3/candidature/candidat/{id}` | Démonstration guidée (CANDIDAT) |
| GET | `/mic3/candidature/job/{id}` | Démonstration (JOB) |

Exemple de détail enrichi :

```json
{
  "id": 1,
  "motivation": "Profil Java / Spring Boot",
  "applicationDate": "2026-12-02",
  "candidate": { "id": 1, "firstname": "Badia", "lastname": "Abouhdid", "email": "badia@example.com",
                 "address": { "id": 1, "street": "Avenue Habib Bourguiba", "houseNumber": "12B", "zipCode": "1001", "candidateId": 1 } },
  "job": { "id": 1, "name": "Java Spring Boot Developer", "description": "...", "available": true, "date": "2026-09-01" }
}
```

## Gestion des erreurs distantes

| Situation | Exception | Réponse de candidature |
|---|---|---|
| Candidat ou job introuvable | `FeignException.NotFound` | 404 Not Found |
| Service arrêté (connexion refusée, timeout) | `RetryableException` | 503 Service Unavailable |
| Service absent d'Eureka (le load balancer renvoie 503) | `FeignException.ServiceUnavailable` | 503 Service Unavailable |
| JSON illisible pour le DTO | `DecodeException` | 502 Bad Gateway |

`RemoteErrorHandler` (`@RestControllerAdvice`) : Spring choisit le gestionnaire le plus spécifique, donc
`NotFound` et `DecodeException` passent avant `FeignException`. Les 400 et 409 sont des décisions métier
de candidature ; les 404, 502 et 503 traduisent ce qui s'est passé chez un autre service.

Chaque appel a aussi une durée maximale explicite (`connect-timeout=2000`, `read-timeout=5000`).

## Lancer et tester

Ordre : **MySQL** (XAMPP, importer `job/database/job_db.sql`) → **Eureka** → **candidat** et **job** → **candidature**.
Attendre que CANDIDAT et JOB apparaissent dans http://localhost:8761 (jusqu'à 30 s : *fetch registry*).

La base H2 de candidat est vide au démarrage : créer d'abord le candidat n°1 (requête 0 de [`requests.http`](requests.http)).

| N° | Scénario | Résultat attendu |
|---|---|---|
| 1 | Postuler avec un candidat et un job existants | 201 Created |
| 2 | Postuler une deuxième fois au même job | 409 Conflict |
| 3 | `PATCH /api/jobs/3/availability?available=false` sur job, puis postuler au job 3 | 409 Conflict |
| 4 | Postuler avec un `candidateId` inexistant | 404 Not Found |
| 5 | Arrêter candidat, attendre son retrait d'Eureka, puis postuler | 503 Service Unavailable |
| 6 | Observer `---> GET http://CANDIDAT/…` dans la console de candidature | appels Feign visibles |

Toutes les requêtes sont prêtes dans [`requests.http`](requests.http) (IntelliJ HTTP Client).

Tests automatiques (sans Eureka : les clients Feign sont des mocks) :

```bash
cd microservices/canditature
mvn test
```

`ApplicationApiTest` couvre les règles 1 à 5, le 201, les 409, 404, 400, 502, 503, le détail enrichi, la liste filtrée, le PUT et le DELETE.

### Captures à fournir (dossier `backend/docs/`)

- Dashboard Eureka avec CANDIDAT, JOB et CANDIDATURE
- Un POST réussi (201)
- Un cas 409

## Bonus : répartition de charge sur deux instances de candidat

```bash
java -jar candidat.jar --server.port=8091   # ou VM option -Dserver.port=8091 dans IntelliJ
```

L'`instance-id` de candidat contient déjà le port, donc Eureka affiche **CANDIDAT (2)**. Les appels
`GET /mic3/candidature/candidat/1` alternent entre 8081 et 8091 (round robin, côté client), sans aucune modification de
`CandidatClient`.

> Les deux instances ont chacune leur propre base H2 en mémoire : créer le candidat n°1 sur **les deux** (8081 et 8091),
> sinon un appel sur deux renvoie 404.

## Réponses à l'exercice de diagnostic (chapitre 6)

1. **503 juste après le démarrage, qui disparaît seul** : le cache local du registre n'est rafraîchi que toutes les 30 s ;
   tant que CANDIDAT n'y figure pas, le load balancer ne trouve aucune instance.
2. **404 avec un client sur `/candidates/{id}`** : il vient de **candidat** (chemin inexistant, `/mic1` oublié). Les logs Feign
   montrent `<--- HTTP/1.1 404` sur `GET http://CANDIDAT/candidates/1`, donc la réponse vient bien du service distant.
3. **200 avec `firstName` null** : Jackson ignore les clés inconnues ; la clé JSON est `firstname`, le champ `firstName`
   ne reçoit rien, sans erreur.
4. **Job arrêté, avec fallback** : renvoyer la candidature avec `job = null` et un indicateur « détail indisponible »,
   sans jamais inventer un job.

## Quiz

Q1 b · Q2 b · Q3 b · Q4 FAUX · Q5 b (409) · Q6 b · Q7 FAUX
