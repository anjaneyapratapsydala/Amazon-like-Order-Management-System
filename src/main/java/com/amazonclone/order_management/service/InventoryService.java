package com.amazonclone.order_management.service;

import com.amazonclone.order_management.dto.CreateInventoryRequest;
import com.amazonclone.order_management.dto.InventoryResponse;
import com.amazonclone.order_management.entity.Inventory;
import com.amazonclone.order_management.entity.Product;
import com.amazonclone.order_management.exception.DuplicateResourceException;
import com.amazonclone.order_management.exception.InsufficientInventoryException;
import com.amazonclone.order_management.exception.InvalidOperationException;
import com.amazonclone.order_management.exception.ResourceNotFoundException;
import com.amazonclone.order_management.repository.InventoryRepository;
import com.amazonclone.order_management.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            ProductRepository productRepository) {

        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public InventoryResponse createInventory(
            CreateInventoryRequest request) {

        if (inventoryRepository
                .existsByProductId(request.getProductId())) {

            throw new DuplicateResourceException(
                    "Inventory already exists for product"
            );
        }

        Product product =
                productRepository.findById(
                        request.getProductId()
                ).orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found"
                        )
                );

        Inventory inventory =
                new Inventory(
                        product,
                        request.getQuantity()
                );

        Inventory saved =
                inventoryRepository.save(inventory);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public InventoryResponse getInventory(
            Long productId) {

        Inventory inventory =
                inventoryRepository
                        .findByProductId(productId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found"
                                )
                        );

        return toResponse(inventory);
    }

    @Transactional
    public void reserveInventory(
            Long productId,
            int quantity) {

        if (quantity <= 0) {
            throw new InvalidOperationException(
                    "Quantity must be greater than zero"
            );
        }

        Inventory inventory =
                inventoryRepository
                        .findByProductIdForUpdate(productId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found"
                                )
                        );

        int available =
                inventory.getAvailableQuantity();

        if (available < quantity) {
            throw new InsufficientInventoryException(
                    "Insufficient inventory"
            );
        }

        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity
        );

        inventoryRepository.save(inventory);
    }
    private InventoryResponse toResponse(
            Inventory inventory) {

        return new InventoryResponse(
                inventory.getProduct().getId(),
                inventory.getQuantity(),
                inventory.getReservedQuantity(),
                inventory.getAvailableQuantity()
        );
    }

    @Transactional
    public void confirmReservation(Long productId, int quantity) {

        if (quantity <= 0) {
            throw new InvalidOperationException(
                    "Quantity must be greater than zero"
            );
        }

        Inventory inventory =
                inventoryRepository
                        .findByProductIdForUpdate(productId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found for product id: "
                                                + productId
                                )
                        );

        // Verify that sufficient stock is reserved
        if (inventory.getReservedQuantity() < quantity) {
            throw new InvalidOperationException(
                    "Insufficient reserved inventory for product id: "
                            + productId
            );
        }

        // Deduct the purchased quantity from physical stock
        inventory.setQuantity(
                inventory.getQuantity() - quantity
        );

        // Remove the corresponding reservation
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity
        );

        inventoryRepository.save(inventory);
    }

    @Transactional
    public void releaseReservation(Long productId, int quantity) {

        if (quantity <= 0) {
            throw new InvalidOperationException(
                    "Quantity must be greater than zero"
            );
        }

        Inventory inventory =
                inventoryRepository
                        .findByProductIdForUpdate(productId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Inventory not found for product id: "
                                                + productId
                                )
                        );

        // Verify that sufficient stock is reserved
        if (inventory.getReservedQuantity() < quantity) {
            throw new InvalidOperationException(
                    "Cannot release more inventory than reserved "
                            + "for product id: " + productId
            );
        }

        // Release the reserved quantity
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() - quantity
        );

        inventoryRepository.save(inventory);
    }

    @Transactional
    public void restockInventory(Long productId,int quantity){
        if(quantity<=0){
            throw new InvalidOperationException(
                    "Quantity must be greater than zero"
            );
        }

        Inventory inventory = inventoryRepository
                                      .findByProductIdForUpdate(productId)
                                        .orElseThrow(()->
                                                new ResourceNotFoundException(
                                                        "Inventory not found for product id "
                                                ));

        inventory.setQuantity(
                inventory.getQuantity()+quantity
        );

        inventoryRepository.save(inventory);
    }
}