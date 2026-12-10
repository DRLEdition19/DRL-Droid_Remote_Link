package com.example.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BootReceiver oficial do DRL para iniciar o servidor de virtualização automaticamente
 * ao ligar o smartphone quando a opção "Iniciar ao Ligar o Celular" estiver ativa.
 */
class DrlBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = context.getSharedPreferences("drl_host_prefs", Context.MODE_PRIVATE)
            val autoStart = prefs.getBoolean("auto_start_on_boot", true)
            if (autoStart) {
                Log.i("DrlBootReceiver", "Iniciando DrlVirtualHostService após boot do sistema.")
                DrlVirtualHostService.startHostService(context)
            }
        }
    }
}
