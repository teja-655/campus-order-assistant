# Autonomous Campus Store Order Assistant (Android Java)

**Course:** OOPs with Java Laboratory (`1BAIL306`) — III Semester  
**Department:** Artificial Intelligence & Machine Learning, DSCE, Bengaluru  
**Student:** G Keshav Teja (`1DS25AI032`)  
**Guide:** Dr. Aruna M G

---

## What Was Built

An individual Android mobile app in **Java 17** using **Android Studio / Gradle**, **Material Components**, and **SQLite (`campus_store.db` v2)**:

- **15 Campus Store Items (`P101`–`P115`)** across `Stationery`, `Apparel`, `Electronics`, `Books`, and `Accessories` with custom studio artwork (`ProductArtwork`)
- **Product Quick-View & Quantity Stepper:** Tap any product card to view description, stock, adjust quantity (`-` / `+`), add to Shopping Bag, or ask Campus AI
- **Shopping Bag & Student Promo Codes:** Tap the top-right bag button to edit quantities, apply `DSCE10` (10% off) or `CAMPUS50` (Rs. 50 off Rs. 500+), and check out multiple items via `CreateOrderTool`
- **Persistent Wishlist (`Saved`) & Order Timeline:** Saved items and orders persist in SQLite (`wishlist`, `cart`, `orders`, `products`), and tapping any order card opens a visual step-by-step tracking timeline
- **Interactive Offline AI Assistant (`8` Polymorphic Tools):**
  - `search_products`, `check_inventory`, `create_order`, `track_order`, `cancel_order`, `process_refund`, `recommend_products`, `order_insights`
  - Understands budget filters (`"items under 500"`), comparisons (`"compare mouse and usb hub"`), lab/exam recommendations, order spend insights, promo codes (`DSCE10` / `CAMPUS50`), typos (`"notbook"`, `"calci"`), pronouns (`"order 2 of those"`), policy/small talk Q&A, typing indicator, and dynamic follow-up suggestion chips
- **24 JUnit 4 Unit Tests:** Across `ModelAndExceptionTest` (5), `ToolRegistryAndToolsTest` (9), and `OrderAssistantAgentTest` (10)

## How to Run & Verify in Android Studio

1. Open `CampusOrderAssistant` in **Android Studio** and let Gradle sync.
2. Run unit tests: right-click `app/src/test/java/com/dsce/aiml/orderassistant` → **Run 'Tests in orderassistant'** (24 tests).
3. Click **▶ Run** to deploy to your emulator or Android phone.
4. *(Tip)* Open top-right menu → **Reset Demo Data** before presenting to load fresh catalog stock, wishlist, cart, and sample orders (`10481`–`10483`).
