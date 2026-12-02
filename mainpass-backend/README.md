# MainPass — Backend

API REST para controle de acesso com convites digitais e QR Code. Java 21, Spring Boot 4.1.1, Maven, Spring Security/JWT, MySQL 8.4 e Flyway.

## Desenvolvimento local (Windows)

Abra a pasta que contém o `pom.xml` no IntelliJ, configure JDK 21 e use Maven 3.9+. Inicie um MySQL acessível. Se já houver um banco do MainPass, faça backup antes de migrar; não apague o volume ou as migrations.

Teste a conexão com as credenciais existentes:

```powershell
mysql -h localhost -P 3306 -u acesso -p
```

O schema padrão é `acesso_qrcode`. Se estiver usando outro, ajuste `DB_URL` ou `DB_NAME` (Docker). Utilize um usuário próprio para a aplicação; ele precisa das permissões necessárias às migrations do Flyway e ao CRUD nesse schema. O usuário e a senha devem corresponder ao servidor real.

Configure as variáveis no IntelliJ (Run > Edit Configurations > Environment variables) ou na mesma sessão do PowerShell que executará o Maven:

- `DB_USER`: usuário real; `DB_USERNAME` é aceito apenas por compatibilidade.
- `DB_PASSWORD`: senha real (não publique).
- `DB_URL`: opcional para banco local padrão.
- `JWT_SECRET` e `MAINPASS_CONVITE_TOKEN_SECRET`: segredos independentes com pelo menos 32 bytes.
- `SPRING_PROFILES_ACTIVE=dev`: somente em banco de demonstração, para carregar `db/dev`.
- `CORS_ORIGINS`: origens do frontend, por padrão localhost nas portas 5173 e 4173.

O arquivo `.env` não é carregado automaticamente pelo Spring Boot ao executar `mvn spring-boot:run`. Use as variáveis reais do processo. O Docker Compose lê `.env` e injeta as variáveis no container.

```powershell
mvn clean test
mvn spring-boot:run
```

API: http://localhost:8080 | Swagger: http://localhost:8080/swagger-ui/index.html | Saúde: http://localhost:8080/actuator/health

## Docker Compose (alternativa)

```powershell
Copy-Item .env.example .env
# Edite .env antes de executar o comando a seguir.
docker compose up --build -d
docker compose ps
docker compose logs -f api
```

Se houver MySQL local ocupando a porta 3306, use apenas um servidor ou ajuste os mapeamentos e a configuração correspondente. `DB_USER` não deve ser `root` no Compose. Alterar as variáveis de inicialização não altera senhas de um volume MySQL já criado. Ajuste as credenciais no banco existente sem remover os dados.

## Perfis e segurança

Cadastro público cria CONVIDADO. USUARIO é morador; OPERADOR é portaria; ADMIN é administrador. A API exige autorização do servidor. O perfil padrão não carrega dados de demonstração. Use dev explicitamente apenas com banco separado de desenvolvimento. O seeder de porteiro exige perfil dev, `PORTEIRO_SEED_ENABLED=true` e dados de configuração, e não redefine senha/perfil de conta existente. Contas de demonstração antigas precisam ser desativadas ou ter suas credenciais alteradas antes de qualquer publicação; o código não as remove. Não misture o banco de dev com o de produção. Segredos existentes devem ser preservados na implantação se ainda forem confiáveis: trocar o segredo JWT encerra sessões; trocar o segredo de convite invalida QR Codes emitidos. Se foram publicados, rotacione-os e reemita os convites.

## Fluxo e rotas principais

- `POST /api/auth/login` e `POST /api/auth/cadastro`.
- `GET /api/me` e `POST /api/auth/refresh`.
- `/api/morador/convidados`, `/api/morador/solicitacoes`, `/api/morador/convites`.
- `/api/convidado/qrcodes`, `/api/convidado/entradas`, `/api/convidado/solicitacoes`.
- `/api/portaria/convites/pendentes`, `/api/portaria/convites/{id}/aprovar` e `/recusar`.
- `POST /api/acessos/validar`: operador/admin autenticado, corpo `{"token":"...","ambienteId":1}` (ID de ambiente ativo real). O service encaminha tokens MPC ao validador de convite; os demais ao validador convencional. Resposta: `resultado`, `motivo`, `nomeUsuario`.
- `GET /api/acessos`: histórico; filtro `resultado=AUTORIZADO`, `RECUSADO` ou `CODIGO_INVALIDO`.
- `/api/chamados` e rotas de chat de morador/convidado.

## Estrutura

`src/main/java/br/mainpass/acesso` organiza controllers, services, entidades, DTOs e repositories por domínio. `src/main/resources/db/migration` contém V1–V11; não edite migrations já aplicadas. `src/test/java` contém testes unitários. `PATCHES.md` é histórico e pode descrever pendências já corrigidas neste pacote; use este README e o Swagger como referência atual.

## Limites e validação

Execute testes reais de MySQL e a leitura do QR no navegador antes de publicar. O pacote não é uma auditoria de produção: HTTPS, backups, rate limiting, gestão de segredos, política LGPD, autorização por condomínio/ambiente e testes de concorrência ainda precisam ser avaliados. `ddl-auto=validate` pode revelar divergências preexistentes; corrija por novas migrations, não com `ddl-auto=update` ou `flyway clean`.
