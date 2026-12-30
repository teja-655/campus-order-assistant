package com.dsce.aiml.orderassistant.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dsce.aiml.orderassistant.R;
import com.dsce.aiml.orderassistant.agent.AgentResponse;
import com.dsce.aiml.orderassistant.agent.OfflineToolPlanner;
import com.dsce.aiml.orderassistant.agent.OrderAssistantAgent;
import com.dsce.aiml.orderassistant.exception.AssistantException;
import com.dsce.aiml.orderassistant.model.CartItem;
import com.dsce.aiml.orderassistant.model.ChatMessage;
import com.dsce.aiml.orderassistant.model.Order;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.Product;
import com.dsce.aiml.orderassistant.repository.OrderRepository;
import com.dsce.aiml.orderassistant.repository.ProductRepository;
import com.dsce.aiml.orderassistant.storage.SqliteOrderRepository;
import com.dsce.aiml.orderassistant.storage.SqliteProductRepository;
import com.dsce.aiml.orderassistant.storage.StoreDatabaseHelper;
import com.dsce.aiml.orderassistant.tool.CancelOrderTool;
import com.dsce.aiml.orderassistant.tool.CheckInventoryTool;
import com.dsce.aiml.orderassistant.tool.CreateOrderTool;
import com.dsce.aiml.orderassistant.tool.OrderInsightsTool;
import com.dsce.aiml.orderassistant.tool.ProcessRefundTool;
import com.dsce.aiml.orderassistant.tool.PromoPricing;
import com.dsce.aiml.orderassistant.tool.RecommendProductsTool;
import com.dsce.aiml.orderassistant.tool.SearchProductsTool;
import com.dsce.aiml.orderassistant.tool.ToolRegistry;
import com.dsce.aiml.orderassistant.tool.TrackOrderTool;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Main Android UI hosting Discover Catalog (15 items), Shopping Bag + Promos,
 * Smart Interactive AI Chat, Persistent Wishlist, and SQLite-backed Orders.
 */
public class MainActivity extends AppCompatActivity {

    private enum TabMode {
        DISCOVER,
        SEARCH,
        ASSISTANT,
        SAVED,
        ORDERS
    }

    private static final List<String> STARTER_CHIPS = Arrays.asList(
            "Recommend for Java Lab",
            "Items under Rs. 500",
            "Compare Mouse vs Hub",
            "Order 2 Notebooks",
            "Order Keyboard",
            "Active Promo Codes",
            "Show My Orders",
            "Track 10482"
    );

    private StoreDatabaseHelper dbHelper;
    private ProductRepository productRepository;
    private OrderRepository orderRepository;
    private ToolRegistry toolRegistry;
    private OrderAssistantAgent assistantAgent;

    private final ExecutorService workerExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private LinearLayout panelCatalog;
    private LinearLayout panelAssistant;
    private LinearLayout panelOrders;
    private LinearLayout layoutEmptyCatalog;

    private RecyclerView recyclerChat;
    private RecyclerView recyclerProducts;
    private EditText etChatInput;
    private EditText etSearchCatalog;
    private TextView tvOrdersSummary;
    private TextView tvOrdersTotalValue;
    private TextView tvCartBadge;
    private TextView tvEmptyCatalogTitle;
    private TextView tvEmptyCatalogSubtitle;
    private ChipGroup chipGroupQuickReplies;

    private ImageView ivNavDiscover;
    private TextView tvNavDiscover;
    private ImageView ivNavSearch;
    private TextView tvNavSearch;
    private ImageView ivNavSaved;
    private TextView tvNavSaved;
    private ImageView ivNavOrders;
    private TextView tvNavOrders;

    private final Map<TextView, String> categoryPills = new LinkedHashMap<>();
    private String selectedCategory = "All";
    private TabMode currentTab = TabMode.DISCOVER;
    private String activeCartPromoCode = "";

    private ChatAdapter chatAdapter;
    private ProductAdapter productAdapter;
    private OrderAdapter orderAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initBackend();
        initViews();
        initListeners();
        addWelcomeMessage();
        updateQuickReplyChips(STARTER_CHIPS);
        switchTab(TabMode.DISCOVER);
        refreshCatalogAndOrders();
        refreshCartBadge();
    }

    private void initBackend() {
        dbHelper = new StoreDatabaseHelper(this);
        productRepository = new SqliteProductRepository(dbHelper);
        orderRepository = new SqliteOrderRepository(dbHelper);

        toolRegistry = new ToolRegistry(Arrays.asList(
                new SearchProductsTool(productRepository),
                new CheckInventoryTool(productRepository),
                new CreateOrderTool(productRepository, orderRepository),
                new TrackOrderTool(orderRepository),
                new CancelOrderTool(orderRepository, productRepository),
                new ProcessRefundTool(orderRepository),
                new RecommendProductsTool(productRepository),
                new OrderInsightsTool(orderRepository)
        ));
        assistantAgent = new OrderAssistantAgent(toolRegistry, new OfflineToolPlanner());
    }

    private void initViews() {
        panelCatalog = findViewById(R.id.panelCatalog);
        panelAssistant = findViewById(R.id.panelAssistant);
        panelOrders = findViewById(R.id.panelOrders);
        layoutEmptyCatalog = findViewById(R.id.layoutEmptyCatalog);

        recyclerChat = findViewById(R.id.recyclerChat);
        etChatInput = findViewById(R.id.etChatInput);
        etSearchCatalog = findViewById(R.id.etSearchCatalog);
        tvOrdersSummary = findViewById(R.id.tvOrdersSummary);
        tvOrdersTotalValue = findViewById(R.id.tvOrdersTotalValue);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        tvEmptyCatalogTitle = findViewById(R.id.tvEmptyCatalogTitle);
        tvEmptyCatalogSubtitle = findViewById(R.id.tvEmptyCatalogSubtitle);
        chipGroupQuickReplies = findViewById(R.id.chipGroupQuickReplies);

        ivNavDiscover = findViewById(R.id.ivNavDiscover);
        tvNavDiscover = findViewById(R.id.tvNavDiscover);
        ivNavSearch = findViewById(R.id.ivNavSearch);
        tvNavSearch = findViewById(R.id.tvNavSearch);
        ivNavSaved = findViewById(R.id.ivNavSaved);
        tvNavSaved = findViewById(R.id.tvNavSaved);
        ivNavOrders = findViewById(R.id.ivNavOrders);
        tvNavOrders = findViewById(R.id.tvNavOrders);

        categoryPills.put(findViewById(R.id.catAll), "All");
        categoryPills.put(findViewById(R.id.catStationery), "Stationery");
        categoryPills.put(findViewById(R.id.catApparel), "Apparel");
        categoryPills.put(findViewById(R.id.catElectronics), "Electronics");
        categoryPills.put(findViewById(R.id.catBooks), "Books");
        categoryPills.put(findViewById(R.id.catAccessories), "Accessories");

        chatAdapter = new ChatAdapter((position, confirmed) -> {
            chatAdapter.markActionHandled(position);
            submitUserMessage(confirmed ? "yes" : "no");
        });
        recyclerChat.setLayoutManager(new LinearLayoutManager(this));
        recyclerChat.setAdapter(chatAdapter);

        productAdapter = new ProductAdapter(new ProductAdapter.OnProductActionListener() {
            @Override
            public void onProductDetailsClicked(Product product) {
                showProductDetailSheet(product);
            }

            @Override
            public void onQuickAddClicked(Product product) {
                if (product.getStock() <= 0) {
                    switchTab(TabMode.ASSISTANT);
                    submitUserMessage("order " + product.getName());
                    return;
                }
                addProductToBag(product, 1);
            }

            @Override
            public void onWishlistToggled(Product product, boolean saved) {
                dbHelper.setWishlisted(product.getId(), saved);
                if (currentTab == TabMode.SAVED) {
                    refreshCatalogOnly();
                }
                Toast.makeText(MainActivity.this,
                        saved ? "Saved " + product.getName() : "Removed from Saved",
                        Toast.LENGTH_SHORT).show();
            }
        });
        productAdapter.setWishlistIds(dbHelper.getWishlistIds());

        recyclerProducts = findViewById(R.id.recyclerProducts);
        recyclerProducts.setLayoutManager(new GridLayoutManager(this, 2));
        recyclerProducts.setAdapter(productAdapter);

        orderAdapter = new OrderAdapter(new OrderAdapter.OnOrderActionListener() {
            @Override
            public void onOrderAction(Order order, String prefix) {
                switchTab(TabMode.ASSISTANT);
                submitUserMessage(prefix + order.getOrderId());
            }

            @Override
            public void onOrderCardClicked(Order order) {
                showOrderTimelineSheet(order);
            }
        });
        RecyclerView recyclerOrders = findViewById(R.id.recyclerOrders);
        recyclerOrders.setLayoutManager(new LinearLayoutManager(this));
        recyclerOrders.setAdapter(orderAdapter);
    }

    private void initListeners() {
        findViewById(R.id.btnMenuGrid).setOnClickListener(this::showOptionsPopup);
        findViewById(R.id.btnAssistantMore).setOnClickListener(this::showOptionsPopup);
        findViewById(R.id.btnOrdersMore).setOnClickListener(this::showOptionsPopup);
        findViewById(R.id.btnAuditBell).setOnClickListener(v -> showAuditLogDialog());
        findViewById(R.id.btnOpenCart).setOnClickListener(v -> showShoppingBagSheet());

        findViewById(R.id.btnAssistantBack).setOnClickListener(v -> switchTab(TabMode.DISCOVER));
        findViewById(R.id.btnOrdersBack).setOnClickListener(v -> switchTab(TabMode.DISCOVER));
        findViewById(R.id.btnOrdersAskAssistant).setOnClickListener(v -> switchTab(TabMode.ASSISTANT));
        findViewById(R.id.btnEmptyExplore).setOnClickListener(v -> {
            etSearchCatalog.setText("");
            selectedCategory = "All";
            updateCategoryPillStyles();
            switchTab(TabMode.DISCOVER);
        });

        findViewById(R.id.navDiscover).setOnClickListener(v -> switchTab(TabMode.DISCOVER));
        findViewById(R.id.navSearch).setOnClickListener(v -> {
            switchTab(TabMode.SEARCH);
            etSearchCatalog.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(etSearchCatalog, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        findViewById(R.id.btnNavAssistantFab).setOnClickListener(v -> switchTab(TabMode.ASSISTANT));
        findViewById(R.id.navSaved).setOnClickListener(v -> switchTab(TabMode.SAVED));
        findViewById(R.id.navOrders).setOnClickListener(v -> switchTab(TabMode.ORDERS));

        findViewById(R.id.btnAskAi).setOnClickListener(v -> {
            String query = etSearchCatalog.getText() == null ? "" : etSearchCatalog.getText().toString().trim();
            switchTab(TabMode.ASSISTANT);
            if (!query.isEmpty()) {
                etSearchCatalog.setText("");
                submitUserMessage(query);
            }
        });

        for (Map.Entry<TextView, String> entry : categoryPills.entrySet()) {
            entry.getKey().setOnClickListener(v -> {
                selectedCategory = entry.getValue();
                if (currentTab == TabMode.SAVED) {
                    currentTab = TabMode.DISCOVER;
                    updateBottomNavHighlight(TabMode.DISCOVER);
                }
                updateCategoryPillStyles();
                refreshCatalogAndOrders();
                recyclerProducts.scrollToPosition(0);
            });
        }

        ImageButton btnSend = findViewById(R.id.btnSend);
        btnSend.setOnClickListener(v -> sendCurrentInput());

        etChatInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrentInput();
                return true;
            }
            return false;
        });

        etSearchCatalog.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(etSearchCatalog.getWindowToken(), 0);
                }
                return true;
            }
            return false;
        });

        etSearchCatalog.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshCatalogOnly();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void switchTab(TabMode target) {
        currentTab = target;
        boolean showCatalog = (target == TabMode.DISCOVER || target == TabMode.SEARCH || target == TabMode.SAVED);
        panelCatalog.setVisibility(showCatalog ? View.VISIBLE : View.GONE);
        panelAssistant.setVisibility(target == TabMode.ASSISTANT ? View.VISIBLE : View.GONE);
        panelOrders.setVisibility(target == TabMode.ORDERS ? View.VISIBLE : View.GONE);

        updateBottomNavHighlight(target);
        refreshCatalogAndOrders();
    }

    private void updateBottomNavHighlight(TabMode target) {
        int active = ContextCompat.getColor(this, R.color.text_primary);
        int inactive = ContextCompat.getColor(this, R.color.text_secondary);

        setNavState(ivNavDiscover, tvNavDiscover, target == TabMode.DISCOVER, active, inactive);
        setNavState(ivNavSearch, tvNavSearch, target == TabMode.SEARCH, active, inactive);
        setNavState(ivNavSaved, tvNavSaved, target == TabMode.SAVED, active, inactive);
        setNavState(ivNavOrders, tvNavOrders, target == TabMode.ORDERS, active, inactive);
    }

    private void setNavState(ImageView icon, TextView label, boolean isActive, int activeColor, int inactiveColor) {
        int color = isActive ? activeColor : inactiveColor;
        icon.setColorFilter(color);
        label.setTextColor(color);
        label.setTypeface(null, isActive ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void updateCategoryPillStyles() {
        int activeText = ContextCompat.getColor(this, android.R.color.white);
        int inactiveText = ContextCompat.getColor(this, R.color.text_primary);

        for (Map.Entry<TextView, String> entry : categoryPills.entrySet()) {
            TextView pill = entry.getKey();
            boolean active = entry.getValue().equalsIgnoreCase(selectedCategory);
            pill.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
            pill.setTextColor(active ? activeText : inactiveText);
            pill.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private void showOptionsPopup(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.top_app_bar_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_audit_log) {
                showAuditLogDialog();
                return true;
            }
            if (item.getItemId() == R.id.action_clear_chat) {
                clearChatSession();
                return true;
            }
            if (item.getItemId() == R.id.action_reset_demo) {
                resetDemoData();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void sendCurrentInput() {
        String text = etChatInput.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        etChatInput.setText("");
        submitUserMessage(text);
    }

    private void submitUserMessage(String message) {
        chatAdapter.clearPreviousPendingActions();
        chatAdapter.addMessage(new ChatMessage(ChatMessage.Sender.USER, message, currentTime()));
        chatAdapter.showTypingIndicator(currentTime());
        scrollChatToBottom();

        workerExecutor.execute(() -> {
            AgentResponse response = assistantAgent.handleUserMessage(message);
            mainHandler.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                chatAdapter.removeTypingIndicator();

                if (!response.getExecutedTools().isEmpty()) {
                    StringBuilder trace = new StringBuilder();
                    for (String call : response.getExecutedTools()) {
                        if (trace.length() > 0) {
                            trace.append("\n");
                        }
                        trace.append("[TOOL CALLED] ").append(call);
                    }
                    chatAdapter.addMessage(new ChatMessage(
                            ChatMessage.Sender.TOOL_TRACE, trace.toString(), currentTime()));
                }

                boolean hasPending = response.getPendingAction() != null;
                chatAdapter.addMessage(new ChatMessage(
                        ChatMessage.Sender.ASSISTANT,
                        response.getReply(),
                        currentTime(),
                        hasPending));

                List<String> suggestions = response.getQuickReplies();
                updateQuickReplyChips(suggestions.isEmpty() ? STARTER_CHIPS : suggestions);

                scrollChatToBottom();
                refreshCatalogAndOrders();
            }, 260);
        });
    }

    private void updateQuickReplyChips(List<String> labels) {
        chipGroupQuickReplies.removeAllViews();
        int bgColor = ContextCompat.getColor(this, R.color.card_bg);
        int strokeColor = ContextCompat.getColor(this, R.color.border_subtle);
        int textColor = ContextCompat.getColor(this, R.color.text_primary);

        float strokePx = getResources().getDisplayMetrics().density;
        for (String label : labels) {
            Chip chip = new Chip(this);
            chip.setText(label);
            chip.setTextSize(12.5f);
            chip.setTextColor(textColor);
            chip.setChipBackgroundColor(ColorStateList.valueOf(bgColor));
            chip.setChipStrokeColor(ColorStateList.valueOf(strokeColor));
            chip.setChipStrokeWidth(strokePx);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setOnClickListener(v -> submitUserMessage(label));
            chipGroupQuickReplies.addView(chip);
        }
    }

    private void addProductToBag(Product product, int quantity) {
        Map<String, Integer> cart = dbHelper.getCartQuantities();
        int currentQty = cart.containsKey(product.getId()) ? cart.get(product.getId()) : 0;
        int nextQty = currentQty + quantity;
        if (nextQty > product.getStock()) {
            Toast.makeText(this,
                    "Only " + product.getStock() + " unit(s) available in stock.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        dbHelper.setCartQuantity(product.getId(), nextQty);
        refreshCartBadge();
        Toast.makeText(this,
                "Added " + quantity + "x " + product.getName() + " to bag",
                Toast.LENGTH_SHORT).show();
    }

    private void showProductDetailSheet(Product product) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_product_detail, null);
        dialog.setContentView(view);

        ImageView ivImage = view.findViewById(R.id.ivDetailImage);
        TextView tvMeta = view.findViewById(R.id.tvDetailMeta);
        TextView tvName = view.findViewById(R.id.tvDetailName);
        TextView tvPrice = view.findViewById(R.id.tvDetailPrice);
        TextView tvStock = view.findViewById(R.id.tvDetailStock);
        TextView tvDesc = view.findViewById(R.id.tvDetailDesc);
        TextView tvQty = view.findViewById(R.id.tvQtyValue);
        MaterialButton btnMinus = view.findViewById(R.id.btnQtyMinus);
        MaterialButton btnPlus = view.findViewById(R.id.btnQtyPlus);
        MaterialButton btnAskAi = view.findViewById(R.id.btnDetailAskAi);
        MaterialButton btnAddToBag = view.findViewById(R.id.btnDetailAddToBag);

        ivImage.setImageResource(ProductArtwork.resolveDrawable(product.getId()));
        tvMeta.setText(product.getId() + " • " + product.getCategory());
        tvName.setText(product.getName());
        tvPrice.setText(String.format(Locale.US, "Rs. %.0f", product.getPrice()));
        tvDesc.setText(product.getDescription());

        if (product.getStock() > 0) {
            tvStock.setText(product.getStock() + " in stock • Ready for campus pickup");
            tvStock.setTextColor(ContextCompat.getColor(this, R.color.status_delivered));
        } else {
            tvStock.setText("Out of stock");
            tvStock.setTextColor(ContextCompat.getColor(this, R.color.status_cancelled));
            btnAddToBag.setText("Find Alternatives");
        }

        final int[] qty = {1};
        btnMinus.setOnClickListener(v -> {
            if (qty[0] > 1) {
                qty[0] -= 1;
                tvQty.setText(String.valueOf(qty[0]));
            }
        });
        btnPlus.setOnClickListener(v -> {
            int max = Math.max(1, product.getStock());
            if (qty[0] < max) {
                qty[0] += 1;
                tvQty.setText(String.valueOf(qty[0]));
            }
        });

        btnAskAi.setOnClickListener(v -> {
            dialog.dismiss();
            switchTab(TabMode.ASSISTANT);
            submitUserMessage("tell me about " + product.getName());
        });

        btnAddToBag.setOnClickListener(v -> {
            dialog.dismiss();
            if (product.getStock() <= 0) {
                switchTab(TabMode.ASSISTANT);
                submitUserMessage("order " + product.getName());
            } else {
                addProductToBag(product, qty[0]);
            }
        });

        dialog.show();
    }

    private void showShoppingBagSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_cart, null);
        dialog.setContentView(view);

        TextView btnClearCart = view.findViewById(R.id.btnClearCart);
        TextView tvCartEmpty = view.findViewById(R.id.tvCartEmpty);
        RecyclerView recyclerCart = view.findViewById(R.id.recyclerCart);
        LinearLayout layoutFooter = view.findViewById(R.id.layoutCartFooter);
        EditText etPromo = view.findViewById(R.id.etPromoCode);
        MaterialButton btnApplyPromo = view.findViewById(R.id.btnApplyPromo);
        TextView tvPromoFeedback = view.findViewById(R.id.tvPromoFeedback);
        TextView tvSubtotal = view.findViewById(R.id.tvCartSubtotal);
        TextView tvDiscount = view.findViewById(R.id.tvCartDiscount);
        TextView tvTotal = view.findViewById(R.id.tvCartTotal);
        MaterialButton btnCheckout = view.findViewById(R.id.btnCheckoutCart);

        etPromo.setText(activeCartPromoCode);

        final Runnable[] refreshBagUi = new Runnable[1];
        CartAdapter cartAdapter = new CartAdapter((item, newQty) -> {
            if (newQty > item.getProduct().getStock()) {
                Toast.makeText(this, "Max stock reached", Toast.LENGTH_SHORT).show();
                return;
            }
            dbHelper.setCartQuantity(item.getProduct().getId(), newQty);
            refreshCartBadge();
            refreshBagUi[0].run();
        });
        recyclerCart.setLayoutManager(new LinearLayoutManager(this));
        recyclerCart.setAdapter(cartAdapter);

        refreshBagUi[0] = () -> {
            List<CartItem> items = loadCartItems();
            cartAdapter.setItems(items);
            boolean empty = items.isEmpty();
            tvCartEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            recyclerCart.setVisibility(empty ? View.GONE : View.VISIBLE);
            layoutFooter.setVisibility(empty ? View.GONE : View.VISIBLE);
            btnClearCart.setVisibility(empty ? View.GONE : View.VISIBLE);

            double subtotal = items.stream().mapToDouble(CartItem::getSubtotal).sum();
            double discount = PromoPricing.computeDiscount(subtotal, activeCartPromoCode);
            double total = Math.max(0, subtotal - discount);

            tvSubtotal.setText(String.format(Locale.US, "Rs. %.0f", subtotal));
            tvDiscount.setText(String.format(Locale.US, "-Rs. %.0f", discount));
            tvTotal.setText(String.format(Locale.US, "Rs. %.0f", total));

            if (!activeCartPromoCode.isEmpty()) {
                tvPromoFeedback.setVisibility(View.VISIBLE);
                tvPromoFeedback.setText(PromoPricing.describePromoRule(activeCartPromoCode, subtotal));
                tvPromoFeedback.setTextColor(ContextCompat.getColor(this,
                        discount > 0 ? R.color.status_delivered : R.color.status_cancelled));
            } else {
                tvPromoFeedback.setVisibility(View.GONE);
            }
        };

        btnApplyPromo.setOnClickListener(v -> {
            activeCartPromoCode = PromoPricing.normalizeCode(etPromo.getText().toString());
            refreshBagUi[0].run();
        });

        btnClearCart.setOnClickListener(v -> {
            dbHelper.clearCart();
            activeCartPromoCode = "";
            etPromo.setText("");
            refreshCartBadge();
            refreshBagUi[0].run();
        });

        btnCheckout.setOnClickListener(v -> {
            List<CartItem> items = loadCartItems();
            if (items.isEmpty()) {
                return;
            }
            btnCheckout.setEnabled(false);
            workerExecutor.execute(() -> {
                String error = null;
                for (CartItem item : items) {
                    Optional<Product> latest = productRepository.findById(item.getProduct().getId());
                    if (!latest.isPresent() || !latest.get().isInStock(item.getQuantity())) {
                        error = item.getProduct().getName() + " does not have enough stock left.";
                        break;
                    }
                }
                if (error == null) {
                    boolean campus50Applied = false;
                    for (CartItem item : items) {
                        Map<String, String> args = new LinkedHashMap<>();
                        args.put("product_id", item.getProduct().getId());
                        args.put("quantity", String.valueOf(item.getQuantity()));
                        if (PromoPricing.CODE_DSCE10.equals(activeCartPromoCode)) {
                            args.put("promo_code", PromoPricing.CODE_DSCE10);
                        } else if (PromoPricing.CODE_CAMPUS50.equals(activeCartPromoCode)
                                && !campus50Applied && item.getSubtotal() >= 500) {
                            args.put("promo_code", PromoPricing.CODE_CAMPUS50);
                            campus50Applied = true;
                        }
                        try {
                            toolRegistry.run("create_order", args);
                        } catch (AssistantException ex) {
                            error = ex.getMessage();
                            break;
                        }
                    }
                }
                String finalError = error;
                mainHandler.post(() -> {
                    dialog.dismiss();
                    if (finalError != null) {
                        Toast.makeText(this, finalError, Toast.LENGTH_LONG).show();
                    } else {
                        dbHelper.clearCart();
                        activeCartPromoCode = "";
                        refreshCartBadge();
                        refreshCatalogAndOrders();
                        switchTab(TabMode.ORDERS);
                        Toast.makeText(this,
                                "Placed " + items.size() + " order(s) successfully!",
                                Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        refreshBagUi[0].run();
        dialog.show();
    }

    private void showOrderTimelineSheet(Order order) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.bottom_sheet_order_timeline, null);
        dialog.setContentView(view);

        TextView tvTitle = view.findViewById(R.id.tvTimelineTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvTimelineSubtitle);
        TextView tvStep1 = view.findViewById(R.id.tvStep1);
        TextView tvStep2 = view.findViewById(R.id.tvStep2);
        TextView tvStep3 = view.findViewById(R.id.tvStep3);
        MaterialButton btnManage = view.findViewById(R.id.btnTimelineAskAi);

        tvTitle.setText("Order #" + order.getOrderId() + " • " + order.getStatus().name());
        String promo = order.getPromoCode().isEmpty() ? "" : " (Promo: " + order.getPromoCode() + ")";
        tvSubtitle.setText(String.format(Locale.US, "%dx %s • Rs. %.0f%s",
                order.getQuantity(), order.getProductName(), order.getTotalAmount(), promo));

        OrderStatus s = order.getStatus();
        int doneColor = ContextCompat.getColor(this, R.color.status_delivered);
        int pendingColor = ContextCompat.getColor(this, R.color.text_secondary);
        int alertColor = ContextCompat.getColor(this, R.color.status_cancelled);

        if (s == OrderStatus.CANCELLED || s == OrderStatus.REFUNDED) {
            tvStep1.setText("✓ Order Placed (" + order.getCreatedDate() + ")");
            tvStep1.setTextColor(doneColor);
            tvStep2.setText("✕ Order Cancelled (Inventory Restored)");
            tvStep2.setTextColor(alertColor);
            tvStep3.setText(s == OrderStatus.REFUNDED
                    ? "✓ Refund Completed (Rs. " + (int) order.getTotalAmount() + ")"
                    : "• Eligible for Instant Refund via AI Assistant");
            tvStep3.setTextColor(s == OrderStatus.REFUNDED ? doneColor : pendingColor);
        } else {
            boolean shippedOrDelivered = (s == OrderStatus.SHIPPED || s == OrderStatus.DELIVERED);
            boolean delivered = (s == OrderStatus.DELIVERED);
            tvStep1.setText("✓ Order Placed (" + order.getCreatedDate() + ")");
            tvStep1.setTextColor(doneColor);
            tvStep2.setText((shippedOrDelivered ? "✓ " : "• ") + "Dispatched from Campus Hub");
            tvStep2.setTextColor(shippedOrDelivered ? doneColor : pendingColor);
            tvStep3.setText((delivered ? "✓ " : "• ") + "Delivered / ETA: " + order.getExpectedDeliveryDate());
            tvStep3.setTextColor(delivered ? doneColor : pendingColor);
        }

        btnManage.setOnClickListener(v -> {
            dialog.dismiss();
            switchTab(TabMode.ASSISTANT);
            submitUserMessage("track order " + order.getOrderId());
        });

        dialog.show();
    }

    private List<CartItem> loadCartItems() {
        List<CartItem> result = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : dbHelper.getCartQuantities().entrySet()) {
            Optional<Product> productOpt = productRepository.findById(entry.getKey());
            if (productOpt.isPresent()) {
                result.add(new CartItem(productOpt.get(), entry.getValue()));
            }
        }
        return result;
    }

    private void refreshCartBadge() {
        int count = 0;
        for (int qty : dbHelper.getCartQuantities().values()) {
            count += qty;
        }
        if (count > 0) {
            tvCartBadge.setVisibility(View.VISIBLE);
            tvCartBadge.setText(String.valueOf(count));
        } else {
            tvCartBadge.setVisibility(View.GONE);
        }
    }

    private void refreshCatalogOnly() {
        String search = etSearchCatalog.getText() == null ? "" : etSearchCatalog.getText().toString();
        List<Product> filtered = new ArrayList<>(productRepository.search(search));

        if (!"All".equalsIgnoreCase(selectedCategory)) {
            filtered = filtered.stream()
                    .filter(p -> selectedCategory.equalsIgnoreCase(p.getCategory()))
                    .collect(Collectors.toList());
        }
        if (currentTab == TabMode.SAVED) {
            filtered = filtered.stream()
                    .filter(p -> productAdapter.isWishlisted(p.getId()))
                    .collect(Collectors.toList());
        }
        productAdapter.setProducts(filtered);

        if (filtered.isEmpty()) {
            recyclerProducts.setVisibility(View.GONE);
            layoutEmptyCatalog.setVisibility(View.VISIBLE);
            if (currentTab == TabMode.SAVED) {
                tvEmptyCatalogTitle.setText("No saved items yet");
                tvEmptyCatalogSubtitle.setText("Tap the heart icon on any campus item to save it here.");
            } else {
                tvEmptyCatalogTitle.setText("No matching items");
                tvEmptyCatalogSubtitle.setText("Try another keyword, or tap the purple AI sparkle button to ask Campus AI!");
            }
        } else {
            recyclerProducts.setVisibility(View.VISIBLE);
            layoutEmptyCatalog.setVisibility(View.GONE);
        }
    }

    private void refreshCatalogAndOrders() {
        refreshCatalogOnly();

        List<Order> orders = orderRepository.findAll();
        orderAdapter.setOrders(orders);
        long activeCount = orders.stream().filter(Order::isInProgress).count();
        double netSpend = orders.stream()
                .filter(Order::countsTowardSpend)
                .mapToDouble(Order::getTotalAmount)
                .sum();
        tvOrdersSummary.setText(getString(R.string.orders_summary_count, (int) activeCount, orders.size()));
        tvOrdersTotalValue.setText(getString(R.string.orders_summary_total, netSpend));
    }

    private void addWelcomeMessage() {
        chatAdapter.addMessage(new ChatMessage(
                ChatMessage.Sender.ASSISTANT,
                "Hey! I'm your DSCE Campus AI Assistant.\n"
                        + "Ask me naturally to recommend items for labs, filter by budget (\"under 500\"), "
                        + "compare products, apply student promo codes (DSCE10 / CAMPUS50), or manage your orders!",
                currentTime()));
    }

    private void clearChatSession() {
        assistantAgent.resetSession();
        chatAdapter.clearAll();
        addWelcomeMessage();
        updateQuickReplyChips(STARTER_CHIPS);
        Toast.makeText(this, "Chat cleared", Toast.LENGTH_SHORT).show();
    }

    private void showAuditLogDialog() {
        List<String> log = toolRegistry.getAuditLog();
        String message = log.isEmpty()
                ? "No tools have been executed yet in this session."
                : TextUtils.join("\n", log);
        new AlertDialog.Builder(this)
                .setTitle("Tool Execution Audit Log")
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show();
    }

    private void resetDemoData() {
        workerExecutor.execute(() -> {
            dbHelper.resetDemoData();
            toolRegistry.clearAuditLog();
            assistantAgent.resetSession();
            activeCartPromoCode = "";
            mainHandler.post(() -> {
                productAdapter.clearWishlist();
                chatAdapter.clearAll();
                addWelcomeMessage();
                updateQuickReplyChips(STARTER_CHIPS);
                refreshCatalogAndOrders();
                refreshCartBadge();
                Toast.makeText(this, "Demo catalog & orders reset", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void scrollChatToBottom() {
        int count = chatAdapter.getItemCount();
        if (count > 0) {
            recyclerChat.smoothScrollToPosition(count - 1);
        }
    }

    private String currentTime() {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        workerExecutor.shutdownNow();
    }
}
