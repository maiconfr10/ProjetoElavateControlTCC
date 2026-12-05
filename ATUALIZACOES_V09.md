# ElevateControl v0.9 — Atualizações aplicadas

O pacote contém todo o código-fonte do backend e frontend extraído da última cópia do repositório enviada pelo usuário, com as seguintes mudanças:

- Cliente: novo cadastro completo transacional (cliente + prédio/endereço + 1–20 elevadores, com identificação, marca e modelo).
- Prédios e elevadores: remoção de botões de criação; edição das informações já cadastradas.
- Clientes: edição, desativação lógica e reativação; preservação do histórico e bloqueio de acesso de cliente inativo no backend.
- Equipe e acessos: edição de usuários, perfis e vínculos; desativação e reativação com proteção do administrador e dos técnicos com trabalhos pendentes.
- Banco: Flyway V4 (coluna `clientes.ativo`), preservando dados.
- SQL demonstrativo: 01 atualizado com clientes ativos; 04 atualizado com verificações de ativos/inativos; 02 e 03 preservados e compatíveis.
- Carregamento automático: `DEMO_AUTO_SEED` mantido, sempre opcional e para banco local vazio.

## Compatibilidade

A versão 0.9 é uma evolução não destrutiva da 0.8. **Não execute o script 00** a menos que deseje apagar todo um banco de testes.

## Verificações realizadas

- TypeScript: `tsc -b` aprovado.
- Java 21: parser sintático em 61 fontes, sem erros de sintaxe.
- Scripts SQL: conferidas as contagens e dependências dos scripts.
- Pendente: Maven/JUnit, build Vite de produção e integração real com MySQL. Realize essas etapas no Spring Tools e VS Code antes de substituir o sistema usado na apresentação.
