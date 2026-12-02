
package com.payflow.payment.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreatePaymentRequest(

        @NotBlank
        String sourceWalletId,

        @NotBlank
        String destinationWalletId,

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 15, fraction = 4)
        BigDecimal amount,

        @NotBlank
        @Pattern(regexp = "INR")
        String currency,

        @Size(max = 255)
        String description

) {
}
