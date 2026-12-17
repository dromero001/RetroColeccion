package es.retrocoleccion

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import es.retrocoleccion.data.AvisoPrecio
import es.retrocoleccion.data.euros
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Cada noche (hacia las 4:00, cuando Android lo permita y haya internet) consulta en la fuente de precios los
 * precios de la colección y de la lista de deseos, guarda el historial y avisa si salta alguna alerta.
 */
class PreciosNocturnos(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as RetroApp
        return try {
            val r = app.repo.valorarColeccion { _, _ -> }
            app.preferencias.ultimaNocturna = System.currentTimeMillis()
            app.preferencias.resultadoNocturna =
                "Colección: ${euros(r.valoracion.totalCent)} (${r.valoracion.juegosConPrecio} juegos con precio)" +
                    if (r.avisos.isNotEmpty()) " · ${r.avisos.size} avisos" else ""
            Notificaciones.mostrar(applicationContext, r.avisos)
            Result.success()
        } catch (e: Exception) {
            app.preferencias.resultadoNocturna = "Falló la última consulta: ${e.message ?: e.javaClass.simpleName}"
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val NOMBRE = "precios-nocturnos"

        /** Programa la consulta diaria. Con `reprogramar` se sustituye la que hubiera. */
        fun programar(ctx: Context, reprogramar: Boolean = false) {
            val ahora = LocalDateTime.now()
            var siguiente = ahora.toLocalDate().atTime(4, 0)
            if (!siguiente.isAfter(ahora)) siguiente = siguiente.plusDays(1)
            val espera = Duration.between(ahora, siguiente).toMinutes()

            val trabajo = PeriodicWorkRequestBuilder<PreciosNocturnos>(24, TimeUnit.HOURS, 3, TimeUnit.HOURS)
                .setInitialDelay(espera, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                NOMBRE,
                if (reprogramar) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                trabajo,
            )
        }

        fun cancelar(ctx: Context) = WorkManager.getInstance(ctx).cancelUniqueWork(NOMBRE)
    }
}

object Notificaciones {
    private const val CANAL = "avisos-precio"

    private fun crearCanal(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(CANAL, "Avisos de precio", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Cuando un juego llega a tu precio de aviso o un deseo baja de tu máximo"
            }
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    fun permitidas(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun mostrar(ctx: Context, avisos: List<AvisoPrecio>) {
        if (avisos.isEmpty() || !permitidas(ctx)) return
        crearCanal(ctx)
        val abrir = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val nm = NotificationManagerCompat.from(ctx)
        avisos.forEachIndexed { i, a ->
            val n = NotificationCompat.Builder(ctx, CANAL)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(a.titulo)
                .setContentText(a.texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(a.texto))
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build()
            try {
                nm.notify(((a.idJuego ?: 0) * 10 + (a.idDeseo ?: 0) * 10 + 1 + i).toInt(), n)
            } catch (_: SecurityException) {
            }
        }
    }
}
