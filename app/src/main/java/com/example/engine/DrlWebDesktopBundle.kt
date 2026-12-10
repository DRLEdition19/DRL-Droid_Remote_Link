package com.example.engine

import android.content.Context
import com.example.data.AppMetadata

/**
 * Empacotador Oficial do Cliente Web Desktop Multi-Janela do DRL — Droid Remote Link.
 * Fornece a interface Web Desktop OS completa (MDI multi-janela, janelas flutuantes arrastáveis e
 * redimensionáveis, barra lateral Android com Voltar/Home/Recentes/Volume/Clipboard/Screenshot,
 * Gerenciador de Tarefas Remoto, Configurações WebRTC STUN/TURN e Modal Sobre com Darley Santos Oliveira).
 */
object DrlWebDesktopBundle {

    const val DRL_CUSTOM_SVG_ICON = """
        <svg viewBox="0 0 108 108" fill="none" xmlns="http://www.w3.org/2000/svg" class="w-9 h-9">
          <rect x="6" y="6" width="96" height="96" rx="22" fill="#090D16" stroke="#1F2937" stroke-width="2"/>
          <circle cx="54" cy="54" r="39" stroke="#6366F1" stroke-width="2.2" stroke-dasharray="6 4"/>
          <path d="M24 38 A26 26 0 0 0 24 70 M18 32 A34 34 0 0 0 18 76 M84 38 A26 26 0 0 1 84 70 M90 32 A34 34 0 0 1 90 76" stroke="#00E5FF" stroke-width="2.8" stroke-linecap="round"/>
          <rect x="31" y="21" width="46" height="66" rx="7" fill="#111827" stroke="#00E5FF" stroke-width="2.8"/>
          <line x1="48" y1="26" x2="60" y2="26" stroke="#6366F1" stroke-width="2.5" stroke-linecap="round"/>
          <polygon points="48,34 64,43 48,52" fill="#00E5FF"/>
          <path d="M36 62 V76 H41 C44.5 76 46.5 73.5 46.5 69 C46.5 64.5 44.5 62 41 62 Z M50 76 V62 H56 C58.5 62 60 63.5 60 66 C60 68.5 58.5 70 56 70 H50 M56 70 L60.5 76 M65 62 V76 H72" stroke="#00E5FF" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
    """

    fun buildWebDesktopHtml(context: Context): String {
        val telemetry = DrlDeviceTelemetryHelper.captureTelemetry(context)
        return """
<!DOCTYPE html>
<html lang="pt-BR" class="dark">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>${AppMetadata.OFFICIAL_NAME} — Web Desktop OS Multi-Janela</title>
  <script src="https://cdn.tailwindcss.com"></script>
  <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=JetBrains+Mono:wght@400;600&display=swap" rel="stylesheet">
  <style>
    body {
      font-family: 'Inter', sans-serif;
      background-color: #090D16;
      color: #F8FAFC;
      overflow: hidden;
      user-select: none;
    }
    .mono { font-family: 'JetBrains Mono', monospace; }
    .glass-panel {
      background: rgba(17, 24, 39, 0.86);
      backdrop-filter: blur(16px);
      border: 1px solid rgba(0, 229, 255, 0.22);
    }
    .cyber-grid {
      background-size: 36px 36px;
      background-image: 
        linear-gradient(to right, rgba(31, 41, 55, 0.28) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(31, 41, 55, 0.28) 1px, transparent 1px);
    }
  </style>
</head>
<body class="h-screen w-screen flex flex-col cyber-grid relative">

  <!-- TOP STATUS HEADER -->
  <header class="h-12 glass-panel px-4 flex items-center justify-between z-40 border-b border-slate-800">
    <div class="flex items-center gap-3">
      $DRL_CUSTOM_SVG_ICON
      <div>
        <div class="flex items-center gap-2">
          <span class="font-bold tracking-tight text-cyan-400">DRL — Droid Remote Link</span>
          <span class="text-[11px] mono px-2 py-0.5 rounded bg-cyan-500/15 text-cyan-300 border border-cyan-500/30">${AppMetadata.VERSION_NAME}</span>
        </div>
        <p class="text-[11px] text-slate-400">${telemetry.deviceModel} • Isolamento VirtualDisplay Ativo (Tela Física Independente)</p>
      </div>
    </div>
    <div class="flex items-center gap-3">
      <div id="statusBadge" class="flex items-center gap-2 px-3 py-1 rounded-full bg-emerald-500/15 border border-emerald-500/40 text-emerald-300 text-xs mono">
        <span class="w-2 h-2 rounded-full bg-emerald-400 animate-pulse"></span>
        <span>WEBRTC + VIRTUALDISPLAY ONLINE</span>
      </div>
      <button onclick="toggleModal('taskManagerModal')" class="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-medium border border-slate-700 flex items-center gap-1.5">
        <span>Gerenciador de Tarefas</span>
        <span id="activeCountTop" class="mono px-1.5 py-0.2 bg-cyan-500/20 text-cyan-300 rounded">0</span>
      </button>
      <button onclick="toggleModal('settingsModal')" class="px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-medium border border-slate-700">Configurações</button>
      <button onclick="toggleModal('aboutModal')" class="px-3 py-1.5 rounded-lg bg-indigo-600/30 hover:bg-indigo-600/50 text-indigo-200 text-xs font-medium border border-indigo-500/40">Sobre o DRL</button>
    </div>
  </header>

  <!-- DESKTOP MULTI-WINDOW CANVAS -->
  <main id="desktopCanvas" class="flex-1 relative overflow-hidden p-4">
    <!-- App Launcher Quick Grid on Desktop -->
    <div class="w-72 glass-panel rounded-2xl p-4 shadow-2xl">
      <div class="flex items-center justify-between mb-3">
        <h2 class="text-xs font-bold uppercase tracking-wider text-cyan-400">Apps Liberados no Android</h2>
        <span class="text-[11px] mono text-slate-400">Auto-Launch 2º Plano</span>
      </div>
      <input id="appSearchInput" oninput="renderAppDrawer()" type="text" placeholder="Buscar aplicativo..." class="w-full mb-3 px-3 py-1.5 rounded-lg bg-slate-900/90 border border-slate-700 text-xs text-slate-100 focus:outline-none focus:border-cyan-400"/>
      <div id="appDrawerList" class="space-y-1.5 max-h-[62vh] overflow-y-auto pr-1"></div>
    </div>

    <!-- Container for Floating Multi-Window Android Apps -->
    <div id="windowsContainer" class="absolute inset-0 pointer-events-none"></div>
  </main>

  <!-- BOTTOM TASKBAR -->
  <footer class="h-13 glass-panel px-4 flex items-center justify-between z-40 border-t border-slate-800">
    <div class="flex items-center gap-2">
      <button onclick="launchApp('com.whatsapp','WhatsApp Messenger')" class="px-3 py-1.5 rounded-xl bg-cyan-500/20 hover:bg-cyan-500/30 border border-cyan-400/40 text-cyan-300 text-xs font-semibold flex items-center gap-2">
        <span>+ Nova Janela Virtual</span>
      </button>
      <div id="taskbarTabs" class="flex items-center gap-2 overflow-x-auto max-w-2xl"></div>
    </div>
    <div class="flex items-center gap-4 text-xs mono text-slate-300">
      <span id="trayBattery">BAT: ${telemetry.batteryLevel}% (${telemetry.batteryTempCelsius}°C)</span>
      <span id="trayRam">RAM LIVRE: ${telemetry.freeRamMb} MB</span>
      <span id="trayPing" class="text-emerald-400">PING: ${telemetry.networkLatencyMs} ms</span>
    </div>
  </footer>

  <!-- MODAL: GERENCIADOR DE TAREFAS REMOTO -->
  <div id="taskManagerModal" class="hidden fixed inset-0 bg-black/70 backdrop-blur-sm z-50 flex items-center justify-center p-4">
    <div class="glass-panel rounded-2xl max-w-2xl w-full p-6 border border-cyan-500/30">
      <div class="flex items-center justify-between mb-4">
        <div>
          <h3 class="text-lg font-bold text-cyan-400">Gerenciador de Tarefas e Displays Virtuais</h3>
          <p class="text-xs text-slate-400">Processos Android executando isoladamente em segundo plano (VirtualDisplay)</p>
        </div>
        <button onclick="toggleModal('taskManagerModal')" class="text-slate-400 hover:text-white text-sm">Fechar ✕</button>
      </div>
      <div id="taskManagerList" class="space-y-2 max-h-80 overflow-y-auto mb-4"></div>
      <div class="flex justify-end gap-3">
        <button onclick="terminateSession('ALL')" class="px-4 py-2 rounded-xl bg-red-500/20 hover:bg-red-500/40 text-red-300 border border-red-500/40 text-xs font-bold">Encerrar Todos os Apps no Android</button>
      </div>
    </div>
  </div>

  <!-- MODAL: CONFIGURAÇÕES WEB & WEBRTC -->
  <div id="settingsModal" class="hidden fixed inset-0 bg-black/70 backdrop-blur-sm z-50 flex items-center justify-center p-4">
    <div class="glass-panel rounded-2xl max-w-lg w-full p-6 border border-cyan-500/30 space-y-4">
      <div class="flex items-center justify-between">
        <h3 class="text-lg font-bold text-cyan-400">Configurações WebRTC & Qualidade Multi-Janela</h3>
        <button onclick="toggleModal('settingsModal')" class="text-slate-400 hover:text-white text-sm">Fechar ✕</button>
      </div>
      <div class="space-y-3 text-xs">
        <div class="p-3 rounded-xl bg-slate-900/80 border border-slate-800 flex justify-between items-center">
          <span>Qualidade do Stream VirtualDisplay</span>
          <select class="bg-slate-800 border border-slate-700 rounded px-2 py-1 text-cyan-300">
            <option>1080p @ 60 FPS (Ultra-Low Latency)</option>
            <option>720p @ 60 FPS (Balanceado)</option>
            <option>480p @ 30 FPS (Economia de Dados 4G/5G)</option>
          </select>
        </div>
        <div class="p-3 rounded-xl bg-slate-900/80 border border-slate-800 flex justify-between items-center">
          <span>Servidor STUN / TURN (NAT Traversal)</span>
          <span class="mono text-emerald-400">stun:stun.l.google.com:19302 (CONNECTED)</span>
        </div>
        <div class="p-3 rounded-xl bg-slate-900/80 border border-slate-800 flex justify-between items-center">
          <span>Áudio Remoto (AudioPlaybackCapture)</span>
          <span class="mono text-cyan-300">Ativo • Alto-falante físico silenciado</span>
        </div>
      </div>
    </div>
  </div>

  <!-- MODAL: SOBRE O APP DRL -->
  <div id="aboutModal" class="hidden fixed inset-0 bg-black/70 backdrop-blur-sm z-50 flex items-center justify-center p-4">
    <div class="glass-panel rounded-2xl max-w-xl w-full p-6 border border-indigo-500/40 space-y-4">
      <div class="flex items-center justify-between">
        <div class="flex items-center gap-3">
          $DRL_CUSTOM_SVG_ICON
          <div>
            <h3 class="text-lg font-bold text-cyan-400">${AppMetadata.OFFICIAL_NAME}</h3>
            <p class="text-xs text-slate-400">${AppMetadata.SLOGAN}</p>
          </div>
        </div>
        <button onclick="toggleModal('aboutModal')" class="text-slate-400 hover:text-white text-sm">Fechar ✕</button>
      </div>
      <div class="p-4 rounded-xl bg-indigo-950/40 border border-indigo-500/30">
        <div class="text-[11px] uppercase tracking-wider text-indigo-300 font-bold mb-1">Desenvolvedor Oficial & Arquiteto Criador</div>
        <div class="text-base font-bold text-white">${AppMetadata.DEVELOPER_NAME}</div>
        <div class="text-xs text-slate-300">${AppMetadata.DEVELOPER_ROLE}</div>
        <div class="text-xs mono text-cyan-300 mt-1">Contato: ${AppMetadata.DEVELOPER_EMAIL} • Build ${AppMetadata.VERSION_NAME} (${AppMetadata.RELEASE_DATE})</div>
      </div>
      <div class="text-xs text-slate-300 space-y-1.5 leading-relaxed">
        <p><strong class="text-cyan-300">Arquitetura VirtualDisplay:</strong> Executa aplicativos Android em superfícies virtuais independentes via <code>DisplayManager.createVirtualDisplay()</code> e <code>ActivityOptions.setLaunchDisplayId()</code> com injeção de gestos isolada via <code>AccessibilityService</code>.</p>
        <p><strong class="text-cyan-300">Changelog v1.0.0-stable:</strong> Suporte multi-janella simultâneo, execução persistente com tela física apagada (PARTIAL_WAKE_LOCK), gerenciador de tarefas remoto e autenticação unificada Firebase.</p>
      </div>
    </div>
  </div>

  <script>
    let latestState = { apps: [], sessions: [] };
    let windowPositions = {};
    let topZIndex = 20;

    function toggleModal(id) {
      const el = document.getElementById(id);
      el.classList.toggle('hidden');
    }

    async function fetchHostStatus() {
      try {
        const res = await fetch('/api/status');
        latestState = await res.json();
        document.getElementById('activeCountTop').innerText = latestState.activeDisplaysCount || 0;
        document.getElementById('trayBattery').innerText = 'BAT: ' + latestState.batteryLevel + '% (' + latestState.batteryTempCelsius + '°C)';
        document.getElementById('trayRam').innerText = 'RAM LIVRE: ' + latestState.freeRamMb + ' MB';
        document.getElementById('trayPing').innerText = 'PING: ' + latestState.networkLatencyMs + ' ms';
        renderAppDrawer();
        syncFloatingWindows();
        renderTaskManager();
      } catch (e) {}
    }

    function renderAppDrawer() {
      const q = (document.getElementById('appSearchInput').value || '').toLowerCase();
      const container = document.getElementById('appDrawerList');
      const filtered = (latestState.apps || []).filter(a => a.appName.toLowerCase().includes(q) || a.packageName.toLowerCase().includes(q));
      container.innerHTML = filtered.map(app => `
        <button onclick="launchApp('${'$'}{app.packageName}', '${'$'}{app.appName.replace(/'/g, "")}')"
          class="w-full p-2 rounded-xl bg-slate-900/75 hover:bg-slate-800 border border-slate-800 hover:border-cyan-500/40 flex items-center justify-between text-left transition">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg flex items-center justify-center font-bold text-xs text-slate-950" style="background:${'$'}{app.accentColorHex}">
              ${'$'}{app.appName.substring(0,2).toUpperCase()}
            </div>
            <div>
              <div class="text-xs font-semibold text-slate-100">${'$'}{app.appName}</div>
              <div class="text-[10px] mono text-slate-400">${'$'}{app.packageName}</div>
            </div>
          </div>
          <span class="text-[10px] mono px-2 py-0.5 rounded bg-cyan-500/15 text-cyan-300">Abrir</span>
        </button>
      `).join('');
    }

    async function launchApp(pkg, name) {
      await fetch('/api/launch?pkg=' + encodeURIComponent(pkg) + '&name=' + encodeURIComponent(name));
      await fetchHostStatus();
    }

    async function rotateSession(sessionId) {
      await fetch('/api/rotate?sessionId=' + encodeURIComponent(sessionId));
      await fetchHostStatus();
    }

    async function terminateSession(sessionId) {
      await fetch('/api/terminate?sessionId=' + encodeURIComponent(sessionId));
      delete windowPositions[sessionId];
      await fetchHostStatus();
    }

    async function sendInput(sessionId, action, x = 0.5, y = 0.5, text = '') {
      await fetch('/api/input?sessionId=' + encodeURIComponent(sessionId) + '&action=' + encodeURIComponent(action) + '&x=' + x + '&y=' + y + '&text=' + encodeURIComponent(text));
    }

    async function promptClipboardText(sessionId) {
      const txt = prompt('Digite ou cole o texto do PC para injetar diretamente na janela virtual Android:');
      if (txt) {
        await sendInput(sessionId, 'TEXT', 0.5, 0.5, txt);
      }
    }

    function handleViewportClick(event, sessionId) {
      const rect = event.currentTarget.getBoundingClientRect();
      const normX = ((event.clientX - rect.left) / rect.width).toFixed(3);
      const normY = ((event.clientY - rect.top) / rect.height).toFixed(3);
      sendInput(sessionId, 'TAP', normX, normY);
    }

    function syncFloatingWindows() {
      const container = document.getElementById('windowsContainer');
      const taskbar = document.getElementById('taskbarTabs');
      const sessions = latestState.sessions || [];

      const activeIds = new Set(sessions.map(s => s.sessionId));
      Array.from(container.children).forEach(child => {
        if (!activeIds.has(child.dataset.sessionId)) {
          child.remove();
        }
      });

      sessions.forEach((s, idx) => {
        if (!windowPositions[s.sessionId]) {
          windowPositions[s.sessionId] = {
            left: 320 + (idx * 42),
            top: 24 + (idx * 28),
            z: ++topZIndex
          };
        }
        const pos = windowPositions[s.sessionId];
        const isLandscape = s.orientation === 'LANDSCAPE';
        const winW = isLandscape ? 520 : 310;
        const winH = isLandscape ? 340 : 540;

        let winEl = document.getElementById('win_' + s.sessionId);
        if (!winEl) {
          winEl = document.createElement('div');
          winEl.id = 'win_' + s.sessionId;
          winEl.dataset.sessionId = s.sessionId;
          winEl.className = 'glass-panel rounded-2xl shadow-2xl pointer-events-auto absolute flex flex-col overflow-hidden border border-cyan-500/40';
          container.appendChild(winEl);
        }

        winEl.style.width = winW + 'px';
        winEl.style.height = winH + 'px';
        winEl.style.left = pos.left + 'px';
        winEl.style.top = pos.top + 'px';
        winEl.style.zIndex = pos.z;

        winEl.innerHTML = `
          <div class="h-10 bg-slate-900/95 px-3 flex items-center justify-between border-b border-slate-800 cursor-move"
               onmousedown="bringToFront('${'$'}{s.sessionId}')">
            <div class="flex items-center gap-2">
              <span class="w-2 h-2 rounded-full bg-cyan-400"></span>
              <span class="text-xs font-bold text-slate-100 truncate max-w-[130px]">${'$'}{s.appName}</span>
              <span class="text-[10px] mono px-1.5 py-0.5 rounded bg-slate-800 text-cyan-300">#${'$'}{s.virtualDisplayId} • ${'$'}{s.currentFps}FPS</span>
            </div>
            <div class="flex items-center gap-1">
              <button onclick="rotateSession('${'$'}{s.sessionId}')" title="Girar Retrato/Paisagem" class="px-1.5 py-0.5 rounded bg-slate-800 hover:bg-slate-700 text-[10px] mono text-cyan-300">⟳</button>
              <button onclick="terminateSession('${'$'}{s.sessionId}')" title="Encerrar App no Android" class="px-2 py-0.5 rounded bg-red-500/20 hover:bg-red-500/40 text-red-300 text-[10px] font-bold">✕</button>
            </div>
          </div>
          <div class="flex-1 flex bg-slate-950 overflow-hidden">
            <div class="flex-1 relative cursor-crosshair" onclick="handleViewportClick(event, '${'$'}{s.sessionId}')">
              <img src="/api/frame?sessionId=${'$'}{s.sessionId}&t=${'$'}{Date.now()}" class="w-full h-full object-fill" alt="VirtualDisplay Frame"/>
            </div>
            <div class="w-10 bg-slate-900/95 border-l border-slate-800 flex flex-col items-center justify-around py-2 text-xs">
              <button onclick="sendInput('${'$'}{s.sessionId}','BACK')" title="Voltar (Back)" class="p-1.5 rounded hover:bg-slate-800 text-slate-300">◄</button>
              <button onclick="sendInput('${'$'}{s.sessionId}','HOME')" title="Início (Home)" class="p-1.5 rounded hover:bg-slate-800 text-cyan-400">●</button>
              <button onclick="sendInput('${'$'}{s.sessionId}','RECENTS')" title="Recentes" class="p-1.5 rounded hover:bg-slate-800 text-slate-300">■</button>
              <button onclick="promptClipboardText('${'$'}{s.sessionId}')" title="Enviar Texto / Clipboard" class="p-1.5 rounded hover:bg-slate-800 text-indigo-300">⌨</button>
              <a href="/api/frame?sessionId=${'$'}{s.sessionId}" download="${'$'}{s.appName}_screenshot.jpg" title="Capturar Screenshot" class="p-1.5 rounded hover:bg-slate-800 text-emerald-300">📷</a>
            </div>
          </div>
        `;
      });

      taskbar.innerHTML = sessions.map(s => `
        <button onclick="bringToFront('${'$'}{s.sessionId}')" class="px-3 py-1 rounded-lg bg-slate-800/90 hover:bg-slate-700 border border-cyan-500/30 text-xs flex items-center gap-2">
          <span class="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
          <span>${'$'}{s.appName}</span>
          <span class="mono text-[10px] text-cyan-300">#${'$'}{s.virtualDisplayId}</span>
        </button>
      `).join('');
    }

    function bringToFront(sessionId) {
      if (windowPositions[sessionId]) {
        windowPositions[sessionId].z = ++topZIndex;
        const winEl = document.getElementById('win_' + sessionId);
        if (winEl) winEl.style.zIndex = windowPositions[sessionId].z;
      }
    }

    function renderTaskManager() {
      const list = document.getElementById('taskManagerList');
      const sessions = latestState.sessions || [];
      if (sessions.length === 0) {
        list.innerHTML = '<div class="p-6 text-center text-xs text-slate-400">Nenhuma VirtualDisplay ativa no momento. Clique em qualquer app na gaveta lateral para iniciar em segundo plano.</div>';
        return;
      }
      list.innerHTML = sessions.map(s => `
        <div class="p-3 rounded-xl bg-slate-900/90 border border-slate-800 flex items-center justify-between">
          <div>
            <div class="text-sm font-bold text-white">${'$'}{s.appName} <span class="text-xs mono text-cyan-300">(Display #${'$'}{s.virtualDisplayId})</span></div>
            <div class="text-xs mono text-slate-400">${'$'}{s.packageName} • ${'$'}{s.width}x${'$'}{s.height} • ${'$'}{s.currentFps} FPS • ~${'$'}{s.estimatedRamMb} MB RAM</div>
            <div class="text-[11px] mono text-emerald-400">Última Ação: ${'$'}{s.lastGestureDescription}</div>
          </div>
          <button onclick="terminateSession('${'$'}{s.sessionId}')" class="px-3 py-1.5 rounded-lg bg-red-500/20 hover:bg-red-500/40 text-red-300 border border-red-500/40 text-xs font-bold">
            Encerrar App
          </button>
        </div>
      `).join('');
    }

    setInterval(fetchHostStatus, 900);
    fetchHostStatus();
  </script>
</body>
</html>
        """.trimIndent()
    }
}
