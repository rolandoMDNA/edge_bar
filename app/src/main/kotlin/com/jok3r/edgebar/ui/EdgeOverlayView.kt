package com.jok3r.edgebar.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jok3r.edgebar.AppCategory
import com.jok3r.edgebar.AppInfo
import com.jok3r.edgebar.AppRepository
import com.jok3r.edgebar.security.SafeAppLauncher
import kotlin.math.abs

enum class SidebarMode {
    NORMAL,
    EDIT
}

/**
 * Asocia cada categoría con un icono intuitivo y claro para el usuario.
 */
private fun AppCategory.icon(): ImageVector = when (this) {
    AppCategory.FAVORITES -> Icons.Default.Star
    AppCategory.COMMUNICATION -> Icons.Default.Forum
    AppCategory.TOOLS -> Icons.Default.Build
    AppCategory.GAMES -> Icons.Default.SportsEsports
}

@Composable
fun EdgeOverlayView(
    repository: AppRepository,
    isRightEdge: Boolean,
    yPosition: Int,
    handleWidth: Int = 14,
    handleHeight: Int = 80,
    menuWidth: Int = 76,
    handleOpacity: Float = 0.85f,
    useThemeColor: Boolean = true,
    customBarColor: Long = 0xFF4285F4L,
    onYPositionChange: (Int) -> Unit,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onStartQuickTimer: (Int) -> Unit = {}
) {
    val context = LocalContext.current

    var mode by remember { mutableStateOf(SidebarMode.NORMAL) }
    var showTimerPopup by remember { mutableStateOf(false) }
    // Controla si el menú desplegable radial/adyacente de categorías muestra etiquetas expandidas
    var showExpandedCategoryMenu by remember { mutableStateOf(false) }
    var currentCategory by remember { mutableStateOf(AppCategory.FAVORITES) }
    var allApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var selectedPackagesMap by remember { mutableStateOf<Map<AppCategory, List<String>>>(emptyMap()) }
    val currentY by rememberUpdatedState(yPosition)

    // Estado de scroll persistente para la lista de selección de aplicaciones:
    // se mantiene en el nivel raíz del Composable para NO reiniciarse jamás al elegir o quitar apps.
    val pickerLazyListState = rememberLazyListState()
    var selectedLetterFilter by remember { mutableStateOf<Char?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        allApps = repository.getInstalledApps()
        val map = mutableMapOf<AppCategory, List<String>>()
        AppCategory.values().forEach { category ->
            val saved = repository.getSelectedPackages(category)
            map[category] = if (saved.isEmpty() && allApps.isNotEmpty() && category == AppCategory.FAVORITES) {
                val defaults = allApps.take(6).map { it.packageName }
                repository.saveSelectedPackages(category, defaults)
                defaults
            } else {
                saved
            }
        }
        selectedPackagesMap = map
    }

    // Colores dinámicos del tema del usuario o color personalizado elegido
    val accentColor = if (useThemeColor) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(customBarColor)
    }

    val panelBackgroundColor = if (useThemeColor) {
        MaterialTheme.colorScheme.surfaceColorAtElevation(6.dp).copy(alpha = 0.96f)
    } else {
        Color(customBarColor).copy(alpha = 0.18f)
            .compositeOver(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
    }

    val targetPanelWidth = when {
        !isExpanded -> 0.dp
        mode == SidebarMode.NORMAL -> menuWidth.dp
        else -> 332.dp
    }

    val panelWidth by animateDpAsState(
        targetValue = targetPanelWidth,
        animationSpec = spring(stiffness = 700f),
        label = "panelWidth"
    )

    // Al abrir o cerrar el menú lateral, restablecer SIEMPRE de manera garantizada a Favoritos
    LaunchedEffect(isExpanded) {
        currentCategory = AppCategory.FAVORITES
        showExpandedCategoryMenu = false
        showTimerPopup = false
        if (!isExpanded) {
            mode = SidebarMode.NORMAL
            searchQuery = ""
        }
    }

    if (!isExpanded) {
        // PESTAÑA / TIRADOR LATERAL CONFIGURABLE EN ANCHO, ALTO Y COLOR
        val handleShape = RoundedCornerShape(
            topStart = if (isRightEdge) 12.dp else 0.dp,
            bottomStart = if (isRightEdge) 12.dp else 0.dp,
            topEnd = if (isRightEdge) 0.dp else 12.dp,
            bottomEnd = if (isRightEdge) 0.dp else 12.dp
        )
        Box(
            modifier = Modifier
                .width(handleWidth.coerceIn(6, 48).dp)
                .height(handleHeight.coerceIn(36, 240).dp)
                .systemGestureExclusion()
                .shadow(6.dp, handleShape)
                .clip(handleShape)
                .background(accentColor.copy(alpha = handleOpacity.coerceIn(0.15f, 1f)))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.3f),
                    shape = handleShape
                )
                .pointerInput(isRightEdge) {
                    var totalDragX = 0f
                    var totalDragY = 0f
                    var isDraggingVertically = false
                    detectDragGestures(
                        onDragStart = {
                            totalDragX = 0f
                            totalDragY = 0f
                            isDraggingVertically = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDragX += dragAmount.x
                            totalDragY += dragAmount.y

                            if (!isDraggingVertically && abs(totalDragX) > 24f && abs(totalDragX) > abs(totalDragY)) {
                                if (isRightEdge && totalDragX < -24f) {
                                    onExpandedChange(true)
                                } else if (!isRightEdge && totalDragX > 24f) {
                                    onExpandedChange(true)
                                }
                            } else if (abs(totalDragY) > 12f) {
                                isDraggingVertically = true
                                val nextY = (currentY + dragAmount.y.toInt()).coerceIn(60, 2200)
                                onYPositionChange(nextY)
                            }
                        }
                    )
                }
                .clickable { onExpandedChange(true) },
            contentAlignment = Alignment.Center
        ) {
            // Línea interior sutil de agarre
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((handleHeight * 0.4f).coerceAtLeast(16f).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.7f))
            )
        }
    } else {
        // FONDO EXTERIOR TRANSPARENTE PARA CERRAR AL TOCAR FUERA
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (mode == SidebarMode.EDIT) 0.48f else 0.20f))
                .clickable {
                    mode = SidebarMode.NORMAL
                    currentCategory = AppCategory.FAVORITES
                    showExpandedCategoryMenu = false
                    showTimerPopup = false
                    onExpandedChange(false)
                }
        ) {
            when (mode) {
                SidebarMode.NORMAL -> {
                    // DISEÑO DOCK INTELIGENTE DE PULGAR:
                    // 1. Columna principal del ancho de 1 icono con scroll vertical infinito.
                    // 2. Mini-barra adyacente de categorías en la zona inferior del pulgar + botón inferior desplegable.
                    Row(
                        modifier = Modifier
                            .align(if (isRightEdge) Alignment.CenterEnd else Alignment.CenterStart)
                            .padding(vertical = 20.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isRightEdge) {
                            // Mini-barra adyacente a la izquierda de la columna principal (al alcance del pulgar derecho)
                            AdjacentThumbCategoryDock(
                                currentCategory = currentCategory,
                                showLabels = showExpandedCategoryMenu,
                                showTimerPopup = showTimerPopup,
                                accentColor = accentColor,
                                backgroundColor = panelBackgroundColor,
                                onSelectCategory = { cat ->
                                    currentCategory = cat
                                    showExpandedCategoryMenu = false
                                },
                                onToggleTimer = {
                                    showTimerPopup = !showTimerPopup
                                },
                                onStartQuickTimer = { secs ->
                                    showTimerPopup = false
                                    onStartQuickTimer(secs)
                                    onExpandedChange(false)
                                },
                                onOpenEditMode = {
                                    showExpandedCategoryMenu = false
                                    showTimerPopup = false
                                    mode = SidebarMode.EDIT
                                }
                            )

                            MainAppColumnPanel(
                                panelWidth = panelWidth,
                                isRightEdge = true,
                                currentCategory = currentCategory,
                                showExpandedCategoryMenu = showExpandedCategoryMenu,
                                accentColor = accentColor,
                                panelBackgroundColor = panelBackgroundColor,
                                selectedPackagesMap = selectedPackagesMap,
                                allApps = allApps,
                                onToggleCategoryMenu = {
                                    showExpandedCategoryMenu = !showExpandedCategoryMenu
                                },
                                onOpenEditMode = { mode = SidebarMode.EDIT },
                                onLaunchApp = { pkg ->
                                    currentCategory = AppCategory.FAVORITES
                                    showExpandedCategoryMenu = false
                                    if (SafeAppLauncher.launchAppSafely(context, pkg)) {
                                        onExpandedChange(false)
                                    }
                                }
                            )
                        } else {
                            // Borde izquierdo: columna principal primero y mini-barra adyacente a su derecha
                            MainAppColumnPanel(
                                panelWidth = panelWidth,
                                isRightEdge = false,
                                currentCategory = currentCategory,
                                showExpandedCategoryMenu = showExpandedCategoryMenu,
                                accentColor = accentColor,
                                panelBackgroundColor = panelBackgroundColor,
                                selectedPackagesMap = selectedPackagesMap,
                                allApps = allApps,
                                onToggleCategoryMenu = {
                                    showExpandedCategoryMenu = !showExpandedCategoryMenu
                                },
                                onOpenEditMode = { mode = SidebarMode.EDIT },
                                onLaunchApp = { pkg ->
                                    currentCategory = AppCategory.FAVORITES
                                    showExpandedCategoryMenu = false
                                    if (SafeAppLauncher.launchAppSafely(context, pkg)) {
                                        onExpandedChange(false)
                                    }
                                }
                            )

                            AdjacentThumbCategoryDock(
                                currentCategory = currentCategory,
                                showLabels = showExpandedCategoryMenu,
                                showTimerPopup = showTimerPopup,
                                accentColor = accentColor,
                                backgroundColor = panelBackgroundColor,
                                onSelectCategory = { cat ->
                                    currentCategory = cat
                                    showExpandedCategoryMenu = false
                                },
                                onToggleTimer = {
                                    showTimerPopup = !showTimerPopup
                                },
                                onStartQuickTimer = { secs ->
                                    showTimerPopup = false
                                    onStartQuickTimer(secs)
                                    onExpandedChange(false)
                                },
                                onOpenEditMode = {
                                    showExpandedCategoryMenu = false
                                    showTimerPopup = false
                                    mode = SidebarMode.EDIT
                                }
                            )
                        }
                    }
                }

                SidebarMode.EDIT -> {
                    val panelShape = RoundedCornerShape(
                        topStart = if (isRightEdge) 26.dp else 0.dp,
                        bottomStart = if (isRightEdge) 26.dp else 0.dp,
                        topEnd = if (isRightEdge) 0.dp else 26.dp,
                        bottomEnd = if (isRightEdge) 0.dp else 26.dp
                    )

                    Surface(
                        modifier = Modifier
                            .width(panelWidth)
                            .fillMaxHeight()
                            .padding(vertical = 16.dp)
                            .align(if (isRightEdge) Alignment.CenterEnd else Alignment.CenterStart)
                            .border(1.dp, accentColor.copy(alpha = 0.35f), panelShape)
                            .clickable(enabled = false) {},
                        color = panelBackgroundColor,
                        shadowElevation = 18.dp,
                        shape = panelShape
                    ) {
                        val currentPackages = selectedPackagesMap[currentCategory] ?: emptyList()
                        val selectedApps = currentPackages.mapNotNull { pkg ->
                            allApps.firstOrNull { it.packageName == pkg }
                        }

                        val availableLetters = remember(allApps) {
                            allApps.mapNotNull { it.name.firstOrNull()?.uppercaseChar() }.distinct().sorted()
                        }

                        val filteredApps = remember(allApps, selectedLetterFilter, searchQuery) {
                            allApps.filter { app ->
                                val matchesLetter = selectedLetterFilter == null ||
                                        app.name.firstOrNull()?.uppercaseChar() == selectedLetterFilter
                                val matchesQuery = searchQuery.isBlank() ||
                                        app.name.contains(searchQuery.trim(), ignoreCase = true)
                                matchesLetter && matchesQuery
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Cabecera del editor
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Configurar Menú",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = {
                                        mode = SidebarMode.NORMAL
                                        currentCategory = AppCategory.FAVORITES
                                        searchQuery = ""
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Listo", fontSize = 13.sp)
                                }
                            }

                            // Selector visual de Categoría con Iconos
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppCategory.values().forEach { cat ->
                                    val selected = currentCategory == cat
                                    FilterChip(
                                        selected = selected,
                                        onClick = { currentCategory = cat },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = cat.icon(),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        label = { Text(cat.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                    )
                                }
                            }

                            // Sección 1: Apps seleccionadas en esta categoría (Reordenar con flechas o quitar)
                            Text(
                                text = "En ${currentCategory.title} (${selectedApps.size}) — Usa ↑↓ para ordenar:",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )

                            if (selectedApps.isEmpty()) {
                                Text(
                                    text = "Toca cualquier app de la lista inferior para añadirla.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 165.dp)
                                        .padding(horizontal = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    itemsIndexed(selectedApps, key = { _, a -> "sel_${a.packageName}" }) { index, app ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${index + 1}.",
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentColor,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.width(22.dp)
                                                )
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = app.name,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = app.name,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                IconButton(
                                                    onClick = {
                                                        if (index > 0) {
                                                            val mutable = currentPackages.toMutableList()
                                                            val item = mutable.removeAt(index)
                                                            mutable.add(index - 1, item)
                                                            repository.saveSelectedPackages(currentCategory, mutable)
                                                            selectedPackagesMap = selectedPackagesMap.toMutableMap().apply {
                                                                put(currentCategory, mutable)
                                                            }
                                                        }
                                                    },
                                                    enabled = index > 0,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.KeyboardArrowUp,
                                                        contentDescription = "Subir",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        if (index < selectedApps.size - 1) {
                                                            val mutable = currentPackages.toMutableList()
                                                            val item = mutable.removeAt(index)
                                                            mutable.add(index + 1, item)
                                                            repository.saveSelectedPackages(currentCategory, mutable)
                                                            selectedPackagesMap = selectedPackagesMap.toMutableMap().apply {
                                                                put(currentCategory, mutable)
                                                            }
                                                        }
                                                    },
                                                    enabled = index < selectedApps.size - 1,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Bajar",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        val updated = currentPackages - app.packageName
                                                        repository.saveSelectedPackages(currentCategory, updated)
                                                        selectedPackagesMap = selectedPackagesMap.toMutableMap().apply {
                                                            put(currentCategory, updated)
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Quitar",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                            // Buscador rápido + Filtro alfabético
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Buscar aplicación...", fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Limpiar", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                                textStyle = MaterialTheme.typography.bodySmall
                            )

                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selectedLetterFilter == null) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable { selectedLetterFilter = null }
                                    ) {
                                        Text(
                                            text = "Todas",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedLetterFilter == null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                items(availableLetters) { letter ->
                                    val isSelected = selectedLetterFilter == letter
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable {
                                            selectedLetterFilter = if (isSelected) null else letter
                                        }
                                    ) {
                                        Text(
                                            text = letter.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Lista de todas las aplicaciones con scroll persistente (pickerLazyListState)
                            LazyColumn(
                                state = pickerLazyListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filteredApps, key = { "pick_${it.packageName}" }) { app ->
                                    val isSelected = currentPackages.contains(app.packageName)
                                    val orderIndex = currentPackages.indexOf(app.packageName)

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            accentColor.copy(alpha = 0.16f)
                                        } else {
                                            Color.Transparent
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                val updated = if (isSelected) {
                                                    currentPackages - app.packageName
                                                } else {
                                                    currentPackages + app.packageName
                                                }
                                                repository.saveSelectedPackages(currentCategory, updated)
                                                selectedPackagesMap = selectedPackagesMap.toMutableMap().apply {
                                                    put(currentCategory, updated)
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.name,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = app.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentColor
                                                ) {
                                                    Text(
                                                        text = "#${orderIndex + 1}",
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Columna principal de 1 icono de ancho con:
 * - Insignia superior compacta de la categoría actual
 * - Carrusel vertical infinito de aplicaciones
 * - Botón flotante inferior de categoría (al alcance del pulgar) que despliega/contrae las etiquetas del dock adyacente
 */
@Composable
private fun MainAppColumnPanel(
    panelWidth: androidx.compose.ui.unit.Dp,
    isRightEdge: Boolean,
    currentCategory: AppCategory,
    showExpandedCategoryMenu: Boolean,
    accentColor: Color,
    panelBackgroundColor: Color,
    selectedPackagesMap: Map<AppCategory, List<String>>,
    allApps: List<AppInfo>,
    onToggleCategoryMenu: () -> Unit,
    onOpenEditMode: () -> Unit,
    onLaunchApp: (String) -> Unit
) {
    val panelShape = RoundedCornerShape(
        topStart = if (isRightEdge) 26.dp else 0.dp,
        bottomStart = if (isRightEdge) 26.dp else 0.dp,
        topEnd = if (isRightEdge) 0.dp else 26.dp,
        bottomEnd = if (isRightEdge) 0.dp else 26.dp
    )

    Surface(
        modifier = Modifier
            .width(panelWidth)
            .heightIn(min = 290.dp, max = 560.dp)
            .border(1.dp, accentColor.copy(alpha = 0.4f), panelShape)
            .clickable(enabled = false) {},
        color = panelBackgroundColor,
        shadowElevation = 18.dp,
        shape = panelShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cabecera compacta: Icono + Nombre de la categoría actual
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.15f),
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .clickable { onToggleCategoryMenu() }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = currentCategory.icon(),
                        contentDescription = currentCategory.title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = currentCategory.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 9.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Carrusel vertical infinito de aplicaciones
            AnimatedContent(
                targetState = currentCategory,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "categoryApps",
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
            ) { category ->
                val pkgs = selectedPackagesMap[category] ?: emptyList()
                val apps = pkgs.mapNotNull { p -> allApps.firstOrNull { it.packageName == p } }

                if (apps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clickable { onOpenEditMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Añadir apps",
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Añadir\nApps",
                                textAlign = TextAlign.Center,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                } else {
                    val count = apps.size
                    val infiniteCount = if (count > 1) 100_000 else count
                    val initialIndex = if (count > 1) (50_000 / count) * count else 0
                    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(infiniteCount) { index ->
                            val appIndex = index % count
                            val app = apps[appIndex]
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onLaunchApp(app.packageName) },
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.name,
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // BOTÓN INFERIOR DE CATEGORÍAS EN ZONA DEL PULGAR:
            // Al tocarlo, expande o contrae el menú radial/adyacente con los nombres de las categorías
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (showExpandedCategoryMenu) accentColor else accentColor.copy(alpha = 0.2f),
                modifier = Modifier
                    .size(46.dp)
                    .clickable { onToggleCategoryMenu() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Menú de Categorías",
                        tint = if (showExpandedCategoryMenu) Color.White else accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Mini-barra adyacente de categorías situada en la zona inferior (al alcance natural del pulgar).
 * Permite cambiar entre ⭐ Favoritos, 💬 Social, 🛠️ Herramientas y 🎮 Juegos con un solo toque del pulgar,
 * y se despliega con etiquetas completas cuando el usuario pulsa el botón inferior de categorías.
 */
@Composable
private fun AdjacentThumbCategoryDock(
    currentCategory: AppCategory,
    showLabels: Boolean,
    showTimerPopup: Boolean,
    accentColor: Color,
    backgroundColor: Color,
    onSelectCategory: (AppCategory) -> Unit,
    onToggleTimer: () -> Unit,
    onStartQuickTimer: (Int) -> Unit,
    onOpenEditMode: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 6.dp)
    ) {
        // Popup rápido de temporizador si está activo
        AnimatedVisibility(visible = showTimerPopup) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = backgroundColor,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .clickable(enabled = false) {}
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1 to "1m", 5 to "5m", 10 to "10m").forEach { (mins, label) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.2f),
                            modifier = Modifier.clickable { onStartQuickTimer(mins * 60) }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dock vertical adyacente en zona del pulgar:
        // Ordenado de arriba hacia abajo para que ⭐ Favoritos quede justo en la base junto al pulgar
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = backgroundColor,
            shadowElevation = 14.dp,
            modifier = Modifier
                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Acciones rápidas arriba del mini-dock: Editar y Temporizador
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenEditMode() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    AnimatedVisibility(
                        visible = showLabels,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        Text(
                            text = "  Editar Apps",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleTimer() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Temporizador",
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(18.dp)
                    )
                    AnimatedVisibility(
                        visible = showLabels,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        Text(
                            text = "  Temporizador",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier
                        .width(28.dp)
                        .padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // Categorías invertidas (Juegos -> Herramientas -> Social -> Favoritos abajo del todo junto al pulgar)
                AppCategory.values().reversed().forEach { category ->
                    val isSelected = currentCategory == category
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) accentColor else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectCategory(category) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = category.icon(),
                                contentDescription = category.title,
                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            AnimatedVisibility(
                                visible = showLabels,
                                enter = expandHorizontally() + fadeIn(),
                                exit = shrinkHorizontally() + fadeOut()
                            ) {
                                Text(
                                    text = "  ${category.title}",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
