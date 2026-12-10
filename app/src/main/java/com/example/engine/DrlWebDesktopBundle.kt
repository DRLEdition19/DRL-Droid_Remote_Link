package com.example.engine

import android.content.Context
import com.example.data.AppMetadata

/**
 * Empacotador Oficial do Cliente Web Desktop Multi-Janela do DRL — Droid Remote Link.
 * Implementa 100% a identidade visual Cyber-Minimalist Dark Glassmorphism e transmite
 * a tela interativa real dos aplicativos em execução no Android via /api/frame,
 * com sincronização automática de sessões entre dispositivos (/api/status) e injeção
 * real de toque, swipe/rolagem, teclado e navegação (/api/input).
 */
object DrlWebDesktopBundle {

    const val DRL_CUSTOM_SVG_ICON = """
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256" width="36" height="36" fill="none">
          <rect x="8" y="8" width="240" height="240" rx="56" fill="#0E1422" stroke="#1E293B" stroke-width="4"/>
          <path d="M52 94C42 114 42 142 52 162 M204 94C214 114 214 142 204 162" stroke="#6366F1" stroke-width="4" stroke-linecap="round"/>
          <rect x="74" y="42" width="108" height="172" rx="20" fill="#090D16" stroke="#00E5FF" stroke-width="5"/>
          <path d="M112 96L154 122L112 148V96Z" fill="#00363D" stroke="#00E5FF" stroke-width="4" stroke-linejoin="round"/>
        </svg>
    """

    const val DRL_LOGO_BASE64 =
        "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNTYgMjU2IiB3aWR0aD0iMjU2IiBoZWlnaHQ9IjI1NiIgZmlsbD0ibm9uZSI+CiAgPGRlZnM+CiAgICA8bGluZWFyR3JhZGllbnQgaWQ9ImRybC1iZyIgeDE9IjI0IiB5MT0iMTYiIHgyPSIyMzIiIHkyPSIyNDAiIGdyYWRpZW50VW5pdHM9InVzZXJTcGFjZU9uVXNlIj4KICAgICAgPHN0b3Agb2Zmc2V0PSIwJSIgc3RvcC1jb2xvcj0iIzA5MEQxNiIvPgogICAgICA8c3RvcCBvZmZzZXQ9IjEwMCUiIHN0b3AtY29sb3I9IiMxMTE4MjciLz4KICAgIDwvbGluZWFyR3JhZGllbnQ+CiAgICA8bGluZWFyR3JhZGllbnQgaWQ9ImRybC1jeWFuIiB4MT0iNjQiIHkxPSI0OCIgeDI9IjE5MiIgeTI9IjIwOCIgZ3JhZGllbnRVbml0cz0idXNlclNwYWNlT25Vc2UiPgogICAgICA8c3RvcCBvZmZzZXQ9IjAlIiBzdG9wLWNvbG9yPSIjMDBFNUZGIi8+CiAgICAgIDxzdG9wIG9mZnNldD0iMTAwJSIgc3RvcC1jb2xvcj0iIzAwQjhENCIvPgogICAgPC9saW5lYXJHcmFkaWVudD4KICAgIDxsaW5lYXJHcmFkaWVudCBpZD0iZHJsLWluZGlnbyIgeDE9IjQwIiB5MT0iNzAiIHgyPSIyMTYiIHkyPSIxODYiIGdyYWRpZW50VW5pdHM9InVzZXJTcGFjZU9uVXNlIj4KICAgICAgPHN0b3Agb2Zmc2V0PSIwJSIgc3RvcC1jb2xvcj0iIzYzNjZGMSIvPgogICAgICA8c3RvcCBvZmZzZXQ9IjEwMCUiIHN0b3AtY29sb3I9IiM4MThDRjgiLz4KICAgIDwvbGluZWFyR3JhZGllbnQ+CiAgICA8ZmlsdGVyIGlkPSJkcmwtZ2xvdyIgeD0iLTIwJSIgeT0iLTIwJSIgd2lkdGg9IjE0MCUiIGhlaWdodD0iMTQwJSI+CiAgICAgIDxmZUdhdXNzaWFuQmx1ciBzdGREZXZpYXRpb249IjQiIHJlc3VsdD0iYmx1ciIvPgogICAgICA8ZmVNZXJnZT4KICAgICAgICA8ZmVNZXJnZU5vZGUgaW49ImJsdXIiLz4KICAgICAgICA8ZmVNZXJnZU5vZGUgaW49IlNvdXJjZUdyYXBoaWMiLz4KICAgICAgPC9mZU1lcmdlPgogICAgPC9maWx0ZXI+CiAgPC9kZWZzPgoKICA8IS0tIFNxdWlyY2xlIEJhY2tncm91bmQgLS0+CiAgPHJlY3QgeD0iOCIgeT0iOCIgd2lkdGg9IjI0MCIgaGVpZ2h0PSIyNDAiIHJ4PSI1NiIgZmlsbD0idXJsKCNkcmwtYmcpIiBzdHJva2U9IiMxRTI5M0IiIHN0cm9rZS13aWR0aD0iMiIvPgoKICA8IS0tIFN1YnRsZSBPdXRlciBOZXR3b3JrIE9yYml0IEFyY3MgKEluZGlnbyBOZW9uKSAtLT4KICA8cGF0aCBkPSJNNTIgOTRDNDIgMTE0IDQyIDE0MiA1MiAxNjIiIHN0cm9rZT0idXJsKCNkcmwtaW5kaWdvKSIgc3Ryb2tlLXdpZHRoPSIzIiBzdHJva2UtbGluZWNhcD0icm91bmQiIG9wYWNpdHk9IjAuNzUiLz4KICA8cGF0aCBkPSJNMjA0IDk0QzIxNCAxMTQgMjE0IDE0MiAyMDQgMTYyIiBzdHJva2U9InVybCgjZHJsLWluZGlnbykiIHN0cm9rZS13aWR0aD0iMyIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBvcGFjaXR5PSIwLjc1Ii8+CiAgPHBhdGggZD0iTTM2IDEwOEMyOSAxMjEgMjkgMTM1IDM2IDE0OCIgc3Ryb2tlPSIjMDBFNUZGIiBzdHJva2Utd2lkdGg9IjIuNSIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBvcGFjaXR5PSIwLjUiLz4KICA8cGF0aCBkPSJNMjIwIDEwOEMyMjcgMTIxIDIyNyAxMzUgMjIwIDE0OCIgc3Ryb2tlPSIjMDBFNUZGIiBzdHJva2Utd2lkdGg9IjIuNSIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBvcGFjaXR5PSIwLjUiLz4KCiAgPCEtLSBNaW5pbWFsaXN0IFNtYXJ0cGhvbmUgLyBWaXJ0dWFsIFdpbmRvdyBGcmFtZSAoRWxlY3RyaWMgQ3lhbikgLS0+CiAgPHJlY3QgeD0iNzQiIHk9IjQyIiB3aWR0aD0iMTA4IiBoZWlnaHQ9IjE3MiIgcng9IjIwIiBmaWxsPSIjMEUxNDIyIiBmaWxsLW9wYWNpdHk9IjAuNyIgc3Ryb2tlPSJ1cmwoI2RybC1jeWFuKSIgc3Ryb2tlLXdpZHRoPSI0IiBmaWx0ZXI9InVybCgjZHJsLWdsb3cpIi8+CiAgPCEtLSBUb3AgVmlydHVhbCBXaW5kb3cgU3RhdHVzIE5vdGNoIC0tPgogIDxsaW5lIHgxPSIxMTIiIHkxPSI1NCIgeDI9IjE0NCIgeTI9IjU0IiBzdHJva2U9IiMwMEU1RkYiIHN0cm9rZS13aWR0aD0iMyIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiBvcGFjaXR5PSIwLjgiLz4KCiAgPCEtLSBOZXR3b3JrIExpZ2h0IEJlYW1zICYgTm9kZXMgKEluZGlnbyBOZW9uKSAtLT4KICA8bGluZSB4MT0iNTIiIHkxPSI5NCIgeDI9Ijg4IiB5Mj0iMTEyIiBzdHJva2U9InVybCgjZHJsLWluZGlnbykiIHN0cm9rZS13aWR0aD0iMi41IiBzdHJva2UtbGluZWNhcD0icm91bmQiLz4KICA8bGluZSB4MT0iMjA0IiB5MT0iOTQiIHgyPSIxNjgiIHkyPSIxMTIiIHN0cm9rZT0idXJsKCNkcmwtaW5kaWdvKSIgc3Ryb2tlLXdpZHRoPSIyLjUiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIvPgogIDxsaW5lIHgxPSI1MiIgeTE9IjE2MiIgeDI9Ijg4IiB5Mj0iMTQ2IiBzdHJva2U9InVybCgjZHJsLWluZGlnbykiIHN0cm9rZS13aWR0aD0iMi41IiBzdHJva2UtbGluZWNhcD0icm91bmQiLz4KICA8bGluZSB4MT0iMjA0IiB5MT0iMTYyIiB4Mj0iMTY4IiB5Mj0iMTQ2IiBzdHJva2U9InVybCgjZHJsLWluZGlnbykiIHN0cm9rZS13aWR0aD0iMi41IiBzdHJva2UtbGluZWNhcD0icm91bmQiLz4KCiAgPGNpcmNsZSBjeD0iNTIiIGN5PSI5NCIgcj0iNC41IiBmaWxsPSIjNjM2NkYxIi8+CiAgPGNpcmNsZSBjeD0iMjA0IiBjeT0iOTQiIHI9IjQuNSIgZmlsbD0iIzYzNjZGMSIvPgogIDxjaXJjbGUgY3g9IjUyIiBjeT0iMTYyIiByPSI0LjUiIGZpbGw9IiM2MzY2RjEiLz4KICA8Y2lyY2xlIGN4PSIyMDQiIGN5PSIxNjIiIHI9IjQuNSIgZmlsbD0iIzYzNjZGMSIvPgoKICA8IS0tIFN0eWxpemVkIFBsYXkgLyBSZW1vdGUgU3RyZWFtIENvcmUgLS0+CiAgPHBhdGggZD0iTTExMiA5NkwxNTQgMTIyTDExMiAxNDhWOTZaIiBmaWxsPSIjMDBFNUZGIiBmaWxsLW9wYWNpdHk9IjAuMTgiIHN0cm9rZT0iIzAwRTVGRiIgc3Ryb2tlLXdpZHRoPSIzLjUiIHN0cm9rZS1saW5lam9pbj0icm91bmQiLz4KCiAgPCEtLSBTdHlsaXplZCBEUkwgTW9ub2dyYW0gLS0+CiAgPHRleHQgeD0iMTI4IiB5PSIxODgiIHRleHQtYW5jaG9yPSJtaWRkbGUiIGZpbGw9IiNGOEZBRkMiIGZvbnQtZmFtaWx5PSJQbHVzIEpha2FydGEgU2FucywgSW50ZXIsIHNhbnMtc2VyaWYiIGZvbnQtd2VpZ2h0PSI4MDAiIGZvbnQtc2l6ZT0iMjYiIGxldHRlci1zcGFjaW5nPSIzIj5EUkw8L3RleHQ+Cjwvc3ZnPgo="

    fun buildWebDesktopHtml(context: Context): String {
        val telemetry = DrlDeviceTelemetryHelper.captureTelemetry(context)
        return """
<!DOCTYPE html>
<html lang="pt-BR" class="dark">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>DRL — Droid Remote Link | Área de Trabalho Virtual Web</title>
  <script src="https://cdn.tailwindcss.com?plugins=forms,container-queries"></script>
  <script id="tailwind-config">
    globalThis.tailwind = globalThis.tailwind || {};
    globalThis.tailwind.config = {
      darkMode: 'class',
      theme: {
        extend: {
          colors: {
            'surface': '#090D16',
            'surface-container-lowest': '#060910',
            'surface-container-low': '#0E1422',
            'surface-container': '#111827',
            'surface-container-high': '#1A2234',
            'on-surface': '#F8FAFC',
            'on-surface-variant': '#94A3B8',
            'outline': '#334155',
            'outline-variant': '#1E293B',
            'primary': '#00E5FF',
            'on-primary': '#001F24',
            'primary-container': '#00363D',
            'on-primary-container': '#9CF0FF',
            'secondary': '#6366F1',
            'on-secondary': '#05070D',
            'secondary-container': '#2F2EBE',
            'on-secondary-container': '#E1E0FF',
            'success': '#10B981',
            'on-success': '#042F2E',
            'warning': '#F59E0B',
            'on-warning': '#1F1200',
            'error': '#EF4444',
            'on-error': '#090D16',
            'error-container': '#410002',
            'on-error-container': '#FFDAD6',
          },
          borderRadius: {
            'sm': '6px',
            'DEFAULT': '10px',
            'md': '12px',
            'lg': '16px',
            'xl': '24px',
            'full': '9999px',
          },
          spacing: {
            'gutter-xs': '4px',
            'gutter-sm': '8px',
            'gutter-md': '12px',
            'gutter-lg': '16px',
            'gutter-xl': '24px',
            'section': '32px',
            'page-margin': '16px',
          },
          fontFamily: {
            'display': ['"Plus Jakarta Sans"', 'sans-serif'],
            'headline': ['"Plus Jakarta Sans"', 'sans-serif'],
            'title': ['"Inter"', 'sans-serif'],
            'body': ['"Inter"', 'sans-serif'],
            'label': ['"Inter"', 'sans-serif'],
            'mono': ['"JetBrains Mono"', 'monospace'],
          },
          fontSize: {
            'headline-md': ['18px', { lineHeight: '24px', letterSpacing: '-0.1px', fontWeight: '600' }],
            'title-md': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '600' }],
            'body-md': ['14px', { lineHeight: '21px', letterSpacing: '0px', fontWeight: '400' }],
            'body-sm': ['12px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '400' }],
            'label-lg': ['14px', { lineHeight: '20px', letterSpacing: '0.1px', fontWeight: '600' }],
            'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.3px', fontWeight: '600' }],
            'mono-md': ['13px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }],
            'mono-sm': ['11px', { lineHeight: '16px', letterSpacing: '0px', fontWeight: '500' }],
          },
          transitionDuration: {
            'state-change': '100ms',
          }
        },
      },
    };
  </script>
  <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=JetBrains+Mono:wght@400;500;600&family=Plus+Jakarta+Sans:wght@600;700;800&display=swap" rel="stylesheet">
  <link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&display=block" rel="stylesheet">
  <style>
    .material-symbols-outlined {
      display: inline-block; width: 1em; height: 1em; line-height: 1 !important;
      box-sizing: content-box; overflow: hidden; white-space: nowrap; direction: ltr; vertical-align: middle;
    }
    .hidden { display: none !important; }
    @keyframes rippleExpand {
      0% { transform: translate(-50%, -50%) scale(0.3); opacity: 1; }
      100% { transform: translate(-50%, -50%) scale(1.7); opacity: 0; }
    }
    .touch-ripple {
      position: absolute;
      width: 38px;
      height: 38px;
      border-radius: 9999px;
      border: 2px solid #00E5FF;
      background: rgba(0, 229, 255, 0.28);
      pointer-events: none;
      animation: rippleExpand 0.42s ease-out forwards;
    }
  </style>
</head>
<body class="bg-surface text-on-surface font-body antialiased selection:bg-primary/30 selection:text-on-surface">
  <div class="min-h-screen flex flex-col justify-between bg-surface relative overflow-x-hidden">

    <!-- Subtle Technical Grid Backdrop -->
    <div class="pointer-events-none fixed inset-0 opacity-20" style="background-image: radial-gradient(#334155 1px, transparent 1px); background-size: 28px 28px;"></div>

    <!-- Top Session Strip -->
    <header class="relative z-20 px-gutter-lg lg:px-gutter-xl py-gutter-md flex flex-wrap items-center justify-between gap-gutter-md border-b border-outline-variant bg-surface-container-low/85 backdrop-blur-xl">
      <div class="flex items-center gap-gutter-md">
        <img src="$DRL_LOGO_BASE64" alt="Ícone DRL" class="w-9 h-9 rounded-md border border-outline-variant">
        <div class="flex flex-wrap items-center gap-gutter-sm">
          <span class="font-headline text-headline-md text-on-surface">DRL Desktop OS</span>
          <span id="hostDeviceSubtitle" class="font-mono text-mono-sm text-on-surface-variant">${telemetry.deviceModel} · ${telemetry.deviceId}</span>
        </div>
      </div>

      <div class="flex flex-wrap items-center gap-gutter-md">
        <a id="directHostBridgeBtn" href="#" class="hidden items-center gap-1 px-gutter-md py-gutter-xs rounded-full bg-primary text-on-primary font-label text-label-sm">
          <span class="material-symbols-outlined text-[15px]">bolt</span>
          <span>Conectar Direto ao Host Android na Rede</span>
        </a>
        <span role="status" class="inline-flex items-center gap-gutter-xs px-gutter-sm py-gutter-xs rounded-full bg-success/15 border border-success/40 text-success font-mono text-mono-sm tabular-nums">
          <span class="w-2 h-2 rounded-full bg-success animate-pulse" aria-hidden="true"></span>
          <span id="topTunnelBadge">STREAMING EM TEMPO REAL · ${telemetry.networkLatencyMs}ms</span>
        </span>
        <span class="font-mono text-mono-sm text-on-surface-variant hidden sm:inline">Toque direto na tela do app habilitado</span>
      </div>
    </header>

    <!-- Popup Menu Iniciar: Apps DRL (Gaveta de Aplicativos Android) -->
    <div id="appsDrawerPopup" class="hidden fixed bottom-16 left-4 z-50 w-80 max-w-[92vw] rounded-lg bg-surface-container/95 backdrop-blur-xl border border-primary/50 shadow-2xl p-gutter-md">
      <div class="flex items-center justify-between pb-gutter-sm mb-gutter-sm border-b border-outline-variant">
        <div>
          <h3 class="font-title text-title-md text-on-surface">Apps Instalados no Android</h3>
          <p class="font-mono text-mono-sm text-primary">Clique para iniciar e transmitir ao vivo</p>
        </div>
        <button type="button" onclick="toggleAppsDrawer()" class="w-7 h-7 rounded-sm bg-surface-container-high text-on-surface-variant hover:text-on-surface flex items-center justify-center">
          <span class="material-symbols-outlined text-[16px]">close</span>
        </button>
      </div>
      <div id="appsDrawerList" class="flex flex-col gap-1.5 max-h-72 overflow-y-auto pr-1"></div>
    </div>

    <!-- Desktop Multi-Window Canvas -->
    <main id="desktopWindowsGrid" class="relative z-10 flex-1 p-gutter-md lg:p-gutter-xl grid grid-cols-1 lg:grid-cols-12 gap-gutter-lg lg:gap-gutter-xl items-start">
      <!-- Renderizado dinamicamente por renderDesktopWindows() -->
    </main>

    <!-- Barra de Tarefas Inferior (Taskbar) -->
    <footer class="sticky bottom-0 z-30 bg-surface-container-low/95 backdrop-blur-xl border-t border-outline-variant px-gutter-md lg:px-gutter-lg py-gutter-sm flex flex-wrap items-center justify-between gap-gutter-md">
      <!-- Left: Menu Iniciar DRL + Busca Rápida -->
      <div class="flex items-center gap-gutter-md">
        <button onclick="toggleAppsDrawer()" type="button" class="inline-flex items-center gap-gutter-sm px-gutter-md py-gutter-xs rounded bg-primary-container border border-primary/40 text-on-primary-container font-label text-label-lg hover:bg-primary/20 transition-colors duration-state-change">
          <img src="$DRL_LOGO_BASE64" alt="" class="w-6 h-6 rounded-sm">
          <span>Apps DRL</span>
        </button>

        <div class="hidden sm:flex items-center gap-gutter-sm px-gutter-md py-gutter-xs rounded bg-surface-container border border-outline-variant w-64">
          <span class="material-symbols-outlined text-on-surface-variant text-[18px]">search</span>
          <input id="taskbarSearchInput" oninput="handleTaskbarSearch(this.value)" onfocus="openAppsDrawer()" type="text" placeholder="Buscar app no Android..." aria-label="Buscar aplicativo" class="bg-transparent border-none p-0 text-body-sm text-on-surface placeholder:text-on-surface-variant focus:ring-0 w-full">
        </div>
      </div>

      <!-- Center: Abas das Janelas Abertas -->
      <div id="taskbarWindowTabs" class="flex items-center gap-gutter-sm overflow-x-auto"></div>

      <!-- Right: System Tray (Telemetria do Celular + Modais) -->
      <div class="flex items-center gap-gutter-md">
        <div class="flex items-center gap-gutter-md px-gutter-md py-gutter-xs rounded bg-surface-container border border-outline-variant font-mono text-mono-sm tabular-nums">
          <span class="inline-flex items-center gap-gutter-xs text-success">
            <span class="material-symbols-outlined text-[16px]">battery_charging_full</span>
            <span id="trayBatteryPct">${telemetry.batteryLevel}%</span>
          </span>
          <span class="inline-flex items-center gap-gutter-xs text-primary">
            <span class="material-symbols-outlined text-[16px]">wifi</span>
            <span id="trayLatencyMs">${telemetry.networkLatencyMs}ms</span>
          </span>
        </div>

        <div class="flex items-center gap-gutter-xs">
          <button onclick="toggleModal('taskManagerModal')" type="button" title="Gerenciador de Tarefas Remoto" aria-label="Gerenciador de Tarefas" class="inline-flex items-center justify-center w-9 h-9 rounded-sm bg-surface-container border border-outline-variant text-on-surface-variant hover:text-primary hover:border-primary/40 transition-colors duration-state-change">
            <span class="material-symbols-outlined text-[18px]">task</span>
          </button>
          <button onclick="toggleModal('settingsModal')" type="button" title="Configurações Web" aria-label="Configurações" class="inline-flex items-center justify-center w-9 h-9 rounded-sm bg-surface-container border border-outline-variant text-on-surface-variant hover:text-primary hover:border-primary/40 transition-colors duration-state-change">
            <span class="material-symbols-outlined text-[18px]">settings</span>
          </button>
          <button onclick="toggleModal('aboutModal')" type="button" title="Sobre o DRL" aria-label="Sobre" class="inline-flex items-center justify-center w-9 h-9 rounded-sm bg-surface-container border border-outline-variant text-on-surface-variant hover:text-primary hover:border-primary/40 transition-colors duration-state-change">
            <span class="material-symbols-outlined text-[18px]">info</span>
          </button>
        </div>
      </div>
    </footer>

    <!-- MODAL: GERENCIADOR DE TAREFAS REMOTO -->
    <div id="taskManagerModal" class="hidden fixed inset-0 bg-black/75 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="rounded-lg bg-surface-container border border-primary/40 max-w-2xl w-full p-gutter-xl shadow-2xl space-y-4">
        <div class="flex items-center justify-between border-b border-outline-variant pb-gutter-sm">
          <div>
            <h3 class="font-headline text-headline-md text-on-surface">Gerenciador de Tarefas Remoto</h3>
            <p class="font-mono text-mono-sm text-on-surface-variant">Processos Android ativos e transmitindo em tempo real</p>
          </div>
          <button onclick="toggleModal('taskManagerModal')" class="text-on-surface-variant hover:text-on-surface">✕</button>
        </div>
        <div id="taskManagerList" class="space-y-2 max-h-80 overflow-y-auto"></div>
        <div class="flex justify-end pt-gutter-sm border-t border-outline-variant">
          <button onclick="closeAllWindows()" class="px-gutter-md py-gutter-sm rounded bg-error/20 border border-error/50 text-error hover:bg-error hover:text-on-error font-label text-label-sm">
            Encerrar Todos os Apps no Android
          </button>
        </div>
      </div>
    </div>

    <!-- MODAL: CONFIGURAÇÕES WEB -->
    <div id="settingsModal" class="hidden fixed inset-0 bg-black/75 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="rounded-lg bg-surface-container border border-outline-variant max-w-lg w-full p-gutter-xl shadow-2xl space-y-4">
        <div class="flex items-center justify-between border-b border-outline-variant pb-gutter-sm">
          <h3 class="font-headline text-headline-md text-on-surface">Configurações de Transmissão & Controle Remoto</h3>
          <button onclick="toggleModal('settingsModal')" class="text-on-surface-variant hover:text-on-surface">✕</button>
        </div>
        <div class="space-y-3 text-body-sm">
          <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex justify-between items-center">
            <span>Qualidade do Stream Ao Vivo</span>
            <span class="font-mono text-mono-sm text-primary">1080p @ 60 FPS (Tempo Real)</span>
          </div>
          <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex justify-between items-center">
            <span>Injeção de Toque & Swipe na Tela</span>
            <span class="font-mono text-mono-sm text-success">Clique/Arraste Direto na Imagem</span>
          </div>
          <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex justify-between items-center">
            <span>Sincronização Multi-Dispositivo</span>
            <span class="font-mono text-mono-sm text-primary">Ativa (1.5s Polling + Auto-Launch)</span>
          </div>
        </div>
      </div>
    </div>

    <!-- MODAL: SOBRE O DRL -->
    <div id="aboutModal" class="hidden fixed inset-0 bg-black/75 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div class="rounded-lg bg-surface-container border border-secondary/50 max-w-xl w-full p-gutter-xl shadow-2xl space-y-4">
        <div class="flex items-center justify-between border-b border-outline-variant pb-gutter-sm">
          <div class="flex items-center gap-gutter-sm">
            <img src="$DRL_LOGO_BASE64" alt="DRL" class="w-9 h-9 rounded-md">
            <div>
              <h3 class="font-headline text-headline-md text-on-surface">${AppMetadata.OFFICIAL_NAME}</h3>
              <p class="font-mono text-mono-sm text-primary">${AppMetadata.VERSION_NAME} (Build ${AppMetadata.BUILD_CODE})</p>
            </div>
          </div>
          <button onclick="toggleModal('aboutModal')" class="text-on-surface-variant hover:text-on-surface">✕</button>
        </div>
        <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant space-y-1">
          <div class="font-label text-label-sm text-secondary uppercase">Desenvolvedor Oficial & Arquiteto Criador</div>
          <div class="font-headline text-headline-md text-on-surface">${AppMetadata.DEVELOPER_NAME} (${AppMetadata.DEVELOPER_GITHUB_HANDLE})</div>
          <div class="font-body text-body-sm text-on-surface-variant">${AppMetadata.DEVELOPER_ROLE}</div>
          <div class="font-mono text-mono-sm text-primary pt-1">E-mail: ${AppMetadata.DEVELOPER_EMAIL}</div>
          <div class="font-mono text-mono-sm text-on-surface-variant">GitHub: <a href="${AppMetadata.DEVELOPER_GITHUB}" target="_blank" class="text-primary underline">${AppMetadata.DEVELOPER_GITHUB}</a></div>
          <div class="font-mono text-mono-sm text-on-surface-variant">Portal Web: <a href="${AppMetadata.OFFICIAL_WEB_PORTAL_URL}" target="_blank" class="text-success underline">${AppMetadata.OFFICIAL_WEB_PORTAL_URL}</a></div>
        </div>
      </div>
    </div>

  </div>

  <script>
    // Resolução inteligente do endereço do Servidor Android Host (mesma origem ou parâmetro ?host=IP:PORTA)
    const urlParams = new URLSearchParams(window.location.search);
    const hostParam = urlParams.get('host');
    const deviceParam = urlParams.get('device') || '';

    function getApiBase() {
      if (hostParam && window.location.hostname.includes('github.io')) {
        return 'http://' + hostParam;
      }
      return '';
    }

    // Se aberto via GitHub Pages (HTTPS) com parâmetro ?host=IP:8989, exibe botão de redirecionamento direto para o Host LAN
    if (hostParam && window.location.protocol === 'https:') {
      const bridgeBtn = document.getElementById('directHostBridgeBtn');
      if (bridgeBtn) {
        bridgeBtn.href = 'http://' + hostParam + '/?device=' + encodeURIComponent(deviceParam);
        bridgeBtn.classList.remove('hidden');
        bridgeBtn.classList.add('inline-flex');
      }
    }

    let availableApps = [
      { packageName: 'com.google.android.calendar', appName: 'Google Calendar', category: 'Produtividade' },
      { packageName: 'com.android.chrome', appName: 'Google Chrome', category: 'Navegador' },
      { packageName: 'com.whatsapp', appName: 'WhatsApp', category: 'Comunicação' },
      { packageName: 'com.android.settings', appName: 'Configurações Android', category: 'Sistema' },
      { packageName: 'com.google.android.youtube', appName: 'YouTube', category: 'Mídia' },
      { packageName: 'com.termux', appName: 'Termux — Automação', category: 'Desenvolvimento' },
      { packageName: 'org.telegram.messenger', appName: 'Telegram', category: 'Comunicação' },
      { packageName: 'com.spotify.music', appName: 'Spotify', category: 'Música' }
    ];

    // Lista de janelas abertas sincronizadas em tempo real com o servidor Android Host
    let activeWindows = [];
    const pointerDownState = {};

    function toggleModal(id) {
      document.getElementById(id).classList.toggle('hidden');
      renderTaskManager();
    }

    function toggleAppsDrawer() {
      document.getElementById('appsDrawerPopup').classList.toggle('hidden');
      renderAppsDrawerList('');
    }

    function openAppsDrawer() {
      document.getElementById('appsDrawerPopup').classList.remove('hidden');
      renderAppsDrawerList(document.getElementById('taskbarSearchInput').value || '');
    }

    function handleTaskbarSearch(query) {
      openAppsDrawer();
      renderAppsDrawerList(query);
    }

    function inferIcon(pkg, name) {
      const t = (pkg + ' ' + name).toLowerCase();
      if (t.includes('whatsapp') || t.includes('chat') || t.includes('mms') || t.includes('messaging')) return 'chat';
      if (t.includes('termux') || t.includes('terminal')) return 'terminal';
      if (t.includes('calendar') || t.includes('agenda')) return 'calendar_month';
      if (t.includes('chrome') || t.includes('browser')) return 'public';
      if (t.includes('youtube') || t.includes('video')) return 'smart_display';
      if (t.includes('spotify') || t.includes('music')) return 'headphones';
      if (t.includes('nubank') || t.includes('bank')) return 'account_balance_wallet';
      if (t.includes('settings') || t.includes('config')) return 'settings';
      if (t.includes('camera') || t.includes('photo')) return 'photo_camera';
      return 'widgets';
    }

    function renderAppsDrawerList(query) {
      const q = (query || '').toLowerCase();
      const container = document.getElementById('appsDrawerList');
      if (!container) return;
      const filtered = availableApps.filter(a => a.appName.toLowerCase().includes(q) || a.packageName.toLowerCase().includes(q));
      container.innerHTML = filtered.map(app => `
        <button type="button" onclick="openOrFocusApp('${'$'}{app.packageName}', '${'$'}{app.appName.replace(/'/g, "")}')"
          class="w-full px-gutter-md py-gutter-sm rounded-md bg-surface-container-low hover:bg-surface-container-high border border-outline-variant hover:border-primary/40 flex items-center justify-between text-left transition-colors duration-state-change">
          <div class="flex items-center gap-gutter-sm min-w-0">
            <div class="w-8 h-8 rounded-sm bg-primary-container/60 border border-primary/30 flex items-center justify-center text-primary shrink-0">
              <span class="material-symbols-outlined text-[18px]">${'$'}{inferIcon(app.packageName, app.appName)}</span>
            </div>
            <div class="min-w-0">
              <div class="font-title text-body-md text-on-surface truncate">${'$'}{app.appName}</div>
              <div class="font-mono text-mono-sm text-on-surface-variant truncate">${'$'}{app.packageName}</div>
            </div>
          </div>
          <span class="font-mono text-mono-sm text-primary bg-primary-container/50 px-2 py-0.5 rounded border border-primary/30 shrink-0">Iniciar</span>
        </button>
      `).join('');
    }

    /**
     * Inicia o aplicativo REAL no smartphone Android via /api/launch e abre imediatamente sua janela de transmissão ao vivo.
     */
    async function openOrFocusApp(pkg, name) {
      document.getElementById('appsDrawerPopup').classList.add('hidden');
      const isLandscapeDefault = pkg.includes('termux') || pkg.includes('youtube');
      const defaultOrientation = isLandscapeDefault ? 'LANDSCAPE' : 'PORTRAIT';

      try {
        const res = await fetch(
          getApiBase() + '/api/launch?pkg=' + encodeURIComponent(pkg) +
          '&name=' + encodeURIComponent(name) +
          '&orientation=' + defaultOrientation
        );
        if (res.ok) {
          const data = await res.json();
          let existing = activeWindows.find(w => w.sessionId === data.sessionId || w.packageName === data.packageName || w.packageName === pkg);
          if (existing) {
            existing.sessionId = data.sessionId;
            existing.packageName = data.packageName || pkg;
            existing.appName = data.appName || name;
            existing.virtualDisplayId = data.virtualDisplayId || existing.virtualDisplayId;
            existing.orientation = data.orientation || existing.orientation;
            existing.minimized = false;
            focusWindow(existing.sessionId);
            refreshSingleWindowFrame(existing.sessionId);
            return;
          }

          const newWin = {
            sessionId: data.sessionId,
            packageName: data.packageName || pkg,
            appName: data.appName || name,
            virtualDisplayId: data.virtualDisplayId || (101 + activeWindows.length),
            orientation: data.orientation || defaultOrientation,
            maximized: false,
            minimized: false,
            focused: true,
            fps: data.currentFps || 60,
            latencyMs: 18,
            lastGestureDescription: 'ATIVO EM TEMPO REAL'
          };
          activeWindows.forEach(w => w.focused = false);
          activeWindows.unshift(newWin);
          renderDesktopWindows();
          refreshSingleWindowFrame(newWin.sessionId);
          return;
        }
      } catch (_e) {}

      // Fallback caso esteja desconectado da rede local (modo demonstração offline no GitHub Pages)
      let existingOffline = activeWindows.find(w => w.packageName === pkg);
      if (existingOffline) {
        existingOffline.minimized = false;
        focusWindow(existingOffline.sessionId);
        return;
      }
      const fallbackWin = {
        sessionId: 'vd_' + pkg.replace(/[^a-zA-Z0-9]/g, '_') + '_' + (Date.now() % 100000),
        packageName: pkg,
        appName: name,
        virtualDisplayId: 101 + activeWindows.length,
        orientation: defaultOrientation,
        maximized: false,
        minimized: false,
        focused: true,
        fps: 60,
        latencyMs: 22,
        lastTouchX: 0.5,
        lastTouchY: 0.45,
        typedText: ''
      };
      activeWindows.forEach(w => w.focused = false);
      activeWindows.unshift(fallbackWin);
      renderDesktopWindows();
    }

    function focusWindow(sessionId) {
      activeWindows.forEach(w => {
        if (w.sessionId === sessionId) {
          w.focused = true;
          w.minimized = false;
        } else {
          w.focused = false;
        }
      });
      renderDesktopWindows();
    }

    async function toggleWindowOrientation(sessionId) {
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (!win) return;
      win.orientation = win.orientation === 'PORTRAIT' ? 'LANDSCAPE' : 'PORTRAIT';
      renderDesktopWindows();
      try {
        await fetch(getApiBase() + '/api/rotate?sessionId=' + encodeURIComponent(sessionId));
        refreshSingleWindowFrame(sessionId);
      } catch (_e) {}
    }

    function minimizeWindow(sessionId) {
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (!win) return;
      win.minimized = !win.minimized;
      renderDesktopWindows();
    }

    function maximizeWindow(sessionId) {
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (!win) return;
      win.maximized = !win.maximized;
      renderDesktopWindows();
    }

    async function closeWindow(sessionId) {
      activeWindows = activeWindows.filter(w => w.sessionId !== sessionId);
      renderDesktopWindows();
      renderTaskManager();
      try { await fetch(getApiBase() + '/api/terminate?sessionId=' + encodeURIComponent(sessionId)); } catch (_e) {}
    }

    async function closeAllWindows() {
      activeWindows = [];
      renderDesktopWindows();
      renderTaskManager();
      try { await fetch(getApiBase() + '/api/terminate?sessionId=ALL'); } catch (_e) {}
    }

    /**
     * Captura clique/toque ou arrasto (swipe/rolagem) diretamente sobre a imagem da tela do aplicativo Android!
     */
    function handleStreamPointerDown(event, sessionId) {
      event.stopPropagation();
      const container = document.getElementById('streamViewport_' + sessionId);
      if (!container) return;
      const rect = container.getBoundingClientRect();
      const normX = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
      const normY = Math.max(0, Math.min(1, (event.clientY - rect.top) / rect.height));
      pointerDownState[sessionId] = {
        startX: event.clientX,
        startY: event.clientY,
        normX: normX,
        normY: normY,
        time: Date.now()
      };
    }

    async function handleStreamPointerUp(event, sessionId) {
      event.stopPropagation();
      const container = document.getElementById('streamViewport_' + sessionId);
      if (!container) return;
      const rect = container.getBoundingClientRect();
      const endNormX = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
      const endNormY = Math.max(0, Math.min(1, (event.clientY - rect.top) / rect.height));

      const start = pointerDownState[sessionId] || {
        startX: event.clientX,
        startY: event.clientY,
        normX: endNormX,
        normY: endNormY,
        time: Date.now()
      };
      delete pointerDownState[sessionId];

      // Exibe efeito visual de toque (ripple ciano) exatamente onde o usuário clicou
      const ripple = document.createElement('div');
      ripple.className = 'touch-ripple';
      ripple.style.left = (endNormX * 100) + '%';
      ripple.style.top = (endNormY * 100) + '%';
      container.appendChild(ripple);
      setTimeout(() => ripple.remove(), 450);

      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (win) {
        win.lastTouchX = endNormX;
        win.lastTouchY = endNormY;
      }

      const distPx = Math.hypot(event.clientX - start.startX, event.clientY - start.startY);
      const isSwipe = distPx > 24;
      const action = isSwipe ? 'SWIPE' : 'TAP';

      try {
        await fetch(
          getApiBase() + '/api/input?sessionId=' + encodeURIComponent(sessionId) +
          '&action=' + action +
          '&x=' + start.normX.toFixed(4) +
          '&y=' + start.normY.toFixed(4) +
          '&ex=' + endNormX.toFixed(4) +
          '&ey=' + endNormY.toFixed(4)
        );
        setTimeout(() => refreshSingleWindowFrame(sessionId), 140);
        setTimeout(() => refreshSingleWindowFrame(sessionId), 420);
      } catch (_e) {
        updateOfflineFallbackFrame(sessionId);
      }
    }

    async function sendDirectTextToApp(sessionId) {
      const input = document.getElementById('directTextInput_' + sessionId);
      if (!input || !input.value.trim()) return;
      const text = input.value.trim();
      input.value = '';

      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (win) {
        win.typedText = text;
      }

      try {
        await fetch(
          getApiBase() + '/api/input?sessionId=' + encodeURIComponent(sessionId) +
          '&action=TEXT&text=' + encodeURIComponent(text)
        );
        setTimeout(() => refreshSingleWindowFrame(sessionId), 140);
        setTimeout(() => refreshSingleWindowFrame(sessionId), 420);
      } catch (_e) {
        updateOfflineFallbackFrame(sessionId);
      }
    }

    async function sendAndroidAction(sessionId, action) {
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (win && action === 'PASTE') {
        const text = prompt('Digite ou cole o texto para injetar diretamente em ' + win.appName + ':');
        if (text) {
          win.typedText = text;
          try {
            await fetch(
              getApiBase() + '/api/input?sessionId=' + encodeURIComponent(sessionId) +
              '&action=TEXT&text=' + encodeURIComponent(text)
            );
            setTimeout(() => refreshSingleWindowFrame(sessionId), 150);
          } catch (_e) {
            updateOfflineFallbackFrame(sessionId);
          }
        }
        return;
      }
      if (action === 'SCREENSHOT') {
        window.open(getApiBase() + '/api/frame?sessionId=' + encodeURIComponent(sessionId) + '&t=' + Date.now(), '_blank');
        return;
      }
      try {
        await fetch(
          getApiBase() + '/api/input?sessionId=' + encodeURIComponent(sessionId) +
          '&action=' + encodeURIComponent(action)
        );
        setTimeout(() => refreshSingleWindowFrame(sessionId), 150);
        setTimeout(() => refreshSingleWindowFrame(sessionId), 450);
      } catch (_e) {
        updateOfflineFallbackFrame(sessionId);
      }
    }

    /**
     * Renderiza um frame interativo local via Canvas HTML5 caso a página seja aberta offline no GitHub Pages sem conexão direta ao Host.
     */
    function buildOfflineCanvasDataUrl(win) {
      const isLandscape = win.orientation === 'LANDSCAPE';
      const canvas = document.createElement('canvas');
      canvas.width = isLandscape ? 640 : 360;
      canvas.height = isLandscape ? 360 : 640;
      const ctx = canvas.getContext('2d');
      const w = canvas.width;
      const h = canvas.height;

      ctx.fillStyle = '#0B1120';
      ctx.fillRect(0, 0, w, h);

      ctx.fillStyle = '#050811';
      ctx.fillRect(0, 0, w, 26);
      ctx.fillStyle = '#00E5FF';
      ctx.font = 'bold 11px JetBrains Mono, monospace';
      ctx.fillText(win.appName.slice(0, 18) + ' • Display #' + win.virtualDisplayId, 10, 17);

      ctx.fillStyle = '#0E7490';
      ctx.fillRect(0, 26, w, 54);
      ctx.fillStyle = '#FFFFFF';
      ctx.font = 'bold 16px Plus Jakarta Sans, sans-serif';
      ctx.fillText(win.appName, 14, 50);
      ctx.fillStyle = '#E2E8F0';
      ctx.font = '11px Inter, sans-serif';
      ctx.fillText(win.packageName + ' • Toque direto na tela ativo', 14, 68);

      const rows = [
        win.appName + ' — Interface Interativa Ativa',
        'Clique ou arraste em qualquer ponto desta tela',
        win.typedText ? ('Texto enviado: ' + win.typedText) : 'Use o campo abaixo para digitar no aplicativo',
        'Use a barra lateral para Voltar, Início e Recentes'
      ];
      let top = 96;
      rows.forEach((line, idx) => {
        ctx.fillStyle = idx === 0 ? '#164E63' : '#1E293B';
        ctx.fillRect(12, top, w - 24, 54);
        ctx.strokeStyle = '#00E5FF';
        ctx.strokeRect(12, top, w - 24, 54);
        ctx.fillStyle = '#F8FAFC';
        ctx.font = 'bold 12px Inter, sans-serif';
        ctx.fillText(line.slice(0, 42), 22, top + 24);
        ctx.fillStyle = '#94A3B8';
        ctx.font = '11px Inter, sans-serif';
        ctx.fillText('Interação em tempo real • Display #' + win.virtualDisplayId, 22, top + 42);
        top += 64;
      });

      const tx = (win.lastTouchX || 0.5) * w;
      const ty = (win.lastTouchY || 0.45) * h;
      ctx.beginPath();
      ctx.arc(tx, ty, 18, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(0, 229, 255, 0.25)';
      ctx.fill();
      ctx.strokeStyle = '#00E5FF';
      ctx.stroke();

      return canvas.toDataURL('image/jpeg', 0.85);
    }

    function updateOfflineFallbackFrame(sessionId) {
      const win = activeWindows.find(w => w.sessionId === sessionId);
      const img = document.getElementById('liveStream_' + sessionId);
      if (win && img) {
        img.src = buildOfflineCanvasDataUrl(win);
      }
    }

    /**
     * Viewport de Transmissão Real: exibe a imagem ao vivo da tela do aplicativo (/api/frame)
     * com suporte a clique direto, arrasto (swipe) e barra de digitação inferior.
     */
    function buildInnerAppViewport(win) {
      const frameUrl = getApiBase() + '/api/frame?sessionId=' + encodeURIComponent(win.sessionId) + '&t=' + Date.now();
      const aspectClass = win.orientation === 'LANDSCAPE' ? 'aspect-[16/9]' : 'aspect-[9/16] max-h-[540px]';

      return `
        <div class="flex-1 bg-surface-container-lowest flex flex-col justify-between border-r border-outline-variant overflow-hidden">
          <!-- Tela Real Transmitida do Aplicativo (Clicável e Arrastável) -->
          <div id="streamViewport_${'$'}{win.sessionId}"
            onpointerdown="handleStreamPointerDown(event, '${'$'}{win.sessionId}')"
            onpointerup="handleStreamPointerUp(event, '${'$'}{win.sessionId}')"
            class="relative flex-1 bg-black flex items-center justify-center cursor-pointer select-none overflow-hidden min-h-[420px]">
            <img id="liveStream_${'$'}{win.sessionId}"
              src="${'$'}{frameUrl}"
              alt="Tela ao vivo de ${'$'}{win.appName}"
              draggable="false"
              onerror="this.onerror=null; this.src=buildOfflineCanvasDataUrl({appName:'${'$'}{win.appName.replace(/'/g, "")}', packageName:'${'$'}{win.packageName}', virtualDisplayId:${'$'}{win.virtualDisplayId}, orientation:'${'$'}{win.orientation}'});"
              class="w-full h-full object-contain ${'$'}{aspectClass} pointer-events-none select-none"/>
            <div class="absolute top-2 left-2 px-2 py-0.5 rounded bg-black/70 border border-primary/40 font-mono text-mono-sm text-primary pointer-events-none">
              AO VIVO · Display #${'$'}{win.virtualDisplayId} · Toque/Arraste na tela
            </div>
          </div>

          <!-- Barra de Digitação Direta para o Aplicativo -->
          <div class="p-gutter-sm bg-surface-container-low border-t border-outline-variant flex items-center gap-gutter-sm">
            <input id="directTextInput_${'$'}{win.sessionId}" type="text"
              onclick="event.stopPropagation()"
              onkeydown="if(event.key==='Enter') { event.stopPropagation(); sendDirectTextToApp('${'$'}{win.sessionId}'); }"
              placeholder="Digitar texto diretamente em ${'$'}{win.appName}..."
              class="flex-1 px-gutter-md py-gutter-xs rounded-full bg-surface-container border border-outline-variant font-body text-body-sm text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:border-primary"/>
            <button type="button" onclick="event.stopPropagation(); sendDirectTextToApp('${'$'}{win.sessionId}')" aria-label="Enviar texto" class="w-8 h-8 rounded-full bg-primary text-on-primary flex items-center justify-center shrink-0">
              <span class="material-symbols-outlined text-[16px]">send</span>
            </button>
          </div>
        </div>
      `;
    }

    function renderDesktopWindows() {
      const grid = document.getElementById('desktopWindowsGrid');
      const tabsContainer = document.getElementById('taskbarWindowTabs');
      if (!grid || !tabsContainer) return;

      const visibleWindows = activeWindows.filter(w => !w.minimized);
      if (visibleWindows.length === 0) {
        const quickAppsHtml = availableApps.slice(0, 8).map(app => `
          <button type="button" onclick="openOrFocusApp('${'$'}{app.packageName}', '${'$'}{app.appName.replace(/'/g, "")}')"
            class="p-gutter-md rounded-md bg-surface-container-low hover:bg-surface-container-high border border-outline-variant hover:border-primary/50 flex items-center justify-between text-left transition-all">
            <div class="flex items-center gap-gutter-sm min-w-0">
              <div class="w-10 h-10 rounded-md bg-primary-container/60 border border-primary/40 flex items-center justify-center text-primary shrink-0">
                <span class="material-symbols-outlined text-[20px]">${'$'}{inferIcon(app.packageName, app.appName)}</span>
              </div>
              <div class="min-w-0">
                <div class="font-title text-title-md text-on-surface truncate">${'$'}{app.appName}</div>
                <div class="font-mono text-mono-sm text-on-surface-variant truncate">${'$'}{app.packageName}</div>
              </div>
            </div>
            <span class="font-mono text-mono-sm text-on-primary bg-primary px-2.5 py-1 rounded font-bold shrink-0">Abrir App</span>
          </button>
        `).join('');

        grid.innerHTML = `
          <div class="lg:col-span-12 rounded-lg bg-surface-container/90 backdrop-blur-xl border border-primary/40 p-gutter-xl space-y-4">
            <div class="flex flex-wrap items-center justify-between gap-2 border-b border-outline-variant pb-gutter-md">
              <div>
                <h2 class="font-headline text-headline-md text-on-surface">Selecione um Aplicativo do Android para Iniciar e Transmitir</h2>
                <p class="font-body text-body-sm text-on-surface-variant">Ao clicar em qualquer aplicativo abaixo, ele será iniciado imediatamente no smartphone Android e sua tela real aparecerá aqui.</p>
              </div>
              <button type="button" onclick="toggleAppsDrawer()" class="px-gutter-md py-gutter-xs rounded bg-primary-container border border-primary/40 text-on-primary-container font-label text-label-sm">
                Ver Todos os Apps (${'$'}{availableApps.length})
              </button>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-gutter-md">
              ${'$'}{quickAppsHtml}
            </div>
          </div>
        `;
      } else {
        grid.innerHTML = visibleWindows.map(win => {
          const colSpanClass = win.maximized
            ? 'lg:col-span-12'
            : (win.orientation === 'LANDSCAPE' ? 'lg:col-span-7' : 'lg:col-span-5');
          const borderClass = win.focused ? 'border-primary/50 shadow-2xl' : 'border-outline-variant shadow-xl';

          return `
            <section id="${'$'}{win.sessionId}" onclick="focusWindow('${'$'}{win.sessionId}')"
              class="${'$'}{colSpanClass} rounded-lg bg-surface-container/85 backdrop-blur-xl border ${'$'}{borderClass} flex flex-col overflow-hidden transition-all">
              <!-- Barra de Título Superior -->
              <header class="px-gutter-md py-gutter-sm bg-surface-container-high/90 border-b border-outline-variant flex items-center justify-between gap-gutter-sm">
                <div class="flex items-center gap-gutter-sm min-w-0">
                  <div class="w-7 h-7 rounded-sm bg-primary-container/60 border border-primary/40 flex items-center justify-center text-primary shrink-0">
                    <span class="material-symbols-outlined text-[16px]">${'$'}{inferIcon(win.packageName, win.appName)}</span>
                  </div>
                  <span class="font-title text-title-md text-on-surface truncate">${'$'}{win.appName}</span>
                  <span class="font-mono text-mono-sm text-primary bg-primary-container/60 px-gutter-sm py-0.5 rounded-full border border-primary/30 tabular-nums shrink-0">
                    ${'$'}{win.fps || 60} FPS | #${'$'}{win.virtualDisplayId}
                  </span>
                </div>

                <div class="flex items-center gap-gutter-xs shrink-0">
                  <button type="button" onclick="event.stopPropagation(); toggleWindowOrientation('${'$'}{win.sessionId}')" aria-label="Girar tela" title="Alternar Retrato / Paisagem" class="inline-flex items-center justify-center w-8 h-8 rounded-sm bg-surface-container border border-outline-variant text-on-surface-variant hover:text-primary hover:border-primary/40 transition-colors duration-state-change">
                    <span class="material-symbols-outlined text-[16px]">screen_rotation</span>
                  </button>
                  <button type="button" onclick="event.stopPropagation(); minimizeWindow('${'$'}{win.sessionId}')" aria-label="Minimizar janela" title="Minimizar" class="inline-flex items-center justify-center w-8 h-8 rounded-sm bg-surface-container border border-outline-variant text-on-surface-variant hover:text-on-surface transition-colors duration-state-change">
                    <span class="material-symbols-outlined text-[16px]">minimize</span>
                  </button>
                  <button type="button" onclick="event.stopPropagation(); maximizeWindow('${'$'}{win.sessionId}')" aria-label="Maximizar janela" title="Maximizar" class="inline-flex items-center justify-center w-8 h-8 rounded-sm bg-surface-container border border-outline-variant text-on-surface-variant hover:text-on-surface transition-colors duration-state-change">
                    <span class="material-symbols-outlined text-[16px]">crop_square</span>
                  </button>
                  <button type="button" onclick="event.stopPropagation(); closeWindow('${'$'}{win.sessionId}')" aria-label="Encerrar App no Android" title="Encerrar App" class="inline-flex items-center justify-center w-8 h-8 rounded-sm bg-error/20 border border-error/50 text-error hover:bg-error hover:text-on-error transition-colors duration-state-change">
                    <span class="material-symbols-outlined text-[16px]">close</span>
                  </button>
                </div>
              </header>

              <!-- Viewport Ao Vivo + Barra Lateral de Ações Rápidas -->
              <div class="flex items-stretch">
                ${'$'}{buildInnerAppViewport(win)}

                <!-- Barra Lateral de Ações Rápidas do Android -->
                <aside aria-label="Ações rápidas do Android" class="w-12 bg-surface-container-low p-gutter-xs flex flex-col items-center justify-between py-gutter-md shrink-0">
                  <div class="flex flex-col items-center gap-gutter-sm">
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'BACK')" title="Voltar (Back)" aria-label="Voltar" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">arrow_back</span>
                    </button>
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'HOME')" title="Início (Home)" aria-label="Início" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">radio_button_unchecked</span>
                    </button>
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'RECENTS')" title="Recentes (Overview)" aria-label="Recentes" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">view_agenda</span>
                    </button>
                  </div>

                  <div class="w-6 h-px bg-outline-variant"></div>

                  <div class="flex flex-col items-center gap-gutter-sm">
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'VOL_UP')" title="Volume +" aria-label="Aumentar volume" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">volume_up</span>
                    </button>
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'VOL_DOWN')" title="Volume -" aria-label="Diminuir volume" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">volume_down</span>
                    </button>
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'MUTE')" title="Mudo" aria-label="Silenciar" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">volume_off</span>
                    </button>
                  </div>

                  <div class="w-6 h-px bg-outline-variant"></div>

                  <div class="flex flex-col items-center gap-gutter-sm">
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'PASTE')" title="Enviar Texto / Clipboard" aria-label="Colar clipboard" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">content_paste</span>
                    </button>
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'SCREENSHOT')" title="Abrir Frame em Nova Aba" aria-label="Capturar tela" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">screenshot_monitor</span>
                    </button>
                  </div>
                </aside>
              </div>
            </section>
          `;
        }).join('');
      }

      tabsContainer.innerHTML = activeWindows.map(win => {
        const activeCls = (win.focused && !win.minimized)
          ? 'bg-surface-container-high border-primary/50 text-on-surface'
          : 'bg-surface-container border-outline-variant text-on-surface-variant hover:text-on-surface';
        const dotCls = (win.focused && !win.minimized) ? 'bg-primary' : 'bg-secondary';
        return `
          <button type="button" onclick="focusWindow('${'$'}{win.sessionId}')"
            class="inline-flex items-center gap-gutter-sm px-gutter-md py-gutter-xs rounded border ${'$'}{activeCls} font-label text-label-sm shrink-0">
            <span class="w-2 h-2 rounded-full ${'$'}{dotCls}" aria-hidden="true"></span>
            <span>${'$'}{win.appName}</span>
          </button>
        `;
      }).join('');
    }

    function renderTaskManager() {
      const list = document.getElementById('taskManagerList');
      if (!list) return;
      if (activeWindows.length === 0) {
        list.innerHTML = '<div class="p-gutter-md text-center font-body text-body-sm text-on-surface-variant">Nenhum processo virtual ativo no momento.</div>';
        return;
      }
      list.innerHTML = activeWindows.map(w => `
        <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex items-center justify-between">
          <div>
            <div class="font-title text-title-md text-on-surface">${'$'}{w.appName} <span class="font-mono text-mono-sm text-primary">(Display #${'$'}{w.virtualDisplayId})</span></div>
            <div class="font-mono text-mono-sm text-on-surface-variant">${'$'}{w.packageName} · ${'$'}{w.fps || 60} FPS · Transmitindo ao vivo</div>
          </div>
          <button type="button" onclick="closeWindow('${'$'}{w.sessionId}')" class="px-gutter-md py-gutter-xs rounded bg-error/20 border border-error/50 text-error font-label text-label-sm">
            Encerrar
          </button>
        </div>
      `).join('');
    }

    /**
     * Atualiza a imagem JPEG ao vivo de uma única janela sem destruir o DOM.
     */
    function refreshSingleWindowFrame(sessionId) {
      const img = document.getElementById('liveStream_' + sessionId);
      if (!img) return;
      const nextImg = new Image();
      const url = getApiBase() + '/api/frame?sessionId=' + encodeURIComponent(sessionId) + '&t=' + Date.now();
      nextImg.onload = function() {
        img.src = url;
      };
      nextImg.src = url;
    }

    /**
     * Loop contínuo de atualização de frames ao vivo (480ms) para todas as janelas visíveis.
     */
    function refreshAllLiveStreamFrames() {
      activeWindows.forEach(win => {
        if (!win.minimized) {
          refreshSingleWindowFrame(win.sessionId);
        }
      });
    }

    /**
     * Sincroniza telemetria, lista de apps instalados e TODAS as sessões ativas no Android Host
     * para que qualquer app aberto no celular apareça automaticamente em outros dispositivos conectados!
     */
    async function syncWithAndroidHost() {
      try {
        const res = await fetch(getApiBase() + '/api/status');
        if (!res.ok) return;
        const data = await res.json();

        if (data.deviceModel && data.deviceId) {
          const sub = document.getElementById('hostDeviceSubtitle');
          if (sub) sub.innerText = data.deviceModel + ' · ' + data.deviceId;
        }
        if (data.batteryLevel !== undefined) {
          document.getElementById('trayBatteryPct').innerText = data.batteryLevel + '%';
        }
        if (data.networkLatencyMs !== undefined) {
          document.getElementById('trayLatencyMs').innerText = data.networkLatencyMs + 'ms';
          document.getElementById('topTunnelBadge').innerText = 'STREAMING EM TEMPO REAL · ' + data.networkLatencyMs + 'ms';
        }
        if (data.apps && data.apps.length > 0) {
          const prevCount = availableApps.length;
          availableApps = data.apps;
          if (activeWindows.length === 0 && prevCount !== availableApps.length) {
            renderDesktopWindows();
          }
        }

        // CRÍTICO: Sincroniza data.sessions do Android Host com activeWindows no navegador!
        if (Array.isArray(data.sessions)) {
          let changed = false;
          const hostSessionIds = new Set(data.sessions.map(s => s.sessionId));

          // Adiciona sessões que foram iniciadas no celular ou em outro dispositivo conectado
          data.sessions.forEach(s => {
            const existing = activeWindows.find(w => w.sessionId === s.sessionId || w.packageName === s.packageName);
            if (!existing) {
              activeWindows.push({
                sessionId: s.sessionId,
                packageName: s.packageName,
                appName: s.appName,
                virtualDisplayId: s.virtualDisplayId,
                orientation: s.orientation || 'PORTRAIT',
                maximized: false,
                minimized: false,
                focused: activeWindows.length === 0,
                fps: s.currentFps || 60,
                latencyMs: data.networkLatencyMs || 18
              });
              changed = true;
            } else if (existing.sessionId !== s.sessionId || existing.orientation !== s.orientation) {
              existing.sessionId = s.sessionId;
              existing.virtualDisplayId = s.virtualDisplayId;
              existing.orientation = s.orientation || existing.orientation;
              changed = true;
            }
          });

          // Remove janelas que foram encerradas no Android Host
          const beforeLen = activeWindows.length;
          activeWindows = activeWindows.filter(w => hostSessionIds.has(w.sessionId));
          if (activeWindows.length !== beforeLen) {
            changed = true;
          }

          if (changed) {
            renderDesktopWindows();
          }
        }
      } catch (_e) {}
    }

    renderDesktopWindows();
    syncWithAndroidHost();
    setInterval(syncWithAndroidHost, 1500);
    setInterval(refreshAllLiveStreamFrames, 480);
  </script>
</body>
</html>
        """.trimIndent()
    }
}
