# Kafka Boutique

Deux microservices Spring Boot qui traitent une commande de bout en bout en communiquant uniquement par Kafka. Si un service tombe en panne, les commandes attendent dans Kafka et sont traitées à son redémarrage.

Projet d'apprentissage, centré sur la fiabilité des échanges entre services : saga, outbox transactionnelle, consommateur idempotent et dead letter topic.

**Technologies :** Java 17, Spring Boot 4.2, Spring Kafka, Kafka 4.4, Spring Data JPA, H2, JUnit 5, Docker

## Le parcours d'une commande

```mermaid
sequenceDiagram
    actor Client
    participant O as order-service
    participant K as Kafka
    participant S as stock-service
    Client->>O: POST /orders
    O->>O: Enregistre la commande et le message outbox (1 transaction)
    O-->>Client: 202 Accepted, statut PENDING
    O->>K: Le relais publie OrderPlaced (topic orders)
    K->>S: OrderPlaced
    S->>S: Ignore les doublons, réserve le stock
    S->>K: StockResult (topic stock-events)
    K->>O: StockResult
    O->>O: Statut CONFIRMED ou REJECTED
```

Chaque service a sa propre base de données. La clé des messages est l'`orderId` : tous les messages d'une commande vont dans la même partition et restent dans l'ordre.

## Les problèmes traités

| Problème | Solution | Code |
| --- | --- | --- |
| Une commande annulée en base, mais déjà annoncée dans Kafka | Outbox transactionnelle : le message est enregistré avec la commande, puis publié par un relais | `OrderService`, `OutboxMessage` |
| Un message livré deux fois | Consommateur idempotent : l'`eventId` est enregistré dans la même transaction que la réservation | `StockService`, `ProcessedEvent` |
| Un message impossible à traiter | 3 nouveaux essais pour une erreur passagère, envoi direct dans `orders-dlt` pour une erreur définitive | `KafkaConfig` |
| Une opération répartie sur deux bases | Saga par chorégraphie : chaque service réagit aux événements de l'autre | `OrdersListener`, `StockEventsListener` |

## Deux bugs instructifs

**L'événement fantôme.** Appeler `kafka.send` dans la méthode transactionnelle semblait suffire. Mais si la base fait un rollback, le message est déjà parti, et du stock est réservé pour une commande qui n'existe pas. L'outbox règle ce problème, et `Etape6OutboxTest` le vérifie.

**Le doublon.** En ajoutant l'outbox, j'avais laissé l'ancien envoi direct : le même événement partait deux fois, avec le même `eventId`. Le test l'a détecté. L'outbox peut aussi renvoyer un message si le relais s'arrête juste après l'envoi, d'où l'importance du consommateur idempotent.

## Test de panne

J'ai arrêté `stock-service`, puis passé 5 commandes. Elles sont restées `PENDING`, en attente dans Kafka :

```text
GROUP           TOPIC    PARTITION  CURRENT-OFFSET  LOG-END-OFFSET  LAG
stock-service   orders   0          6               7               1
stock-service   orders   1          3               4               1
stock-service   orders   2          1               4               3
```

Au redémarrage, le service a repris au dernier offset enregistré. Le stock final était exact : 100 claviers au départ, 15 commandes de 2, il en restait 70.

## Lancer le projet

Prérequis : JDK 17 ou plus récent, et Docker. Sous Windows, remplacez `./mvnw` par `.\mvnw.cmd`.

```bash
docker compose up -d
./mvnw -pl stock-service spring-boot:run   # port 8082
./mvnw -pl order-service spring-boot:run   # port 8081, dans un autre terminal
```

Puis, dans un troisième terminal (Bash ou Git Bash) :

```bash
curl -X PUT localhost:8082/stock/clavier/100
curl -X POST localhost:8081/orders -H "Content-Type: application/json" -d '{"productId":"clavier","quantity":2}'
curl localhost:8081/orders/<id>
```

## Tests

```bash
./mvnw test
```

Les 11 tests démarrent leur propre broker Kafka en mémoire, sans Docker. Ils couvrent la publication, la réservation, la saga, les doublons, les messages en erreur et le rollback.

## Limites connues

- `stock-service` modifie sa base et publie sa réponse sans outbox : il a encore une double écriture.
- Le relais outbox est prévu pour une seule instance. À plusieurs, il faudrait verrouiller les lignes lues ou utiliser Debezium.
- Aucune alerte ne surveille `orders-dlt` ni le lag.
- H2 remplace une vraie base de production.
