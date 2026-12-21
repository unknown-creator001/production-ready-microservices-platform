package learning.platformorders;

import java.net.URI;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Public order API exposed through the gateway; business logic remains in service. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service){this.service=service;}

    @PostMapping
    public ResponseEntity<Order> place(@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody Order.Request request){
        var result=service.place(key,request);
        return ResponseEntity.status(result.replayed()?200:201)
                .location(URI.create("/api/orders/"+result.order().id())).body(result.order());
    }
    @GetMapping("/{id}")
    public Order get(@PathVariable UUID id){return service.get(id);}
}
