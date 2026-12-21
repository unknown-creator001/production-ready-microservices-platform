package learning.catalog;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/**
 * Read-only fictional catalog with independently owned data.
 * Price is integer minor units to preserve exact arithmetic across services.
 */
@RestController
@RequestMapping("/api/catalog")
public class CatalogController {
    public record Product(String sku,String name,long unitPriceMinor){}
    private final Map<String,Product> products=Map.of(
            "NOTE-01",new Product("NOTE-01","Notebook",1250),
            "PEN-02",new Product("PEN-02","Sample pen",250));

    @GetMapping
    public List<Product> list(){return products.values().stream().sorted(java.util.Comparator.comparing(Product::sku)).toList();}

    @GetMapping("/{sku}")
    public Product get(@PathVariable String sku){
        Product value=products.get(sku);
        if(value==null)throw ApiException.missing("Product not found.");
        return value;
    }
}
