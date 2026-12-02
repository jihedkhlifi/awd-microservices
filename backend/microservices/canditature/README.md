# Atelier 3 — Communication synchrone
Java 17, Spring Boot 3.2.5, Spring Cloud 2023.0.4. Nom Eureka CANDIDATURE (conserve la route Gateway existante). H2 en memoire : donnees perdues au redemarrage.

## Demarrage
1. MySQL (job_db), puis Eureka :8761, Candidat :8081, Job :8082, Candidature :8085.
2. Recharger Maven et lancer `esprit.canditature.CanditatureApplication`. Sur Windows : `mvnw.cmd spring-boot:run`.
3. Attendre les inscriptions Eureka : http://localhost:8761/.
4. Verifier les IDs existants : GET http://localhost:8081/mic1/candidates et http://localhost:8082/api/jobs. Creer les donnees via leurs API si necessaire.

## Postman
Base : http://localhost:8085/mic3/candidature
- GET /candidat/1 et GET /job/1 : 200 si existants.
- POST /applications, Content-Type: application/json : `{"candidateId":1,"jobId":1,"motivation":"Je souhaite postuler"}` (adapter les IDs) : 201.
- Repeter le POST : 409.
- GET /applications ; GET /applications?candidateId=1 ; GET /applications/1 : detail enrichi.
- PUT /applications/1 : `{"motivation":"Nouvelle motivation"}` : 200.
- DELETE /applications/1 : 204.
- Job ferme : PATCH http://localhost:8082/api/jobs/1/availability?available=false puis POST : 409.
- ID candidat absent : 404. Date future : 400. Arret candidat et retrait Eureka : 503.
- Gateway (si lancee) : http://localhost:8090/mic3/candidature/applications.

Captures a realiser : Eureka avec les 3 services, POST 201, POST 409, logs Feign. Aucun resultat de test reel n'est fourni. Bonus Resilience4j non inclus.
