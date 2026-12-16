package br.com.fabex.demo.controller;

import br.com.fabex.demo.dto.BatchOperationResponse;
import br.com.fabex.demo.dto.CustomerRequest;
import br.com.fabex.demo.dto.MonitoringStatusResponse;
import br.com.fabex.demo.model.Customer;
import br.com.fabex.demo.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    /**
     * Substitui uma execução da thread GenerateCustomerTask.
     * Cria um Customer com UUID automático (ou nome informado no body).
     */
    @PostMapping
    public ResponseEntity<Customer> createCustomer(@RequestBody(required = false) CustomerRequest request) {
        String name = (request != null) ? request.name() : null;
        Customer created = customerService.createCustomer(name);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Substitui as múltiplas threads produtoras (GenerateCustomerTask) via requisição em lote.
     */
    @PostMapping("/generate")
    public ResponseEntity<BatchOperationResponse> generateBatch(
            @RequestParam(defaultValue = "10") int count) {
        List<Customer> created = customerService.generateCustomers(count);
        int totalInMemory = customerService.getMonitoringStatus().customersInMemory();

        BatchOperationResponse response = new BatchOperationResponse(
                "Customers gerados com sucesso",
                count,
                created.size(),
                totalInMemory
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Substitui uma iteração da thread consumidora ProcessCustomerTask.
     * Retorna 200 OK com o Customer processado ou 204 No Content se não houver itens pendentes.
     */
    @PostMapping("/process")
    public ResponseEntity<Customer> processNextCustomer() {
        return customerService.processNextCustomer()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Processa múltiplos customers pendentes em uma única requisição HTTP.
     */
    @PostMapping("/process-batch")
    public ResponseEntity<BatchOperationResponse> processBatch(
            @RequestParam(defaultValue = "10") int count) {
        List<Customer> processed = customerService.processBatch(count);
        int totalInMemory = customerService.getMonitoringStatus().customersInMemory();

        BatchOperationResponse response = new BatchOperationResponse(
                "Processamento em lote concluído",
                count,
                processed.size(),
                totalInMemory
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Substitui a thread principal de monitoramento de CustomerHarness e CustomerManager.howManyCustomers().
     */
    @GetMapping("/status")
    public ResponseEntity<MonitoringStatusResponse> getStatus() {
        return ResponseEntity.ok(customerService.getMonitoringStatus());
    }

    /**
     * Lista todos os customers atualmente retidos na memória.
     */
    @GetMapping
    public ResponseEntity<List<Customer>> getAllCustomers() {
        return ResponseEntity.ok(customerService.getAllCustomers());
    }

    /**
     * Esvazia a lista de customers retidos em memória e reinicia os índices da fila.
     */
    @DeleteMapping
    public ResponseEntity<BatchOperationResponse> clearCustomers() {
        int removedCount = customerService.clearCustomers();

        BatchOperationResponse response = new BatchOperationResponse(
                "Lista de customers esvaziada com sucesso",
                removedCount,
                removedCount,
                0
        );
        return ResponseEntity.ok(response);
    }
}
