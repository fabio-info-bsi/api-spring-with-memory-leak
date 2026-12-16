# API Spring with Memory Leak (`api-spring-with-memory-leak`)

Aplicação Spring Boot desenvolvida para demonstrar, reproduzir e diagnosticar cenários de **retenção intencional de memória (*Memory Leak*)** em ambientes isolados.

O projeto converte um modelo clássico baseado em múltiplas *threads* produtoras/consumidoras (`GenerateCustomerTask` e `ProcessCustomerTask`) em uma API RESTful síncrona e *thread-safe*, mantendo intencionalmente as referências dos objetos processados em memória para permitir testes de carga, observabilidade da JVM e análise de *Heap Dumps*.

---

## 📋 Requisitos e Tecnologias

- **Java:** 25 (`Eclipse Temurin`)
- **Framework:** Spring Boot 4.2.0 (`spring-boot-starter-webmvc`)
- **Utilitários:** Lombok
- **Build:** Maven 3.9+
- **Containerização:** Docker & Docker Compose

---

## 🏗️ Estrutura do Projeto

```text
.
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── pom.xml
├── dumps/                              # Diretório mapeado para saída automática de heap dumps (.hprof)
└── src/main/java/br/com/fabex/apispringwithmemoryleak/
    ├── ApiSpringWithMemoryLeakApplication.java
    ├── controller/
    │   └── CustomerController.java     # Endpoints REST para geração, consumo, status e limpeza
    ├── dto/
    │   ├── BatchOperationResponse.java
    │   ├── CustomerRequest.java
    │   └── MonitoringStatusResponse.java
    ├── model/
    │   └── Customer.java               # Entidade retida na fila em memória
    └── service/
        └── CustomerService.java        # Gerenciamento sincronizado da lista e simulação do leak
```

---

## 🚀 Build e Execução

### Opção 1: Via Docker e Docker Compose (Recomendado para Testes Isolados)

O ambiente Docker já está pré-configurado com limites rígidos de recursos (`256 MB` de RAM para o contêiner e `-Xmx128m` para o *Heap* da JVM) para facilitar a reprodução rápida de `OutOfMemoryError` sem afetar a máquina hospedeira.

1. **Construir a imagem e iniciar o contêiner em segundo plano:**
   ```bash
   docker compose up --build -d
   ```

2. **Acompanhar os logs da aplicação em tempo real:**
   ```bash
   docker compose logs -f
   ```

3. **Parar e remover os contêineres:**
   ```bash
   docker compose down
   ```

---

### Opção 2: Execução Local (Maven / JVM)

1. **Compilar e empacotar o projeto:**
   ```bash
   mvn clean package -DskipTests
   ```

2. **Executar a aplicação com limites de memória e flag de *Heap Dump*:**
   ```bash
   mkdir -p dumps
   java -Xms64m -Xmx128m \
        -XX:+HeapDumpOnOutOfMemoryError \
        -XX:HeapDumpPath=./dumps/heapdump.hprof \
        -jar target/api-spring-with-memory-leak-0.0.1-SNAPSHOT.jar
   ```

A API estará disponível em: `http://localhost:8080`

---

## 🔌 Documentação da API REST (`curl`)

Todos os recursos estão expostos sob o caminho base `/api/customers`.

### 1. Criar um único Customer
Cria um registro na fila. Se o corpo JSON não for informado, um `UUID` aleatório será gerado como nome.

* **Com nome customizado:**
  ```bash
  curl -X POST http://localhost:8080/api/customers \
    -H "Content-Type: application/json" \
    -d '{"name": "João Silva"}'
  ```

* **Com UUID automático:**
  ```bash
  curl -X POST http://localhost:8080/api/customers
  ```

### 2. Gerar Customers em Lote
Simula múltiplas *threads* produtoras inserindo registros em massa na memória (valor padrão de `count` é `10`).

```bash
curl -X POST "http://localhost:8080/api/customers/generate?count=10000"
```

### 3. Processar o Próximo Customer da Fila
Consome o próximo registro pendente. Retorna `200 OK` com o objeto processado ou `204 No Content` caso não haja itens pendentes. **Nota:** o objeto não é removido da lista interna.

```bash
curl -i -X POST http://localhost:8080/api/customers/process
```

### 4. Processar Customers em Lote
Consome até o limite especificado por `count` (valor padrão é `10`).

```bash
curl -X POST "http://localhost:8080/api/customers/process-batch?count=5000"
```

### 5. Consultar Status da Fila e Memória da JVM
Retorna o total de objetos retidos, itens pendentes, último ID processado e métricas de memória (`free`, `used`, `total`, `max`) em KB.

```bash
curl -X GET http://localhost:8080/api/customers/status
```

### 6. Listar Todos os Customers em Memória
Retorna um *snapshot* de todos os objetos atualmente mantidos na lista.

```bash
curl -X GET http://localhost:8080/api/customers
```

### 7. Esvaziar a Lista de Customers
Limpa a lista em memória (`customers.clear()`), reinicia os contadores e libera as referências para o *Garbage Collector* (GC).

```bash
curl -X DELETE http://localhost:8080/api/customers
```

---

## 🔍 Guia de Testes, Monitoramento e Diagnóstico

### 1. Reproduzindo o Memory Leak via Terminal

Execute a sequência abaixo para encher o *Heap* de `128 MB` e observar a degradação e o estouro de memória:
