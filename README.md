# ZestGo-Restaurant

ZestGo is a food ordering web app built with Java Servlets, JSP and MySQL (TiDB Cloud).

## Features

- Register and login with BCrypt password hashing
- Login attempt limit: 5 failed tries lock the email and IP for 15 minutes
- Restaurant list and search
- Menu per restaurant
- Cart with add, update and remove
- Checkout with server-side field checks and menu price verification
- Order history and soft delete of orders
- Favorites
- Change password
- Installable PWA with offline service worker
- Responsive layout for phones

## Requirements

- JDK 17
- MySQL-compatible database (TiDB Cloud or MySQL 8)
- Servlet API 4.0 jar at `.github/build-tools/javax.servlet-api-4.0.1.jar` (CI downloads it)

The database driver `mysql-connector-j-9.7.0.jar` and `jbcrypt-0.4.jar` are in `src/main/webapp/WEB-INF/lib/`.

## Environment variables

| Name | Meaning |
| --- | --- |
| `DB_URL` | JDBC URL, for example `jdbc:mysql://HOST:4000/food_delivery_application?sslMode=VERIFY_IDENTITY&serverTimezone=UTC` |
| `DB_USERNAME` | Database user name (required) |
| `DB_PASSWORD` | Database password (required) |
| `PORT` | Port for the Docker start script (default `8080`) |

Do not put real values in the repository.

## Database tables

The app uses these tables in the database named in `DB_URL`:

- `register` (`register_id`, `name`, `email`, `address`, `password`, `role`)
- `food_app` (`RestaurantID`, `Name`, `CuisineType`, `DeliveryTime`, `Address`, `AdminUserID`, `Rating`, `IsActive`, `ImagePath`, `Price`)
- `menu` (`MenuID`, `RestaurantID`, `ItemName`, `Description`, `Price`, `Rating`, `ImagePath`)
- `favorites` (`userName`, `restaurantId`)
- `orders` (`orderId`, `customerName`, `mobile`, `address`, `paymentMethod`, `totalAmount`, `restaurantId`, `restaurantName`, `email`, `orderDate`, `isDeleted`)
- `orders_items` (`orderId`, `menuId`, `itemName`, `price`, `quantity`, `total`, `imagePath`)

Run `sql/performance_indexes.sql` once to add the performance indexes. It is safe to run again.

## Build

```sh
sh ./scripts/build-war.sh
```

This compiles the Java sources and builds `FoodApp.war` in the repository root.

## Run with Tomcat

Deploy `FoodApp.war` to Tomcat 9 as `ROOT.war` and set the environment variables above.

For Docker:

```sh
docker build -t zestgo .
docker run -e DB_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... -p 8080:8080 zestgo
```

On Render, set the same environment variables on the service. The `start.sh` script maps Render's `PORT` to Tomcat.

## Project layout

- `src/main/java/com/Food/Servlet`: servlets for login, register, menu, cart, checkout, orders, favorites and password change
- `src/main/java/com/Food/Model`: plain data classes
- `src/main/java/com/Food/DAO` and `DAOimpl`: data access
- `src/main/java/com/Food/utility`: database connection pool, HTML escaping and login attempt limiter
- `src/main/webapp`: JSP pages, styles, PWA files and images
- `sql/performance_indexes.sql`: database indexes
- `scripts/build-war.sh`: local and CI build script
