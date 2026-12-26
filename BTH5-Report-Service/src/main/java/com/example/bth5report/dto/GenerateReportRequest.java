package com.example.bth5report.dto;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
public record GenerateReportRequest(
  @JsonAlias("order_id") @NotNull @Positive Long orderId,
  @NotEmpty List<@NotNull @Valid Line> items
){
 public record Line(@JsonAlias("product_id") @NotNull @Positive Long productId,
                    @JsonAlias("total_sold") @NotNull @Positive Integer totalSold,
                    @NotNull @DecimalMin("0") BigDecimal revenue,
                    @NotNull @DecimalMin("0") BigDecimal cost){}
}
