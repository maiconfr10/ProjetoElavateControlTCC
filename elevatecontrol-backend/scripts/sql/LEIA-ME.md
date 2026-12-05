# Scripts SQL de demonstração — ElevateControl v0.8

Use somente para dados fictícios no banco **local** `elevatecontrol`.

**Automático (opcional):** defina `DEMO_AUTO_SEED=true` no Environment do
Spring Tools. Após Flyway e bootstrap do administrador, o backend carrega
`01`, `02` e `03` somente se a base não tiver dados operacionais.
Nunca execute manualmente os scripts 01–03 quando a carga automática estiver ligada.

**Manual:** com `DEMO_AUTO_SEED=false`, depois de iniciar o backend pela primeira vez,
execute os arquivos SQL na ordem `01`, `02`, `03` e use `04` para conferir.

**ATENÇÃO:** `00_RECRIAR_BANCO_APAGA_TUDO.sql` destrói o banco e jamais é
executado pela carga automática. Não use com dados importantes.

Veja `../../CARGA_AUTOMATICA_V08.md` e `../../README-DEMONSTRACAO.md`.


**v0.9:** Flyway V4 adiciona `clientes.ativo` (DEFAULT TRUE). Os scripts 01 e 04 foram atualizados; 02 e 03 continuam válidos. O script 00 é destrutivo e não participa da carga automática.
