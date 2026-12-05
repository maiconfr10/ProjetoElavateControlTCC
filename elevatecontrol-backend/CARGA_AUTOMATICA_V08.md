# ElevateControl v0.8 — Carga automática de demonstração

## Objetivo

Na **primeira inicialização de um banco vazio**, criar as tabelas com Flyway,
criar o administrador inicial e inserir os registros fictícios (scripts SQL 01, 02 e 03)
**automaticamente**, sem executar esses arquivos manualmente no Workbench.

## Passo 1 — Preparar MySQL

Verifique que o MySQL 8 está ativo e crie apenas o banco:

```sql
CREATE DATABASE IF NOT EXISTS elevatecontrol
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

**NÃO apague nem recrie um banco que contenha dados importantes.** O script `00` não
faz parte da inicialização automática.

## Passo 2 — Spring Tools

Importe `elevatecontrol-backend` como Maven Project (`pom.xml`). Depois abra
**Run > Run Configurations... > Spring Boot App > ElevateControlApplication > Environment**.

| Name | Value |
| --- | --- |
| `DB_USER` | `root` (ou seu usuário local; há `root` como padrão) |
| `DB_PASSWORD` | senha local do MySQL — nunca coloque no GitHub |
| `DB_URL` | `jdbc:mysql://localhost:3306/elevatecontrol` (opcional; já vem configurado) |
| `BOOTSTRAP_ADMIN_PASSWORD` | senha inicial forte (mínimo 12 caracteres) |
| `DEMO_AUTO_SEED` | `true` |

O nome e o e-mail iniciais do administrador já possuem valores padrão.
Clique **Apply → Run**. A sequência será:

1. MySQL conecta ao banco `elevatecontrol`.
2. Flyway aplica `V1`, `V2` e `V3` se necessário.
3. `BootstrapAdmin` cria o administrador (somente se ainda não existir).
4. O seeder verifica se a base possui outros dados.
5. Se estiver vazia, executa **01, 02, 03** em uma única transação.
6. O backend inicia na porta `8090`.

O `00_RECRIAR_BANCO_APAGA_TUDO.sql` **nunca** é utilizado automaticamente.
O `04_CONFERIR_DADOS.sql` serve apenas para verificação manual.

## Passo 3 — Conferir dados

No MySQL Workbench:

```sql
USE elevatecontrol;
SELECT COUNT(*) AS clientes FROM clientes;      -- 4
SELECT COUNT(*) AS predios FROM predios;        -- 6
SELECT COUNT(*) AS elevadores FROM elevadores;  -- 10
SELECT COUNT(*) AS chamados FROM chamados;      -- 11
SELECT COUNT(*) AS checklists FROM checklists;   -- 4
SELECT perfil, COUNT(*) AS total FROM usuarios GROUP BY perfil;
```

Resultado esperado com um administrador criado pelo Spring:
`admin=1`, `tecnico=3`, `cliente=4`.

## Reinicialização

Se você encerrar e iniciar o backend novamente, os registros existentes
fazem a carga ser **ignorada**, sem duplicação nem atualização de dados.
Se houver **qualquer dado operacional** já cadastrado, também não tentará
executar os scripts, por segurança.

## Para desligar

Altere `DEMO_AUTO_SEED` para `false` ou remova-o da aba Environment.
Por padrão a função já fica desligada.

## Avisos

- Não combine esta opção com o perfil Spring `demo` nem `prod`.
- Execute apenas no **MySQL local** e somente para demonstração.
- As contas fictícias possuem senhas conhecidas; nunca publique esse banco na internet.
- Mudar `BOOTSTRAP_ADMIN_PASSWORD` após o administrador existir **não** altera sua senha no MySQL.
- Se a carga falhar, o backend registra o erro e reverte a transação dos três scripts.
- Os arquivos SQL são incorporados pelo Maven no classpath para uso via STS ou JAR.


**v0.9:** Flyway V4 adiciona `clientes.ativo` (DEFAULT TRUE). Os scripts 01 e 04 foram atualizados; 02 e 03 continuam válidos. O script 00 é destrutivo e não participa da carga automática.
