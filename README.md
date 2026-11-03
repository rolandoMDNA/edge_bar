# ⚡ EdgeBar Pro — Smart Sidebar & Dynamic Island for Android

<p align="center">
  <img src="docs/feature_graphic.png" alt="EdgeBar Pro Banner" width="820" />
</p>

**EdgeBar Pro** es una aplicación nativa para Android desarrollada en **Kotlin** y **Jetpack Compose (Material 3)** que combina una **Barra Lateral Inteligente de una sola mano (Smart Thumb Dock)** con una **Isla Dinámica interactiva (Dynamic Island)** de alto rendimiento y ejecución 100% local.

---

## 🚀 Descarga Directa (APK v1.0)

Puedes descargar e instalar directamente el APK firmado de la versión **1.0** para cualquier dispositivo Android (Android 7.0+ / API 24+) desde la sección oficial de **[Releases v1.0](../../releases/tag/v1.0)**.

---

## ✨ Características Principales

### 1. 📱 Barra Lateral con "Dock Inteligente de Pulgar"
* **Apertura garantizada en ⭐ Favoritos**: Siempre que despliegas la barra lateral se abre en tu lista principal de Favoritos.
* **Columna compacta de 1 icono + Carrusel Vertical Infinito**: Desliza tus aplicaciones hacia arriba o hacia abajo en bucle continuo sin límites.
* **Mini-barra adyacente en zona del pulgar**: Cambia entre **⭐ Favoritos**, **💬 Social**, **🛠️ Herramientas** y **🎮 Juegos** con un solo toque del pulgar en la parte inferior de la pantalla, o despliega las etiquetas completas pulsando el botón inferior de cuadrícula.
* **Editor Inteligente con Buscador y Memoria de Posición**: Añade, quita y reordena aplicaciones con buscador en tiempo real, filtros alfabéticos (`A-Z`) y conservación exacta de la posición de scroll.
* **Personalización Total**: Adapta los colores automáticamente al tema **Material You** del usuario o elige un color personalizado, y ajusta el ancho, alto, posición vertical y opacidad del tirador lateral.

### 2. 🏝️ Isla Dinámica Interactiva (Dynamic Island)
* **Reproductor Multimedia con Ecualizador Animado**: Muestra carátula del álbum, ondas de audio en tiempo real y controles completos (*Anterior*, *Play/Pausa*, *Siguiente*) al expandir.
* **Avisos del Sistema y Conectividad**:
  * 🔋 Animación al conectar el cargador con porcentaje de batería.
  * 🎧 Detección automática al conectar auriculares Bluetooth o por cable.
  * 🔔 Indicador visual al cambiar entre modo **Sonido**, **Vibración** y **Silencio**.
  * ⏱️ Temporizador rápido integrado (`1m`, `5m`, `10m`) con cuenta atrás en vivo.
  * 📞 Avisos de llamadas activas y notificaciones entrantes.
* **Modo Pantalla Completa Inteligente**: La Isla Dinámica se oculta automáticamente al girar la pantalla en modo horizontal (juegos o vídeos a pantalla completa) y reaparece al volver a vertical.

---

## 🛠️ Compilación desde el Código Fuente

### Requisitos
* **JDK 17**
* **Android SDK** (API 35 / 37)

### Comandos
```bash
# Compilar APK Debug
./gradlew assembleDebug

# Compilar APK y Android App Bundle (AAB) de Lanzamiento (Release)
./gradlew assembleRelease bundleRelease
```

---

## 📄 Política de Privacidad
Consulta nuestra [Política de Privacidad (PRIVACY_POLICY.md)](./PRIVACY_POLICY.md).
