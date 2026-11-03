package com.jok3r.edgebar

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jok3r.edgebar.service.EdgeAccessibilityService
import com.jok3r.edgebar.service.EdgeNotificationService
import com.jok3r.edgebar.service.EdgeOverlayService
import com.jok3r.edgebar.ui.theme.EdgeBarTheme

class MainActivity : ComponentActivity() {

    private val hasOverlayPermissionState = mutableStateOf(false)
    private val hasNotificationListenerState = mutableStateOf(false)
    private val hasAccessibilityState = mutableStateOf(false)
    private val serviceRunningState = mutableStateOf(false)

    private lateinit var repository: AppRepository

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshPermissionsAndState()
        if (hasOverlayPermissionState.value && !serviceRunningState.value) {
            startEdgeBarService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Blindaje Anti-Tapjacking: rechaza cualquier toque si otra aplicación maliciosa se superpone a esta pantalla
        window.decorView.filterTouchesWhenObscured = true
        repository = AppRepository(this)
        refreshPermissionsAndState()

        setContent {
            EdgeBarTheme {
                val hasOverlayPermission by hasOverlayPermissionState
                val hasNotificationListener by hasNotificationListenerState
                val hasAccessibility by hasAccessibilityState
                val serviceRunning by serviceRunningState

                var isRightEdge by remember { mutableStateOf(repository.getIsRightEdge()) }
                var yPosition by remember { mutableStateOf(repository.getYPosition().toFloat()) }
                var handleWidth by remember { mutableStateOf(repository.getHandleWidth()) }
                var handleHeight by remember { mutableStateOf(repository.getHandleHeight()) }
                var menuWidth by remember { mutableStateOf(repository.getMenuWidth()) }
                var handleOpacity by remember { mutableStateOf(repository.getHandleOpacity()) }
                var useThemeColor by remember { mutableStateOf(repository.getUseThemeColor()) }
                var customBarColor by remember { mutableStateOf(repository.getCustomBarColor()) }

                var isDynamicIslandEnabled by remember { mutableStateOf(repository.getIsDynamicIslandEnabled()) }
                var islandX by remember { mutableStateOf(repository.getIslandX()) }
                var islandY by remember { mutableStateOf(repository.getIslandY()) }
                var islandWidth by remember { mutableStateOf(repository.getIslandWidth()) }
                var islandHeight by remember { mutableStateOf(repository.getIslandHeight()) }

                // Feature Toggles
                var featureMedia by remember { mutableStateOf(repository.getFeatureMedia()) }
                var featureCalls by remember { mutableStateOf(repository.getFeatureCalls()) }
                var featureNotifications by remember { mutableStateOf(repository.getFeatureNotifications()) }
                var featureBattery by remember { mutableStateOf(repository.getFeatureBattery()) }
                var featureRinger by remember { mutableStateOf(repository.getFeatureRinger()) }
                var featureTimer by remember { mutableStateOf(repository.getFeatureTimer()) }
                var featureHeadset by remember { mutableStateOf(repository.getFeatureHeadset()) }
                var featureFollowCutout by remember { mutableStateOf(repository.getFeatureFollowCutout()) }

                val scrollState = rememberScrollState()

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Cabecera
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Barra Lateral + Isla Dinámica Premium",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                color = if (serviceRunning) Color(0xFF1B5E20) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = if (serviceRunning) "● ACTIVO" else "○ DETENIDO",
                                    color = if (serviceRunning) Color(0xFFA5D6A7) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // TARJETA PRINCIPAL DE CONTROL: PERMISO + BOTÓN INICIAR / DETENER SERVICIO
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!hasOverlayPermission) {
                                    Text(
                                        text = "Paso 1: Concede el permiso de superposición para poder dibujar la barra y la Isla Dinámica en pantalla.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Button(
                                        onClick = { requestOverlayPermission() },
                                        modifier = Modifier.fillMaxWidth().height(54.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        )
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.grant_permission), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF4CAF50),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Permiso de Superposición activo y verificado",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            if (serviceRunning) {
                                                stopEdgeBarService()
                                            } else {
                                                repository.saveIsRightEdge(isRightEdge)
                                                repository.saveYPosition(yPosition.toInt())
                                                startEdgeBarService()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(56.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (serviceRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (serviceRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (serviceRunning) stringResource(R.string.stop_service) else stringResource(R.string.start_service),
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // 3. PERMISOS COMPLEMENTARIOS PARA COMPORTAMIENTO EXCELENTE
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Permisos de Integración (100% Local)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                // Notificaciones y Sesiones Multimedia
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (hasNotificationListener) "Música y Notificaciones ✅" else "Música y Notificaciones",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "Detecta canciones en reproducción, carátulas, llamadas y avisos.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                    ) {
                                        Text(if (hasNotificationListener) "Activo" else "Activar")
                                    }
                                }

                                HorizontalDivider()

                                // Accesibilidad para mostrar la Isla sobre el panel de notificaciones
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (hasAccessibility) "Isla Sobre Notificaciones ✅" else "Mostrar Sobre Cortina de Notificaciones",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "Evita que la Isla Dinámica desaparezca al bajar la barra de notificaciones o ajustes rápidos.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                                    ) {
                                        Text(if (hasAccessibility) "Activo" else "Activar")
                                    }
                                }
                            }
                        }

                        // 4. CONFIGURACIÓN DE LA BARRA LATERAL (EDGEBAR)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Ajustes de Barra Lateral (EdgeBar)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Lado del tirador en pantalla", style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FilterChip(
                                        selected = !isRightEdge,
                                        onClick = {
                                            isRightEdge = false
                                            repository.saveIsRightEdge(false)
                                            notifyServiceSettingsChanged()
                                        },
                                        label = { Text("Borde Izquierdo") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = isRightEdge,
                                        onClick = {
                                            isRightEdge = true
                                            repository.saveIsRightEdge(true)
                                            notifyServiceSettingsChanged()
                                        },
                                        label = { Text("Borde Derecho") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                // COLOR DE LA BARRA: TEMA DEL USUARIO O COLOR PERSONALIZADO
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Color Automático del Tema (Material You)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Adopta el color de tu fondo de pantalla o elige uno propio abajo",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = useThemeColor,
                                        onCheckedChange = {
                                            useThemeColor = it
                                            repository.saveUseThemeColor(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "O elige un color personalizado para la barra:",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                val colorPalette = listOf(
                                    0xFF4285F4L to "Azul",
                                    0xFF00C853L to "Verde",
                                    0xFFAA00FFL to "Violeta",
                                    0xFFFF5252L to "Coral",
                                    0xFFFFAB00L to "Ámbar",
                                    0xFF00E5FFL to "Cian",
                                    0xFFF50057L to "Rosa",
                                    0xFFFFFFFFL to "Blanco"
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    colorPalette.forEach { (colorHex, _) ->
                                        val isSelectedColor = !useThemeColor && customBarColor == colorHex
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(colorHex))
                                                .border(
                                                    width = if (isSelectedColor) 3.dp else 1.dp,
                                                    color = if (isSelectedColor) MaterialTheme.colorScheme.onSurface else Color.Gray.copy(alpha = 0.5f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    useThemeColor = false
                                                    customBarColor = colorHex
                                                    repository.saveUseThemeColor(false)
                                                    repository.saveCustomBarColor(colorHex)
                                                    notifyServiceSettingsChanged()
                                                }
                                        )
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                // DIMENSIONES CONFIGURABLES DE LA BARRA Y DEL MENÚ
                                Text(
                                    text = "Ancho de la pestaña en el borde: $handleWidth dp",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = handleWidth.toFloat(),
                                    onValueChange = {
                                        handleWidth = it.toInt()
                                        repository.saveHandleWidth(handleWidth)
                                        notifyServiceSettingsChanged()
                                    },
                                    valueRange = 6f..36f
                                )

                                Text(
                                    text = "Largo de la pestaña en el borde: $handleHeight dp",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = handleHeight.toFloat(),
                                    onValueChange = {
                                        handleHeight = it.toInt()
                                        repository.saveHandleHeight(handleHeight)
                                        notifyServiceSettingsChanged()
                                    },
                                    valueRange = 40f..200f
                                )

                                Text(
                                    text = "Ancho del menú desplegado (1 icono): $menuWidth dp",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = menuWidth.toFloat(),
                                    onValueChange = {
                                        menuWidth = it.toInt()
                                        repository.saveMenuWidth(menuWidth)
                                        notifyServiceSettingsChanged()
                                    },
                                    valueRange = 60f..110f
                                )

                                Text(
                                    text = "Opacidad de la pestaña: ${(handleOpacity * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = handleOpacity,
                                    onValueChange = {
                                        handleOpacity = it
                                        repository.saveHandleOpacity(handleOpacity)
                                        notifyServiceSettingsChanged()
                                    },
                                    valueRange = 0.2f..1.0f
                                )

                                Text(
                                    text = "Posición Vertical (también puedes arrastrar la pestaña): ${yPosition.toInt()} px",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = yPosition,
                                    onValueChange = {
                                        yPosition = it
                                        repository.saveYPosition(it.toInt())
                                        notifyServiceSettingsChanged()
                                    },
                                    valueRange = 80f..2000f
                                )
                            }
                        }

                        // 5. CONFIGURACIÓN Y LISTA DE FUNCIONES DE LA ISLA DINÁMICA
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Isla Dinámica (Estilo iOS)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Píldora interactiva sobre la cámara frontal",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isDynamicIslandEnabled,
                                        onCheckedChange = {
                                            isDynamicIslandEnabled = it
                                            repository.saveIsDynamicIslandEnabled(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )
                                }

                                if (isDynamicIslandEnabled) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                    // CALIBRACIÓN DE TAMAÑO Y POSICIÓN
                                    Text(
                                        text = "Dimensiones y Posición sobre la Cámara",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text("Ancho de la Isla: $islandWidth dp", style = MaterialTheme.typography.bodySmall)
                                    Slider(
                                        value = islandWidth.toFloat(),
                                        onValueChange = {
                                            islandWidth = it.toInt()
                                            repository.saveIslandWidth(islandWidth)
                                            notifyServiceSettingsChanged()
                                        },
                                        valueRange = 60f..260f
                                    )

                                    Text("Alto de la Isla: $islandHeight dp", style = MaterialTheme.typography.bodySmall)
                                    Slider(
                                        value = islandHeight.toFloat(),
                                        onValueChange = {
                                            islandHeight = it.toInt()
                                            repository.saveIslandHeight(islandHeight)
                                            notifyServiceSettingsChanged()
                                        },
                                        valueRange = 20f..80f
                                    )

                                    Text("Ajuste fino de posición (X: $islandX, Y: $islandY)", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = {
                                            islandX -= 1; repository.saveIslandX(islandX); notifyServiceSettingsChanged()
                                        }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Izquierda") }

                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            IconButton(onClick = {
                                                islandY -= 1; repository.saveIslandY(islandY); notifyServiceSettingsChanged()
                                            }) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Arriba") }
                                            IconButton(onClick = {
                                                islandY += 1; repository.saveIslandY(islandY); notifyServiceSettingsChanged()
                                            }) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Abajo") }
                                        }

                                        IconButton(onClick = {
                                            islandX += 1; repository.saveIslandX(islandX); notifyServiceSettingsChanged()
                                        }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Derecha") }
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                    // LISTA DE FUNCIONES ACTIVABLES A GUSTO DEL USUARIO
                                    Text(
                                        text = "Funciones de la Isla Dinámica",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Activa o desactiva cada función individualmente según tu preferencia:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.ScreenRotation,
                                        title = "Ocultar en Pantalla Completa / Horizontal",
                                        subtitle = "Al ver vídeos, jugar o girar el móvil en pantalla completa, la Isla Dinámica desaparece por completo para no tapar contenido.",
                                        checked = featureFollowCutout,
                                        onCheckedChange = {
                                            featureFollowCutout = it
                                            repository.saveFeatureFollowCutout(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.MusicNote,
                                        title = "Reproductor y Ecualizador Multimedia",
                                        subtitle = "Muestra carátula, ecualizador animado en vivo, controles al tocar y abre la app al mantener presionado.",
                                        checked = featureMedia,
                                        onCheckedChange = {
                                            featureMedia = it
                                            repository.saveFeatureMedia(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.Call,
                                        title = "Onda de Llamadas Entrantes",
                                        subtitle = "Muestra un indicador de teléfono y ecualizador verde animado cuando entra una llamada.",
                                        checked = featureCalls,
                                        onCheckedChange = {
                                            featureCalls = it
                                            repository.saveFeatureCalls(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.Notifications,
                                        title = "Notificaciones en Burbuja",
                                        subtitle = "Despliega avisos entrantes en la isla y permite ver la última notificación tocando el lado izquierdo.",
                                        checked = featureNotifications,
                                        onCheckedChange = {
                                            featureNotifications = it
                                            repository.saveFeatureNotifications(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.BatteryChargingFull,
                                        title = "Estado de Carga y Batería (Estilo iOS)",
                                        subtitle = "Animación al enchufar el cargador con porcentaje e indicador visual de carga.",
                                        checked = featureBattery,
                                        onCheckedChange = {
                                            featureBattery = it
                                            repository.saveFeatureBattery(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.Vibration,
                                        title = "Alerta de Modo Silencio / Vibración / Sonido",
                                        subtitle = "Muestra en la isla cuando cambias el perfil de sonido del teléfono.",
                                        checked = featureRinger,
                                        onCheckedChange = {
                                            featureRinger = it
                                            repository.saveFeatureRinger(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.Timer,
                                        title = "Temporizador en Vivo (Live Activity)",
                                        subtitle = "Cuenta regresiva en tiempo real en la píldora naranja con pausa y cancelación rápida.",
                                        checked = featureTimer,
                                        onCheckedChange = {
                                            featureTimer = it
                                            repository.saveFeatureTimer(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    IslandFeatureSwitchItem(
                                        icon = Icons.Default.Headphones,
                                        title = "Conexión de Auriculares y Bluetooth",
                                        subtitle = "Animación estilo AirPods al conectar auriculares inalámbricos o por cable.",
                                        checked = featureHeadset,
                                        onCheckedChange = {
                                            featureHeadset = it
                                            repository.saveFeatureHeadset(it)
                                            notifyServiceSettingsChanged()
                                        }
                                    )

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                    // BOTONES DE PRUEBA EN VIVO DE LA ISLA DINÁMICA
                                    Text(
                                        text = "Probar Animaciones de la Isla Ahora",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { previewIsland("BATTERY") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) { Text("Batería", fontSize = 12.sp) }

                                        FilledTonalButton(
                                            onClick = { previewIsland("RINGER") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) { Text("Sonido", fontSize = 12.sp) }

                                        FilledTonalButton(
                                            onClick = { previewIsland("HEADSET") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) { Text("Audio BT", fontSize = 12.sp) }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { previewIsland("NOTIFICATION") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) { Text("Notificación", fontSize = 12.sp) }

                                        FilledTonalButton(
                                            onClick = { previewIsland("TIMER") },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) { Text("Timer 1m", fontSize = 12.sp) }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionsAndState()
    }

    private fun refreshPermissionsAndState() {
        hasOverlayPermissionState.value = Settings.canDrawOverlays(this)
        hasNotificationListenerState.value = isNotificationListenerEnabled()
        hasAccessibilityState.value = isAccessibilityServiceEnabled()
        serviceRunningState.value = EdgeOverlayService.isRunning
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val cn = ComponentName(this, EdgeNotificationService::class.java)
        return flat.contains(cn.flattenToString())
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        if (EdgeAccessibilityService.isEnabled()) return true
        val expectedComponentName = ComponentName(this, EdgeAccessibilityService::class.java)
        val enabledServicesSetting = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServicesSetting.contains(expectedComponentName.flattenToString()) ||
                enabledServicesSetting.contains("${packageName}/${EdgeAccessibilityService::class.java.name}")
    }

    private fun startEdgeBarService() {
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return
        }
        val intent = Intent(this, EdgeOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        serviceRunningState.value = true
    }

    private fun stopEdgeBarService() {
        stopService(Intent(this, EdgeOverlayService::class.java))
        serviceRunningState.value = false
    }

    private fun notifyServiceSettingsChanged() {
        if (serviceRunningState.value) {
            val intent = Intent(this, EdgeOverlayService::class.java).apply {
                action = "UPDATE_SETTINGS"
            }
            startService(intent)
        }
    }

    private fun previewIsland(type: String) {
        if (!Settings.canDrawOverlays(this)) {
            requestOverlayPermission()
            return
        }
        val intent = Intent(this, EdgeOverlayService::class.java).apply {
            action = "PREVIEW_ISLAND_STATE"
            putExtra("state", type)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !serviceRunningState.value) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        serviceRunningState.value = true
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlayPermissionLauncher.launch(intent)
    }
}

@Composable
fun IslandFeatureSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
