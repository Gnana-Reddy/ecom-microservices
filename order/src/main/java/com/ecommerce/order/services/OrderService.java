package com.ecommerce.order.services;

import com.ecommerce.order.dto.OrderCreatedEvent;
import com.ecommerce.order.dto.OrderItemDTO;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.models.*;
import com.ecommerce.order.repositories.OrderRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    private final OrderRepository orderRepo;
    private final CartService cartService;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.name}")
    private String exchangeName;

    @Value("${rabbitmq.routing.key}")
    private String routingKey;

    public Optional<OrderResponse> createOrder(String userId){

        //Validate cart items
        List<CartItem> cartItems = cartService.getCart(userId);

        if(cartItems.isEmpty()){
            return Optional.empty();
        }

        // validate user with given userId
//        Optional<User> userOpt = userRepo.findById(Long.valueOf(userId));
//
//        if(userOpt.isEmpty()){
//            return Optional.empty();
//        }
//
//        User user = userOpt.get();

        //calculate total amount of cart items
        BigDecimal totalAmount  = cartItems.stream()
                .map(CartItem :: getPrice)
                .reduce(BigDecimal.ZERO,BigDecimal::add);

        //create an order
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setTotalAmount(totalAmount);

        List<OrderItem> orderItems = cartItems.stream()
                .map(cartItem-> new OrderItem(
                        null,
                        cartItem.getProductId(),
                        cartItem.getQuantity(),
                        cartItem.getPrice(),
                        order)
                ).toList();

        order.setItems(orderItems);

        Order savedOrder = orderRepo.save(order);

        //clear cart items
        cartService.clearCart(userId);

        //Publish order created event
        OrderCreatedEvent event = new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getUserId(),
                savedOrder.getStatus(),
                mapToOrderItemDTO(savedOrder.getItems()),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt()
        );
        rabbitTemplate.convertAndSend(exchangeName,routingKey,event);

        return Optional.of(mapToOrderResponse(savedOrder));
    }

    public List<OrderItemDTO> mapToOrderItemDTO(List<OrderItem> items){
        return items.stream().
                map(item->new OrderItemDTO(
                        item.getId(),
                        item.getProductId(),
                        item.getQuantity(),
                        item.getPrice(),
                        item.getPrice().multiply(new BigDecimal(item.getQuantity()))
                )).toList();
    }

    private OrderResponse mapToOrderResponse(Order order){
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setStatus(order.getStatus());
        response.setTotalAmount(order.getTotalAmount());

        List<OrderItemDTO> orderItems = order.getItems().stream()
                    .map(orderItem->new OrderItemDTO(
                            orderItem.getId(),
                            String.valueOf(orderItem.getProductId()),
                            orderItem.getQuantity(),
                            orderItem.getPrice(),
                            orderItem.getPrice().multiply(BigDecimal.valueOf(orderItem.getQuantity()))
                    )).toList();

        response.setItems(orderItems);
        response.setCreatedAt(order.getCreatedAt());
        return response;
    }
}
