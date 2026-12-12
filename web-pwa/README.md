# Sabadou Football Club — Web PWA (React + TypeScript + Vite)

Versão Web PWA instalável (Android, iOS e Desktop) do **Sabadou Football Club**, conectada em tempo real às mesmas tabelas `pelada_*` e ao bucket `pelada-imagens` no Supabase.

## Como executar localmente

```bash
cd web-pwa
npm install
npm run dev
```

## Build de produção (Vercel / Netlify / Cloudflare Pages)

```bash
cd web-pwa
npm install
npm run build
```

A pasta de saída gerada é `dist/`, pronta para publicar como PWA HTTPS com `manifest.json`, Service Worker (`sw.js`) e ícones para Android, iOS (`apple-touch-icon.png`) e Desktop.
