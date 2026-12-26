# Webhook do GitHub

Uma issue aberta no seu fork de demonstração vira um ticket, passa pela triagem e recebe um comentário com stack, causa provável, arquivos suspeitos e casos parecidos.

```
GitHub -> POST /webhooks/github -> ticket.opened -> triagem -> ticket.triaged -> comentário na issue
```

## Configurar

1. No `.env`:

   ```bash
   GITHUB_WEBHOOK_SECRET=<openssl rand -hex 24>
   GITHUB_WEBHOOK_REPOS=seu-usuario/seu-fork
   GITHUB_COMMENT_TOKEN=<token fine-grained, só nesse repositório, com "Issues: read and write">
   ```

2. Exponha a porta `8082` com um túnel temporário (o serviço só escuta em localhost).
3. No fork: Settings > Webhooks > Add webhook. URL `https://<túnel>/webhooks/github`, content type `application/json`, o mesmo segredo e só o evento **Issues**.

## Proteções

- Sem segredo configurado, todo pedido é recusado. A assinatura HMAC do corpo é conferida antes de ler o JSON.
- Só os repositórios da lista são ouvidos e comentados. Tickets importados de projetos de terceiros nunca recebem comentário.
- O corpo do pedido é limitado a 1 MB antes de conferir a assinatura.
- Com uma chave pessoal não dá para criar nem alterar o ticket de uma issue: só o webhook e a chave da instalação podem.
- Um evento repetido não comenta de novo.
- O texto da issue e do modelo vai como código no comentário: não menciona pessoas nem cria link em outros projetos.

> **Atenção:** o comentário mostra títulos de casos e caminhos de arquivos da base, e o modelo lê o conteúdo dos casos. Em um repositório público, qualquer pessoa pode abrir uma issue para tentar extrair isso. Use só com a base de demonstração ou em repositórios privados do time.
