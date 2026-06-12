package com.interviewprep.shop.dto;

import com.interviewprep.shop.entity.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Request + response DTOs for the Product API. */
public final class ProductDtos {

    private ProductDtos() {}

    public record CreateRequest(
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 64)  String sku,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @PositiveOrZero int stock
    ) {}

    public record UpdateRequest(
            @NotBlank @Size(max = 200) String name,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @PositiveOrZero int stock
    ) {}

    public record ProductResponse(Long id, String name, String sku, BigDecimal price, int stock) {
        public static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getName(), p.getSku(), p.getPrice(), p.getStock());
        }
    }
}
