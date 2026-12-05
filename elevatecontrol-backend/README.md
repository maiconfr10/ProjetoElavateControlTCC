# 🛗 ElevateControl — Backend v0.8

**API REST do sistema de gestão de manutenção de elevadores · Projeto Integrador / TCC**

Backend com **Java 21, Spring Boot 3.5.16, Spring Security, Spring Data JPA, Maven, MySQL 8, Flyway e Apache PDFBox**. Gerencia usuários e permissões, clientes, prédios, elevadores, chamados, visitas, checklist mensal de 29 rotinas, auditoria e relatórios PDF.

> **Versão 0.8:** inclui a aprovação de atendimento corretivo pelo cliente e o campo de síndico/administrativo no cadastro de prédios. Esta é uma aplicação acadêmica; não foi homologada para produção.

## Configuracao simplificada para o PC do curso

Este pacote ja traz `DB_USER=root`, a URL `localhost:3306/elevatecontrol`,
`BOOTSTRAP_ADMIN_NAME=Administrador Inicial` e `BOOTSTRAP_ADMIN_EMAIL=admin@exemplo.com`
como valores padrao no `application.yml`. **As senhas continuam fora do codigo.**

No **Spring Tools > Run Configurations > Environment**, basta definir
`DB_PASSWORD` (senha real do MySQL) e `BOOTSTRAP_ADMIN_PASSWORD`
(senha inicial forte com 12 ou mais caracteres). Se voce tiver variaveis antigas
nesse painel, elas substituem os valores padrao do projeto.

Como alternativa, no Windows com Maven instalado, abra `INICIAR_BACKEND_WINDOWS.cmd`:
ele pergunta as duas senhas sem exibi-las no terminal e inicia o backend.

Veja `CONFIGURACAO_PC_CURSO.md` para o passo a passo completo.

## 1. Requisitos

- JDK **21** (`java -version`).
- Maven instalado (`mvn -version`) ou importação Maven pelo Spring Tools/Eclipse.
- MySQL **8.x** (no computador local ou via Docker Compose).
- Banco chamado `elevatecontrol`, acessível pelo usuário configurado.

## 2. Preparar o banco sem apagar registros

No MySQL Workbench, execute **apenas se o banco ainda não existir**:

```sql
CREATE DATABASE IF NOT EXISTS elevatecontrol
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

**Não é necessário executar `CREATE TABLE` manualmente.** O **Flyway** realiza as migrações ao iniciar:

| Arquivo | Função |
| --- | --- |
| `V1__schema.sql` | Estrutura inicial das tabelas |
| `V2__primeiro_acesso.sql` | Flags de troca obrigatória de senha e configuração inicial |
| `V3__aceite_cliente_e_responsavel_predio.sql` | Responsável pelo prédio e auditoria do aceite do cliente |

A migração V3 foi projetada para **preservar os dados existentes**. Faça backup do MySQL antes de atualizar um banco já utilizado. Não execute `scripts/sql/00_RECRIAR_BANCO_APAGA_TUDO.sql`: ele **apaga todos os dados**.

## 3. Configurar no Spring Tools (STS/Eclipse)

1. **File → Import → Maven → Existing Maven Projects** e selecione `elevatecontrol-backend`, onde está o `pom.xml`.
2. Abra **Run → Run Configurations → Spring Boot App → ElevateControlApplication → Environment**.
3. Adicione as variáveis abaixo (não coloque senhas no `application.yml`):

| Name | Value de exemplo / orientação |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/elevatecontrol` |
| `DB_USER` | Usuário local do MySQL, por exemplo `root` no PC do curso |
| `DB_PASSWORD` | **Senha real do MySQL naquele computador** (não publicar) |
| `BOOTSTRAP_ADMIN_NAME` | `Administrador Inicial` |
| `BOOTSTRAP_ADMIN_EMAIL` | E-mail administrativo exclusivo criado por você |
| `BOOTSTRAP_ADMIN_PASSWORD` | Senha inicial forte com **pelo menos 12 caracteres** |
| `FRONTEND_ORIGINS` | `http://localhost:5173` (padrão) |

4. Clique **Apply → Run**. Por padrão, o Spring Boot usa a porta **8090**.
5. Consulte `http://localhost:8090/actuator/health` e verifique o status `UP`.

**Primeiro administrador:** o `BootstrapAdmin` só cria a conta se **não houver administrador cadastrado**. A conta inicial exige alteração de nome, e-mail e senha no primeiro acesso. Alterar `BOOTSTRAP_ADMIN_PASSWORD` depois não muda a senha de uma conta já existente.

> Um arquivo `.env` criado para o Docker Compose **não é lido automaticamente** pelas configurações de execução do Spring Tools ou pelo `mvn spring-boot:run`. Defina as variáveis no processo Java ou no sistema operacional.

## 4. Executar pelo Maven

Depois de definir as variáveis de ambiente no terminal:

```bash
mvn clean test
mvn spring-boot:run
```

Para gerar o JAR e executá-lo:

```bash
mvn clean package
java -jar target/elevatecontrol-backend-1.0.0.jar
```

O `pom.xml` define a versão do artefato como `1.0.0` (versão **técnica** do JAR), enquanto a versão funcional do sistema documentada aqui é **0.8**.

### MySQL pelo Docker (opcional)

O projeto inclui `docker-compose.yml` com o MySQL 8.4. Copie `.env.example` para `.env`, substitua todos os placeholders de senhas e execute:

```bash
docker compose --env-file .env up -d
```

Se já estiver usando o MySQL do Windows na porta 3306, **não inicie o contêiner na mesma porta**. O Compose sobe o banco, **não a aplicação Java**; informe também `DB_USER` e `DB_PASSWORD` ao Spring Boot.

## 5. Regras de negócio v0.8

1. O **administrador** cadastra cliente, prédio, elevador e usuário técnico; pode atribuir chamados.
2. Um usuário **Cliente** é associado a um cliente/condomínio e acessa os prédios desse cadastro, conforme as permissões aplicadas pela API.
3. Ao abrir chamado, a interface orienta a seleção **Cliente → Prédio → Elevador**; o backend confere se o elevador pertence ao prédio e se um usuário Cliente está autorizado.
4. Apenas o **técnico atribuído** pode iniciar o chamado e registrar sua visita técnica.
5. Se o corretivo for registrado como **Atendimento regularizado**, o chamado fica em **Aguardando confirmação do cliente**.
6. Somente um usuário com perfil **Cliente** e vínculo com o prédio do chamado pode executar `POST /api/chamados/{id}/confirmar`. A API registra `confirmadoPorClienteId` e `confirmadoEm` e muda o status para **Concluído**.
7. Os PDFs dos relatórios técnicos são gerados pelo backend; a confirmação autenticada não equivale, por si só, a assinatura digital qualificada.

## 6. Principais endpoints

| Operação | Endpoint |
| --- | --- |
| Obter CSRF e sessão | `GET /api/auth/csrf`, `GET /api/auth/me` |
| Login / logout | `POST /api/auth/login`, `POST /api/auth/logout` |
| Primeiro acesso | `POST /api/auth/complete-setup` |
| Alterar senha e perfil | `POST /api/auth/change-password`, `PUT /api/auth/profile` |
| Recuperação de senha | `POST /api/auth/forgot-password`, `POST /api/auth/reset-password` |
| Clientes | `GET/POST /api/clientes`, `GET /api/clientes/nomes-visiveis` |
| Prédios | `GET/POST /api/predios` |
| Elevadores | `GET/POST /api/elevadores`, `PATCH /api/elevadores/{id}` |
| Usuários | `GET/POST /api/usuarios` |
| Chamados | `GET/POST /api/chamados`, `PATCH /api/chamados/{id}/atribuicao`, `POST /api/chamados/{id}/iniciar` |
| Confirmar corretivo | `POST /api/chamados/{id}/confirmar` |
| Visitas/checklists | `GET/POST /api/checklists`, `GET /api/checklists/catalogo/mensal-2026` |
| Histórico | `GET /api/chamados/{id}/visitas` |
| Indicadores | `GET /api/dashboard/resumo` |
| Relatório PDF | `GET /api/relatorios/{id}/pdf` |
| Saúde | `GET /actuator/health` |

Veja também [docs/CONTRATOS_API.md](docs/CONTRATOS_API.md) para documentação de contratos anterior à v0.8; para o fluxo novo, prevalecem este README e [ATUALIZACAO-V08.md](ATUALIZACAO-V08.md).

## 7. Segurança

- Senhas de contas: **BCrypt**; sessão por cookie HttpOnly e CSRF protegido pelo Spring Security.
- O cliente só acessa dados autorizados de seu vínculo; o técnico só inicia chamados atribuídos a ele.
- `DB_PASSWORD` e `BOOTSTRAP_ADMIN_PASSWORD` pertencem ao ambiente local, **não ao GitHub**.
- Em HTTPS real, use `SESSION_COOKIE_SECURE=true` e revise CORS, configuração de proxy, segurança de cookies, e-mails e rate limiting.
- Recuperação por e-mail depende de SMTP configurado; os campos `SMTP_*` são opcionais para o restante da API.
- O perfil Spring `demo` contém dados e credenciais fictícios; **não ative em produção** e não o misture com scripts de demonstração manual.

## 8. Scripts de demonstração (opcionais e perigosos)

Pasta: `scripts/sql/`.

| Ordem | Script | Atenção |
| --- | --- | --- |
| 00 | `00_RECRIAR_BANCO_APAGA_TUDO.sql` | **DESTRÓI o banco**; nunca executar se quiser preservar dados |
| 01 | `01_CADASTROS_DEMO.sql` | Cadastros fictícios |
| 02 | `02_CHAMADOS_DEMO.sql` | Chamados fictícios |
| 03 | `03_VISITAS_RELATORIOS_DEMO.sql` | Visitas e relatórios fictícios |
| 04 | `04_CONFERIR_DADOS.sql` | Consultas para conferir a base |

Os scripts 01 e 02 são da versão v0.8 e incluem `nome_responsavel` e a confirmação do chamado CH-1008. O script 03 preserva os registros fictícios. **A execução real no MySQL deve ser validada no PC do curso**. Com a carga automática ativada, não execute os scripts manualmente.

## 9. Popular o banco automaticamente na primeira inicialização (opcional)

O backend oferece agora **`DEMO_AUTO_SEED=true`**. A opção vem **desativada por padrão** (`false`).
Com ela ativa, depois que o Flyway tiver aplicado V1, V2 e V3 e o
`BootstrapAdmin` tiver criado o administrador, o backend executará automaticamente:

1. `01_CADASTROS_DEMO.sql` — clientes, prédios, elevadores e 7 usuários fictícios;
2. `02_CHAMADOS_DEMO.sql` — 11 chamados fictícios;
3. `03_VISITAS_RELATORIOS_DEMO.sql` — 4 checklists/relatórios fictícios.

Os scripts são os mesmos arquivos de `scripts/sql/`; o **Maven os inclui no classpath do JAR**.
Um único commit JDBC confirma a carga completa; em caso de erro, ocorre rollback.

**Como ativar no Spring Tools:** Run → Run Configurations → Spring Boot App →
`ElevateControlApplication` → Environment → Add:

| Name | Value |
| --- | --- |
| `DB_PASSWORD` | Senha do seu MySQL (não publicar) |
| `BOOTSTRAP_ADMIN_PASSWORD` | Senha inicial forte (12+ caracteres, não publicar) |
| `DEMO_AUTO_SEED` | `true` |

Depois, **Apply → Run**. Em banco vazio, crie apenas o banco `elevatecontrol`
antes de iniciar. O Flyway cria as tabelas, o administrador é criado e, em seguida,
os dados de demonstração são inseridos.

**Segurança e proteção contra duplicações:**

- O `00_RECRIAR_BANCO_APAGA_TUDO.sql` e o `04_CONFERIR_DADOS.sql` **nunca**
  são executados automaticamente.
- Se já existem usuários que não são administradores, clientes, prédios,
  elevadores, chamados ou checklists, **a carga inteira é ignorada**; nunca
  sobrescreve registros existentes nem tenta completar parcialmente dados.
- Em reinicializações, portanto, os dados não são duplicados.
- Não ative com os perfis Spring `demo` ou `prod`. O recurso só aceita
  **MySQL local** (`localhost` ou `127.0.0.1`), banco `elevatecontrol`.
- Os sete usuários fictícios possuem senha pública descrita nos scripts;
  não exponha a instância à internet.
- Para desligar, remova `DEMO_AUTO_SEED` do Environment ou use `false`.
- **O banco não é criado automaticamente**: crie-o antes no MySQL Workbench.
- O `BOOTSTRAP_ADMIN_PASSWORD` não redefine a senha de um administrador já existente.

> Com `DEMO_AUTO_SEED=true`, **não rode manualmente os scripts 01–03**.
> Para um banco com dados, faça backup; a carga automática será pulada.

## 10. Teste mínimo antes de apresentar

1. `mvn clean test` e `mvn clean package` sem erros.
2. Inicialização com banco novo e migrações Flyway V1 → V2 → V3.
3. Login administrador e troca de senha do primeiro acesso.
4. Cadastro de cliente, prédio com responsável, elevador, técnico e usuário Cliente vinculado.
5. Chamado corretivo atribuído; confirmar que apenas o técnico pode iniciar e registrar.
6. Visita regularizada → **Aguardando confirmação do cliente**.
7. Usuário Cliente autorizado confirma → **Concluído**; usuário de outro cliente não pode confirmar.
8. Download do PDF e conferência da informação de aprovação.

## 11. Resultado da revisão deste ZIP

A estrutura foi inspecionada (fontes, DTOs, controladores, segurança, migrações e testes Java). **Não foi possível executar os testes Maven nem uma integração MySQL neste ambiente**, porque o Maven e as dependências Java não estão disponíveis. Consulte [RELATORIO_DE_REVISAO_V08.md](../RELATORIO_DE_REVISAO_V08.md) para limitações e verificações executadas.

Consulte também o [guia do frontend](../elevatecontrol-frontend/README.md), [ATUALIZACAO-V08.md](ATUALIZACAO-V08.md) e [README-DEMONSTRACAO.md](README-DEMONSTRACAO.md) (histórico de demonstração v0.7).


**v0.9:** Flyway V4 adiciona `clientes.ativo` (DEFAULT TRUE). Os scripts 01 e 04 foram atualizados; 02 e 03 continuam válidos. O script 00 é destrutivo e não participa da carga automática.


## Atualização v0.9 — Cadastro completo e gestão de acessos

O frontend e o backend agora permitem cadastrar cliente + prédio + elevadores em uma operação, editar cadastros de edifícios e equipamentos, desativar clientes sem perder o histórico e atualizar/desativar/reativar acessos de usuários. O Flyway V4 acrescenta `clientes.ativo`, com valor padrão TRUE. Ver o arquivo `../TESTES_E_MIGRACAO_V09.md`.
