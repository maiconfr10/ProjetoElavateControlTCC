# ElevateControl Frontend v0.8 - Atualização do fluxo de cliente

Mudanças de interface e integração com o backend v0.8:

- Cadastro de prédio: campo visível `Nome do síndico ou administrativo` no lugar de `Nome do prédio`. A identificação técnica do prédio é obtida do endereço, preservando os nomes existentes no banco.
- Abertura de chamados: escolher **Cliente → Prédio do cliente → Elevador**. Usuário com perfil Cliente fica limitado ao seu vínculo.
- Administração: botão **Iniciar atendimento** foi retirado. Somente o técnico responsável visualiza e executa esse comando.
- Registro corretivo com todos os elevadores regularizados: pode ser salvo **sem assinatura de aprovação do cliente**; o status muda para **Aguardando confirmação do cliente**.
- Cliente vinculado: botão **Confirmar conclusão do atendimento** na visualização do chamado. A API valida a permissão e registra usuário/data.
- Dashboards e listagens: novo status e avisos de confirmação pendente.

## Execução

```bash
npm install
npm run dev
npm run build
```

Para backend real, use `.env` local com `VITE_AUTH_MODE=api` e `VITE_API_URL=http://localhost:8090/api` (conforme `.env.example`). Não inclua senhas em arquivos `VITE_`.

## Compatibilidade

Requer backend v0.8 com `POST /api/chamados/{id}/confirmar`, campos `nomeResponsavel`, `confirmadoEm` e `confirmadoPorClienteId`. Mantenha frontend e backend na mesma versão. O modo demo mantém a regra localmente; **não substitui** a validação de segurança no servidor.
