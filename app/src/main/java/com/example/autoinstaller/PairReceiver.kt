package com.example.autoinstaller

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PairReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val txt = RemoteInput.getResultsFromIntent(i)?.getCharSequence(Notif.KEY)?.toString()?.trim() ?: return
        val pending = goAsync()
        Thread {
            try {
                val parts = txt.split(Regex("\\s+"))
                val code = parts.last()
                // "port code" dile port nibe, nahole mDNS diye pairing port khuje nibe
                val port = if (parts.size > 1) parts[0].toIntOrNull()
                           else Mdns.find(ctx, "_adb-tls-pairing._tcp.", 4000)
                if (port == null) Notif.ask(ctx, "Pairing port paoa jayni. 'port code' likhun")
                else if (Adb.get(ctx).pair("127.0.0.1", port, code)) Notif.done(ctx, "Pair hoyeche ✓")
                else Notif.ask(ctx, "Pair hoyni. Abar code likhun")
            } catch (e: Exception) {
                Notif.ask(ctx, "Error: ${e.message}")
            } finally { pending.finish() }
        }.start()
    }
}
