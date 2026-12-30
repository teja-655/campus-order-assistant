package com.dsce.aiml.orderassistant;

import com.dsce.aiml.orderassistant.agent.AgentResponse;
import com.dsce.aiml.orderassistant.agent.OfflineToolPlanner;
import com.dsce.aiml.orderassistant.agent.OrderAssistantAgent;
import com.dsce.aiml.orderassistant.agent.PlanStep;
import com.dsce.aiml.orderassistant.agent.ToolCall;
import com.dsce.aiml.orderassistant.agent.ToolPlanner;
import com.dsce.aiml.orderassistant.model.OrderStatus;
import com.dsce.aiml.orderassistant.model.PendingAction;
import com.dsce.aiml.orderassistant.repository.InMemoryOrderRepository;
import com.dsce.aiml.orderassistant.repository.InMemoryProductRepository;
import com.dsce.aiml.orderassistant.tool.CancelOrderTool;
import com.dsce.aiml.orderassistant.tool.CheckInventoryTool;
import com.dsce.aiml.orderassistant.tool.CreateOrderTool;
import com.dsce.aiml.orderassistant.tool.OrderInsightsTool;
import com.dsce.aiml.orderassistant.tool.ProcessRefundTool;
import com.dsce.aiml.orderassistant.tool.RecommendProductsTool;
import com.dsce.aiml.orderassistant.tool.SearchProductsTool;
import com.dsce.aiml.orderassistant.tool.ToolRegistry;
import com.dsce.aiml.orderassistant.tool.TrackOrderTool;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Automated scenario tests verifying tool chains, conversational intelligence,
 * budget/comparison tools, promo codes, context memory, and guardrails.
 */
public class OrderAssistantAgentTest {

    private InMemoryProductRepository productRepo;
    private InMemoryOrderRepository orderRepo;
    private ToolRegistry toolRegistry;
    private OrderAssistantAgent agent;

    @Before
    public void setUp() {
        productRepo = new InMemoryProductRepository();
        orderRepo = new InMemoryOrderRepository();
        toolRegistry = new ToolRegistry(Arrays.asList(
                new SearchProductsTool(productRepo),
                new CheckInventoryTool(productRepo),
                new CreateOrderTool(productRepo, orderRepo),
                new TrackOrderTool(orderRepo),
                new CancelOrderTool(orderRepo, productRepo),
                new ProcessRefundTool(orderRepo),
                new RecommendProductsTool(productRepo),
                new OrderInsightsTool(orderRepo)
        ));
        agent = new OrderAssistantAgent(toolRegistry, new OfflineToolPlanner());
    }

    @Test
    public void placeOrderInStockExecutesToolChainAfterConfirmation() {
        AgentResponse step1 = agent.handleUserMessage("Order 2 blue runner hoodie");
        assertEquals(2, step1.getExecutedTools().size());
        assertTrue(step1.getExecutedTools().get(0).startsWith("search_products("));
        assertTrue(step1.getExecutedTools().get(1).startsWith("check_inventory("));
        assertNotNull(step1.getPendingAction());
        assertEquals(PendingAction.ActionType.PLACE_ORDER, step1.getPendingAction().getActionType());
        assertTrue(step1.getReply().contains("1798"));

        AgentResponse step2 = agent.handleUserMessage("yes, confirm");
        assertEquals(1, step2.getExecutedTools().size());
        assertTrue(step2.getExecutedTools().get(0).startsWith("create_order("));
        assertNull(step2.getPendingAction());
        assertTrue(step2.getReply().contains("10484"));
        assertTrue(orderRepo.findById("10484").isPresent());
        assertEquals(6, productRepo.findById("P102").get().getStock());

        // Context-aware follow-up without repeating order ID
        AgentResponse followUp = agent.handleUserMessage("whats the status of the order placed");
        assertTrue(followUp.getExecutedTools().get(0).startsWith("track_order(10484)"));
        assertTrue(followUp.getReply().contains("PLACED"));
    }

    @Test
    public void orderWithPromoCodeAndProductPronounMemoryWorks() {
        AgentResponse details = agent.handleUserMessage("tell me about wireless mouse");
        assertTrue(details.getReply().contains("Wireless Optical Mouse"));
        assertEquals("P103", agent.getLastProductId());

        AgentResponse pronounOrder = agent.handleUserMessage("order 2 of those with DSCE10");
        assertNotNull(pronounOrder.getPendingAction());
        assertTrue(pronounOrder.getReply().contains("1170")); // 2 * 650 = 1300 - 130 = 1170
        assertTrue(pronounOrder.getReply().contains("DSCE10"));

        AgentResponse confirmed = agent.handleUserMessage("confirm");
        assertTrue(confirmed.getReply().contains("1170"));
        assertEquals(10, productRepo.findById("P103").get().getStock());
    }

    @Test
    public void budgetRecommendationComparisonAndOrderInsightsWork() {
        AgentResponse budget = agent.handleUserMessage("items under 500");
        assertTrue(budget.getExecutedTools().get(0).startsWith("recommend_products("));
        assertTrue(budget.getReply().contains("A4 Flowchart & Graph Pad"));
        assertFalse(budget.getQuickReplies().isEmpty());

        AgentResponse compare = agent.handleUserMessage("compare mouse and usb hub");
        assertTrue(compare.getExecutedTools().get(0).startsWith("recommend_products("));
        assertTrue(compare.getReply().contains("saves Rs. 849"));

        AgentResponse insights = agent.handleUserMessage("show all my orders");
        assertTrue(insights.getExecutedTools().get(0).startsWith("order_insights("));
        assertTrue(insights.getReply().contains("1789"));
    }

    @Test
    public void smallTalkAndPolicyQuestionsRespondConversationally() {
        AgentResponse smallTalk = agent.handleUserMessage("how are you");
        assertTrue(smallTalk.getExecutedTools().isEmpty());
        assertFalse(smallTalk.getReply().contains("could not find"));
        assertTrue(smallTalk.getReply().contains("DSCE Campus Store"));

        AgentResponse policy = agent.handleUserMessage("what is the refund policy?");
        assertTrue(policy.getReply().contains("DELIVERED"));
    }

    @Test
    public void decliningConfirmationPreventsOrderCreation() {
        AgentResponse step1 = agent.handleUserMessage("Order 2 spiral notebooks");
        assertNotNull(step1.getPendingAction());

        AgentResponse declined = agent.handleUserMessage("no");
        assertTrue(declined.getExecutedTools().isEmpty());
        assertNull(declined.getPendingAction());
        assertEquals(25, productRepo.findById("P101").get().getStock());
        assertEquals(3, orderRepo.findAll().size());
    }

    @Test
    public void trackOrderReturnsLiveStatusAndEta() {
        AgentResponse response = agent.handleUserMessage("Where is order 10482?");
        assertEquals(1, response.getExecutedTools().size());
        assertTrue(response.getExecutedTools().get(0).startsWith("track_order(10482)"));
        assertTrue(response.getReply().contains("SHIPPED"));
        assertTrue(response.getReply().contains("2026-12-15"));
    }

    @Test
    public void outOfStockOffersAlternativesWithoutCreatingOrder() {
        AgentResponse response = agent.handleUserMessage("Order mechanical gaming keyboard");
        assertEquals(2, response.getExecutedTools().size());
        assertTrue(response.getExecutedTools().get(0).startsWith("search_products("));
        assertTrue(response.getExecutedTools().get(1).startsWith("check_inventory("));
        assertNull(response.getPendingAction());
        assertTrue(response.getReply().contains("unavailable"));
        assertTrue(response.getReply().contains("alternatives"));
        assertEquals(3, orderRepo.findAll().size());
    }

    @Test
    public void cancelAfterShippingIsRejectedAndOffersRefund() {
        AgentResponse response = agent.handleUserMessage("Cancel order 10482");
        assertEquals(1, response.getExecutedTools().size());
        assertTrue(response.getExecutedTools().get(0).startsWith("track_order(10482)"));
        assertNull(response.getPendingAction());
        assertTrue(response.getReply().contains("SHIPPED"));
        assertTrue(response.getReply().toLowerCase().contains("refund"));
        assertEquals(OrderStatus.SHIPPED, orderRepo.findById("10482").get().getStatus());
    }

    @Test
    public void cancelPlacedOrderAndProcessRefundWithConfirmations() {
        AgentResponse cancelPrompt = agent.handleUserMessage("cancel order 10483");
        assertNotNull(cancelPrompt.getPendingAction());
        assertEquals(PendingAction.ActionType.CANCEL_ORDER,
                cancelPrompt.getPendingAction().getActionType());

        AgentResponse cancelled = agent.handleUserMessage("yes");
        assertTrue(cancelled.getExecutedTools().get(0).startsWith("cancel_order(10483)"));
        assertEquals(OrderStatus.CANCELLED, orderRepo.findById("10483").get().getStatus());
        assertEquals(13, productRepo.findById("P103").get().getStock());

        AgentResponse refundPrompt = agent.handleUserMessage("refund order 10483");
        assertNotNull(refundPrompt.getPendingAction());
        assertEquals(PendingAction.ActionType.PROCESS_REFUND,
                refundPrompt.getPendingAction().getActionType());

        AgentResponse refunded = agent.handleUserMessage("confirm");
        assertTrue(refunded.getExecutedTools().get(0).startsWith("process_refund(10483)"));
        assertEquals(OrderStatus.REFUNDED, orderRepo.findById("10483").get().getStatus());
    }

    @Test
    public void maxStepsGuardrailStopsInfiniteToolLoop() {
        ToolPlanner infiniteLoopPlanner = (msg, obs, pending, lastOrder) ->
                PlanStep.callTool(new ToolCall("search_products",
                        Collections.singletonMap("query", "")));
        OrderAssistantAgent guardedAgent = new OrderAssistantAgent(toolRegistry, infiniteLoopPlanner);

        AgentResponse response = guardedAgent.handleUserMessage("test loop");
        assertEquals(OrderAssistantAgent.MAX_STEPS, response.getExecutedTools().size());
        assertTrue(response.getReply().contains("maximum step guardrail"));
    }
}
