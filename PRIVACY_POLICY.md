# Política de Privacidad — EdgeBar Pro

**Última actualización:** Noviembre 2026  
**Aplicación:** EdgeBar Pro (`com.jok3r.edgebar`)  
**Desarrollador:** Rolando MDNA (Jok3r Studio)

---

## 1. Resumen General: Ejecución 100% Local y Sin Recopilación de Datos
**EdgeBar Pro** ha sido diseñada bajo el principio de privacidad absoluta desde el diseño (*Privacy by Design*). La aplicación **no solicita el permiso de acceso a Internet (`android.permission.INTERNET`)**, no se conecta a ningún servidor externo, no incluye SDKs de publicidad ni herramientas de rastreo o analítica de terceros.

Todos los ajustes, preferencias de diseño y listas de aplicaciones favoritas se almacenan exclusivamente en la memoria interna local del dispositivo del usuario.

---

## 2. Uso de Permisos Especiales en Android

Para ofrecer sus funciones principales de barra lateral de acceso rápido (*Edge Sidebar*) e *Isla Dinámica* (*Dynamic Island*), **EdgeBar Pro** puede solicitar al usuario los siguientes permisos del sistema, todos procesados estrictamente en local:

### a) Permiso de Superposición sobre otras aplicaciones (`SYSTEM_ALERT_WINDOW`)
* **Finalidad:** Dibujar el tirador lateral interactivo, el menú de aplicaciones favoritas y la cápsula de la Isla Dinámica sobre la pantalla mientras el usuario utiliza su dispositivo.
* **Tratamiento de datos:** No recopila ni almacena ningún dato.

### b) Consulta de Aplicaciones Instaladas (`QUERY_ALL_PACKAGES`)
* **Finalidad:** Permitir al usuario visualizar la lista de aplicaciones instaladas en su teléfono para que pueda elegir cuáles desea fijar en sus categorías de acceso rápido (*Favoritos*, *Social*, *Herramientas* y *Juegos*) y lanzarlas con un toque.
* **Tratamiento de datos:** La lista de paquetes instalados se consulta en tiempo de ejecución dentro del dispositivo y jamás se transmite ni comparte con terceros.

### c) Acceso a Notificaciones (`BIND_NOTIFICATION_LISTENER_SERVICE`) — *Opcional*
* **Finalidad:** Mostrar avisos visuales breves en la Isla Dinámica cuando entra una notificación o llamada, así como detectar sesiones activas de reproducción de música (`MediaSession`) para mostrar el ecualizador animado y los controles multimedia (*Reproducir / Pausar / Siguiente / Anterior*).
* **Tratamiento de datos:** El texto de las notificaciones se muestra temporalmente en memoria volátil durante unos segundos y se descarta de inmediato. Nunca se guarda en disco ni sale del dispositivo.

### d) Servicio de Accesibilidad (`BIND_ACCESSIBILITY_SERVICE`) — *Opcional*
* **Finalidad:** Permitir que la capa visual de la Isla Dinámica (`TYPE_ACCESSIBILITY_OVERLAY`) permanezca visible de forma fluida incluso cuando el usuario despliega la cortina de notificaciones o el panel de ajustes rápidos, y facilitar la apertura rápida de la barra de notificaciones al deslizar hacia abajo sobre la Isla.
* **Tratamiento de datos:** El servicio está configurado explícitamente en el sistema operativo con `canRetrieveWindowContent="false"` y sin intercepción de eventos de texto ni teclado (`accessibilityEventTypes=""`). **EdgeBar Pro no lee el contenido de la pantalla, no registra pulsaciones ni recopila ningún dato personal o sensible a través de la API de Accesibilidad.**

### e) Servicio en Primer Plano de Uso Especial (`FOREGROUND_SERVICE_SPECIAL_USE`)
* **Finalidad:** Mantener activa la barra lateral flotante y la Isla Dinámica de manera continua mientras el servicio está encendido por el usuario.

---

## 3. Compartición de Datos con Terceros
**EdgeBar Pro** no vende, alquila, transfiere ni comparte ningún dato del usuario con terceros bajo ninguna circunstancia.

---

## 4. Seguridad
La aplicación opera en un entorno aislado sin acceso a red, valida las intenciones de lanzamiento de aplicaciones y protege la interfaz de configuración frente a superposiciones no autorizadas.

---

## 5. Contacto
Si tienes cualquier duda sobre esta Política de Privacidad, puedes contactar con el desarrollador a través del repositorio oficial en GitHub:
* https://github.com/rolandoMDNA/EdgeBar
