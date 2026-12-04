package com.dixieit.minimallauncher.media

import android.service.notification.NotificationListenerService

/**
 * Servizio vuoto: serve solo perché Android permette di leggere le sessioni
 * multimediali attive (per il widget musica) alle app con accesso alle notifiche.
 * Le notifiche non vengono lette né salvate.
 */
class MediaNotificationListener : NotificationListenerService()
