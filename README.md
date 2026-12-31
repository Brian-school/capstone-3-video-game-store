# Video Game Store

A full-stack online store for video games, consoles and gaming accessories. Shoppers can browse products, fill a cart and check out, and admins can manage what's for sale.

- **Backend:** Java 27, Spring Boot 4, Spring Security with JWT, Spring Data JPA, MySQL
- **Frontend:** plain HTML, CSS and JavaScript, with nothing to install or build. The frontend was vibecoded.

## Running with Docker

This starts the frontend, backend and database together. You only need Docker with Compose.

1. Make sure nothing else is using port 8080.
2. From the project root, run:

   ```
   docker compose up --build
   ```

3. Open <http://localhost:8080>.

The database is created with sample data the first time it starts.

- **Stop:** press `Ctrl+C`, or run `docker compose down`. Your data is kept.
- **Start over with a fresh database:** run `docker compose down -v`. This deletes all accounts, carts and orders.

## Running without Docker

You need **JDK 27**, **MySQL**, and **Python 3** (or any other simple web server) for the frontend.

1. **Create the database.** From the project root, run the script below, or open it in MySQL Workbench and run it there.

   ```
   mysql -u root -p < database/create_database_videogamestore.sql
   ```

   > Running this script again deletes the existing `videogamestore` database and recreates it.

2. **Set your MySQL login.** Update `spring.datasource.username` and `spring.datasource.password` in `src/backend/main/resources/application.properties` to match your MySQL setup.

3. **Start the backend.** Run `ECommerceApplication` from your IDE, or run this from the project root (`mvnw.cmd` on Windows). `JAVA_HOME` needs to point to JDK 27.

   ```
   ./mvnw spring-boot:run
   ```

   The API runs at <http://localhost:8080>.

4. **Start the frontend.** In a second terminal:

   ```
   cd src/frontend
   python3 -m http.server 3000
   ```

5. Open <http://localhost:3000>.

## Features

### Shopping
- Browse by category, search by name, and filter by price and subcategory
- Product pages with price, description and current stock
- A cart that is saved to your account, so it's still there the next time you sign in
- Stock levels that refresh every 10 seconds, with limits that stop you from ordering more than is available
- Checkout that creates an order, reduces stock, and shows a confirmation with shipping and the total. Shipping is a randomly generated placeholder for now.

### Accounts
- Register and sign in, with hashed passwords and JWT authentication
- A profile with your contact details and address, which is used as the shipping address at checkout

### Admin
- Add, edit and delete products and categories
- Admin actions are checked by the backend, so regular users can't perform them through the API either

To try the admin features, sign in with the sample account `admin` / `password`. There is also a regular sample account, `user` / `password`.

## Project structure

| Path | Contents |
|---|---|
| `src/backend` | Spring Boot API |
| `src/frontend` | Website |
| `database` | Script that creates the database and sample data |
| `Dockerfile`, `docker-compose.yml` | Docker setup |

## API overview

| Endpoint | Purpose | Access |
|---|---|---|
| `POST /register`, `POST /login` | Create an account, sign in | Everyone |
| `GET /products`, `GET /categories` | Browse the store | Everyone |
| `POST`, `PUT`, `DELETE` on `/products` and `/categories` | Manage the store | Admins |
| `/cart` | View, change and clear your cart | Signed-in users |
| `/profile` | View and update your profile | Signed-in users |
| `POST /orders` | Check out | Signed-in users |
