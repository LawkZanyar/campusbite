package com.campusbite.kitchen;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderRepository;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.BusinessException;
import com.campusbite.common.NotFoundException;

/**
 * M7 Kitchen Order Board (owner: Fatemeh).
 * Builds the kitchen board and lets the kitchen move orders to the next status,
 * one at a time or many at once.
 */
@Service
public class KitchenBoardService {

    private final OrderRepository orderRepository;
    private final OrderStatusService orderStatusService;

    /** Spring passes Hananeh's OrderRepository (contract) and my OrderStatusService. */
    public KitchenBoardService(OrderRepository orderRepository, OrderStatusService orderStatusService) {
        this.orderRepository = orderRepository;
        this.orderStatusService = orderStatusService;
    }

    /**
     * The board for one date. Key = slot label ("12:00 - 12:15"), value = the cards
     * in that slot. Cancelled orders are left out. Inside a slot the open orders come
     * first and the finished ones (COLLECTED, NO_SHOW) last.
     */
    public Map<String, List<BoardCard>> getBoard(LocalDate date) {
        Map<String, List<BoardCard>> open = new LinkedHashMap<>();
        Map<String, List<BoardCard>> finished = new LinkedHashMap<>();
        for (Order order : orderRepository.findBySlotDate(date)) {
            if (order.getStatus() == OrderStatus.CANCELLED) {
                continue;
            }
            String slotLabel = order.getSlotLabel();
            open.putIfAbsent(slotLabel, new ArrayList<>());
            finished.putIfAbsent(slotLabel, new ArrayList<>());
            BoardCard card = new BoardCard(order, kitchenButtons(order.getStatus()));
            if (StatusFlow.isFinal(order.getStatus())) {
                finished.get(slotLabel).add(card);
            } else {
                open.get(slotLabel).add(card);
            }
        }
        for (Map.Entry<String, List<BoardCard>> entry : open.entrySet()) {
            entry.getValue().addAll(finished.get(entry.getKey()));
        }
        return open;
    }

    /**
     * A kitchen button was pressed. The kitchen may never cancel: that is the student's
     * job (and cancelling must give the stock back). Everything else is checked by
     * OrderStatusService.
     *
     * @throws InvalidStatusTransitionException if the move is not allowed
     */
    public void updateStatus(Long orderId, OrderStatus next, Long staffUserId) {
        if (next == OrderStatus.CANCELLED) {
            throw new InvalidStatusTransitionException("Only the student can cancel an order.");
        }
        orderStatusService.changeStatus(orderId, next, staffUserId);
    }

    /**
     * Bulk update: tries every ticked order. An order that can't move (wrong status,
     * unknown id) is skipped and counted, the others still change. Each changeStatus
     * call goes through Spring's proxy of OrderStatusService, so every order gets its
     * own transaction: one failure doesn't undo the others.
     */
    public BulkResult updateMany(List<Long> orderIds, OrderStatus next, Long staffUserId) {
        int changed = 0;
        int skipped = 0;
        for (Long orderId : orderIds) {
            try {
                updateStatus(orderId, next, staffUserId);
                changed++;
            } catch (BusinessException | NotFoundException ex) {
                skipped++;       // not allowed now (wrong status) or the id does not exist
            }
        }
        return new BulkResult(changed, skipped);
    }

    /**
     * One order for the staff detail page.
     *
     * @throws NotFoundException if the order does not exist
     */
    public Order getOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " was not found."));
    }

    /** The next statuses the KITCHEN may choose. Cancelling is only for the student. */
    private List<OrderStatus> kitchenButtons(OrderStatus current) {
        List<OrderStatus> buttons = new ArrayList<>();
        for (OrderStatus next : StatusFlow.nextStatuses(current)) {
            if (next != OrderStatus.CANCELLED) {
                buttons.add(next);
            }
        }
        return buttons;
    }
}
