package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.example.data.model.AppCategory
import com.example.data.model.AppEntry
import com.example.data.model.AppFolder
import com.example.data.model.IconStyle
import com.example.data.model.LayoutDensity
import com.example.data.model.PerModeConfig
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.liquidGlass
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.theme.TextWhiteSecondary
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    games: List<AppEntry>,
    focusedIndex: Int,
    onGameFocused: (Int) -> Unit,
    onLaunchGame: (AppEntry) -> Unit,
    onToggleFavorite: (AppEntry) -> Unit,
    onSetCustomGameBanner: (packageName: String, uri: Uri?) -> Unit,
    modeConfig: PerModeConfig = PerModeConfig(),
    folders: List<AppFolder> = emptyList(),
    onHideApp: (AppEntry) -> Unit = {},
    onMoveAppOrder: (AppEntry, Int) -> Unit = { _, _ -> },
    onAssignFolder: (AppEntry, String?) -> Unit = { _, _ -> },
    accentColor: Color = ElectricCyan,
    reduceMotion: Boolean = false,
    animationSpeed: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var activeFolderFilter by remember { mutableStateOf<String?>(null) }

    val displayedGames = remember(games, activeFolderFilter) {
        if (activeFolderFilter == null) {
            games
        } else {
            games.filter { it.folderId == activeFolderFilter }
        }
    }

    val safeFocusedIdx = if (displayedGames.isNotEmpty()) focusedIndex.coerceIn(0, displayedGames.lastIndex) else 0
    val focusedGame = displayedGames.getOrNull(safeFocusedIdx)

    // Photo picker for setting custom game hero wallpaper
    var targetPackageForPicker by remember { mutableStateOf<String?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val pkg = targetPackageForPicker
        if (pkg != null && uri != null) {
            try {
                val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
            } catch (_: Exception) {
            }
            onSetCustomGameBanner(pkg, uri)
        }
        targetPackageForPicker = null
    }

    LaunchedEffect(safeFocusedIdx, displayedGames.size) {
        if (displayedGames.isNotEmpty() && safeFocusedIdx in displayedGames.indices) {
            if (reduceMotion) {
                listState.scrollToItem(index = maxOf(0, safeFocusedIdx - 1))
            } else {
                listState.animateScrollToItem(index = maxOf(0, safeFocusedIdx - 1))
            }
        }
    }

    val itemSpacing = when (modeConfig.density) {
        LayoutDensity.COMPACT -> 12.dp
        LayoutDensity.COMFORTABLE -> 18.dp
        LayoutDensity.SPACIOUS -> 26.dp
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Upper third: Folders bar (if any) + Horizontal App/Game Carousel
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (folders.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FolderFilterPill(
                                label = "All Tiles",
                                isSelected = activeFolderFilter == null,
                                accentColor = accentColor,
                                onClick = { activeFolderFilter = null }
                            )
                        }
                        items(folders, key = { it.id }) { folder ->
                            FolderFilterPill(
                                label = "📁 ${folder.name}",
                                isSelected = activeFolderFilter == folder.id,
                                accentColor = accentColor,
                                onClick = {
                                    activeFolderFilter = if (activeFolderFilter == folder.id) null else folder.id
                                }
                            )
                        }
                    }
                }

                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((136 * modeConfig.tileSizeScale).dp)
                ) {
                    itemsIndexed(displayedGames, key = { _, game -> game.packageName }) { index, game ->
                        val isFocused = index == safeFocusedIdx
                        val relativeOffset = (index - safeFocusedIdx).coerceIn(-3, 3)
                        CarouselGameCard(
                            game = game,
                            index = index,
                            isFocused = isFocused,
                            relativeOffset = relativeOffset,
                            modeConfig = modeConfig,
                            accentColor = accentColor,
                            reduceMotion = reduceMotion,
                            animationSpeed = animationSpeed,
                            onClick = {
                                if (isFocused) {
                                    onLaunchGame(game)
                                } else {
                                    val globalIdx = games.indexOfFirst { it.packageName == game.packageName }
                                    onGameFocused(if (globalIdx >= 0) globalIdx else index)
                                }
                            }
                        )
                    }
                }
            }

            // Bottom Left: Active Game Details & Glass "Play Game" action button
            if (focusedGame != null) {
                ActiveGameDetailsPane(
                    game = focusedGame,
                    folders = folders,
                    accentColor = accentColor,
                    onPlay = { onLaunchGame(focusedGame) },
                    onToggleFavorite = { onToggleFavorite(focusedGame) },
                    onCustomWallpaper = {
                        targetPackageForPicker = focusedGame.packageName
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onHideApp = { onHideApp(focusedGame) },
                    onMoveLeft = { onMoveAppOrder(focusedGame, -1) },
                    onMoveRight = { onMoveAppOrder(focusedGame, 1) },
                    onAssignFolder = { folderId -> onAssignFolder(focusedGame, folderId) },
                    onAppInfo = {
                        try {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", focusedGame.packageName, null)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FolderFilterPill(
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .liquidGlass(
                shape = RoundedCornerShape(14.dp),
                backgroundColor = if (isSelected) accentColor.copy(alpha = 0.28f) else Color(0x240F172A),
                strokeColors = if (isSelected) listOf(accentColor, GlassWhiteHigh) else listOf(GlassWhiteHigh, GlassWhiteLow),
                isFocusedLens = isSelected
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) TextWhitePrimary else TextWhiteSecondary,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CarouselGameCard(
    game: AppEntry,
    index: Int,
    isFocused: Boolean,
    relativeOffset: Int,
    modeConfig: PerModeConfig,
    accentColor: Color,
    reduceMotion: Boolean,
    animationSpeed: Float,
    onClick: () -> Unit
) {
    val tileAccent = Color(game.ambientColorLong)
    val baseW = (102f * modeConfig.tileSizeScale).dp
    val baseH = (112f * modeConfig.tileSizeScale).dp
    val cornerShape = RoundedCornerShape(modeConfig.cornerRadiusDp.dp)

    // Staggered entrance animation
    val entranceProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            delay((index.coerceAtMost(10) * 35L / animationSpeed.coerceAtLeast(0.5f)).toLong())
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (260 / animationSpeed.coerceAtLeast(0.5f)).toInt(),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    // Parallax horizontal shift & subtle rotation based on carousel focus distance
    val parallaxRotationY by animateFloatAsState(
        targetValue = if (reduceMotion || isFocused) 0f else (relativeOffset * -4.5f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "parallax_rot_y"
    )
    val parallaxTranslationY by animateFloatAsState(
        targetValue = if (reduceMotion) 0f else if (isFocused) -4f else 2f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "parallax_ty"
    )

    val iconClipShape = when (modeConfig.iconStyle) {
        IconStyle.CIRCLE -> CircleShape
        IconStyle.SHARP -> RoundedCornerShape(6.dp)
        IconStyle.SQUIRCLE -> RoundedCornerShape(16.dp)
        IconStyle.ROUNDED_SQUARE -> RoundedCornerShape(12.dp)
        IconStyle.NEON_TINT, IconStyle.MONOCHROME -> RoundedCornerShape(14.dp)
    }

    val colorFilter = when (modeConfig.iconStyle) {
        IconStyle.MONOCHROME -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        IconStyle.NEON_TINT -> ColorFilter.tint(accentColor.copy(alpha = 0.85f), androidx.compose.ui.graphics.BlendMode.Modulate)
        else -> null
    }

    LiquidGlassCard(
        isSelected = isFocused,
        onClick = onClick,
        accentColor = tileAccent,
        shape = cornerShape,
        modifier = Modifier
            .size(width = baseW, height = baseH)
            .graphicsLayer {
                alpha = entranceProgress.value
                translationY = (1f - entranceProgress.value) * 24f + parallaxTranslationY
                rotationY = parallaxRotationY
                cameraDistance = 12f * density
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val iconSize = (52f * modeConfig.tileSizeScale).dp
            if (game.customBannerUri != null) {
                AsyncImage(
                    model = game.customBannerUri,
                    contentDescription = game.label,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconClipShape)
                )
            } else if (game.icon != null) {
                Image(
                    bitmap = game.icon.toBitmap(96, 96).asImageBitmap(),
                    contentDescription = game.label,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconClipShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .clip(iconClipShape)
                        .background(tileAccent.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (modeConfig.showLabels) {
                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = game.label,
                    color = if (isFocused) TextWhitePrimary else TextWhiteSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Favorite Star badge if bookmarked
        if (game.isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE50914)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveGameDetailsPane(
    game: AppEntry,
    folders: List<AppFolder>,
    accentColor: Color,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCustomWallpaper: () -> Unit,
    onHideApp: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onAssignFolder: (String?) -> Unit,
    onAppInfo: () -> Unit
) {
    var showOptionsMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Metadata badges
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassPill(
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Text(
                    text = if (game.category == AppCategory.GAME) "CONSOLE / GAME" else "APPLICATION",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            LiquidGlassPill(
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Text(
                    text = "READY TO LAUNCH",
                    color = TextWhiteSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (game.customBannerUri != null) {
                LiquidGlassPill(
                    shape = RoundedCornerShape(10.dp),
                    accentColor = NeonViolet
                ) {
                    Text(
                        text = "CUSTOM HERO ART",
                        color = NeonViolet,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Active Game Title
        Text(
            text = game.label,
            color = TextWhitePrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Action Buttons Row: Liquid Glass "Play Game" + 3-Dot Options
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Liquid Glass "Play Game" Button
            LiquidGlassButton(
                onClick = onPlay,
                isPrimary = true,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play Icon",
                        tint = Color(0xFF0A0F1D),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Launch",
                        color = Color(0xFF0A0F1D),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Custom Wallpaper Shortcut
            LiquidGlassButton(
                onClick = onCustomWallpaper,
                isPrimary = false,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Hero Wallpaper",
                        tint = TextWhitePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Set Hero Art",
                        color = TextWhitePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 3-Dot Options Menu
            Box {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            backgroundColor = Color(0x22121A2B),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                        )
                        .clickable { showOptionsMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options Menu",
                        tint = TextWhitePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = showOptionsMenu,
                    onDismissRequest = { showOptionsMenu = false },
                    modifier = Modifier
                        .background(Color(0xE60E1422))
                        .liquidGlass(
                            shape = RoundedCornerShape(14.dp),
                            strokeColors = listOf(GlassWhiteHigh, GlassWhiteLow)
                        )
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (game.isFavorite) "Remove from Favorites" else "Pin to Favorites",
                                color = TextWhitePrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (game.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = accentColor
                            )
                        },
                        onClick = {
                            showOptionsMenu = false
                            onToggleFavorite()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move Tile Left", color = TextWhitePrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, tint = accentColor)
                        },
                        onClick = {
                            showOptionsMenu = false
                            onMoveLeft()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move Tile Right", color = TextWhitePrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = accentColor)
                        },
                        onClick = {
                            showOptionsMenu = false
                            onMoveRight()
                        }
                    )
                    folders.forEach { folder ->
                        val isInFolder = game.folderId == folder.id
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isInFolder) "Remove from ${folder.name}" else "Move to Folder: ${folder.name}",
                                    color = TextWhitePrimary
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = NeonViolet)
                            },
                            onClick = {
                                showOptionsMenu = false
                                onAssignFolder(if (isInFolder) null else folder.id)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Set Custom Wallpaper", color = TextWhitePrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Image, contentDescription = null, tint = accentColor)
                        },
                        onClick = {
                            showOptionsMenu = false
                            onCustomWallpaper()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Hide from Launcher", color = TextWhitePrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = TextWhiteSecondary)
                        },
                        onClick = {
                            showOptionsMenu = false
                            onHideApp()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Application Info", color = TextWhitePrimary) },
                        leadingIcon = {
                            Icon(Icons.Default.Info, contentDescription = null, tint = TextWhiteSecondary)
                        },
                        onClick = {
                            showOptionsMenu = false
                            onAppInfo()
                        }
                    )
                }
            }
        }
    }
}
