# Library Management System

In-memory Java 17 library system: catalogue, patrons, lending and inventory, plus multi-branch transfers, reservations with notifications and recommendations. No external dependencies.

## Getting started

### Prerequisites

- JDK 17 to 21 (check with `java -version`)
- Git
- An internet connection for the first build

Gradle does not need to be installed: the included wrapper downloads it.

### Run

```bash
git clone https://github.com/<username>/library-management-system.git
cd library-management-system
```

| Task          | Windows (PowerShell)        | macOS / Linux           |
| ------------- | --------------------------- | ----------------------- |
| Run the demo  | `.\gradlew.bat run`         | `./gradlew run`         |
| Run the tests | `.\gradlew.bat clean check` | `./gradlew clean check` |

A successful test run prints `All tests passed` and `BUILD SUCCESSFUL`.

To run the demo with plain `java`, build first:

```powershell
.\gradlew.bat build
java -cp build\classes\java\main org.airtribe.library.Main
```

On macOS / Linux:

```bash
./gradlew build
java -cp build/classes/java/main org.airtribe.library.Main
```

In IntelliJ IDEA: open the project folder, wait for the Gradle sync, then run `Main.java`.

## Using the demo

`Main` is a scripted walkthrough, not an interactive menu. It sets up two branches, three books and two patrons, then searches, checks out, reserves, returns (which notifies the waiting patron), transfers a book, prints recommendations and shows a rejected checkout.
 
Run it with `.\gradlew.bat run` (Windows) or `./gradlew run` (macOS / Linux). It takes no input: `Main` runs a fixed script and prints the results.
 
| Step | What happens | Look for in the output |
|---|---|---|
| 1. Setup | Adds branches `CEN` and `EAST`, three books, one copy of each at `CEN`, and patrons `P1` and `P2` | `Added branch`, `Added book`, `Added copy`, `Added patron` |
| 2. Search | Searches titles for "java" | `Search 'java': [...]` |
| 3. Checkout | `P1` borrows Effective Java | `Checkout L1: C1 to P1` |
| 4. Reserve | `P2` reserves the borrowed book | `Reservation R1 created for P2` |
| 5. Return | `P1` returns it and `P2` is notified | `Return L1`, `NOTIFY patron P2` |
| 6. Collect | `P2` borrows the held copy | `Reservation R1 FULFILLED`, `Checkout L2` |
| 7. Transfer | Dune moves from `CEN` to `EAST` | `Dispatched C3`, `Received C3` |
| 8. Reports | Shows history, borrowed count and recommendations | `History P1`, `Borrowed at CEN`, `Recommended for P1` |
| 9. Rejected request | `P1` asks for Dune at `CEN` after it has moved | `Handled: No available copy ...` |
 
The `WARNING` line before `Handled` is expected: it is the log entry for the rejected request. Dates depend on the day you run it.
 
To try your own scenario, edit `src/main/java/org/airtribe/library/Main.java` and run it again.

## Using the library in code

`Library` is the entry point. Replace the body of `Main.main` with this to try it:

```java
Library library = new Library(java.time.Clock.systemDefaultZone());
var inventory = library.inventory();
var lending = library.lending();

// Set up branches, a book, a copy and patrons
inventory.addBranch(new Branch("CEN", "Central"));
inventory.addBranch(new Branch("EAST", "East"));
inventory.addBook(new Book("9780134685991", "Effective Java", "Joshua Bloch", 2018, "Programming"));
BookCopy copy = inventory.addCopy("9780134685991", "CEN");
library.patrons().add("P1", "Asha", "asha@example.com", java.util.Set.of("Programming"));
library.patrons().add("P2", "Ravi", "ravi@example.com", java.util.Set.of());

// Search by TITLE, AUTHOR or ISBN
inventory.search(SearchType.AUTHOR, "bloch");

// Lend, reserve and return
lending.checkout("P1", "9780134685991", "CEN");
lending.reserve("P2", "9780134685991", "CEN");
lending.returnCopy(copy.id());                      // P2 is notified
lending.checkout("P2", "9780134685991", "CEN");
lending.history("P1");

// Transfer an available copy between branches
lending.returnCopy(copy.id());
inventory.dispatchTransfer(copy.id(), "EAST");
inventory.receiveTransfer(copy.id());

// Recommendations (up to 3 unread titles)
library.recommendations().recommend("P2", 3);
```

Imports needed (already present in `Main`, apart from any your IDE suggests):

```java
import org.airtribe.library.model.*;
import org.airtribe.library.search.SearchType;
```

Rule violations throw `BusinessRuleException`, unknown ids throw `EntityNotFoundException` (both extend `LibraryException`), and invalid input throws `IllegalArgumentException`.

## Features

| Requirement                       | Where                                        |
| --------------------------------- | -------------------------------------------- |
| Add, update, remove, search books | `InventoryService`, `search` package         |
| Patrons and borrowing history     | `PatronService`, `LendingService.history`    |
| Checkout and return               | `LendingService`                             |
| Available and borrowed inventory  | `InventoryService.copiesAt`                  |
| Branches and transfers            | `dispatchTransfer`, `receiveTransfer`        |
| Reservations and notifications    | `ReservationService`, `NotificationListener` |
| Recommendations                   | `recommendation` package                     |

## Class diagram

```mermaid
classDiagram
    direction LR
    Library *-- InventoryService
    Library *-- PatronService
    Library *-- LendingService
    Library *-- ReservationService
    Library *-- RecommendationService

    InventoryService --> Book
    InventoryService --> BookCopy
    InventoryService --> Branch
    InventoryService --> CopyAvailabilityListener : publishes
    InventoryService ..> SearchStrategyFactory
    SearchStrategyFactory ..> SearchStrategy : creates

    PatronService --> Patron
    LendingService --> Loan
    LendingService --> InventoryService
    LendingService --> PatronService
    LendingService --> ReservationService
    ReservationService ..|> CopyAvailabilityListener
    ReservationService --> Reservation
    ReservationService --> InventoryService
    ReservationService --> PatronService
    ReservationService --> NotificationListener : notifies
    LoggingNotifier ..|> NotificationListener

    RecommendationService --> RecommendationStrategy
    RecommendationService --> LendingService
    ContentBasedStrategy ..|> RecommendationStrategy
    CollaborativeStrategy ..|> RecommendationStrategy
    PopularityStrategy ..|> RecommendationStrategy
    HybridStrategy ..|> RecommendationStrategy
    HybridStrategy o-- RecommendationStrategy

    Repository <|.. InMemoryRepository
    LibraryException <|-- EntityNotFoundException
    LibraryException <|-- BusinessRuleException

    Book "1" <-- "0..*" BookCopy : isbn
    Branch "1" <-- "0..*" BookCopy : branchId
    Patron "1" <-- "0..*" Loan
    BookCopy "1" <-- "0..*" Loan
    Patron "1" <-- "0..*" Reservation

    class Repository~T~ {
        <<interface>>
        +save(T)
        +findById(String)
        +findAll()
        +delete(String)
    }
    class Book {
        +isbn
        +title
        +author
        +publicationYear
        +genre
    }
    class BookCopy {
        -id
        -branchId
        -CopyStatus status
        +lend()
        +giveBack()
        +hold()
        +dispatchTo(branch)
    }
    class Patron {
        +id
        +name
        +email
        +preferredGenres
    }
```

## Design

**Title vs copy.** `Book` is the bibliographic record; `BookCopy` is a physical item with a branch and a status. A library can then own many copies of one ISBN.

**Copy lifecycle.** `AVAILABLE → BORROWED → AVAILABLE`, `AVAILABLE → ON_HOLD → BORROWED`, `AVAILABLE → IN_TRANSIT → AVAILABLE`. `BookCopy` rejects any other transition.

**Patterns**

- _Strategy_: search and recommendation algorithms.
- _Factory_: `SearchStrategyFactory`.
- _Observer_: copy availability drives reservations; reservations drive notifications.
- _Composite_: `HybridStrategy` combines strategies.
- _Repository_: hides storage from services.

**SOLID**

- _SRP_: one service per area of responsibility.
- _OCP_: new recommenders and notification channels are new classes, with no change to services. A new search type adds an enum value and a factory case.
- _LSP_: all strategies and listeners are interchangeable.
- _ISP_: listener and strategy interfaces have one method each.
- _DIP_: services depend on `Repository`, `Clock` and strategy or listener interfaces. `Library` wires the implementations.

**Recommendations.** 0.5 collaborative (Jaccard similarity between readers) + 0.4 content (author, genre, stated preferences) + 0.1 popularity (cold start). Each score is normalised first. Top-k selection uses a bounded heap, O(n log k). Books already borrowed are excluded.

**Logging.** `java.util.logging`: INFO for state changes, WARNING for rejected operations, SEVERE for notification failures. Patron names and emails are not logged.

## Rules and assumptions

- Loans last 14 days; at most 5 active loans; one copy of a title per patron.
- Holds are first come, first served, per pickup branch, and last 3 days. Call `expireHolds()` daily (checkout and reserve also call it).
- A title can be reserved at a branch only when the branch has copies and none is available.
- Copies are returned to their owning branch.
- ISBN format is checked, checksums are not.

## Limitations

Single-threaded, data lives in memory, and loan and reservation lookups are linear scans. A database-backed version would need indexed queries and transactions around checkout.
