# 💇 Salão API

API RESTful para gerenciamento de um salão de beleza: clientes, profissionais, serviços e agendamentos, com regras de negócio de disponibilidade de horários e ciclo de vida do agendamento.

## 🚀 Tecnologias

- **Java 25**
- **Spring Boot 4.1.0** (Web MVC, Data JPA, Validation, Actuator)
- **PostgreSQL** + **Hibernate**
- **springdoc-openapi** (Swagger UI)
- **Lombok**, **SLF4J**
- **Maven** (wrapper incluso)
- **JUnit 5 + Mockito** (testes de service e de controller)

## 🏗️ Arquitetura

Estrutura em camadas, com responsabilidades separadas:

```
br.com.salao
├── controller   # Endpoints REST, validação de entrada e documentação OpenAPI
├── service      # Regras de negócio e transações
├── repository   # Spring Data JPA
├── domain       # Entidades JPA (cliente, profissional, servico, agendamento)
├── dto          # Records de request/response (inclui DTOs públicos)
├── mapper       # Conversão manual DTO <-> Entity
├── exception    # Exceções de negócio e GlobalExceptionHandler
├── scheduler    # Rotinas agendadas
├── enums        # Status, StatusAgendamento, Sexo
└── config       # CORS, OpenAPI, DataSeeder
```

### Decisões de design

- **DTOs com `records`** e **mapper manual**, sem expor entidades na API.
- **Validação** com Jakarta Validation (`@NotBlank`, `@Email`, `@Pattern`, `@Positive`, `@Past`, `@Future`) nos DTOs de entrada.
- **UUID** como chave primária de todas as entidades.
- **Enums como `STRING`** (`@Enumerated(EnumType.STRING)`).
- **Auditoria** de `dataCadastro` e `dataAtualizacao` via `@PrePersist` e `@PreUpdate`.
- **Tratamento global de erros** (`@RestControllerAdvice`) com respostas padronizadas: `400` (validação/regra de negócio), `404`, `409` (duplicidade/integridade) e `500`.
- **Paginação** (`Pageable`) nas listagens, com ordenação padrão por nome (ou data, em agendamentos).

## 📦 Domínio

| Entidade | Descrição |
|---|---|
| **Cliente** | Nome, e-mail e telefone únicos, data de nascimento, sexo, status (`ATIVO`/`INATIVO`) e data do último agendamento. |
| **Profissional** | Dados pessoais, descrição, status e lista de serviços que realiza. |
| **Serviço** | Nome único, descrição, duração em minutos, preço e status. |
| **Agendamento** | Cliente + profissional + serviço, início/fim, status e observações. |

**Relacionamentos:** Profissional ↔ Serviço é `@ManyToMany` (tabela `profissional_servico`). Agendamento referencia Cliente, Profissional e Serviço.

### Regras de negócio implementadas

**Serviço**
- Nasce `INATIVO` e passa a `ATIVO` automaticamente quando há ao menos um profissional ativo vinculado. O status é recalculado ao cadastrar, atualizar, desativar, reativar ou excluir profissionais.

**Agendamento**
- Cliente, profissional e serviço precisam estar `ATIVO`.
- O profissional precisa realizar o serviço escolhido.
- Antecedência mínima de **1 hora**.
- Janela de agendamento: até o fim do mês corrente; se faltarem 10 dias ou menos para o fim do mês, até o fim do mês seguinte.
- Sem conflito de horário para o mesmo profissional (agendamentos cancelados não contam).
- O horário de fim é calculado pela duração do serviço.
- Ao agendar, o campo `ultimoAgendamento` do cliente é atualizado.
- **Transições de status permitidas:**

| De | Para |
|---|---|
| `AGENDADO` | `CONFIRMADO`, `CANCELADO` |
| `CONFIRMADO` | `EM_ANDAMENTO`, `CANCELADO` |
| `EM_ANDAMENTO` | `CONCLUIDO`, `CANCELADO`, `NAO_COMPARECEU` |
| `CONCLUIDO`, `CANCELADO`, `NAO_COMPARECEU` | (estados finais) |

**Horários livres**
- Retorna os intervalos do dia para um profissional e serviço, das **08:00 às 19:00**, indicando quais estão livres e, nos ocupados, qual agendamento os ocupa. No dia atual, ignora horários com menos de 1 hora de antecedência.

**Clientes inativos (rotina agendada)**
- Existe uma rotina (`AgendadorInativacaoCliente`, todo dia às 02:00) que inativa clientes sem agendamento há 6 meses (ou, sem agendamentos, cadastrados há mais de 6 meses) e exclui clientes inativos há mais de 6 meses. Veja a seção [Limitações conhecidas](#-limitações-conhecidas).

## 🔌 Endpoints

Prefixo base: `/api`

### Clientes — `/api/clientes`
| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/` | Cadastra cliente |
| `GET` | `/` | Lista paginada |
| `GET` | `/{id}` | Busca por ID |
| `PUT` | `/{id}` | Atualiza |
| `PUT` | `/{id}/desativar` | Desativa |
| `DELETE` | `/{id}` | Exclui do banco |

### Profissionais — `/api/profissionais`
| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/` | Cadastra (com `servicosIds`) |
| `GET` | `/` | Lista paginada |
| `GET` | `/{id}` | Busca por ID |
| `PUT` | `/{id}` | Atualiza |
| `PUT` | `/{id}/desativar` | Desativa |
| `PUT` | `/{id}/reativar` | Reativa |
| `DELETE` | `/{id}` | Exclui do banco |

### Serviços — `/api/servicos`
| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/` | Cadastra |
| `GET` | `/` | Lista paginada |
| `GET` | `/{id}` | Busca por ID |
| `PUT` | `/{id}` | Atualiza |
| `DELETE` | `/{id}` | Exclui do banco |

### Agendamentos — `/api/agendamentos`
| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/` | Cria agendamento |
| `GET` | `/` | Lista paginada. Filtros opcionais: `clienteId`, `profissionalId`, `status`, `dataInicio`, `dataFim` (ISO, `yyyy-MM-dd`) |
| `GET` | `/{id}` | Busca por ID |
| `PATCH` | `/{id}/status` | Altera o status (respeitando as transições) |
| `DELETE` | `/{id}` | Cancela (muda para `CANCELADO`, não remove do banco) |
| `GET` | `/horarios-livres` | Parâmetros: `profissionalId`, `data` (`yyyy-MM-dd`), `servicoId` |

### Público — `/api/publico`
| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/servicos` | Serviços ativos (id, nome, descrição, duração, preço) |
| `GET` | `/profissionais` | Profissionais ativos e nomes dos serviços ativos que realizam |

### Formatos
- Datas de nascimento: `dd/MM/yyyy`.
- Telefone: exatamente 11 dígitos (DDD + número), ex.: `31987654321`.
- `dataHoraInicio` do agendamento: ISO 8601 (ex.: `2026-12-20T14:00:00`).

### Documentação interativa
Com a aplicação rodando: `http://localhost:8080/swagger-ui.html` (especificação em `/v3/api-docs`).
A collection do Postman está em `Salao.postman_collection.json`.

## 🛠️ Como rodar localmente

### Pré-requisitos
- JDK 25
- PostgreSQL em execução (local ou Docker)

### Passos

1. Clone o repositório:
   ```bash
   git clone https://github.com/icaro-amf/salao.git
   cd salao
   ```
2. Crie o banco no PostgreSQL (por exemplo, `salao`).
3. Crie o arquivo de configuração a partir do modelo (o `application.properties` real não é versionado):
   ```bash
   cp src/main/resources/application.properties.example src/main/resources/application.properties
   ```
   Edite `spring.datasource.url`, `username` e `password`.
4. Execute:
   ```bash
   ./mvnw spring-boot:run
   ```
   A API sobe em `http://localhost:8080`.

### Dados de exemplo (opcional)
O `DataSeeder` popula serviços, profissionais, clientes e agendamentos fictícios, apenas se o banco estiver vazio e apenas com o perfil `seed`:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed
```

### Testes
```bash
./mvnw test
```
Há testes de service e de controller para as quatro entidades e para os endpoints públicos.

### CORS
Por enquanto, o CORS libera as origens `http://localhost:5173`, `http://localhost:3000` e `http://localhost:8081` (ver `WebConfig`).

## ⚠️ Limitações conhecidas

Pontos que ainda precisam ser resolvidos antes de uma entrega em produção:

- **Sem autenticação/autorização:** todos os endpoints são públicos, inclusive os que expõem dados pessoais de clientes.
- **Rotina de inativação não está ativa:** falta `@EnableScheduling` na aplicação, então o `@Scheduled` não é executado.
- **Esquema do banco:** `ddl-auto=update` no arquivo de exemplo; não há migrações versionadas (Flyway/Liquibase).
- **CORS fixo em localhost** e sem configuração por ambiente.
- **Sem reativação de cliente:** um cliente inativado não pode agendar novamente.
- **Horário de funcionamento fixo** (08:00–19:00) apenas na consulta de horários livres; o cadastro do agendamento não valida esse intervalo.

## 📈 Roadmap

- [x] CRUD de Cliente, Profissional e Serviço
- [x] Entidade e regras de Agendamento (conflito, janela, antecedência, transições de status)
- [x] Consulta de horários livres
- [x] Endpoints públicos para o site
- [x] Documentação OpenAPI e collection do Postman
- [x] Testes de service e de controller
- [ ] Habilitar e testar a rotina de inativação/exclusão de clientes
- [ ] Autenticação e autorização (Spring Security + JWT)
- [ ] Configuração por perfil/ambiente (dev/prod) e migrações com Flyway
- [ ] Dockerfile e Docker Compose para deploy

---

Desenvolvido com curiosidade e foco por Ícaro.