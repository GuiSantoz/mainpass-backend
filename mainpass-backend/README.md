
# MainPass — Backend

## Sobre o projeto

O MainPass é um sistema de controle de acesso por QR Code,
desenvolvido como Trabalho de Conclusão de Curso (TCC)
do curso Técnico em Desenvolvimento de Sistemas do SENAI.

O sistema permite gerenciar usuários, convites digitais,
solicitações de acesso e registros de entrada, proporcionando
maior segurança e eficiência no controle de acesso.

## Tecnologias utilizadas

- Java 21
- Spring Boot 4.1.1
- Spring Security
- Spring Data JPA
- Hibernate
- JWT
- HMAC-SHA256
- MySQL 8.4
- Flyway
- Maven
- Google ZXing
- SpringDoc OpenAPI
- Swagger UI
- Docker
- Docker Compose
- JUnit
- Mockito
- JaCoCo

## Requisitos

Para execução com Docker:

- Docker Desktop
- Docker Compose

Para execução local:

- Java JDK 21
- Maven 3.9 ou superior
- MySQL 8.4
- IntelliJ IDEA ou IDE equivalente

## Configuração do ambiente

Na pasta que contém o arquivo pom.xml, copie o arquivo
.env.example para .env, caso ele ainda não exista:

```powershell
if (-not (Test-Path .env)) {
    Copy-Item .env.example .env
}
```

Configure as credenciais e os segredos no arquivo .env.

### Variáveis de ambiente

| Variável | Finalidade |
|---|---|
| DB_NAME | Nome do banco de dados |
| DB_USER | Usuário do banco de dados |
| DB_PASSWORD | Senha do usuário MySQL |
| DB_ROOT_PASSWORD | Senha administrativa do MySQL |
| DB_PORT | Porta externa do MySQL |
| API_PORT | Porta externa da API no Docker |
| MAINPASS_DB_VOLUME | Volume persistente do banco |
| SPRING_PROFILES_ACTIVE | Perfil de execução |
| JWT_SECRET | Chave de assinatura JWT |
| MAINPASS_CONVITE_TOKEN_SECRET | Chave de assinatura dos convites |
| JWT_EXPIRATION_MINUTES | Validade do JWT |
| QRCODE_EXPIRATION_MINUTES | Validade do QR Code convencional |
| CORS_ORIGINS | Origens autorizadas do frontend |
| PORTEIRO_SEED_ENABLED | Habilita a criação do porteiro em desenvolvimento |

As chaves de segurança devem possuir pelo menos 32 bytes,
ser independentes e permanecer privadas.

## Infraestrutura

| Componente | Configuração padrão |
|---|---|
| Projeto Docker | mainpass |
| Aplicação Spring Boot | mainpass-backend |
| Container da API | mainpass-api |
| Container MySQL | mainpass-db |
| Banco de dados | mainpass_db |
| Usuário MySQL | mainpass_user |
| Volume padrão | mainpass_db_data |
| Porta externa MySQL | 3307 |
| Porta interna MySQL | 3306 |
| Porta da API | 8080 |
| Porta do frontend | 5173 |

## Executando com Docker

Abra o Docker Desktop.

No terminal, acesse a pasta que contém o docker-compose.yml.

Valide a configuração:

```powershell
docker compose config --quiet
```

Construa e inicialize os containers:

```powershell
docker compose up --build -d
```

Verifique os serviços:

```powershell
docker compose ps -a
```

Acompanhe os logs do backend:

```powershell
docker compose logs -f api
```

Acompanhe os logs do banco:

```powershell
docker compose logs -f db
```

Para interromper os serviços:

```powershell
docker compose down
```

O comando acima preserva o volume do banco de dados.

## Executando pelo IntelliJ IDEA

Configure o projeto para utilizar Java 21 e Maven.

Inicie somente o banco de dados:

```powershell
docker compose up -d db
```

O application.yml está configurado para importar o arquivo .env
quando ele estiver no diretório de trabalho da aplicação.

Configure o diretório de trabalho do IntelliJ para a pasta
que contém o pom.xml e o arquivo .env.

Execute a classe principal AcessoApplication.java.

Alternativamente, caso o Maven esteja instalado:

```powershell
mvn spring-boot:run
```

Não execute simultaneamente a API pelo IntelliJ e pelo Docker
utilizando a mesma porta.

## Banco de dados

O MainPass utiliza MySQL 8.4.

### Conexão pelo MySQL Workbench

- Connection Name: MainPass
- Hostname: 127.0.0.1
- Port: 3307
- Username: mainpass_user
- Password: senha definida em DB_PASSWORD
- Default Schema: mainpass_db

Para acessar o MySQL pelo Docker:

```powershell
docker compose exec db mysql -u mainpass_user -p mainpass_db
```

Para verificar as tabelas:

```sql
SHOW TABLES;
```

## Migrations

O Flyway é responsável pelo versionamento e pela criação
da estrutura do banco de dados.

Os arquivos de migration estão localizados em:

src/main/resources/db/migration/

As migrations são executadas durante a inicialização
do Spring Boot.

Para consultar o histórico:

```sql
SELECT version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```

O Hibernate utiliza ddl-auto=validate para verificar
a compatibilidade entre as entidades e o banco.

Não altere migrations que já tenham sido executadas.
Mudanças estruturais devem utilizar novas migrations.

## Perfis de execução

### Desenvolvimento (dev)

Destinado exclusivamente a testes e desenvolvimento local.

Pode carregar dados de demonstração e habilitar
a criação de uma conta de portaria.

### Produção (prod)

Destinado à configuração sem dados de demonstração.

Não habilita o seeder de portaria de desenvolvimento.

Uma implantação real exige configurações adicionais
de segurança, HTTPS, backups e gerenciamento de segredos.

Defina explicitamente o perfil desejado no arquivo .env.

## Perfis de usuário

| Perfil | Descrição |
|---|---|
| ADMIN | Administrador do sistema |
| USUARIO | Morador |
| CONVIDADO | Convidado |
| OPERADOR | Operador de portaria |

## Funcionalidades

- Autenticação por JWT
- Controle de acesso por perfil
- Gerenciamento de moradores e convidados
- Gerenciamento de convites
- Geração e validação de QR Codes
- Assinatura de tokens de convite
- Solicitações de acesso
- Solicitações de renovação
- Aprovação e recusa de convites
- Histórico de acessos
- Comunicação entre moradores e convidados
- Controle de ambientes

## Principais endpoints

| Método | Endpoint | Finalidade |
|---|---|---|
| POST | /api/auth/login | Autenticação |
| POST | /api/auth/cadastro | Cadastro público |
| POST | /api/auth/refresh | Renovação do JWT |
| GET | /api/me | Dados do usuário autenticado |
| GET | /api/ambientes | Consulta de ambientes |
| GET | /api/convidado/qrcodes | QR Codes do convidado |
| GET | /api/convidado/entradas | Histórico do convidado |
| GET | /api/convidado/solicitacoes | Solicitações do convidado |
| GET | /api/morador/solicitacoes | Solicitações recebidas |
| GET | /api/portaria/convites/pendentes | Convites pendentes |
| POST | /api/acessos/validar | Validação de QR Code |
| GET | /api/acessos | Histórico de acessos |
| GET | /actuator/health | Saúde da aplicação |

As permissões e os contratos completos dos endpoints
devem ser consultados no Swagger.

## Documentação da API

Swagger UI:

http://localhost:8080/swagger-ui/index.html

OpenAPI:

http://localhost:8080/v3/api-docs

Health Check:

http://localhost:8080/actuator/health

Para verificar a saúde da aplicação pelo PowerShell:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

## Estrutura do projeto

```text
mainpass-backend/
├── src/
│   ├── main/
│   │   ├── java/br/mainpass/acesso/
│   │   └── resources/
│   │       ├── db/
│   │       │   ├── migration/
│   │       │   └── dev/
│   │       ├── application.yml
│   │       └── application-dev.yml
│   └── test/
├── .env.example
├── .gitignore
├── .dockerignore
├── docker-compose.yml
├── Dockerfile
├── pom.xml
└── README.md
```

## Compilação e testes

Com Maven instalado:

```powershell
mvn clean compile
mvn test
mvn clean package
```

O arquivo executável padrão será gerado em:

target/mainpass-backend-0.0.1-SNAPSHOT.jar

Para verificar as dependências:

```powershell
mvn dependency:tree
```

O relatório de cobertura do JaCoCo está disponível em:

target/site/jacoco/index.html

## Segurança

- Autenticação baseada em JWT.
- Controle de autorização no backend.
- Senhas armazenadas utilizando BCrypt.
- Tokens de convite assinados com HMAC-SHA256.
- Validação da validade e utilização dos QR Codes.
- Credenciais armazenadas em variáveis de ambiente.
- Registro das tentativas de acesso.
- Controle de acesso conforme o perfil do usuário.

O arquivo .env nunca deve ser publicado no GitHub.

O arquivo .env.example deve conter somente exemplos
e campos sem credenciais reais.

As contas de demonstração devem permanecer restritas
ao ambiente de desenvolvimento.

## Solução de problemas

### Communications link failure

Verifique se o MySQL está em execução:

```powershell
docker compose ps -a
Test-NetConnection 127.0.0.1 -Port 3307
```

### Access denied

Verifique se as credenciais do .env correspondem
às credenciais existentes no MySQL.

Alterar o .env não modifica automaticamente as senhas
de um banco que já foi inicializado.

### Docker Compose não encontra a configuração

Confirme se o terminal está na pasta correta:

```powershell
Test-Path .\docker-compose.yml
Test-Path .\.env
Test-Path .\pom.xml
```

### API não inicializa

Consulte os logs:

```powershell
docker compose logs --tail=200 api
```

### Banco de dados sem tabelas

Verifique a inicialização do Spring Boot e os logs
do Flyway antes de modificar o banco de dados.

Não crie manualmente tabelas gerenciadas pelas migrations.

## Persistência dos dados

O MySQL utiliza um volume Docker persistente.

Não altere o nome do volume sem verificar onde os dados
existentes estão armazenados.

Realize backups antes de alterações estruturais.

O comando docker compose down -v remove volumes gerenciados
pelo Compose e pode causar perda dos dados armazenados.

## Repositórios

Backend:
https://github.com/GuiSantoz/mainpass-backend

Frontend:
https://github.com/GuiSantoz/mainpass-frontend

## Desenvolvedores

- André Marques Romão
- Guilherme Nícolas Carvalho Santos

## Orientador

- Ricardo Orrico

## Instituição

SENAI — Técnico em Desenvolvimento de Sistemas

São Paulo — 2026

---

MainPass — Sistema de Controle de Acesso via QR Code
