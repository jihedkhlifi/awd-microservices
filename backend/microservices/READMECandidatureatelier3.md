# Atelier 3 — Communication synchrone avec Eureka et OpenFeign

Microservice **candidature** : permet à un candidat de postuler à une offre d'emploi.
Il appelle les microservices **candidat** et **job** avec OpenFeign, en les retrouvant par leur nom dans Eureka (aucune URL ni port en dur).

- Java 17, Spring Boot 3.2.5, Spring Cloud 2023.0.4
- Nom Eureka : **CANDIDATURE** (la faute de frappe « canditature » de l'énoncé a été corrigée pour garder la route Gateway `lb://candidature`)
- Base H2 en mémoire : les données sont perdues au redémarrage
- Swagger UI : http://localhost:8085/swagger-ui.html

## Architecture

| Composant     | Port | Nom Eureka  | Rôle                                         | Stockage      |
|---------------|------|-------------|----------------------------------------------|---------------|
| Eureka Server | 8761 | –           | Annuaire des services                        | –             |
| candidat      | 8081 | CANDIDAT    | Fournisseur : renvoie un candidat par id     | H2            |
| job           | 8082 | JOB         | Fournisseur : renvoie une offre par id       | MySQL (job_db)|
| candidature   | 8085 | CANDIDATURE | Consommateur : appelle candidat et job (Feign)| H2           |

## Démarrage

1. MySQL (base `job_db`), puis Eureka (8761), candidat (8081), job (8082), candidature (8085).
2. Lancer `esprit.canditature.CanditatureApplication` (ou `mvnw.cmd spring-boot:run` sous Windows).
3. Attendre que CANDIDAT, JOB et CANDIDATURE apparaissent sur http://localhost:8761 (jusqu'à 30 s).
4. candidat démarre avec une base vide : créer un candidat via `POST /mic1/candidates` (Swagger candidat : http://localhost:8081/swagger-ui.html).

## Clients OpenFeign

```java
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {
    @GetMapping("/mic1/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}

@FeignClient(name = "JOB")
public interface JobClient {
    @GetMapping("/api/jobs/{id}")
    JobResponse findById(@PathVariable("id") Long id);
}
```

## API REST — base `/mic3/candidature`

| Méthode | URL                   | Description                                              |
|---------|-----------------------|----------------------------------------------------------|
| GET     | `/applications`       | Liste (filtres optionnels `candidateId`, `jobId`)        |
| GET     | `/applications/{id}`  | Candidature enrichie avec le candidat et le job (2 appels Feign) |
| POST    | `/applications`       | Postuler à un job (règles 1 à 5)                         |
| PUT     | `/applications/{id}`  | Modifier la motivation ou la date                        |
| DELETE  | `/applications/{id}`  | Retirer une candidature                                  |
| GET     | `/candidat/{id}`      | Démo : candidat récupéré via Feign                       |
| GET     | `/job/{id}`           | Démo : job récupéré via Feign                            |

## Règles métier (création)

1. Le candidat doit exister → sinon **404**
2. Le job doit exister → sinon **404**
3. Le job doit être disponible (`available = true`) → sinon **409**
4. Un candidat ne postule qu'une fois au même job (contrainte d'unicité `candidate_id, job_id`) → sinon **409**
5. `applicationDate` ne peut pas être dans le futur (date du jour par défaut) → sinon **400**

## Gestion des erreurs distantes

| Situation                         | Exception                        | Réponse |
|-----------------------------------|----------------------------------|---------|
| Candidat ou job introuvable       | `FeignException.NotFound`        | 404     |
| Service arrêté ou absent d'Eureka | `RetryableException` / `FeignException` | 503 |
| Réponse JSON illisible            | `DecodeException`                | 502     |

## Tests réalisés (Swagger)

| N° | Scénario | Résultat |
|----|----------|----------|
| 1 | Postuler avec un candidat et un job existants | 201 Created |
| 2 | Postuler une deuxième fois au même job | 409 Conflict |
| 3 | Postuler à un job indisponible (job 4, `available = false` dans les données initiales) | 409 Conflict |
| 4 | Postuler avec un candidateId inexistant (99) | 404 Not Found |
| 5 | Arrêter candidat puis postuler | 503 Service Unavailable |
| 6 | Logs Feign dans la console (`---> GET http://CANDIDAT/…`) | Appels visibles |
| + | Date de candidature dans le futur | 400 Bad Request |
| + | Candidature enrichie `GET /applications/1` | 200 avec `candidate` et `job` |

## Captures

Toutes les captures sont aussi regroupées dans [docs/atelier3-captures.pdf](docs/atelier3-captures.pdf).

### Dashboard Eureka (CANDIDAT, JOB, CANDIDATURE)
![Eureka](docs/captures/01-eureka-dashboard.png)

### Préparation : création d'un candidat (service candidat)
![Création candidat](docs/captures/00-creation-candidat.png)

### Démo Feign : GET /candidat/2
![Démo Feign](docs/captures/02-get-candidat-feign.png)

### Test 1 — POST réussi (201)
![POST 201](docs/captures/03-post-201.png)

### Test 3 — Job indisponible (409)
![Job fermé 409](docs/captures/06-post-409-job-ferme.png)

### Test 4 — Candidat inexistant (404)
![404](docs/captures/07-post-404.png)

### Règle 5 — Date future (400)
![400](docs/captures/08-post-400-date-future.png)

### Candidature enrichie (2 appels Feign)
![Détail](docs/captures/09-get-application-detail.png)

### Test 5 — Candidat arrêté (503)
![503](docs/captures/12-post-503.png)

## Bonus

Non réalisés : deux instances de candidat en round robin, Resilience4j avec fallback, ErrorDecoder personnalisé.
