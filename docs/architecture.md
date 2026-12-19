# Послойная модель архитектуры

## Стек

| Часть           | Технологии                                |
| --------------- | ----------------------------------------- |
| Язык и runtime  | Java 25                                   |
| Каркас сервера  | Spring Boot 4.2, Spring MVC, Jackson      |
| Доступ к данным | Spring Data JPA, Hibernate ORM 7.4, JDBC  |
| СУБД            | PostgreSQL 16 (`postgres:16-alpine`)      |
| Миграции схемы  | Flyway                                    |
| Сборка          | Maven Wrapper                             |
| Контейнер БД    | Docker Compose                            |
| Внешний клиент  | HTTP/JSON: пользователь или другой сервис |
| Вспомогательное | Lombok, JUnit / Spring Boot Test          |

В проекте нет отдельного фронтенда, кэша, брокера и сервиса авторизации.

Своего слоя представления внутри системы нет: нет Web UI и мобильного клиента. Первый слой самой системы — API. Снаружи к нему обращается HTTP-клиент: пользователь или другой сервис.

## Общая схема

```mermaid
flowchart TB
  subgraph external ["Вне системы"]
    Client["HTTP-клиент<br/>пользователь или другой сервис"]
  end

  subgraph api ["Слой 1. API / Контроллеров"]
    PC["ProductController<br/>/products"]
    RC["ReviewController<br/>/reviews"]
  end

  subgraph bl ["Слой 2. Бизнес-логики"]
    PS["ProductService"]
    RS["ReviewService"]
  end

  subgraph dal ["Слой 3. Доступа к данным"]
    PR["ProductRepository"]
    RR["ReviewRepository"]
    PE["Product"]
    RE["Review"]
    HIB["Hibernate ORM / JDBC"]
  end

  subgraph db ["Слой 4. Данных"]
    PG["PostgreSQL 16<br/>products, reviews,<br/>flyway_schema_history"]
  end

  Client --> PC
  Client --> RC
  PC --> PS
  RC --> RS
  PS --> PR
  RS --> RR
  RS --> PR
  PR --> PE
  RR --> RE
  PR --> HIB
  RR --> HIB
  PE -.-> HIB
  RE -.-> HIB
  HIB --> PG
```

Сущности `Product` и `Review` описывают таблицы. В PostgreSQL ходит Hibernate через JDBC. 

## Внешние клиенты

**Роль.** Вызвать HTTP API и получить ответ. Внутрь слоёв приложения не входят.

**Технологии.** HTTP, JSON.

**Состав.** Пользователь или другой сервис. Скрины лабораторной проверки через Postman собраны в [postman.md](postman.md).

**Связь с системой.** HTTP-клиент вызывает слой API. Бизнес-правил и SQL у клиента нет.

## Слой 1. API / Контроллеры

**Роль.** HTTP-контракт системы и её внешняя граница. Контроллер разбирает запрос, вызывает менеджер бизнес-логики и возвращает JSON. Для REST-сервиса без UI этот слой принимает вход и формирует представление ответа.

**Технологии.** Java 25, Spring Boot 4.2, Spring MVC, Jackson, Tomcat, порт `8081`.

**Состав.**

| Метод    | Путь                              | Контроллер          | Успешный ответ        |
| -------- | --------------------------------- | ------------------- | --------------------- |
| `POST`   | `/products`                       | `ProductController` | `200`, JSON товара    |
| `GET`    | `/products`                       | `ProductController` | `200`, список товаров |
| `GET`    | `/products/{id}`                  | `ProductController` | `200`, JSON товара    |
| `PUT`    | `/products/{id}`                  | `ProductController` | `200`, JSON товара    |
| `DELETE` | `/products/{id}`                  | `ProductController` | `200`, пустое тело    |
| `GET`    | `/products/name/{name}`           | `ProductController` | `200`, список         |
| `GET`    | `/products/category/{category}`   | `ProductController` | `200`, список         |
| `GET`    | `/products/price/{price}`         | `ProductController` | `200`, список         |
| `GET`    | `/products/createdAt/{createdAt}` | `ProductController` | `200`, список         |
| `POST`   | `/reviews`                        | `ReviewController`  | `200`, JSON отзыва    |
| `GET`    | `/reviews`                        | `ReviewController`  | `200`, список отзывов |
| `GET`    | `/reviews/{id}`                   | `ReviewController`  | `200`, JSON отзыва    |
| `PUT`    | `/reviews/{id}`                   | `ReviewController`  | `200`, JSON отзыва    |
| `DELETE` | `/reviews/{id}`                   | `ReviewController`  | `200`, пустое тело    |
| `GET`    | `/reviews/author/{author}`        | `ReviewController`  | `200`, список         |
| `GET`    | `/reviews/text/{text}`            | `ReviewController`  | `200`, список         |
| `GET`    | `/reviews/createdAt/{createdAt}`  | `ReviewController`  | `200`, список         |
| `GET`    | `/reviews/product/{productId}`    | `ReviewController`  | `200`, список         |

Контроллер зависит только от своего сервиса: `ProductController` → `ProductService`, `ReviewController` → `ReviewService`. 

На границе API ходят JPA-сущности `Product` и `Review`, отдельных DTO нет. У отзыва связь `ManyToOne` с товаром загружается сразу (`FetchType.EAGER`). Если товар задан, в JSON отзыва приходит вложенный объект `product`. Если отзыв сохранён без товара, поля `product` в ответе нет.

Отдельного обработчика ошибок нет. `RuntimeException` из сервиса (`Product not found`, `Review not found`) доходит до клиента как `500 Internal Server Error`. Пустой результат фильтра возвращается как `200` и `[]`.

## Слой 2. Бизнес-логика

**Роль.** Правила работы с товаром и отзывом.

**Технологии.** Spring `@Service`, Spring `@Transactional`.

**Состав.**

| Модуль           | Что делает                                                                                                                                          |
| ---------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| `ProductService` | создаёт товар с пустым id; читает, обновляет имя, описание, категорию и цену; удаляет; ищет по полям фильтра; если товара нет — `Product not found` |
| `ReviewService`  | создаёт отзыв с пустым id; читает, обновляет текст, автора и товар; удаляет; ищет по полям фильтра; если отзыва нет — `Review not found`            |

**Связь между модулями.** `ReviewService` зависит от `ReviewRepository` и от `ProductRepository`. При создании и обновлении отзыва он берёт `product.id` и загружает товар. Если id нет, отзыв сохраняется без товара. Если товар не найден — `Product not found`.

Транзакция открывается на методе сервиса. Чтение помечено `readOnly = true`.

Удаление товара, на который ещё ссылаются отзывы, останавливает внешний ключ PostgreSQL `fk_reviews_product`. Сервис заранее отзывы не отвязывает.

## Слой 3. Доступ к данным

**Роль.** Спрятать SQL и отображение таблиц. Бизнес-логика работает с репозиториями и сущностями. В базу ходит Hibernate через JDBC.

**Технологии.** Spring Data JPA, Hibernate ORM 7.4, JDBC, драйвер PostgreSQL.

**Состав.**

| Модуль              | Назначение                                                                                  |
| ------------------- | ------------------------------------------------------------------------------------------- |
| `Product`           | сущность таблицы `products`: id, name, description, category, price, createdAt              |
| `Review`            | сущность таблицы `reviews`: id, text, author, createdAt, связь `product_id` → `products.id` |
| `ProductRepository` | `JpaRepository` + `findByName`, `findByCategory`, `findByPrice`, `findByCreatedAt`          |
| `ReviewRepository`  | `JpaRepository` + `findByAuthor`, `findByText`, `findByCreatedAt`, `findByProductId`        |
| Hibernate / JDBC    | генерирует SQL, открывает соединение, читает и пишет строки                                 |

Hibernate при старте не создаёт таблицы. Стоит `spring.jpa.hibernate.ddl-auto=validate`: схема должна уже совпасть с сущностями. `createdAt` выставляется в `@PrePersist`, если поле пустое.

## Слой 4. Данные

**Роль.** Хранение и выборка.

**Технологии.** PostgreSQL 16 в Docker Compose, база `laba`, пользователь `laba`, порт `5432`, том `postgres_data`.

**Состав.**

| Объект                  | Содержание                                                    |
| ----------------------- | ------------------------------------------------------------- |
| `products`              | товары                                                        |
| `reviews`               | отзывы; `product_id` может быть пустым; внешний ключ на товар |
| индексы `V2`            | поля фильтров API                                             |
| `flyway_schema_history` | журнал применённых миграций                                   |

Сервер подключается строкой `jdbc:postgresql://localhost:5432/laba`. Других хранилищ, архива и внешних справочных систем нет.

## Сквозные слои



```mermaid
flowchart TB
  subgraph server ["Серверные слои"]
    API["API"]
    BL["Бизнес-логика"]
    DAL["Доступ к данным"]
    API --> BL --> DAL
  end

  subgraph cross ["Сквозные слои"]
    CFG["Конфигурация"]
    MIG["Миграции Flyway"]
    TX["Транзакции"]
    LOG["Журналирование"]
    BUILD["Сборка и запуск"]
    SEC["Безопасность: нет"]
    MON["Мониторинг: нет"]
  end

  CFG -.-> API
  CFG -.-> BL
  CFG -.-> DAL
  MIG -.-> DAL
  TX -.-> BL
  LOG -.-> API
  LOG -.-> BL
  LOG -.-> DAL
  BUILD -.-> API
```

| Сквозной слой   | Как сделан в проекте                                                                                                                                | Чего нет                        |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- |
| Конфигурация    | `application.properties`: порт, JDBC, JPA, Flyway; Compose задаёт БД, логин и пароль                                                                | отдельный config-server         |
| Миграции        | Flyway на старте, файлы `V1__create_products_and_reviews.sql` и `V2__add_filter_indexes.sql`; для уже существующей БД включён `baseline-on-migrate` | ручной `ddl-auto=update`        |
| Транзакции      | `@Transactional` на сервисах                                                                                                                        | распределённые транзакции, Saga |
| Журналирование  | стандартные логи Spring Boot, `spring.jpa.show-sql=true`                                                                                            | централизованный сбор логов     |
| Сборка и запуск | `main/mvnw`, Java 25, `docker compose up -d`                                                                                                        | CI в репозитории                |
| Безопасность    | нет логина, ролей и фильтров доступа                                                                                                                | Keycloak, Spring Security       |
| Мониторинг      | нет                                                                                                                                                 | health-метрики, tracing         |
| Кэш             | нет                                                                                                                                                 | Redis и т.п.                    |



## Как проходит запрос

Пример: создать отзыв к товару. Если в JSON нет `product.id`, шаг загрузки товара пропускается, отзыв сохраняется без связи.

```mermaid
sequenceDiagram
  participant C as HTTP-клиент
  participant A as ReviewController
  participant S as ReviewService
  participant RP as ReviewRepository
  participant PP as ProductRepository
  participant H as Hibernate / JDBC
  participant D as PostgreSQL

  C->>A: POST /reviews JSON
  A->>S: createReview(review)
  S->>PP: findById(product.id)
  PP->>H: SELECT products
  H->>D: SQL
  D-->>H: строка товара
  H-->>PP: Product
  PP-->>S: Product
  S->>RP: save(review)
  RP->>H: INSERT reviews
  H->>D: SQL
  D-->>H: id
  H-->>RP: Review
  RP-->>S: Review
  S-->>A: Review
  A-->>C: 200 JSON
```

Цепочка для товара короче: `ProductController` → `ProductService` → `ProductRepository` → Hibernate/JDBC → PostgreSQL. Фильтры идут тем же путём, только репозиторий вызывает `findBy...`.

Правило слоёв соблюдается так:

- внешний клиент знает только HTTP API;
- контроллер знает только сервис;
- сервис знает репозитории;
- репозиторий и Hibernate знают PostgreSQL.



## Границы системы

```mermaid
flowchart LR
  Client["HTTP-клиент<br/>пользователь или другой сервис"] -->|"HTTP :8081"| App["Spring Boot<br/>main"]
  App -->|"JDBC :5432"| DB["PostgreSQL<br/>контейнер laba_postgres"]
  Compose["Docker Compose"] --> DB
  Flyway["Flyway при старте"] --> DB
```

Снаружи системы два runtime: JVM приложения и контейнер PostgreSQL. Приложение само поднимает Tomcat. Compose поднимает только базу. 

## 
