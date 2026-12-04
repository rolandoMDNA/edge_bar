# Política de Privacidad — EdgeBar Pro

**Última actualización:** Diciembre 2026  
**Aplicación:** EdgeBar Pro (`com.jok3r.edgebar`)  
**Desarrollador:** Rolando MDNA (Jok3r Studio)

---

## 1. Resumen General: Ejecución 100% Local y Sin Recopilación de Datos
**EdgeBar Pro** ha sido diseñada bajo el principio de privacidad absoluta desde el diseño (*Privacy by Design*). La aplicación **no solicita el permiso de acceso a Internet (`android.permission.INTERNET`)**, no se conecta a ningún servidor externo, no incluye SDKs de publicidad ni herramientas de rastreo o analítica de terceros.

Todos los ajustes, preferencias de diseño y listas de aplicaciones favoritas se almacenan exclusivamente en la memoria interna local del dispositivo del usuario.

---

## 2. Uso de Permisos en Android

Para ofrecer sus funciones principales de barra lateral de acceso rápido (*Edge Sidebar*) e *Isla Dinámica* (*Dynamic Island*), **EdgeBar Pro** utiliza únicamente permisos estrictamente necesarios procesados 100% en local:

### a) Permiso de Superposición sobre otras aplicaciones (`SYSTEM_ALERT_WINDOW`)
* **Finalidad:** Dibujar el tirador lateral interactivo, el menú de aplicaciones favoritas y la cápsula de la Isla Dinámica sobre la pantalla mientras el usuario utiliza su dispositivo.
* **Tratamiento de datos:** No recopila ni almacena ningún dato.

### b) Visibilidad Estándar de Aplicaciones Lanzables (`<queries>` `CATEGORY_LAUNCHER`)
* **Finalidad:** Permitir al usuario visualizar la lista de aplicaciones con icono de inicio instaladas en su teléfono para que pueda elegir cuáles desea fijar en sus categorías de acceso rápido (*Favoritos*, *Social*, *Herramientas* y *Juegos*). EdgeBar Pro **no utiliza** el permiso amplio `QUERY_ALL_PACKAGES`.
* **Tratamiento de datos:** La lista de aplicaciones se consulta en tiempo de ejecución dentro del dispositivo y jamás se transmite ni comparte con terceros.

### c) Acceso a Notificaciones (`BIND_NOTIFICATION_LISTENER_SERVICE`) — *Opcional (Solo en Edición Completa)*
* **Finalidad:** Mostrar avisos visuales breves en la Isla Dinámica cuando entra una notificación o llamada, así como detectar sesiones activas de reproducción de música (`MediaSession`) para mostrar carátulas, títulos y controles multimedia (*Reproducir / Pausar / Siguiente / Anterior*). La Edición Universal prescinde por completo de este permiso utilizando `AudioManager`.
* **Tratamiento de datos:** El texto de las notificaciones se muestra temporalmente en memoria volátil durante unos segundos y se descarta de inmediato. Nunca se guarda en disco ni sale del dispositivo.

### d) Servicio en Primer Plano de Uso Especial (`FOREGROUND_SERVICE_SPECIAL_USE`)
* **Finalidad:** Mantener activa la barra lateral flotante y la Isla Dinámica de manera continua mientras el servicio está encendido por el usuario.

---

## 3. Compartición de Datos con Terceros
**EdgeBar Pro** no vende, alquila, transfiere ni comparte ningún dato del usuario con terceros bajo ninguna circunstancia.

---

## 4. Contacto
Si tienes cualquier duda sobre esta Política de Privacidad, puedes contactar con el desarrollador a través del repositorio oficial en GitHub:
* https://github.com/rolandoMDNA/EdgeBar
