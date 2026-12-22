package com.feath3red.matcha.hooks
import android.app.Application
import android.content.Context
import com.feath3red.matcha.*

object Matcha {
    @Volatile var config: Config = Snapshot()
        private set
    fun prefs(ctx: Context) = ctx.getSharedPreferences("matcha_integrated_v1",Context.MODE_PRIVATE)
    fun sync(ctx: Context) { config = Snapshot(prefs(ctx).all) }
    @JvmStatic fun boot(app: Application, context: Context) {
        try {
            sync(context)
            ReleaseBanner.install(app)
            if (android.os.Build.VERSION.SDK_INT < 28 || Application.getProcessName()==context.packageName)
                Badges.refresh(context)
        } catch (_: Exception) {}
    }
}
