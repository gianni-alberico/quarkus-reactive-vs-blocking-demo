# Quarkus Threading and Reactive Lab

Ce projet est une expérimentation conçue pour illustrer les différences fondamentales entre le modèle impératif (blocking) et le modèle réactif (non-blocking) au sein de Quarkus. L'objectif est d'observer le comportement des threads d'I/O et des threads Workers en fonction de la stratégie de développement adoptée.

## Configuration

Afin de mettre en évidence les goulots d'étranglement et les mécanismes de file d'attente, les ressources ont été volontairement limitées dans le fichier application.properties :

* quarkus.thread-pool.max-threads=2 : Limite le nombre de threads capables d'exécuter du code bloquant.
* quarkus.http.io-threads=1 : Limite le traitement des entrées HTTP à un seul thread Event Loop.

## Architecture des Endpoints

Le service UsersResource expose trois stratégies de récupération de données, chacune simulant une latence de 5 secondes.

### 1. Modele Imperatif Classique
* Endpoint : /users/{id}
* Comportement : Utilise le modele "Thread-per-request".
* Mecanisme : Le thread worker est physiquement endormi par un Thread.sleep().
* Resultat : Avec 2 threads maximum, les requêtes sont traitées par vagues de deux. Le thread d'I/O est occupé durant toute la phase de blocage.
* Performance : ~15 secondes pour 6 appels (3 cycles de 5s).

### 2. Modele Reactif avec Delegation
* Endpoint : /users/non-blocking/{id}
* Comportement : Libere l'I/O thread immédiatement via runSubscriptionOn.
* Mecanisme : La tache est déléguée au Worker Pool, mais le thread worker reste bloqué par un Thread.sleep().
* Resultat : Les logs START sont immédiats car l'I/O thread est libre pour intercepter les appels suivants. Cependant, les réponses (END) arrivent par paquets de deux à cause de la saturation des workers.
* Performance : ~15 secondes pour 6 appels.



### 3. Modele Reactif Optimisé
* Endpoint : /users/non-blocking-optimized/{id}
* Comportement : Utilise l'asynchronisme pur via Mutiny.
* Mecanisme : Utilise l'opérateur .delayIt(). Le delai est géré par un scheduler non-bloquant (timer).
* Resultat : Aucun thread (I/O ou Worker) n'est bloqué pendant l'attente. Les 6 appels sont initiés et terminés de maniere quasi-simultanée.
* Performance : ~5 secondes pour 6 appels.



## Scripts de Test

Trois scripts Shell sont fournis pour automatiser les tests de charge et valider les hypothèses de performance.

### Instructions d'execution
1. Démarrer Quarkus en mode dev : mvn quarkus:dev
2. Éxecuter les scripts de test dans un terminal séparé :

```bash
# Test de la saturation des threads workers (Modele bloquant)
./multiple-rest-call.sh 6

# Test de la liberation de l'I/O thread (Modele reactif avec blocage interne)
./multiple-rest-call-reactive.sh 6

# Test de la scalabilite maximale (Modele réactif optimal)
./multiple-rest-call-reactive-optimized.sh 6