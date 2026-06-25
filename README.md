# 📋 Task Manager — Plataforma de Gestão e Distribuição de Tarefas

Plataforma completa para gestão e distribuição de tarefas entre gestores e funcionários. Gestores criam projetos, atribuem tarefas por email e acompanham o status em tempo real. Funcionários recebem notificações automáticas via RabbitMQ e gerenciam suas próprias tarefas.

---

## 🏗️ Arquitetura

```
Gestor cria tarefa e atribui por email
        │
        ▼
POST /api/tarefas (emailResponsavel: "dev@empresa.com")
        │
        ├── Busca funcionário pelo email no PostgreSQL
        ├── Salva tarefa com responsavel_id
        ├── Registra histórico de status
        │
        └── RabbitMQ Producer ──▶ [tarefa.atribuida.queue]
                                        │
                                    Consumer processa:
                                    ✉️  Simula envio de email
                                    📱 Pode integrar Slack/Firebase

Redis Cache:
  - tarefas por projeto (TTL 5min)
  - tarefas por responsável (TTL 5min)
  - projetos por gestor (TTL 15min)
  Invalidação automática ao criar/atribuir/atualizar
```

---

## 🚀 Tecnologias

| Tecnologia | Uso |
|---|---|
| Java 17 | Linguagem |
| Spring Boot 3.2 | Framework |
| Spring Security + JWT | Autenticação com perfis GESTOR/FUNCIONARIO |
| RabbitMQ | Notificações de atribuição de tarefas |
| Redis | Cache de tarefas e projetos |
| PostgreSQL 15 | Persistência com histórico de status |
| Docker + Docker Compose | Stack completa com um comando |
| JUnit 5 + Mockito | Testes unitários |
| Swagger UI | Documentação interativa |

---

## 📋 Funcionalidades

- ✅ Cadastro de usuários com perfis: **GESTOR** e **FUNCIONARIO**
- ✅ Criação de projetos com prazo e responsável
- ✅ Criação de tarefas com título, descrição, projeto, tempo estimado e prazo
- ✅ **Atribuição de tarefas por nome e email do funcionário**
- ✅ Notificação automática via **RabbitMQ** ao atribuir tarefa
- ✅ Status das tarefas: `PENDENTE → EM_ANDAMENTO → EM_REVISAO → CONCLUIDA`
- ✅ **Histórico completo de mudanças de status** por tarefa
- ✅ Comentários nas tarefas para colaboração
- ✅ Dashboard do **gestor** com métricas de projetos e tarefas
- ✅ Dashboard do **funcionário** com suas tarefas e progresso
- ✅ **Cache Redis** por projeto e por responsável (TTL configurável)
- ✅ Invalidação automática do cache ao criar/atribuir/atualizar
- ✅ Testes unitários com JUnit 5 e Mockito

---

## ▶️ Como executar

```bash
git clone https://github.com/raffadevs/taskmanager.git
cd taskmanager
docker-compose up --build
```

| Serviço | URL |
|---|---|
| API + Swagger | http://localhost:8080/swagger-ui.html |
| RabbitMQ Dashboard | http://localhost:15672 (rafael/rafael123) |

**Login padrão:** `admin@taskmanager.com / admin123`

---

## 🔁 Fluxo principal

### 1. Login como gestor
```http
POST /api/auth/login
{ "email": "admin@taskmanager.com", "senha": "admin123" }
```

### 2. Criar funcionário
```http
POST /api/usuarios
{ "nome": "Ana Dev", "email": "ana@empresa.com", "senha": "senha123", "perfil": "FUNCIONARIO" }
```

### 3. Criar projeto
```http
POST /api/projetos
{ "nome": "App Mobile", "descricao": "Novo app", "prazo": "2025-12-31" }
```

### 4. Criar e atribuir tarefa por email
```http
POST /api/tarefas
{
  "titulo": "Implementar tela de login",
  "descricao": "Criar tela com validação de campos",
  "projetoId": 1,
  "emailResponsavel": "ana@empresa.com",
  "prioridade": "ALTA",
  "tempoEstimadoHoras": 8,
  "prazo": "2025-07-01T18:00:00"
}
```
→ **Ana recebe notificação automática via RabbitMQ**

### 5. Funcionário atualiza status
```http
PATCH /api/tarefas/1/status
{ "status": "EM_ANDAMENTO", "observacao": "Iniciando desenvolvimento" }
```

### 6. Ver histórico da tarefa
```http
GET /api/tarefas/1/historico
```

---

## 🗂️ Estrutura

```
src/main/java/com/rafael/taskmanager/
├── model/          (Usuario, Projeto, Tarefa, Comentario, HistoricoStatus)
├── repository/     (JPA repositories com queries customizadas)
├── service/        (AuthService, ProjetoService, TarefaService, DashboardService)
├── controller/     (Auth, Usuario, Projeto, Tarefa, Dashboard)
├── messaging/      (RabbitMQ Producer + Consumer)
└── security/       (JWT Filter + Security Config)
```

---

## 👤 Autor

**Rafael Martins** — Desenvolvedor Backend Java  
[Workana](https://www.workana.com) | [GitHub](https://github.com/raffadevs)
