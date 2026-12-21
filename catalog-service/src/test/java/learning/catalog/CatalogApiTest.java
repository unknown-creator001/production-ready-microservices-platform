package learning.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verify catalog contract and request correlation header. */
@SpringBootTest
@AutoConfigureMockMvc
class CatalogApiTest {
    @Autowired MockMvc mvc;

    @Test void catalogHasStablePriceAndCorrelation()throws Exception{
        mvc.perform(get("/api/catalog/NOTE-01").header("X-Request-ID","test-request"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unitPriceMinor").value(1250))
                .andExpect(header().string("X-Request-ID","test-request"));
    }
    @Test void unknownProductIs404()throws Exception{
        mvc.perform(get("/api/catalog/UNKNOWN")).andExpect(status().isNotFound());
    }
}
