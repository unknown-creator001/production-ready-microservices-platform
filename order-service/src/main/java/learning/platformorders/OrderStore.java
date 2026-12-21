package learning.platformorders;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Short local DB transactions; the catalog network call happens elsewhere. */
@Repository
public class OrderStore {
    private final JdbcTemplate jdbc;
    public OrderStore(JdbcTemplate jdbc){this.jdbc=jdbc;}

    @Transactional(readOnly=true)
    public Optional<Order> byKey(String key){
        return jdbc.query("select * from purchase_orders where request_key=?",this::map,key).stream().findFirst();
    }

    @Transactional(readOnly=true)
    public Order get(UUID id){
        return jdbc.query("select * from purchase_orders where id=?",this::map,id).stream().findFirst()
                .orElseThrow(()->ApiException.missing("Order not found."));
    }

    /** Unique claim handles races after concurrent read-only catalog calls. */
    @Transactional
    public Order.Result save(String key,Order.Request request,CatalogClient.Product product){
        UUID id=UUID.randomUUID();
        long total=Math.multiplyExact(product.unitPriceMinor(),request.quantity());
        int created=jdbc.update("insert into purchase_orders(id,request_key,sku,product_name,quantity,unit_price_minor,total_minor) values (?,?,?,?,?,?,?) on conflict(request_key) do nothing",
                id,key,request.sku(),product.name(),request.quantity(),product.unitPriceMinor(),total);
        Order stored=jdbc.queryForObject("select * from purchase_orders where request_key=?",this::map,key);
        checkPayload(stored,request);
        return new Order.Result(stored,created==0);
    }

    static void checkPayload(Order order,Order.Request request){
        if(!order.sku().equals(request.sku())||order.quantity()!=request.quantity())
            throw ApiException.conflict("Idempotency key has a different payload.");
    }

    private Order map(java.sql.ResultSet rs,int n)throws java.sql.SQLException{
        return new Order(rs.getObject("id",UUID.class),rs.getString("sku"),rs.getString("product_name"),
                rs.getInt("quantity"),rs.getLong("unit_price_minor"),rs.getLong("total_minor"));
    }
}
