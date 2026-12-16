package br.com.fabex.demo.service;

import br.com.fabex.demo.dto.MonitoringStatusResponse;
import br.com.fabex.demo.model.Customer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class CustomerService {

    private static final List<Customer> customers = new ArrayList<>();
//    private final List<Customer> customers = new ArrayList<>();
    private int nextAvailableId = 0;
    private int lastProcessedId = -1;

    /**
     * Substitui a lógica de GenerateCustomerTask: cria um novo Customer e o mantém na lista.
     */
    public synchronized Customer createCustomer(String customName) {
        String name = (customName == null || customName.isBlank())
                ? UUID.randomUUID().toString()
                : customName;

        Customer customer = new Customer(name);
        customer.setId(nextAvailableId);
        customers.add(customer);
        nextAvailableId++;

        return customer;
    }

    /**
     * Gera múltiplos customers em uma única requisição (útil para testes de carga em substituição às múltiplas threads).
     */
    public synchronized List<Customer> generateCustomers(int count) {
        int safeCount = Math.max(1, count);
        List<Customer> created = new ArrayList<>(safeCount);
        for (int i = 0; i < safeCount; i++) {
            created.add(createCustomer(null));
        }
        return created;
    }

    /**
     * Substitui ProcessCustomerTask e CustomerManager.getNextCustomer().
     * Nota: mantém propositalmente a referência na lista 'customers' sem removê-la,
     * preservando o comportamento de memory leak do projeto original.
     */
    public synchronized Optional<Customer> processNextCustomer() {
        // Mantém a thread http-nio-8080-exec-xx em estado RUNNING por 3 segundos
        log.info("{}", consumirCpu(.25));
        if (lastProcessedId + 1 < nextAvailableId) {
            lastProcessedId++;
            Customer customer = customers.get(lastProcessedId);
            log.info("Customer processado: {}", customer);
            return Optional.of(customer);
        }
        return Optional.empty();
    }

    // Adicione isso na sua Service ou Controller para teste
//    private double consumirCpu(int duracaoEmSegundos) {
    private double consumirCpu(double duracaoEmSegundos) {
        long fim = System.nanoTime() + (long)(duracaoEmSegundos * 1_000_000_000L);
        double resultado = 0;

        // Loop ativo realizando operações matemáticas pesadas sem parar a thread
        while (System.nanoTime() < fim) {
            for (int i = 1; i < 10_000; i++) {
                resultado += Math.sin(i) * Math.cos(i) / Math.sqrt(i);
            }
        }
        return resultado; // Retornar ou logar evita que o compilador JIT otimize e apague o loop
    }

    /**
     * Processa até 'count' customers pendentes na fila em uma única requisição.
     */
    public synchronized List<Customer> processBatch(int count) {
        int safeCount = Math.max(1, count);
        List<Customer> processed = new ArrayList<>();
        for (int i = 0; i < safeCount; i++) {
            Optional<Customer> next = processNextCustomer();
            if (next.isEmpty()) {
                break;
            }
            processed.add(next.get());
        }
        return processed;
    }

    /**
     * Retorna um snapshot dos customers atualmente retidos em memória.
     */
    public synchronized List<Customer> getAllCustomers() {
        return List.copyOf(customers);
    }

    /**
     * Substitui a thread de monitoramento de CustomerHarness e CustomerManager.howManyCustomers().
     */
    public synchronized MonitoringStatusResponse getMonitoringStatus() {
        int size = customers.size();
        int pending = nextAvailableId - (lastProcessedId + 1);

        Runtime runtime = Runtime.getRuntime();
//        long freeMemoryKb = runtime.freeMemory() / 1024;
        long freeMemoryKb = runtime.freeMemory() / (1024 * 1024);
//        long totalMemoryKb = runtime.totalMemory() / 1024;
        long totalMemoryKb = runtime.totalMemory() / (1024 * 1024);
//        long maxMemoryKb = runtime.maxMemory() / 1024;R
        long maxMemoryKb = runtime.maxMemory() / (1024 * 1024);
        long usedMemoryKb = totalMemoryKb - freeMemoryKb;

        log.info("{} Customers in queue : {} of {} | Available memory: {}m", Instant.now(), size, nextAvailableId, freeMemoryKb);

        return new MonitoringStatusResponse(
                Instant.now(),
                size,
                nextAvailableId,
                lastProcessedId,
                pending,
                freeMemoryKb,
                usedMemoryKb,
                totalMemoryKb,
                maxMemoryKb
        );
    }

    /**
     * Esvazia a lista de customers retidos em memória e reinicia os índices da fila,
     * liberando as referências para o Garbage Collector.
     */
    public synchronized int clearCustomers() {
        // Mantém a thread http-nio-8080-exec-xx em estado RUNNING por 3 segundos
        log.info("{}", consumirCpu(1));
        int removedCount = customers.size();
        customers.clear();
        nextAvailableId = 0;
        lastProcessedId = -1;
        log.info("Lista de customers esvaziada. {} registros removidos da memória.", removedCount);
//        System.gc();
        return removedCount;
    }
}
