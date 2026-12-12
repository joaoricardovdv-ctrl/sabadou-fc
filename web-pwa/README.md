# Sabadou Football Club — Web PWA

Versão **Web PWA** oficial do **Sabadou Football Club** construída em **React, TypeScript e Vite**, instalável na tela inicial de **Android, iOS (Safari) e Desktop**, conectada diretamente às mesmas tabelas `pelada_*` e ao bucket `pelada-imagens` do Supabase usados pelo aplicativo Android.

## Funcionalidades Incluídas (100% Paridade com o Android)

- **Login & Vínculo de Vaga:** Acesso de Jogador (por e-mail, com vínculo às 28 vagas oficiais de mensalistas) e Acesso da Diretoria (senha mestra com proteção contra tentativas incorretas).
- **Home & Destaques da Semana:** Hero card do Time da Semana com aproveitamento da rodada, Artilheiro do Dia, Assistências do Dia e Craque do Dia (com números exclusivos da rodada) e suporte a convidados.
- **Pop-ups Inteligentes:** Enquete aberta sem voto, Times publicados ainda não visualizados, Aviso de mensalidade pendente para o jogador e Resumo financeiro de pendentes para a Diretoria.
- **Sorteio Equilibrado (4 Etapas):** Enquete de presença, aviso de times incompletos (múltiplos de 5), adição rápida de convidados personalizados, algoritmo otimizado de equilíbrio por estrelas + histórico anual de duplas e rotação justa de reservas.
- **Súmula da Rodada:** Lançamento de vitórias/empates/derrotas, gols e assistências (mensalistas e convidados), publicação oficial com soma automática nos rankings gerais e visualização somente leitura para jogadores.
- **Elenco (Diretoria):** Gestão dos 28 mensalistas, alerta e filtro de quem falta vincular cadastro, upload de foto de perfil para o bucket `pelada-imagens`.
- **Mensalidades:** Card Pix personalizável com cópia em 1 toque, virada automática mensal (`YYYY-MM`), baixa mensal/adiantada/anual, selos/emojis de "Jogou devendo", cobrança em 1 clique por WhatsApp (`wa.me`) e E-mail, e lista formatada de pendentes para o grupo.
- **Compartilhamento com Arte Esportiva:** Geração client-side de card esportivo PNG (1080×1350) + legenda editável com Web Share API e fallback de download.
- **PWA Instalável:** `manifest.json`, Service Worker (`sw.js`) e ícones para Android, iOS (`apple-touch-icon.png`) e Desktop.

## Como Rodar e Publicar

```bash
cd web-pwa
npm install
npm run dev      # Desenvolvimento local
npm run build    # Gera a pasta dist/ pronta para Vercel, Netlify ou Cloudflare Pages
```

> As credenciais públicas do Supabase já vêm configuradas como padrão e podem ser sobrescritas via `.env` (`VITE_SUPABASE_URL` e `VITE_SUPABASE_ANON_KEY`).
