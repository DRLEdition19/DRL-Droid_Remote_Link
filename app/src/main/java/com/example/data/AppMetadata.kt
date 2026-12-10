package com.example.data

data class ChangelogRelease(
    val version: String,
    val buildNumber: Int,
    val releaseDate: String,
    val tag: String,
    val summary: String,
    val features: List<String>
)

object AppMetadata {
    const val OFFICIAL_NAME = "DRL — Droid Remote Link"
    const val ACRONYM = "DRL"
    const val SLOGAN = "Seus apps Android em qualquer tela, em tempo real, sem limites."
    const val VERSION_NAME = "v1.0.0-stable"
    const val BUILD_CODE = 100
    const val RELEASE_DATE = "10 de Dezembro de 2026"
    const val TARGET_SDK = "Android 16 (API 36) / Min SDK 24"
    const val TECH_STACK = "Kotlin 2.x • Jetpack Compose M3 • VirtualDisplay • MediaCodec H.264 • WebRTC • Firebase Cloud Firestore & AI Logic"

    // Card Oficial do Desenvolvedor Criador & Links Oficiais do Projeto
    const val DEVELOPER_NAME = "Darley Santos Oliveira"
    const val DEVELOPER_GITHUB_HANDLE = "@DRLEdition19"
    const val DEVELOPER_ROLE = "Arquiteto Principal de Sistemas Android & Engenheiro Full-Stack WebRTC"
    const val DEVELOPER_SPECIALTY = "Virtualização Nativa (VirtualDisplay), Streaming de Baixa Latência & Cloud Systems"
    const val DEVELOPER_EMAIL = "drledition20@gmail.com"
    const val DEVELOPER_GITHUB = "https://github.com/DRLEdition19/DRL-Droid_Remote_Link"
    const val OFFICIAL_WEB_PORTAL_URL = "https://drledition19.github.io/DRL-Droid_Remote_Link/"
    const val DEVELOPER_PORTFOLIO = OFFICIAL_WEB_PORTAL_URL

    val ARCHITECTURE_OVERVIEW = """
        O DRL (Droid Remote Link) é uma plataforma completa de virtualização de aplicativos Android em segundo plano e acesso remoto multi-janela via navegador.
        
        • Portal Web Oficial (GitHub Pages): Acessível globalmente em https://drledition19.github.io/DRL-Droid_Remote_Link/ e código-fonte oficial em https://github.com/DRLEdition19/DRL-Droid_Remote_Link.
        • Isolamento Total (Zero Interferência Física): Utiliza DisplayManager.createVirtualDisplay() com flags de superfície privada combinadas com ActivityOptions.makeBasic().setLaunchDisplayId(virtualDisplayId). Cada aplicativo remoto roda em seu próprio display virtual invisível sem jamais tocar na tela física principal (Display.DEFAULT_DISPLAY).
        • Injeção Direcionada por Display: O DrlAccessibilityService despacha toques, swipes, pinças e eventos de teclado diretamente no displayId alvo via GestureDescription.Builder().setDisplayId(virtualDisplayId).
        • Execução Persistente com Tela Apagada: O DrlVirtualHostService opera como ForegroundService de alta prioridade mantendo PARTIAL_WAKE_LOCK na CPU e WifiLock no modo WIFI_MODE_FULL_LOW_LATENCY, permitindo que o smartphone funcione como servidor mesmo com a tela totalmente bloqueada ou apagada.
        • Cliente Web Desktop OS Embarcado & Cloud: O host serve instantaneamente a interface Web Desktop Multi-Janela via HTTP/WebRTC local (porta 8989) e sincroniza sinalização SDP/ICE e telemetria com o Portal Oficial via Cloud Firestore com isolamento criptográfico por UID.
    """.trimIndent()

    val CHANGELOG_HISTORY = listOf(
        ChangelogRelease(
            version = "v1.0.0-stable",
            buildNumber = 100,
            releaseDate = "10/12/2026",
            tag = "LANÇAMENTO OFICIAL",
            summary = "Build Inicial de Produção da Plataforma DRL — Droid Remote Link criada por Darley Santos Oliveira (@DRLEdition19).",
            features = listOf(
                "Integração direta com o Portal Web Oficial no GitHub Pages (https://drledition19.github.io/DRL-Droid_Remote_Link/) e repositório oficial (https://github.com/DRLEdition19/DRL-Droid_Remote_Link).",
                "Motor de Virtualização Multi-Display (DrlVirtualDisplayEngine) com criação dinâmica de superfícies isoladas via DisplayManager.createVirtualDisplay() e auto-launch em segundo plano via ActivityOptions.setLaunchDisplayId().",
                "Pipeline de Codificação Hardware (MediaCodec H.264/VP8 + ImageReader Frame Pipeline) acoplado à Surface de cada VirtualDisplay com controle adaptativo de bitrate (1 a 12 Mbps) e taxa de quadros (30/60 FPS).",
                "Serviço de Acessibilidade Proprietário (DrlAccessibilityService) com injeção de gestos multi-touch direcionados por displayId (setDisplayId), digitação direta de clipboard/teclado e ações globais (Voltar, Home, Recentes).",
                "Execução Persistente com Tela Apagada (DrlVirtualHostService) equipada com PowerManager.PARTIAL_WAKE_LOCK, WifiManager.WifiLock de baixa latência e BootReceiver para inicialização automática.",
                "Servidor Web Desktop OS Multi-Janela Embarcado (DrlEmbeddedWebServer) com suporte Private Network CORS acessível diretamente pelo Link Direto no navegador sem instalar nada no computador.",
                "Gerenciador de Tarefas Virtual Nativo e Remoto com encerramento imediato de processos (killBackgroundProcesses), destruição de VirtualDisplay e liberação de codecs.",
                "Autenticação Unificada Firebase com Google Sign-In via Jetpack Credential Manager e regras Zero-Trust no Cloud Firestore.",
                "Consultor Diagnóstico IA com Modo de Raciocínio Profundo (ThinkingLevel.HIGH) para otimização de túneis WebRTC, STUN/TURN e telemetria."
            )
        ),
        ChangelogRelease(
            version = "v0.9.5-rc2",
            buildNumber = 95,
            releaseDate = "02/12/2026",
            tag = "RELEASE CANDIDATE",
            summary = "Estabilização do pipeline de áudio interno e reconexão ICE Restart automática.",
            features = listOf(
                "Integração de AudioPlaybackCaptureConfiguration (Android 10+) com opção de silenciar o alto-falante físico do celular durante sessões remotas.",
                "Mecanismo de ICE Restart automático e heartbeat no Cloud Firestore para transições transparentes entre Wi-Fi e 4G/5G.",
                "Design System Cyber-Minimalist Dark Glassmorphism com ícone adaptativo vetorial DRL."
            )
        )
    )
}
