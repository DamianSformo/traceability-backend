package com.tatu.traceability.supplier;

import com.tatu.traceability.common.exception.GlobalExceptionHandler;
import com.tatu.traceability.common.exception.ResourceConflictException;
import com.tatu.traceability.supplier.dto.SupplierRequest;
import com.tatu.traceability.supplier.dto.SupplierResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SupplierControllerTest {
    @Test
    void createsSupplierAndValidatesName() throws Exception {
        var service = mock(SupplierService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new SupplierController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        when(service.create(any(SupplierRequest.class)))
                .thenReturn(new SupplierResponse(1, "Norte", null, null, null, null, null));

        mvc.perform(post("/api/suppliers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Norte\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/suppliers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest());
        verify(service, never()).create(new SupplierRequest("  ", null, null, null));
    }

    @Test
    void returnsConflictForDuplicateName() throws Exception {
        var service = mock(SupplierService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new SupplierController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        when(service.create(any(SupplierRequest.class)))
                .thenThrow(new ResourceConflictException("A supplier with this name already exists"));

        mvc.perform(post("/api/suppliers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Norte\"}"))
                .andExpect(status().isConflict());
    }
}
