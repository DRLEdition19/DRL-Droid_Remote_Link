package com.example.engine

import android.content.Context
import com.example.data.AppMetadata

/**
 * Empacotador Oficial do Cliente Web Desktop Multi-Janela do DRL — Droid Remote Link.
 * Implementa 100% a identidade visual, design tokens, tipografia (Plus Jakarta Sans, Inter, JetBrains Mono),
 * Material Symbols Outlined e UX/UI do DRL Web Desktop OS — Área de Trabalho Virtual.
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
        <span role="status" class="inline-flex items-center gap-gutter-xs px-gutter-sm py-gutter-xs rounded-full bg-success/15 border border-success/40 text-success font-mono text-mono-sm tabular-nums">
          <span class="w-2 h-2 rounded-full bg-success animate-pulse" aria-hidden="true"></span>
          <span id="topTunnelBadge">TÚNEL WEBRTC ATIVO · ${telemetry.networkLatencyMs}ms</span>
        </span>
        <span class="font-mono text-mono-sm text-on-surface-variant hidden sm:inline">Tela física do celular: APAGADA / INDEPENDENTE</span>
      </div>
    </header>

    <!-- Popup Menu Iniciar: Apps DRL (Gaveta de Aplicativos Android) -->
    <div id="appsDrawerPopup" class="hidden fixed bottom-16 left-4 z-50 w-80 max-w-[92vw] rounded-lg bg-surface-container/95 backdrop-blur-xl border border-primary/50 shadow-2xl p-gutter-md">
      <div class="flex items-center justify-between pb-gutter-sm mb-gutter-sm border-b border-outline-variant">
        <div>
          <h3 class="font-title text-title-md text-on-surface">Apps Android (Auto-Launch)</h3>
          <p class="font-mono text-mono-sm text-primary">Execução em VirtualDisplay Isolado</p>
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
            <p class="font-mono text-mono-sm text-on-surface-variant">Processos Android executando isoladamente em VirtualDisplay</p>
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
          <h3 class="font-headline text-headline-md text-on-surface">Configurações WebRTC & VirtualDisplay</h3>
          <button onclick="toggleModal('settingsModal')" class="text-on-surface-variant hover:text-on-surface">✕</button>
        </div>
        <div class="space-y-3 text-body-sm">
          <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex justify-between items-center">
            <span>Qualidade do Stream H.264</span>
            <span class="font-mono text-mono-sm text-primary">1080p @ 60 FPS (Adaptativo)</span>
          </div>
          <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex justify-between items-center">
            <span>Servidor STUN / TURN</span>
            <span class="font-mono text-mono-sm text-success">stun:stun.l.google.com:19302</span>
          </div>
          <div class="p-gutter-md rounded-md bg-surface-container-lowest border border-outline-variant flex justify-between items-center">
            <span>Áudio Remoto (AudioPlaybackCapture)</span>
            <span class="font-mono text-mono-sm text-primary">Ativo · Celular Silenciado</span>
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
        <p class="font-body text-body-sm text-on-surface-variant">
          Plataforma de virtualização multi-display Android em segundo plano via <code>DisplayManager.createVirtualDisplay()</code>, <code>ActivityOptions.setLaunchDisplayId()</code> e injeção de gestos isolada por <code>AccessibilityService</code>.
        </p>
      </div>
    </div>

  </div>

  <script>
    // Catálogo de aplicativos e estado interativo de cada janela aberta
    let availableApps = [
      { packageName: 'com.whatsapp', appName: 'WhatsApp', icon: 'chat', category: 'Comunicação' },
      { packageName: 'com.termux', appName: 'Termux — Automação', icon: 'terminal', category: 'Desenvolvimento' },
      { packageName: 'com.google.android.calendar', appName: 'Google Calendar', icon: 'calendar_month', category: 'Produtividade' },
      { packageName: 'com.android.chrome', appName: 'Google Chrome', icon: 'public', category: 'Navegador' },
      { packageName: 'com.google.android.youtube', appName: 'YouTube Studio', icon: 'smart_display', category: 'Mídia' },
      { packageName: 'org.telegram.messenger', appName: 'Telegram', icon: 'send', category: 'Comunicação' },
      { packageName: 'com.nubank.production', appName: 'Nubank Finance', icon: 'account_balance_wallet', category: 'Finanças' },
      { packageName: 'com.spotify.music', appName: 'Spotify Audio', icon: 'headphones', category: 'Música' },
      { packageName: 'com.android.settings', appName: 'Configurações Android', icon: 'settings', category: 'Sistema' }
    ];

    let activeWindows = [
      {
        sessionId: 'win_whatsapp',
        packageName: 'com.whatsapp',
        appName: 'WhatsApp',
        virtualDisplayId: 4,
        orientation: 'PORTRAIT',
        maximized: false,
        minimized: false,
        focused: true,
        fps: 60,
        latencyMs: 24,
        chatMessages: [
          { sender: 'peer', text: 'Build 100 do Host Kotlin validada. O MediaCodec está sustentando 60 FPS em H.264 com a tela apagada.', time: '14:28' },
          { sender: 'self', text: 'Perfeito! Estou respondendo direto pelo navegador no escritório enquanto o celular carrega na mochila.', time: '14:31 ✓✓' }
        ]
      },
      {
        sessionId: 'win_termux',
        packageName: 'com.termux',
        appName: 'Termux — Automação',
        virtualDisplayId: 5,
        orientation: 'LANDSCAPE',
        maximized: false,
        minimized: false,
        focused: false,
        fps: 60,
        latencyMs: 22,
        terminalLines: [
          { type: 'cmd', text: '$ drl-daemon --status --display-id=5' },
          { type: 'ok', text: '[OK] VirtualDisplay #5 (1920x1080 @ 60Hz) isolado da tela física' },
          { type: 'info', text: '[WebRTC] Track H.264 Hardware Encoder · Bitrate: 6.4 Mbps (Adaptativo)' },
          { type: 'plain', text: '[Audio] AudioPlaybackCapture ativo · Alto-falante físico: SILENCIADO' },
          { type: 'muted', text: '[Accessibility] GestureDescription pronto para displayId=5 (0ms fila)' }
        ]
      }
    ];

    let calendarEvents = [
      { day: 10, time: '09:30', title: 'Deploy Oficial DRL v1.0.0 — Darley Santos Oliveira' },
      { day: 10, time: '14:00', title: 'Revisão Pipeline WebRTC H.264 Multi-Display' },
      { day: 12, time: '16:00', title: 'Teste de Bateria com Tela Física Apagada (WakeLock)' }
    ];
    let selectedCalendarDay = 10;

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
      if (t.includes('whatsapp') || t.includes('chat')) return 'chat';
      if (t.includes('termux') || t.includes('terminal')) return 'terminal';
      if (t.includes('calendar') || t.includes('agenda')) return 'calendar_month';
      if (t.includes('chrome') || t.includes('browser')) return 'public';
      if (t.includes('youtube') || t.includes('video')) return 'smart_display';
      if (t.includes('spotify') || t.includes('music')) return 'headphones';
      if (t.includes('nubank') || t.includes('bank')) return 'account_balance_wallet';
      if (t.includes('settings') || t.includes('config')) return 'settings';
      return 'widgets';
    }

    function renderAppsDrawerList(query) {
      const q = (query || '').toLowerCase();
      const container = document.getElementById('appsDrawerList');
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
          <span class="font-mono text-mono-sm text-primary bg-primary-container/50 px-2 py-0.5 rounded border border-primary/30 shrink-0">Abrir</span>
        </button>
      `).join('');
    }

    async function openOrFocusApp(pkg, name) {
      document.getElementById('appsDrawerPopup').classList.add('hidden');
      let existing = activeWindows.find(w => w.packageName === pkg);
      if (existing) {
        existing.minimized = false;
        focusWindow(existing.sessionId);
        return;
      }
      const isLandscapeDefault = pkg.includes('termux') || pkg.includes('youtube');
      const newWin = {
        sessionId: 'win_' + pkg.replace(/[^a-zA-Z0-9]/g, '_') + '_' + Date.now(),
        packageName: pkg,
        appName: name,
        virtualDisplayId: 4 + activeWindows.length,
        orientation: isLandscapeDefault ? 'LANDSCAPE' : 'PORTRAIT',
        maximized: false,
        minimized: false,
        focused: true,
        fps: 60,
        latencyMs: 21 + (activeWindows.length % 5),
        chatMessages: [
          { sender: 'peer', text: 'Sessão virtual de ' + name + ' iniciada em segundo plano sem ligar a tela física.', time: 'Agora' }
        ],
        terminalLines: [
          { type: 'cmd', text: '$ drl-launch --package=' + pkg },
          { type: 'ok', text: '[OK] Superfície VirtualDisplay alocada a 60 FPS' }
        ],
        browserUrl: 'https://drledition19.github.io/DRL-Droid_Remote_Link/',
        customLogs: []
      };
      activeWindows.forEach(w => w.focused = false);
      activeWindows.unshift(newWin);
      renderDesktopWindows();

      try {
        await fetch('/api/launch?pkg=' + encodeURIComponent(pkg) + '&name=' + encodeURIComponent(name));
      } catch (_e) {}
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
      try { await fetch('/api/rotate?sessionId=' + encodeURIComponent(sessionId)); } catch (_e) {}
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
      try { await fetch('/api/terminate?sessionId=' + encodeURIComponent(sessionId)); } catch (_e) {}
    }

    async function closeAllWindows() {
      activeWindows = [];
      renderDesktopWindows();
      renderTaskManager();
      try { await fetch('/api/terminate?sessionId=ALL'); } catch (_e) {}
    }

    async function sendChatInWindow(sessionId) {
      const input = document.getElementById('chatInput_' + sessionId);
      if (!input || !input.value.trim()) return;
      const text = input.value.trim();
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (!win) return;
      const now = new Date().toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
      win.chatMessages = win.chatMessages || [];
      win.chatMessages.push({ sender: 'self', text: text, time: now + ' ✓✓' });
      input.value = '';
      renderDesktopWindows();

      try {
        await fetch('/api/input?sessionId=' + encodeURIComponent(sessionId) + '&action=TEXT&text=' + encodeURIComponent(text));
      } catch (_e) {}
    }

    async function runTerminalCommand(sessionId) {
      const input = document.getElementById('termInput_' + sessionId);
      if (!input || !input.value.trim()) return;
      const cmd = input.value.trim();
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (!win) return;
      win.terminalLines = win.terminalLines || [];
      if (cmd === 'clear') {
        win.terminalLines = [];
      } else {
        win.terminalLines.push({ type: 'cmd', text: '$ ' + cmd });
        win.terminalLines.push({ type: 'ok', text: '[Display #' + win.virtualDisplayId + '] Comando executado no host Android em segundo plano.' });
      }
      input.value = '';
      renderDesktopWindows();
      try {
        await fetch('/api/input?sessionId=' + encodeURIComponent(sessionId) + '&action=TEXT&text=' + encodeURIComponent(cmd));
      } catch (_e) {}
    }

    function selectDayInCalendar(day) {
      selectedCalendarDay = day;
      renderDesktopWindows();
    }

    function addCalendarEvent(sessionId) {
      const input = document.getElementById('calInput_' + sessionId);
      if (!input || !input.value.trim()) return;
      calendarEvents.push({
        day: selectedCalendarDay,
        time: new Date().toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }),
        title: input.value.trim()
      });
      input.value = '';
      renderDesktopWindows();
    }

    async function sendAndroidAction(sessionId, action) {
      const win = activeWindows.find(w => w.sessionId === sessionId);
      if (win) {
        if (action === 'PASTE') {
          const text = prompt('Digite ou cole o texto do PC para injetar na janela Android (' + win.appName + '):');
          if (text) {
            if (win.chatMessages) {
              win.chatMessages.push({ sender: 'self', text: text, time: 'Clipboard ✓✓' });
            }
            if (win.terminalLines) {
              win.terminalLines.push({ type: 'cmd', text: '$ ' + text });
            }
            renderDesktopWindows();
            try { await fetch('/api/input?sessionId=' + encodeURIComponent(sessionId) + '&action=TEXT&text=' + encodeURIComponent(text)); } catch (_e) {}
          }
          return;
        }
        if (action === 'SCREENSHOT') {
          window.open('/api/frame?sessionId=' + encodeURIComponent(sessionId), '_blank');
          return;
        }
      }
      try {
        await fetch('/api/input?sessionId=' + encodeURIComponent(sessionId) + '&action=' + encodeURIComponent(action));
      } catch (_e) {}
    }

    function buildInnerAppViewport(win) {
      const lower = (win.packageName + ' ' + win.appName).toLowerCase();

      // 1. Interface Interativa de Chat (WhatsApp / Telegram / Mensagens)
      if (lower.includes('whatsapp') || lower.includes('telegram') || lower.includes('chat')) {
        const msgsHtml = (win.chatMessages || []).map(m => m.sender === 'self' ? `
          <div class="self-end max-w-[84%] rounded-md bg-primary-container/80 border border-primary/40 p-gutter-md">
            <p class="font-body text-body-sm text-on-primary-container">${'$'}{m.text}</p>
            <span class="font-mono text-mono-sm text-primary mt-gutter-xs block text-right">${'$'}{m.time}</span>
          </div>
        ` : `
          <div class="self-start max-w-[84%] rounded-md bg-surface-container-high border border-outline-variant p-gutter-md">
            <p class="font-body text-body-sm text-on-surface">${'$'}{m.text}</p>
            <span class="font-mono text-mono-sm text-on-surface-variant mt-gutter-xs block">${'$'}{m.time}</span>
          </div>
        `).join('');

        return `
          <div class="flex-1 bg-surface-container-lowest p-gutter-md flex flex-col justify-between min-h-[480px] border-r border-outline-variant">
            <div class="flex items-center justify-between pb-gutter-md border-b border-outline-variant">
              <div class="flex items-center gap-gutter-sm">
                <div class="w-9 h-9 rounded-full bg-secondary-container flex items-center justify-center text-on-secondary-container font-label text-label-sm">DR</div>
                <div>
                  <p class="font-title text-title-md text-on-surface">Equipe Engenharia DRL</p>
                  <p class="font-body text-body-sm text-success">online · VirtualDisplay #${'$'}{win.virtualDisplayId}</p>
                </div>
              </div>
              <span class="material-symbols-outlined text-on-surface-variant text-[20px]">more_vert</span>
            </div>

            <div class="flex-1 py-gutter-md flex flex-col gap-gutter-md justify-end overflow-y-auto max-h-[340px]">
              ${'$'}{msgsHtml}
            </div>

            <div class="pt-gutter-sm border-t border-outline-variant flex items-center gap-gutter-sm">
              <input id="chatInput_${'$'}{win.sessionId}" type="text"
                onkeydown="if(event.key==='Enter') sendChatInWindow('${'$'}{win.sessionId}')"
                placeholder="Digite no teclado para enviar ao ${'$'}{win.appName}..."
                class="flex-1 px-gutter-md py-gutter-sm rounded-full bg-surface-container border border-outline-variant font-body text-body-sm text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:border-primary"/>
              <button type="button" onclick="sendChatInWindow('${'$'}{win.sessionId}')" aria-label="Enviar mensagem" class="w-9 h-9 rounded-full bg-primary text-on-primary flex items-center justify-center shrink-0">
                <span class="material-symbols-outlined text-[18px]">send</span>
              </button>
            </div>
          </div>
        `;
      }

      // 2. Interface Interativa do Google Calendar / Agenda
      if (lower.includes('calendar') || lower.includes('agenda')) {
        const days = Array.from({ length: 31 }, (_, i) => i + 1);
        const daysGrid = days.map(d => {
          const isSelected = d === selectedCalendarDay;
          const hasEvent = calendarEvents.some(ev => ev.day === d);
          return `
            <button type="button" onclick="selectDayInCalendar(${'$'}{d})"
              class="h-9 rounded-sm font-mono text-mono-sm flex flex-col items-center justify-center border transition-colors ${'$'}{isSelected ? 'bg-primary text-on-primary border-primary font-bold' : 'bg-surface-container border-outline-variant text-on-surface hover:border-primary/40'}">
              <span>${'$'}{d}</span>
              ${'$'}{hasEvent ? '<span class="w-1.5 h-1.5 rounded-full bg-secondary mt-0.5"></span>' : ''}
            </button>
          `;
        }).join('');

        const dayEvents = calendarEvents.filter(e => e.day === selectedCalendarDay);
        const eventsHtml = dayEvents.length > 0 ? dayEvents.map(e => `
          <div class="p-gutter-sm rounded-sm bg-surface-container-high border-l-2 border-primary flex items-center justify-between">
            <span class="font-body text-body-sm text-on-surface">${'$'}{e.title}</span>
            <span class="font-mono text-mono-sm text-primary">${'$'}{e.time}</span>
          </div>
        `).join('') : `<div class="font-body text-body-sm text-on-surface-variant">Nenhum evento para o dia ${'$'}{selectedCalendarDay}/12. Adicione abaixo:</div>`;

        return `
          <div class="flex-1 bg-surface-container-lowest p-gutter-md flex flex-col justify-between min-h-[480px] border-r border-outline-variant">
            <div class="flex items-center justify-between pb-gutter-sm border-b border-outline-variant">
              <div class="flex items-center gap-gutter-sm">
                <span class="material-symbols-outlined text-primary text-[22px]">calendar_month</span>
                <div>
                  <p class="font-title text-title-md text-on-surface">Dezembro 2026 · Agenda Android</p>
                  <p class="font-mono text-mono-sm text-success">Sincronizado · VirtualDisplay #${'$'}{win.virtualDisplayId}</p>
                </div>
              </div>
              <span class="font-mono text-mono-sm text-primary bg-primary-container/50 px-2 py-0.5 rounded">Dia ${'$'}{selectedCalendarDay}/12</span>
            </div>

            <div class="my-gutter-sm">
              <div class="grid grid-cols-7 gap-1 text-center font-mono text-mono-sm text-on-surface-variant mb-1">
                <span>D</span><span>S</span><span>T</span><span>Q</span><span>Q</span><span>S</span><span>S</span>
              </div>
              <div class="grid grid-cols-7 gap-1">
                ${'$'}{daysGrid}
              </div>
            </div>

            <div class="space-y-1.5 my-gutter-sm max-h-32 overflow-y-auto">
              ${'$'}{eventsHtml}
            </div>

            <div class="pt-gutter-sm border-t border-outline-variant flex items-center gap-gutter-sm">
              <input id="calInput_${'$'}{win.sessionId}" type="text"
                onkeydown="if(event.key==='Enter') addCalendarEvent('${'$'}{win.sessionId}')"
                placeholder="Novo compromisso no dia ${'$'}{selectedCalendarDay}/12..."
                class="flex-1 px-gutter-md py-gutter-sm rounded-full bg-surface-container border border-outline-variant font-body text-body-sm text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:border-primary"/>
              <button type="button" onclick="addCalendarEvent('${'$'}{win.sessionId}')" class="w-9 h-9 rounded-full bg-primary text-on-primary flex items-center justify-center shrink-0">
                <span class="material-symbols-outlined text-[18px]">add</span>
              </button>
            </div>
          </div>
        `;
      }

      // 3. Interface Interativa do Termux / Terminal Linux
      if (lower.includes('termux') || lower.includes('terminal')) {
        const linesHtml = (win.terminalLines || []).map(l => {
          const cls = l.type === 'ok' ? 'text-success' : (l.type === 'info' ? 'text-primary' : (l.type === 'cmd' ? 'text-on-surface-variant' : 'text-on-surface'));
          return `<div class="${'$'}{cls}">${'$'}{l.text}</div>`;
        }).join('');

        return `
          <div class="flex-1 bg-surface-container-lowest p-gutter-lg flex flex-col justify-between min-h-[380px] border-r border-outline-variant font-mono text-mono-sm">
            <div class="flex flex-col gap-gutter-sm overflow-y-auto max-h-72">
              ${'$'}{linesHtml}
              <div class="mt-gutter-sm text-on-surface flex items-center gap-gutter-sm">
                <span class="text-primary shrink-0">~/projetos/drl-server $</span>
                <input id="termInput_${'$'}{win.sessionId}" type="text"
                  onkeydown="if(event.key==='Enter') runTerminalCommand('${'$'}{win.sessionId}')"
                  placeholder="Digite um comando (ex: status, top, clear)..."
                  class="bg-transparent border-none p-0 font-mono text-mono-sm text-on-surface focus:ring-0 w-full"/>
              </div>
            </div>

            <div class="pt-gutter-md border-t border-outline-variant flex items-center justify-between text-on-surface-variant">
              <span>Orientação: ${'$'}{win.orientation === 'LANDSCAPE' ? 'Paisagem 16:9' : 'Retrato 9:16'}</span>
              <span>ICE: connected (Display #${'$'}{win.virtualDisplayId})</span>
            </div>
          </div>
        `;
      }

      // 4. Interface Interativa Universal para Qualquer Outro App Android (Chrome, YouTube, Configurações, etc.)
      return `
        <div class="flex-1 bg-surface-container-lowest p-gutter-md flex flex-col justify-between min-h-[420px] border-r border-outline-variant">
          <div class="flex items-center justify-between pb-gutter-sm border-b border-outline-variant">
            <div class="flex items-center gap-gutter-sm">
              <div class="w-9 h-9 rounded-md bg-primary-container/60 border border-primary/40 flex items-center justify-center text-primary">
                <span class="material-symbols-outlined text-[20px]">${'$'}{inferIcon(win.packageName, win.appName)}</span>
              </div>
              <div>
                <p class="font-title text-title-md text-on-surface">${'$'}{win.appName}</p>
                <p class="font-mono text-mono-sm text-success">${'$'}{win.packageName} · Display #${'$'}{win.virtualDisplayId}</p>
              </div>
            </div>
            <span class="font-mono text-mono-sm text-primary">ATIVO EM 2º PLANO</span>
          </div>

          <div class="my-gutter-md space-y-gutter-sm flex-1">
            <div class="p-gutter-md rounded-md bg-surface-container border border-outline-variant flex items-center justify-between">
              <div>
                <div class="font-title text-body-md text-on-surface">Superfície Virtual Interativa</div>
                <div class="font-body text-body-sm text-on-surface-variant">O aplicativo está executando isoladamente no Display Virtual #${'$'}{win.virtualDisplayId}.</div>
              </div>
              <span class="material-symbols-outlined text-success">check_circle</span>
            </div>

            <div class="grid grid-cols-2 gap-gutter-sm">
              <button type="button" onclick="sendAndroidAction('${'$'}{win.sessionId}', 'TAP')" class="p-gutter-md rounded-md bg-surface-container-high hover:border-primary/50 border border-outline-variant text-left">
                <div class="font-label text-label-sm text-primary">Injetar Toque Central</div>
                <div class="font-mono text-mono-sm text-on-surface-variant">GestureDescription #${'$'}{win.virtualDisplayId}</div>
              </button>
              <button type="button" onclick="sendAndroidAction('${'$'}{win.sessionId}', 'PASTE')" class="p-gutter-md rounded-md bg-surface-container-high hover:border-primary/50 border border-outline-variant text-left">
                <div class="font-label text-label-sm text-secondary">Enviar Texto / Teclado</div>
                <div class="font-mono text-mono-sm text-on-surface-variant">ACTION_SET_TEXT</div>
              </button>
            </div>
          </div>

          <div class="pt-gutter-sm border-t border-outline-variant flex items-center gap-gutter-sm">
            <input id="chatInput_${'$'}{win.sessionId}" type="text"
              onkeydown="if(event.key==='Enter') sendChatInWindow('${'$'}{win.sessionId}')"
              placeholder="Enviar comando ou texto para ${'$'}{win.appName}..."
              class="flex-1 px-gutter-md py-gutter-sm rounded-full bg-surface-container border border-outline-variant font-body text-body-sm text-on-surface placeholder:text-on-surface-variant focus:outline-none focus:border-primary"/>
            <button type="button" onclick="sendChatInWindow('${'$'}{win.sessionId}')" class="w-9 h-9 rounded-full bg-primary text-on-primary flex items-center justify-center shrink-0">
              <span class="material-symbols-outlined text-[18px]">send</span>
            </button>
          </div>
        </div>
      `;
    }

    function renderDesktopWindows() {
      const grid = document.getElementById('desktopWindowsGrid');
      const tabsContainer = document.getElementById('taskbarWindowTabs');

      const visibleWindows = activeWindows.filter(w => !w.minimized);
      if (visibleWindows.length === 0) {
        grid.innerHTML = `
          <div class="lg:col-span-12 rounded-lg bg-surface-container/85 backdrop-blur-xl border border-outline-variant p-gutter-xl text-center space-y-3">
            <div class="font-headline text-headline-md text-on-surface">Nenhuma janela virtual aberta na área de trabalho</div>
            <p class="font-body text-body-sm text-on-surface-variant">Clique no botão <strong>Apps DRL</strong> na barra inferior para iniciar qualquer aplicativo Android em segundo plano.</p>
            <button type="button" onclick="toggleAppsDrawer()" class="px-gutter-lg py-gutter-sm rounded bg-primary text-on-primary font-label text-label-lg">
              Abrir Gaveta de Apps Android
            </button>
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
                    ${'$'}{win.fps} FPS | ${'$'}{win.latencyMs}ms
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

              <!-- Viewport WebRTC + Barra Lateral de Ações Rápidas -->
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
                    <button type="button" onclick="event.stopPropagation(); sendAndroidAction('${'$'}{win.sessionId}', 'SCREENSHOT')" title="Capturar Tela PNG" aria-label="Capturar tela" class="w-9 h-9 rounded-sm text-on-surface-variant hover:text-primary hover:bg-surface-container-high flex items-center justify-center transition-colors duration-state-change">
                      <span class="material-symbols-outlined text-[18px]">screenshot_monitor</span>
                    </button>
                  </div>
                </aside>
              </div>
            </section>
          `;
        }).join('');
      }

      // Renderiza abas da Taskbar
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
            <div class="font-mono text-mono-sm text-on-surface-variant">${'$'}{w.packageName} · ${'$'}{w.fps} FPS · ~210 MB RAM</div>
          </div>
          <button type="button" onclick="closeWindow('${'$'}{w.sessionId}')" class="px-gutter-md py-gutter-xs rounded bg-error/20 border border-error/50 text-error font-label text-label-sm">
            Encerrar
          </button>
        </div>
      `).join('');
    }

    async function syncWithAndroidHost() {
      try {
        const res = await fetch('/api/status');
        if (!res.ok) return;
        const data = await res.json();
        if (data.batteryLevel !== undefined) {
          document.getElementById('trayBatteryPct').innerText = data.batteryLevel + '%';
        }
        if (data.networkLatencyMs !== undefined) {
          document.getElementById('trayLatencyMs').innerText = data.networkLatencyMs + 'ms';
          document.getElementById('topTunnelBadge').innerText = 'TÚNEL WEBRTC ATIVO · ' + data.networkLatencyMs + 'ms';
        }
        if (data.apps && data.apps.length > 0) {
          availableApps = data.apps;
        }
      } catch (_e) {}
    }

    renderDesktopWindows();
    syncWithAndroidHost();
    setInterval(syncWithAndroidHost, 3000);
  </script>
</body>
</html>
        """.trimIndent()
    }
}
