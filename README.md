# GameVault

A digital game store platform built with **Spring Boot 3 + MyBatis**, featuring user management, game browsing, order processing, and activation code distribution.

## Features

- **User System** — Registration / login with Token-based auth ("remember me"), email verification, password recovery
- **Game Store** — Game listings, category & tag filtering, keyword search, game detail pages
- **Order System** — Create, pay, and cancel orders; unpaid orders auto-cancel after 15 minutes
- **Activation Codes** — Automatically assigned to users upon successful payment
- **Admin Panel** — Separate admin authentication and permission control
- **Redis Caching** — Hot games, categories, and tags cached for performance
- **Async Email** — Event-driven async email delivery (verification codes, password recovery)

## Tech Stack

| Layer | Technology |
|-------|------------|
| Framework | Spring Boot 3.2 (MVC / AOP / Transactions) |
| ORM | MyBatis 3.0 |
| Database | MySQL 8.0 |
| Cache | Redis (Jedis 3.10) |
| Connection Pool | HikariCP |
| Frontend | JSP + JSTL + JavaScript |
| Build | Maven (WAR) |
| Java | 17+ |
| Testing | JUnit 5 + Mockito (50 unit tests) |
| Logging | Log4j + AspectJ AOP |
| Email | Apache Commons Email |

## Project Structure

```
gamevault/
└── src/main/
    ├── java/cn/cie/
    │   ├── config/         # Spring Boot Java config (WebMvcConfig)
    │   ├── controller/     # HTTP controllers
    │   ├── services/       # Business logic
    │   ├── mapper/         # MyBatis mapper interfaces
    │   ├── entity/         # Entities & DTOs
    │   ├── aop/            # AOP logging aspect
    │   ├── interceptor/    # Login / auth / admin interceptors
    │   ├── event/          # Async event bus (email)
    │   ├── schedule/       # Scheduled tasks (auto-cancel orders, etc.)
    │   └── utils/          # Utilities (Redis, pagination, password, mail)
    ├── resources/
    │   ├── application.yml          # Unified configuration
    │   ├── jdbc.properties.example  # Database config template
    │   └── mapper/*.xml             # MyBatis SQL mappings
    └── webapp/WEB-INF/
        └── jsp/            # JSP view templates
docs/
└── schema.sql              # Database schema
```

## Database Schema

| Table | Description |
|-------|-------------|
| `user` | User accounts (stat: 0=unverified / 1=active / 2=restricted / 3=deleted) |
| `game` | Game products (stat: 0=pre-release / 1=published / 2=delisted) |
| `order` | Orders (stat: 0=unpaid / 1=paid / 2=cancelled) |
| `orderitem` | Order line items |
| `ordermapper` | Order ↔ orderitem join table |
| `code` | Activation codes (stat: 0=unused / 1=used) |
| `kind` | Game categories |
| `tag` | Game tags |
| `token` | Session tokens |
| `validatecode` | Email verification codes |

Full schema: [docs/schema.sql](docs/schema.sql)

## Getting Started

### Prerequisites

- JDK 17+
- Maven 3.6+
- MySQL 8.0+
- Redis 5.0+

### Setup

**1. Clone the repository**

```bash
git clone https://github.com/your-username/gamevault.git
cd gamevault
```

**2. Initialize the database**

```bash
mysql -u root -p < docs/schema.sql
```

**3. Configure credentials**

Set environment variables (recommended), or edit `application.yml` directly:

```bash
export MYSQL_PASSWORD=your_db_password
export MAIL_USERNAME=your_email@163.com
export MAIL_PASSWORD=your_smtp_password
# Redis defaults to localhost:6379/6 — override if needed:
export REDIS_URL=redis://localhost:6379/6
```

**4. Build and run**

```bash
mvn clean package -DskipTests
java -jar target/gamevault.war
```

Visit `http://localhost:8080`

### Running Tests

```bash
mvn test
# 50 unit tests — no database or Redis required
```

## API Overview

| Module | Endpoint | Description |
|--------|----------|-------------|
| User | `POST /user/validate` | Verify email with code |
| User | `POST /user/sendMail` | Send verification email |
| User | `POST /user/findpassword` | Reset password |
| Game | `GET /game/{id}` | Get game details |
| Order | `POST /order/order` | Create an order |
| Order | `POST /order/{id}/pay` | Pay for an order |
| Order | `POST /order/{id}/cancel` | Cancel an order |

## License

MIT
