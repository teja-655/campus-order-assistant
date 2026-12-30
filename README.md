<div align="center">

# Campus Order Assistant

**Autonomous Campus Store Android App with an Offline Tool-Calling AI Assistant**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Language-Java%2017-ED8B00?logo=openjdk&logoColor=white)
![Database](https://img.shields.io/badge/Database-SQLite%20(v2)-003B57?logo=sqlite&logoColor=white)
![UI](https://img.shields.io/badge/UI-Material%20Components-111111)
![Tests](https://img.shields.io/badge/JUnit%204-24%20Passed-2E7D32?logo=junit5&logoColor=white)
![Min%20SDK](https://img.shields.io/badge/API-24--34-5B62F4)

*A clean, minimalist Android e-commerce app built in Java 17 where an offline Reason–Act–Observe AI agent helps students discover campus essentials, compare items, apply promo codes, place orders, track deliveries, and manage cancellations/refunds safely.*

</div>

---

## About Me & Course Context

| Detail | Information |
| :--- | :--- |
| **Developer / Student** | **G Keshav Teja** (`1DS25AI032`) |
| **Program** | B.E. — III Semester, Artificial Intelligence & Machine Learning |
| **Institution** | Dayananda Sagar College of Engineering (DSCE), Bengaluru |
| **Course** | OOPs with Java Laboratory (`1BAIL306`) — Micro Project |
| **Faculty Guide** | Dr. Aruna M G |
| **GitHub** | [@teja-655](https://github.com/teja-655) |

---

## What This Project Is Mainly About

Campus students regularly buy notebooks, hoodies, electronics, lab manuals, and accessories from their college store—and then need to check availability, track deliveries, cancel mistaken orders, or ask for refunds. Standard static shopping apps only let you tap rigid menus, while naive chatbots lack validation and can accidentally place or cancel orders without asking.

**Campus Order Assistant** solves both problems in one Android app:
1. **Minimalist Campus Storefront** — A clean, editorial-style catalog (`Discover`), persistent wishlist (`Saved`), shopping bag with student promo codes, and visual order tracking timeline.
2. **Offline Autonomous AI Assistant** — A bounded **Reason–Act–Observe** agent (`OrderAssistantAgent`) that parses natural-language requests (even with typos, pronouns, or budget constraints), dispatches **8 polymorphic Java tools** through a central `ToolRegistry`, pauses for **explicit user confirmation** before any state-changing action, and logs every call in an auditable history.
3. **Clean OOP Architecture** — Domain logic, tools, agent planning, and data repositories are completely decoupled from Android UI views, allowing the exact same store engine to run on **SQLite** in the app and **in-memory repositories** in fast **JVM JUnit 4 unit tests**.

---

## App Screenshots

> *These screenshots showcase the minimalist UI design captured from the Android Emulator (`Medium_Phone_API_37.0`). The current committed codebase further expands the catalog from 7 to 15 items (`P101`–`P115`), adds a shopping bag with promo codes, product quick-view sheets, order tracking timelines, and 8 AI tools.*

### Storefront & Smart Filtering

| Discover Catalog (2-Column Grid) | Category Filtering & Sold-Out Badge |
| :---: | :---: |
| <img src="docs/screenshots/discover_catalog.png" width="260" alt="Discover Catalog Screen" /> | <img src="docs/screenshots/electronics_filter.png" width="260" alt="Electronics Category Filter" /> |

### Offline AI Assistant & Confirmation Guardrails

| Multi-Step Tool Trace & Confirm Guardrail | Order Placed with `[TOOL CALLED]` Trace |
| :---: | :---: |
| <img src="docs/screenshots/ai_assistant_confirm.png" width="260" alt="AI Assistant Confirmation Guardrail" /> | <img src="docs/screenshots/ai_assistant_order.png" width="260" alt="AI Assistant Order Execution" /> |

### Orders Summary & Tool Audit Log

| My Orders & SQLite Order Summary | Tool Execution Audit Log |
| :---: | :---: |
| <img src="docs/screenshots/my_orders.png" width="260" alt="My Orders Screen" /> | <img src="docs/screenshots/audit_log.png" width="260" alt="Tool Execution Audit Log" /> |

---

## Bundled Studio Product Artwork (`P101`–`P107`)

Custom studio photography bundled in `app/src/main/res/drawable-nodpi/` alongside crisp vector artwork for `P108`–`P115` (`ProductArtwork.java`):

<p align="center">
  <img src="app/src/main/res/drawable-nodpi/prod_p101_notebook.jpg" width="105" alt="DSCE Spiral Notebook" />
  <img src="app/src/main/res/drawable-nodpi/prod_p102_hoodie.jpg" width="105" alt="Blue Runner Campus Hoodie" />
  <img src="app/src/main/res/drawable-nodpi/prod_p103_mouse.jpg" width="105" alt="Wireless Optical Mouse" />
  <img src="app/src/main/res/drawable-nodpi/prod_p104_usbc_hub.jpg" width="105" alt="USB-C 6-in-1 Hub" />
  <img src="app/src/main/res/drawable-nodpi/prod_p105_lab_manual.jpg" width="105" alt="Java OOP Lab Manual Print" />
  <img src="app/src/main/res/drawable-nodpi/prod_p106_keyboard.jpg" width="105" alt="Mechanical Gaming Keyboard" />
  <img src="app/src/main/res/drawable-nodpi/prod_p107_bottle.jpg" width="105" alt="Insulated Steel Water Bottle" />
</p>

---

## Key Features

- **15-Item Campus Store Catalog (`P101`–`P115`)** across 5 categories: `Stationery`, `Apparel`, `Electronics`, `Books`, and `Accessories` with real-time stock status and `Sold Out` badges.
- **Product Quick-View Sheet & Quantity Stepper:** Tap any product card to view its full description, stock count, adjust quantity (`-` / `+`), add to the shopping bag, or ask Campus AI about it.
- **Shopping Bag & Student Promo Codes:** Manage multiple items, update quantities, apply promo codes (**`DSCE10`** for 10% off, **`CAMPUS50`** for Rs. 50 off orders of Rs. 500+), and check out directly through `CreateOrderTool`.
- **Persistent Wishlist (`Saved`) & Order Timeline:** Save favorites in SQLite, view all orders in `My Orders` with live totals, and tap any order card to open a step-by-step tracking timeline.
- **Interactive Offline AI Assistant:**
  - Handles fuzzy typos (`"notbook"`, `"calci"`), synonyms, budget queries (`"items under 500"`), side-by-side comparisons (`"compare mouse and usb hub"`), lab/exam recommendations, order spend insights, promo codes, and policy/small-talk Q&A.
  - Remembers session context (pronouns like `"order 2 of those"`, last referenced order ID).
  - Enforces safety guardrails: positive-quantity validation, out-of-stock alternative suggestions, `SHIPPED` cancellation rejection, inline **Confirm / Cancel** prompts, `MAX_STEPS = 5` loop cap, and a timestamped **Tool Execution Audit Log**.
- **One-Tap Demo Reset:** Open the top menu → **Reset Demo Data** to restore fresh seeded catalog stock, empty cart/wishlist, and sample orders (`#10481`–`#10483`).

---

## Architecture & Agent Loop

The app follows a clean layered architecture separating UI, AI planning, polymorphic tools, and persistence:

```mermaid
flowchart LR
    UI["Android UI Layer<br/>(MainActivity, Adapters,<br/>Bottom Sheets, ExecutorService)"]
    Agent["Agent Loop Layer<br/>(OrderAssistantAgent,<br/>OfflineToolPlanner, MAX_STEPS=5)"]
    Registry["Tool Registry<br/>(Polymorphic Dispatch +<br/>Timestamped Audit Log)"]
    Tools["8 Concrete Store Tools<br/>search, inventory, create, track,<br/>cancel, refund, recommend, insights"]
    Repo["Repository Interfaces<br/>(SQLite v2 on Android /<br/>InMemory in JUnit 4 Tests)"]

    UI --> Agent
    Agent --> Registry
    Registry --> Tools
    Tools --> Repo
    Repo --> UI
```

**How each user message is processed:**
1. **Reason** — `OfflineToolPlanner` analyzes intent, previous tool observations, active confirmation state, and remembered `lastOrderId` / `lastProductId`.
2. **Act** — Proposes a `ToolCall` executed polymorphically via `ToolRegistry.run(...)` on a background `ExecutorService`.
3. **Observe** — Captures structured `ToolResult` data or handles domain exceptions (`OutOfStockException`, `OrderNotFoundException`, `InvalidOrderStateException`, `InvalidToolInputException`).
4. **Guardrail Check** — Pauses before calling `create_order`, `cancel_order`, or `process_refund` and asks the user via inline **Confirm / Cancel** buttons.
5. **Respond & Sync** — Renders `[TOOL CALLED]` trace badges, follow-up quick-reply chips, and refreshes the SQLite-backed Store, Cart, and Orders views on the main thread.

---

## Implemented Polymorphic Tools (`8` Tools)

| Tool Name | Class | Purpose & Validation |
| :--- | :--- | :--- |
| `search_products` | `SearchProductsTool` | Searches products by keyword, category, ID, synonym, or fuzzy typo match using Java Streams. |
| `check_inventory` | `CheckInventoryTool` | Checks real-time stock, calculates promo discounts (`PromoPricing`), and suggests in-stock alternatives. |
| `create_order` | `CreateOrderTool` | Validates stock, deducts inventory, applies promo code, and persists a new `PLACED` order. |
| `track_order` | `TrackOrderTool` | Returns live order status, total, creation date, and ETA; throws `OrderNotFoundException` if missing. |
| `cancel_order` | `CancelOrderTool` | Cancels only `PLACED` orders and restores stock; throws `InvalidOrderStateException` if shipped/delivered. |
| `process_refund` | `ProcessRefundTool` | Issues refunds only for `CANCELLED` or `DELIVERED` orders and updates status to `REFUNDED`. |
| `recommend_products` | `RecommendProductsTool` | Supports budget filtering, sorting (cheapest/expensive), sold-out lookup, lab/exam picks, and side-by-side comparisons. |
| `order_insights` | `OrderInsightsTool` | Summarizes order history, total spend, active/cancellable/refundable orders using Streams. |

---

## OOP Concepts Demonstrated (`1BAIL306`)

| Concept | Where It Is Applied |
| :--- | :--- |
| **Classes, Encapsulation & Constructor Chaining (`this(...)`)** | `Product`, `Order`, `ChatMessage`, `CartItem`, `PendingAction` |
| **Inheritance, Overloading & Overriding (`@Override`)** | `AbstractStoreTool` base class, overloaded `ProductRepository.search(...)` and `ToolPlanner.planNext(...)`, 8 tool subclasses |
| **Interfaces & Dynamic Polymorphism** | `Tool`, `ToolPlanner`, `Repository<T, ID>` dispatched dynamically via `ToolRegistry` |
| **User-Defined Checked Exceptions** | `AssistantException` hierarchy: `InvalidToolInputException`, `OutOfStockException`, `OrderNotFoundException`, `InvalidOrderStateException` |
| **Generics & Collections** | `Repository<T, ID>`, `Map<String, Tool>`, `List<Product>`, `List<Order>`, `Set<String>` |
| **Functional Programming & Streams API** | `ProductSearchMatcher`, stream filters/sorters/aggregators, `Consumer<String>` audit logger |
| **Multithreading** | Background `ExecutorService` + `Handler(Looper.getMainLooper())` UI updates in `MainActivity` |
| **Android GUI & Event Handling** | Custom bottom navigation bar with floating AI trigger, `RecyclerView` adapters, bottom sheets, chips, popup menus, and inline guardrail buttons |
| **SQLite Database CRUD (`campus_store.db` v2)** | `StoreDatabaseHelper`, `SqliteProductRepository`, `SqliteOrderRepository` |
| **Unit Testing (JUnit 4)** | 24 automated tests across `ModelAndExceptionTest`, `ToolRegistryAndToolsTest`, and `OrderAssistantAgentTest` |

---

## Database Schema (`campus_store.db` v2)

| Table | Columns | Purpose |
| :--- | :--- | :--- |
| `products` | `id` (PK), `name`, `category`, `price`, `stock`, `description` | Stores the 15 seeded items and live inventory counts |
| `orders` | `order_id` (PK), `product_id`, `product_name`, `quantity`, `unit_price`, `total_amount`, `promo_code`, `status`, `created_date`, `expected_delivery_date` | Persists placed, shipped, delivered, cancelled, and refunded orders |
| `wishlist` | `product_id` (PK) | Saves favorited items for the **Saved** tab |
| `cart` | `product_id` (PK), `quantity` | Persists multi-item shopping bag quantities |

---

## Project Structure

```text
CampusOrderAssistant/
├── app/src/main/java/com/dsce/aiml/orderassistant/
│   ├── agent/       # OrderAssistantAgent, OfflineToolPlanner, ToolPlanner, PlanStep, ToolCall, AgentResponse
│   ├── exception/   # AssistantException + 4 domain-specific checked exceptions
│   ├── model/       # Product, Order, OrderStatus, CartItem, ChatMessage, PendingAction, ToolResult
│   ├── repository/  # Generic Repository, ProductRepository, OrderRepository, ProductSearchMatcher, CatalogSeedData, InMemory*
│   ├── storage/     # StoreDatabaseHelper (SQLite v2), SqliteProductRepository, SqliteOrderRepository
│   ├── tool/        # Tool, AbstractStoreTool, ToolRegistry, PromoPricing + 8 concrete tools
│   └── ui/          # MainActivity, ProductAdapter, OrderAdapter, ChatAdapter, CartAdapter, ProductArtwork
├── app/src/main/res/
│   ├── drawable-nodpi/  # Studio product photography (P101–P107)
│   ├── drawable/        # Vector product art (P108–P115), icons, pill shapes, chat bubbles
│   ├── layout/          # Main screen, grid/list cards, bottom sheets (cart, detail, order timeline)
│   ├── menu/            # Overflow menu (Audit Log, Reset Demo Data)
│   └── values/          # colors.xml, strings.xml, themes.xml
├── app/src/test/java/com/dsce/aiml/orderassistant/
│   ├── ModelAndExceptionTest.java     # 5 tests
│   ├── ToolRegistryAndToolsTest.java  # 9 tests
│   └── OrderAssistantAgentTest.java   # 10 tests
└── docs/screenshots/                  # UI showcase images rendered in this README
```

---

## Tech Stack

- **Language:** Java 17
- **Build System:** Gradle 8.7 / Android Gradle Plugin 8.5.2
- **Android SDK:** `minSdk 24` (Android 7.0) · `compileSdk 34` · `targetSdk 34`
- **Libraries:** AndroidX AppCompat `1.7.0`, Material Components `1.12.0`, ConstraintLayout `2.1.4`, RecyclerView `1.3.2`, CardView `1.0.0`
- **Persistence:** SQLite (`SQLiteOpenHelper`, local on-device)
- **Testing:** JUnit `4.13.2`

---

## Getting Started

1. **Clone the repository**
   ```bash
   git clone https://github.com/teja-655/campus-order-assistant.git
   ```
2. **Open in Android Studio**
   - Click **File → Open** and select the `CampusOrderAssistant` folder.
   - Wait for **Gradle Sync** to finish.
   - *Note:* If Android Studio prompts about a missing Gradle wrapper JAR, accept its prompt or run `gradle wrapper` once in the Terminal tab and sync again.
3. **Run the Unit Tests (24 Tests)**
   - Right-click `app/src/test/java/com/dsce/aiml/orderassistant` → **Run 'Tests in orderassistant'**.
   - Or run `:app:testDebugUnitTest` from Gradle.
4. **Run the App**
   - Select an Android Emulator (API 24–34+) or connected phone and click **▶ Run**, **or** build an APK via **Build → Build Bundle(s) / APK(s) → Build APK(s)** (`:app:assembleDebug`).

### Quick Demo Flow to Try
- Browse **Discover**, tap a category pill (`Electronics`, `Stationery`, `Apparel`, `Books`, `Accessories`), or tap the heart icon to save items to **Saved**.
- Tap any product card to open the quick-view sheet, adjust quantity, and add to your **Shopping Bag** — try applying promo code **`DSCE10`** or **`CAMPUS50`**.
- Open the center **AI Chat** button and try:
  - `"items under 500"` — budget recommendation tool
  - `"compare mouse and usb hub"` — side-by-side comparison
  - `"order 2 spiral notebooks"` → **Confirm** — full tool chain + guardrail
  - `"tell me about wireless mouse"` → `"order 2 of those with DSCE10"` — context memory + promo code
  - `"cancel 10482"` — `SHIPPED` cancellation rejection guardrail
  - `"show my orders"` — spend & order insights
- Tap the top-left grid menu (or **⋮**) → **Audit Log** to inspect every recorded tool call, or **Reset Demo Data** to start fresh.

---

## Testing

All **24 JUnit 4 unit tests** pass (`0 failed`, `0 skipped`) covering:
- **`ModelAndExceptionTest` (5 tests)** — constructor chaining, validation, lifecycle rules, and custom exceptions
- **`ToolRegistryAndToolsTest` (9 tests)** — tool dispatch, audit logging, fuzzy/synonym search, promo calculations, inventory updates, and error handling
- **`OrderAssistantAgentTest` (10 tests)** — multi-step tool chains, confirmation/decline guardrails, pronoun context memory, budget/compare/insights flows, policy Q&A, and `MAX_STEPS = 5` loop protection

---

## Future Enhancements

- Plug in a cloud LLM planner (e.g., Gemini API) behind the existing `ToolPlanner` interface alongside the offline planner.
- Integrate UPI payments and push notifications for shipment status updates.
- Sync SQLite data with a REST/Spring Boot backend for multi-device campus store accounts.
- Add Espresso UI tests to complement the 24 JVM unit tests.

---

<div align="center">
  <sub>Built by <strong>G Keshav Teja (1DS25AI032)</strong> · Department of AI &amp; ML, DSCE Bengaluru · <code>1BAIL306</code> OOPs with Java Laboratory</sub>
</div>
