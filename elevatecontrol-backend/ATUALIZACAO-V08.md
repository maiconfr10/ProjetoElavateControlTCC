# Atualização v0.8 - Fluxo corretivo com aceite do cliente

## Novidades
1. Técnico conclui o registro corretivo regularizado sem exigir assinatura do cliente naquele momento; o chamado fica **Aguardando confirmação do cliente**.
2. Usuário com perfil **cliente** vinculado ao mesmo cliente do prédio pode confirmar em `POST /api/chamados/{id}/confirmar`. O servidor confere perfil, vínculo e estado, registra o usuário e a data, e então altera para **Concluído**.
3. Cadastro de prédio registra `nomeResponsavel` (síndico/administrativo), preservando `nome` como identificação técnica gerada a partir do endereço quando omitido.
4. Apenas técnico atribuído pode iniciar atendimento ou registrar visitas.
5. Ao abrir chamado, frontend permite selecionar Cliente → Prédio → Elevador; o backend já valida o vínculo do cliente.

## Banco de dados
**NÃO apague o banco.** Ao iniciar esta versão, o Flyway aplicará automaticamente `V3__aceite_cliente_e_responsavel_predio.sql` em uma instalação com V1 e V2 existentes. Faça backup do banco antes de atualizar. Campos anteriores são preservados, e registros antigos terão `nome_responsavel` nulo até serem atualizados.

## Variáveis no Spring Tools > Run Configurations > Environment
Configure `DB_USER` (no PC do curso: `root`), `DB_PASSWORD` (senha local do MySQL) e, se necessário, `DB_URL`; configure também as variáveis `BOOTSTRAP_ADMIN_*` para uma base nova. Não coloque senhas no Git.

## Teste manual essencial
1. Login como administrador: cadastrar cliente, prédio com responsável e elevador; cadastrar usuário com perfil Cliente e vincular esse cliente; cadastrar técnico.
2. Abrir chamado corretivo escolhendo cliente → prédio → elevador; atribuir técnico.
3. Como técnico, iniciar e registrar visita com `Atendimento regularizado`, sem assinatura de aprovação do cliente. O chamado deve ficar `Aguardando confirmação do cliente`.
4. Como cliente vinculado, abrir o chamado e clicar **Confirmar conclusão**. O status deve mudar para `Concluído` e relatório deve indicar a confirmação.
5. Verificar que cliente de outro vínculo, técnico e admin **não conseguem** confirmar por API; somente técnico atribuído pode iniciar e registrar visita.
6. Confirmar que os scripts de demonstração antigos de recriação do banco são **destrutivos** e não devem ser rodados sobre dados reais.

## Observação
A confirmação nessa versão é uma ação autenticada no aplicativo com registro de usuário e horário, **não uma assinatura digital qualificada**. Para produção, recomenda-se armazenar mais evidências, política de contestação e testes de integração com MySQL.


## Funcionalidade opcional: carga automática de dados de demonstração

Para um novo MySQL **local**, sem dados operacionais, é possível configurar
`DEMO_AUTO_SEED=true` no Environment do Spring Tools. O Spring executa Flyway
V1/V2/V3, cadastra o administrador e carrega os SQLs 01, 02 e 03 em transação
única, sem duplicar registros nas próximas inicializações. A opção fica desligada
por padrão; veja `CARGA_AUTOMATICA_V08.md`.
