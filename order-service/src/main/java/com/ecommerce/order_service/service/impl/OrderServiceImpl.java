package com.ecommerce.order_service.service.impl;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.exception.ResourceNotFoundException;
import com.ecommerce.order_service.mapper.OrderMapper;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.OrderService;
import com.ecommerce.order_service.service.client.InventoryClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
@RefreshScope
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    //    private final WebClient.Builder webClientBuilder;
    private final InventoryClient inventoryClient;
    @Value("${order.enabled:true}")
    private boolean orderEnabled;


    @Override
    public OrderResponse placeOrder(OrderRequest orderRequest) {
        if(!orderEnabled){
            log.warn("Order service is not enabled");
            throw new RuntimeException("Lo siento el servcio de orden no esta disponible");
        }
        log.info("Colocando nuevo pedido");
        Order order = orderMapper.toOrder(orderRequest);
        for(var item : order.getItems()) {
            String sku = item.getSku();
            Integer quantity = item.getQuantity();
            //               webClientBuilder.build().put()
            //                     .uri("http://localhost:8082/api/v1/inventory/reduce/" + sku,
            //                        uriBuilder -> uriBuilder.queryParam("quantity", quantity).build())
            //                     .retrieve()
            //                     .bodyToMono(String.class)
            //                     .block();
            inventoryClient.reduceStock(sku, quantity);
        }
        order.setNumberOrder(UUID.randomUUID().toString());
        OrderResponse orderResponse = orderMapper.toOrderResponse(orderRepository.save(order));
        return orderResponse;
    }

    @Override
    public List<OrderResponse> getAllOrder() {
        return orderRepository.findAll().stream().map(orderMapper::toOrderResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("order", "id", id));
        return orderMapper.toOrderResponse(order);
    }

    @Override
    @Transactional
    public void deleteOrder(Long id) {
        if(!orderRepository.existsById(id)){
            throw  new ResourceNotFoundException("order", "id", id);
        }
        orderRepository.deleteById(id);
    }
}
