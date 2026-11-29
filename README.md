# GooDeals

A price comparison app for electronics (mobiles and laptops). Search for a product and GooDeals fetches live prices from **Amazon India** and **Flipkart**, shows them side by side, tracks price history, and includes **GooBot**, a Gemini-powered shopping assistant.

## Architecture

```
React (Vite, Tailwind)  ──►  Spring Boot API  ──►  Python scraper service (FastAPI)
        :5173                    :8080                       :8000
                                   │
                                   ▼
                              PostgreSQL
```

| Part | Tech | Role |
|------|------|------|
| `frontend/` | React, Vite, Tailwind CSS | Search, filters, product cards, compare tray, chat UI |
| `src/` | Java 21, Spring Boot, JPA | REST API, orchestration, price history, chatbot |
| `scraper-service/` | Python, FastAPI | Scrapes each store and returns JSON |
| database | PostgreSQL 16 | Products and price history |

### Key design points
- **Concurrent search:** `SearchService` queries every store in parallel with `CompletableFuture`, so total latency is the slowest store, not the sum.
- **Pluggable scrapers:** each store implements the `Scraper` interface and extends `AbstractScraper`, so adding a store means adding one class.
- **LRU response cache for GooBot:** the Gemini free tier allows about 20 requests a day. `ChatService` keeps an in-memory LRU cache (`LinkedHashMap` in access-order mode, 50 entries, 30-minute TTL) keyed on the normalized user message, so repeated questions don't use quota.
- **Layered Spring design:** controller, service, repository, with DTOs and a global exception handler (`@ControllerAdvice`).

## API

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/search?query=...` | Search all stores |
| GET | `/api/v1/products/{id}/history` | Price history for a product |
| POST | `/api/v1/chat` | Talk to GooBot |

## Running locally

Requires Docker, or Java 21, Node 18+, Python 3.11+ and PostgreSQL.

```bash
cp .env.example .env        # then put your own Gemini API key in .env
docker compose up --build
```

- Frontend: http://localhost:5173
- API: http://localhost:8080
- Scraper service: http://localhost:8000/health

### Configuration
| Variable | Purpose |
|----------|---------|
| `GOODEAL_GEMINI_API_KEY` | Gemini API key (required for GooBot) |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | Database connection |
| `GOODEAL_SCRAPER_SERVICE_URL` | Where the Java API finds the scraper service |

Secrets live in `.env`, which is git-ignored. Never commit real keys.

## Tests
```bash
mvn test
```

## Notes
Scraping is for learning purposes. Store HTML changes can break scrapers, and sites' terms of service apply.
