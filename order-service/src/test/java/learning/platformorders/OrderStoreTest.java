package learning.platformorders;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.*;

/** Real Postgres: price snapshot, durable replay and conflict are tested. */
@SpringBootTest
class OrderStoreTest {
    @Autowired OrderStore store;
    @Test void saveAndReplayKeepTrustedSnapshot(){
        String key=UUID.randomUUID().toString();
        var request=new Order.Request("NOTE-01",2);
        var first=store.save(key,request,new CatalogClient.Product("NOTE-01","Notebook",1250));
        var second=store.save(key,request,new CatalogClient.Product("NOTE-01","New price",2000));
        assertThat(first.order().id()).isEqualTo(second.order().id());
        assertThat(second.order().totalMinor()).isEqualTo(2500);
        assertThat(second.replayed()).isTrue();
        assertThatThrownBy(()->store.save(key,new Order.Request("NOTE-01",3),new CatalogClient.Product("NOTE-01","Notebook",1250)))
                .isInstanceOf(ApiException.class);
    }
}
