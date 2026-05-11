# PricePulse: Smart Price Tracker

**CSE215L Project Report**  
**Student:** Nazmul Karim Abir  
**Course:** CSE215L - Programming Language II  
**Project Type:** Java OOP Lab Project  

## Objective

PricePulse is a JavaFX-based smart price tracking application designed to help users search products, compare prices, identify the best deals, and track their search history. The project demonstrates core object-oriented programming concepts such as encapsulation, inheritance, method overloading, method overriding, abstraction using an interface, custom exception handling, file-based data storage, and graphical user interface development.

The main objective of this project is to build a practical product comparison system where users can log in, search for products such as laptops, phones, and books, view product details, compare prices from different sources, and receive loyalty-based discounts depending on their search activity.

## Tools and Frameworks Used

| Tool / Framework | Purpose |
|---|---|
| Java 21 | Main programming language |
| JavaFX 21 | Graphical user interface |
| Maven | Project build and dependency management |
| Gson | Reading and writing JSON data |
| JSON Files | Storing users, search history, and cached product data |
| Apify API / Mock API | Product search and marketplace data source |
| IntelliJ IDEA | Development environment |

## Methodology

The project was developed using a modular OOP design. The `models` package stores core data classes such as `Product`, `User`, and `SearchHistoryEntry`. The `Product` class works as the superclass, while `LaptopProduct`, `PhoneProduct`, and `BookProduct` extend it as subclasses. This satisfies the requirement of one superclass and at least three subclasses.

The `services` package contains the main business logic. `AuthService` handles login and registration, `PriceAnalysisService` compares prices and calculates deal rankings, `HistoryService` stores search records, and `CacheService` saves searched products into JSON files. The `ApiService` interface provides abstraction, and both `MockApiService` and `ApifyApiService` implement it.

The `ui` package contains JavaFX screens such as login, signup, dashboard, and product details panels. Custom exception classes are used to handle abnormal situations such as invalid login, invalid search, API failure, and JSON data problems.

## UML Diagram

```mermaid
classDiagram
    class ApiService {
        <<interface>>
        +searchProducts(String query) List~Product~
    }

    class Product {
        -String title
        -double price
        -String category
        -String siteName
        +getEffectivePrice() double
        +getProductType() String
        +computeDealScore() double
        +getLoyaltyAdjustedPrice(User user) double
    }

    class LaptopProduct {
        -String processor
        -String ram
        -String storage
        +getProductType() String
        +getFormattedSummary() String
    }

    class PhoneProduct {
        -String screenSize
        -int batteryMah
        -boolean has5G
        +getProductType() String
        +getFormattedSummary() String
    }

    class BookProduct {
        -String author
        -String isbn
        -String publisher
        +getProductType() String
        +getFormattedSummary() String
    }

    class User {
        -String username
        -String password
        -int searchCount
        +hashPassword(String password) String
        +verifyPassword(String password) boolean
        +getLoyaltyTier() String
        +getLoyaltyDiscountPercent() double
    }

    class SearchHistoryEntry {
        -String query
        -String timestamp
        -int resultCount
        +getDisplaySummary() String
    }

    class AuthService {
        +login(String username, String password) User
        +register(String username, String password) boolean
        +register(String username, String password, String fullName) boolean
    }

    class PriceAnalysisService {
        +findBestPrice(List~Product~ products) Optional~Product~
        +rankByDealScore(List~Product~ products) List~Product~
        +averagePriceBySite(List~Product~ products) Map
    }

    class HistoryService {
        +addEntry(String query, int resultCount)
        +getHistory() List~SearchHistoryEntry~
    }

    class CacheService {
        +saveToCache(String query, List~Product~ products)
        +loadFromCache(String query) List~Product~
    }

    class MockApiService
    class ApifyApiService

    Product <|-- LaptopProduct
    Product <|-- PhoneProduct
    Product <|-- BookProduct
    ApiService <|.. MockApiService
    ApiService <|.. ApifyApiService
    AuthService --> User
    HistoryService --> SearchHistoryEntry
    PriceAnalysisService --> Product
    CacheService --> Product
```

## Functions and Features

| Feature | Description |
|---|---|
| User Login and Signup | Users can create an account and log in securely. Passwords are stored as SHA-256 hashes instead of plain text. |
| Product Search | Users can search products by name, brand, category, or specifications. |
| Price Comparison | The application compares product prices and detects the best available price. |
| Deal Label System | Products are labeled as HOT DEAL, GOOD DEAL, FAIR DEAL, REGULAR, or BEST PRICE based on discount and ranking. |
| Loyalty Discount | Users receive discounts based on total search count. More searches unlock better loyalty tiers. |
| Product Details | The system displays detailed product information for laptops, phones, and books. |
| Search History | Previous searches are saved with query, time, result count, platform, and username. |
| JSON File Storage | User data, history data, and cached search results are stored in JSON files. |
| Custom Exceptions | Invalid login, invalid search, API request, and JSON data errors are handled using custom exception classes. |
| JavaFX Interface | The project includes a modern graphical interface with login, signup, dashboard, table view, charts, and details panel. |

## Snippets of Console Running the Project

```text
$ mvn clean javafx:run
[INFO] Scanning for projects...
[INFO] Building PricePulse 1.0-SNAPSHOT
[INFO] --- javafx-maven-plugin:0.0.8:run ---
PricePulse - Smart Price Tracker
Login screen loaded successfully.
Dashboard opened after successful login.
Product search completed and results displayed in the table.
Search history saved in data/history.json.
```

Suggested screenshots to include in the final submitted report:

1. Login screen  
2. Signup screen  
3. Dashboard with product search results  
4. Product details panel  
5. JSON data file or console run command  

## Major Function Code Snippets

### 1. Best Price Calculation

```java
public Optional<Product> findBestPrice(List<Product> products) {
    if (products == null || products.isEmpty()) return Optional.empty();
    return products.stream()
            .filter(Product::isInStock)
            .min(Comparator.comparingDouble(Product::getEffectivePrice));
}
```

This function finds the cheapest in-stock product by comparing each product's effective price.

### 2. Deal Score Calculation

```java
public double computeDealScore() {
    double discScore = Math.min(getDiscountPercent() * 2.5, 50.0);
    double ratingScore = (rating / 5.0) * 30.0;
    double availScore = isInStock() ? 20.0 : 0.0;
    return Math.min(discScore + ratingScore + availScore, 100.0);
}
```

This method calculates a score out of 100 using discount percentage, rating, and stock availability.

### 3. Method Overriding in Subclass

```java
@Override
public String getProductType() {
    return "Laptop";
}
```

The subclasses override `getProductType()` to return their own product type, such as Laptop, Phone, or Book.

### 4. Method Overloading in AuthService

```java
public boolean register(String username, String password) {
    return registerCore(username, password, null, null);
}

public boolean register(String username, String password, String fullName) {
    return registerCore(username, password, fullName, null);
}
```

These overloaded methods allow user registration with different sets of information.

## OOP Requirement Coverage

| Requirement | Implementation |
|---|---|
| Superclass and subclasses | `Product` is the superclass. `LaptopProduct`, `PhoneProduct`, and `BookProduct` are subclasses. |
| At least two packages | The project uses multiple packages: `models`, `services`, `ui`, `exceptions`, `utils`, and `config`. |
| Encapsulation | Class fields are private and accessed through getters and setters. |
| Method overloading | `AuthService.register()` and `HistoryService.addEntry()` are overloaded. |
| Method overriding | Product subclasses override `getProductType()` and `toString()`. |
| Abstraction using interface | `ApiService` is an interface implemented by `MockApiService` and `ApifyApiService`. |
| Custom exception | `InvalidLoginException`, `InvalidSearchException`, `ApiRequestException`, and `JsonDataException` are custom exceptions. |
| File storage | Data is stored in `users.json`, `history.json`, and cache JSON files. |
| JavaFX / Swing UI | JavaFX is used for the graphical user interface. |

## Uses

PricePulse can be used by students, customers, and small business users to compare product prices before purchasing. It helps users find discounts, check product availability, compare different marketplaces, and maintain a history of searched items. The loyalty system also demonstrates how real applications reward frequent users with discounts.

## Limitations

The application depends on available product data from APIs or mock data, so prices may not always be real-time. JSON file storage is suitable for a lab project or small-scale use, but a database would be better for a larger multi-user system. The project focuses on product searching, comparison, history, and loyalty discounts; it does not include online payment, full inventory management, or invoice printing.

## Contribution

| Name | Work Done | Contribution |
|---|---|---|
| Nazmul Karim Abir | Project idea, OOP class design, JavaFX UI, authentication, product models, price analysis, search history, JSON storage, exception handling, testing, and report preparation | 100% |

## Conclusion

PricePulse successfully fulfills the CSE215L lab project requirements by combining Java OOP principles with a practical JavaFX application. The project includes a superclass with three subclasses, multiple packages, encapsulation, overloading, overriding, interface-based abstraction, custom exception handling, file-based storage, and a graphical user interface.

Through this project, I gained practical experience in designing a modular Java application, managing data using JSON files, handling exceptional cases, and building a user-friendly interface. Overall, PricePulse is a complete lab-level application that demonstrates both programming concepts and real-world usefulness through smart product search and price comparison.
