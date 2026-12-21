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
        // TODO: Validate key, serve terminal replay first, otherwise fetch catalog outside transaction and save.
        throw new UnsupportedOperationException("TODO implementation");
    }

    public Order get(UUID id){return store.get(id);}
}
