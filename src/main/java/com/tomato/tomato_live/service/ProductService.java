package com.tomato.tomato_live.service;

import com.tomato.tomato_live.dto.ProductRequestDTO;
import com.tomato.tomato_live.dto.ProductResponseDTO;
import com.tomato.tomato_live.entity.Product;
import com.tomato.tomato_live.entity.User;
import com.tomato.tomato_live.enums.Role;
import com.tomato.tomato_live.exception.BadRequestException;
import com.tomato.tomato_live.exception.ResourceNotFoundException;
import com.tomato.tomato_live.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Create product
    @Transactional
    public ProductResponseDTO createProduct(
            ProductRequestDTO request, User seller) {

        if (seller.getRole() != Role.RESTAURANT) {
            throw new BadRequestException(
                    "Only restaurants can create products");
        }

        Product product = new Product();

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setAvailable(request.getStock() > 0);
        product.setSeller(seller);

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    // Get all available products
    @Transactional(readOnly = true)
    public List<ProductResponseDTO> getAvailableProducts() {

        return productRepository.findAll()
                .stream()
                .filter(product ->
                        Boolean.TRUE.equals(product.getAvailable())
                                && product.getStock() > 0)
                .map(this::mapToResponse)
                .toList();
    }

    // Get product by ID
    @Transactional(readOnly = true)
    public ProductResponseDTO getProductById(UUID productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found"));

        return mapToResponse(product);
    }

    // Update product
    @Transactional
    public ProductResponseDTO updateProduct(
            UUID productId,
            ProductRequestDTO request,
            User seller) {

        Product product = productRepository.findByIdWithLock(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found"));

        if (!product.getSeller().getId().equals(seller.getId())) {
            throw new BadRequestException(
                    "You cannot update another restaurant's product");
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setAvailable(request.getStock() > 0);

        Product updatedProduct = productRepository.save(product);

        return mapToResponse(updatedProduct);
    }

    // Convert Product entity into response DTO
    private ProductResponseDTO mapToResponse(Product product) {

        return new ProductResponseDTO(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getAvailable(),
                product.getSeller().getId(),
                product.getSeller().getName(),
                product.getCreatedAt()
        );
    }
}