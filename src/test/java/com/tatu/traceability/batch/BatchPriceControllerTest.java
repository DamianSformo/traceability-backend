package com.tatu.traceability.batch;

import com.tatu.traceability.common.exception.GlobalExceptionHandler;
import com.tatu.traceability.item.ItemRepository;
import com.tatu.traceability.product.ProductRepository;
import com.tatu.traceability.supplier.SupplierRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BatchPriceControllerTest {
    @Test
    void rejectsExcessPrecisionInCreateAndUpdateRequests() throws Exception {
        var service = new BatchService(mock(BatchRepository.class), mock(ProductRepository.class),
                mock(SupplierRepository.class), mock(ItemRepository.class));
        var mvc = MockMvcBuilders.standaloneSetup(new BatchController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        var body = """
                {"productId":1,"intakeDate":"2026-01-01","originalQuantity":1,"price":12.345}
                """;
        mvc.perform(post("/api/batches").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Price must have at most 2 decimal places")));
        mvc.perform(put("/api/batches/2").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Price must have at most 2 decimal places")));
    }
}
