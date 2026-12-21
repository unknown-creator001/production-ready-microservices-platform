package learning.platformorders;

import java.util.UUID;
import jakarta.validation.constraints.*;

/** Public order representation, including a trusted server-side price snapshot. */
public record Order(UUID id,String sku,String productName,int quantity,long unitPriceMinor,long totalMinor) {
    public record Request(@NotBlank @Pattern(regexp="[A-Z0-9][A-Z0-9-]{1,31}") String sku,
                          @NotNull @Min(1) @Max(1000) Integer quantity){}
    public record Result(Order order,boolean replayed){}
}
