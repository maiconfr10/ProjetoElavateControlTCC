# ElevateControl v0.8 — Backend preconfigurado para o computador do curso

## O que ja esta configurado no `application.yml`

| Variavel | Valor padrao |
| --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/elevatecontrol?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC` |
| `DB_USER` | `root` |
| `BOOTSTRAP_ADMIN_NAME` | `Administrador Inicial` |
| `BOOTSTRAP_ADMIN_EMAIL` | `admin@exemplo.com` |
| `PORT` | `8090` |

**As senhas nao estao salvas no codigo, e isso e intencional.** Os valores acima sao defaults: se voce definir a mesma variavel no Environment, o valor configurado no Environment prevalece.

## Opcao A — Iniciar pelo Spring Tools (recomendado se voce ja usa o STS)

1. Importe `elevatecontrol-backend` como **Existing Maven Project**.
2. Acesse **Run > Run Configurations > Spring Boot App > ElevateControlApplication > Environment**.
3. Adicione apenas estas variaveis:
   - `DB_PASSWORD` = senha do usuario `root` do MySQL deste computador.
   - `BOOTSTRAP_ADMIN_PASSWORD` = uma senha inicial forte com pelo menos 12 caracteres.
4. Clique **Apply** e depois **Run**.
5. Caso ja existam variaveis antigas `DB_USER`, `DB_URL`, `BOOTSTRAP_ADMIN_NAME` ou `BOOTSTRAP_ADMIN_EMAIL` na configuracao, elas **sobrescrevem os defaults**. Confira se estao corretas.

Essas duas senhas precisam ser cadastradas **uma vez em cada configuracao de execucao do STS**. Nao precisa colocar senha no `application.yml`.

## Opcao B — Iniciar com duplo clique no Windows

Se voce possui **Java 21 e Maven instalados** e MySQL funcionando, execute `INICIAR_BACKEND_WINDOWS.cmd`.
O programa pergunta as duas senhas de forma oculta e inicia o Spring Boot. Nenhuma senha e salva em arquivos. As senhas devem ser digitadas novamente a cada inicializacao desse script.

Se o Windows informar que o Maven nao foi encontrado, utilize a opcao A (Spring Tools) ou instale Maven.

## Antes da primeira execucao

No MySQL Workbench, para criar o banco caso nao exista:

```sql
CREATE DATABASE IF NOT EXISTS elevatecontrol
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Nao precisa criar tabelas manualmente: o **Flyway** aplica V1, V2 e V3 ao iniciar a aplicacao. **Nao execute os scripts destrutivos de demonstracao** sobre banco com dados reais.

A conta `admin@exemplo.com` so e criada quando **nao existe administrador**. Ela exige troca de dados e senha no primeiro acesso. Mudar a variavel de senha depois nao altera a senha de um administrador ja criado.

Teste a aplicacao em `http://localhost:8090/actuator/health`.

## Seguranca

- Evite usar `root` fora de ambiente de testes; em producao crie um usuario MySQL com privilegios limitados.
- Nao envie senhas, `.env`, capturas de credenciais ou configuracoes pessoais ao GitHub.
- Se a senha do administrador ficar exposta, troque-a imediatamente.
- O frontend continua separado e usa a API na porta 8090.


## Carga automática de dados fictícios (opcional, v0.8)

Se o banco `elevatecontrol` estiver **vazio** (somente o admin inicial),
abra **Run Configurations > Spring Boot App > Environment > Add...** e cadastre:

`DEMO_AUTO_SEED=true`

Após o Spring Boot se conectar e o Flyway executar V1/V2/V3, o backend criará
o administrador inicial e carregará os SQLs 01, 02 e 03 automaticamente.
**Não execute os scripts 01–03 manualmente quando esta opção estiver ativa.**
Em outras inicializações, ou se houver dados operacionais, a carga será pulada.
Não apaga tabelas nem executa o script 00.

Para desligar, defina `DEMO_AUTO_SEED=false` (padrão).
Mais detalhes em `CARGA_AUTOMATICA_V08.md`.
