# laba_project_2

REST-сервис товаров и отзывов на Spring Boot, JPA и PostgreSQL.

## Документация

- [Послойная модель архитектуры](docs/architecture.md) — слои, технологии, модули API и бизнес-логики, связи и сквозные механизмы.
- [Запросы Postman](docs/postman.md) — скрины проверки API.

## Запуск

```bash
docker compose up -d
cd main
./mvnw spring-boot:run
```

Сервис слушает `http://localhost:8081`. PostgreSQL должен быть доступен на `localhost:5432`.
