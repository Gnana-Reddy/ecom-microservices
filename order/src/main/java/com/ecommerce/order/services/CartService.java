package com.ecommerce.order.services;


import com.ecommerce.order.clients.ProductServiceClient;
import com.ecommerce.order.clients.UserServiceClient;
import com.ecommerce.order.dto.CartItemRequest;
import com.ecommerce.order.dto.ProductResponse;
import com.ecommerce.order.dto.UserResponse;
import com.ecommerce.order.models.CartItem;
import com.ecommerce.order.repositories.CartItemRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartService {

    private final CartItemRepository cartItemRepo;
    private final ProductServiceClient productServiceClient;
    private final UserServiceClient userServiceClient;
    int attempt = 0;
//    @CircuitBreaker(name = "productService",fallbackMethod = "addToCartFallBack")
@Retry(name = "retryBreaker",fallbackMethod = "addToCartFallBack")
public boolean addToCart(String userId, CartItemRequest request){

        log.info("Cart request received for userId: {}",userId);
        log.trace("This is TRACE LEVEL LOG");
        log.debug("This is DEBUG LEVEL LOG");
        log.warn("This is WARN LEVEL LOG");
        log.error("This is ERROR LEVEL LOG");

    System.out.println("ATTEMPT COUNT :" + ++attempt);

        ProductResponse productResponse = productServiceClient.getProductDetails(request.getProductId());
        if(productResponse == null || productResponse.getStockQuantity() < request.getQuantity()){
            return false;
        }

        UserResponse userResponse = userServiceClient.getUserById(userId);

        if(userResponse == null) return false;

        CartItem existingItem = cartItemRepo.findByUserIdAndProductId(userId,request.getProductId());

        if(existingItem != null){
            existingItem.setQuantity(existingItem.getQuantity()+ request.getQuantity());
            existingItem.setPrice(BigDecimal.valueOf(1000.00));
            cartItemRepo.save(existingItem);
        }else{

            CartItem item = new CartItem();
            item.setUserId(userId);
            item.setProductId(request.getProductId());
            item.setQuantity(request.getQuantity());
            item.setPrice(BigDecimal.valueOf(1000.00));
            cartItemRepo.save(item);
        }
        return true;
    }

    public boolean addToCartFallBack(String userId, CartItemRequest request,Exception exception){

        exception.printStackTrace();
        return false;
    }

    public boolean deleteFromCart(String userId, String productId) {

        CartItem cartItem= cartItemRepo.findByUserIdAndProductId(userId,productId);

        if(cartItem != null){
            cartItemRepo.delete(cartItem);
            return true;
        }
        return false;
    }

    public List<CartItem> getCart(String userId){
        return cartItemRepo.findByUserId(userId);
    }

    public void clearCart(String userId){
            cartItemRepo.deleteByUserId(userId);
    }
}
