# Agente no WhatsApp (proposta, ainda não construído)

Objetivo: lançar e consultar pelo WhatsApp, como hoje no Telegram.

```
WhatsApp ── ponte não oficial ── agente ── API do NextFlow ── banco
                                   │
                                   └── documentos (RAG: regras e ajuda)
```

## Como responderia

| Você manda | Quem resolve | Precisa de IA? |
| --- | --- | --- |
| `LOJA DO LAGO 200` / `gasto diesel 120` | Lançamento rápido (já pronto) | Não |
| "quanto recebi hoje?" | Agente consulta movimento e relatórios | Sim |
| "como estorno um gasto?" | Busca nos documentos (RAG) | Sim |

Valores sempre vêm do banco, nunca de busca em texto: RAG pode trazer um trecho
antigo ou parecido. Todo lançamento mostra a prévia e só grava depois do "sim".

## Regras de segurança

- Só os números que você autorizar são atendidos; grupos ficam de fora.
- O agente não inicia conversa com clientes.
- Ele não apaga nem estorna sem confirmação.
- A ponte fica acessível só neste computador; chaves ficam no `.env`.

## Riscos da API não oficial

Vai contra os termos do WhatsApp: **o número pode ser banido**, sem aviso e sem
recurso. Use um chip separado, nunca o número principal do seu pai. Ela também
pode parar de funcionar quando o WhatsApp muda. A alternativa oficial é a
WhatsApp Cloud API, da Meta.

## O que precisa de você

1. Um número separado para o agente, e você lendo o QR code.
2. Qual serviço de IA usar e a chave dele (você mesmo coloca no `.env`). Tem
   custo por uso, e as perguntas e os valores consultados passam por ele.
3. Onde vai rodar: neste PC (precisa ficar ligado) ou em um servidor pago.

## Ordem

1. Ponte e lançamento pelo formato curto, sem IA.
2. Consultas em linguagem normal.
3. RAG para regras e ajuda.

Ponte sugerida: [Evolution API](https://github.com/EvolutionAPI/evolution-api),
em Docker. Versão e licença ainda serão conferidas antes de instalar.
