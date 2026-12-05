# ElevateControl v0.9 — Migração e testes

## Migração segura do MySQL

- **Não execute** `00_RECRIAR_BANCO_APAGA_TUDO.sql` para atualizar a versão.
- Faça um backup do banco antes da primeira inicialização da nova versão.
- Inicie o novo backend; Flyway executará **V4__cliente_ativo.sql**, acrescentando a coluna `clientes.ativo` com valor inicial `TRUE` para todos os cadastros anteriores.
- A antiga carga automática `DEMO_AUTO_SEED` permanece preservada; só atua em banco **local vazio** quando explicitamente ativada.
- Se já havia cadastros no MySQL, **não execute** novamente os scripts de demonstração.

## Scripts SQL revisados

- `01_CADASTROS_DEMO.sql`: incluiu `ativo=TRUE` nas quatro contas de clientes demonstrativos e comentário de compatibilidade Flyway V4.
- `02_CHAMADOS_DEMO.sql`: revisado — nenhum novo campo obrigatório em `chamados` na V4, sem alterações estruturais.
- `03_VISITAS_RELATORIOS_DEMO.sql`: revisado — nenhum novo campo obrigatório em `checklists` na V4, sem alterações estruturais.
- `04_CONFERIR_DADOS.sql`: incluiu consulta sobre os clientes ativos/inativos, seus prédios e elevadores, e os usuários ativos/inativos.
- `00_RECRIAR_BANCO_APAGA_TUDO.sql`: inalterado, deve ser executado somente por quem deseja **apagar integralmente** um banco de testes.

## Roteiro de validação no computador do curso

1. `mvn test` e `mvn package` no backend (Java 21).
2. `npm install`, `npm run typecheck`, `npm run build` no frontend.
3. Backup do banco; iniciar o backend para aplicar Flyway V4 e conferir a tabela `flyway_schema_history`.
4. Administrador: cadastrar um cliente com endereço, síndico e dois elevadores; confirmar no Workbench que houve um registro em `clientes`, um em `predios` e dois em `elevadores`.
5. Prédios e elevadores: editar endereço, responsável, marca e modelo. Reabrir a página para confirmar persistência.
6. Clientes: desativar um cliente e tentar login com usuário vinculado. O servidor deve negar; reativar e testar novamente.
7. Equipe e acessos: alterar vínculo de usuário Cliente, perfil de um usuário sem trabalhos pendentes e ativação/desativação de contas.
8. Tentar desativar o próprio administrador e um técnico com chamado pendente; a API deve rejeitar.
9. Confirmar que o fluxo de chamados, visita técnica, aceite do cliente e relatórios em PDF permanece funcional.
10. `DEMO_AUTO_SEED=true` somente em banco novo de demonstração, sem dados: conferência esperada de 4 clientes, 6 prédios, 10 elevadores, 8 usuários (incluindo admin), 11 chamados e 4 checklists.

## Limitações de validação nesta entrega

- **Frontend:** checagem TypeScript via `tsc -b` executada com sucesso.
- **Java:** 61 arquivos `.java` analisados sintaticamente pelo parser do JDK 21, sem erros de sintaxe.
- **Não validados aqui:** compilação Maven com dependências, testes JUnit com Spring, build Vite com binários Linux nativos e integração com seu MySQL (localhost). Essas etapas precisam ser concluídas no computador de execução.
