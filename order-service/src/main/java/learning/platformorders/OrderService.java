package learning.platformorders;

import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * A completed replay works even when catalog is unavailable. A new order
 * requires a trusted catalog value, never a guessed fallback price.
 */
@Service
public class OrderService {
    private final OrderStore store;
    private final CatalogClient catalog;
    public OrderService(OrderStore store,CatalogClient catalog){this.store=store;this.catalog=catalog;}

    public Order.Result place(String key,Order.Request request){
        if(key==null||!key.matches("[A-Za-z0-9_-]{1,80}"))throw ApiException.bad("Invalid Idempotency-Key.");
        var previous=store.byKey(key);
        if(previous.isPresent()){
            OrderStore.checkPayload(previous.get(),request);
            return new Order.Result(previous.get(),true);
        }
        // Read outside transaction. If the dependency fails, no partial order is saved.
        CatalogClient.Product quote=catalog.get(request.sku());
        return store.save(key,request,quote);
    }

    public Order get(UUID id){return store.get(id);}
}
