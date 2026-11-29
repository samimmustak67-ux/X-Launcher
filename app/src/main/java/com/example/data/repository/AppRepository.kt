package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.example.data.db.GameMetadataEntity
import com.example.data.db.LauncherDao
import com.example.data.model.AppCategory
import com.example.data.model.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class AppRepository(
    private val context: Context,
    private val launcherDao: LauncherDao
) {
    private val packageManager: PackageManager = context.packageManager

    // Combines real PackageManager queries with Room persistence metadata
    fun getInstalledAppsFlow(): Flow<List<AppEntry>> {
        val installedAppsFlow = flow {
            emit(loadInstalledApps())
        }.flowOn(Dispatchers.IO)

        return installedAppsFlow.combine(launcherDao.getAllGameMetadata()) { installedList, metadataList ->
            val metaMap = metadataList.associateBy { it.packageName }
            installedList.mapIndexed { idx, app ->
                val meta = metaMap[app.packageName]
                if (meta != null) {
                    app.copy(
                        customBannerUri = meta.customBannerUri,
                        isFavorite = meta.isFavorite,
                        isHidden = meta.isHidden,
                        sortOrder = if (meta.sortOrder != 0) meta.sortOrder else idx,
                        folderId = meta.folderId,
                        playTimeMinutes = meta.playTimeMinutes,
                        lastPlayedTimestamp = meta.lastPlayedTimestamp
                    )
                } else {
                    app.copy(sortOrder = idx)
                }
            }.sortedWith(
                compareByDescending<AppEntry> { it.isFavorite }
                    .thenBy { it.sortOrder }
                    .thenByDescending { it.lastPlayedTimestamp }
                    .thenBy { it.label.lowercase() }
            )
        }
    }

    private fun loadInstalledApps(): List<AppEntry> {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = packageManager.queryIntentActivities(mainIntent, 0)
        val selfPackage = context.packageName

        val result = mutableListOf<AppEntry>()

        for (resolveInfo in resolveInfos) {
            val pkg = resolveInfo.activityInfo.packageName
            if (pkg == selfPackage) continue

            val label = resolveInfo.loadLabel(packageManager).toString()
            val icon = resolveInfo.loadIcon(packageManager)
            val appInfo = resolveInfo.activityInfo.applicationInfo

            val isGame = isGamePackage(appInfo, pkg, label)
            val ambientColor = extractDominantColor(icon)

            result.add(
                AppEntry(
                    packageName = pkg,
                    activityName = resolveInfo.activityInfo.name,
                    label = label,
                    icon = icon,
                    category = if (isGame) AppCategory.GAME else AppCategory.APP,
                    ambientColorLong = ambientColor
                )
            )
        }

        if (result.isEmpty()) {
            result.addAll(getDemoConsoleEntries())
        }

        return result
    }

    private fun isGamePackage(appInfo: ApplicationInfo, packageName: String, label: String): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            if (appInfo.category == ApplicationInfo.CATEGORY_GAME) {
                return true
            }
        }
        val nameLower = "$packageName $label".lowercase()
        val gameKeywords = listOf("game", "play", "quest", "craft", "rpg", "racing", "strike", "arena", "simulator", "puzzle")
        return gameKeywords.any { nameLower.contains(it) }
    }

    private fun extractDominantColor(drawable: Drawable?): Long {
        if (drawable == null) return 0xFF0070D1L
        return try {
            val bitmap = when (drawable) {
                is BitmapDrawable -> drawable.bitmap
                else -> {
                    val bmp = Bitmap.createBitmap(
                        maxOf(drawable.intrinsicWidth.takeIf { it > 0 } ?: 48, 48),
                        maxOf(drawable.intrinsicHeight.takeIf { it > 0 } ?: 48, 48),
                        Bitmap.Config.ARGB_8888
                    )
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bmp
                }
            }
            val w = bitmap.width
            val h = bitmap.height
            val color = bitmap.getPixel(w / 2, h / 2)
            (color.toLong() and 0xFFFFFFFFL) or 0xFF000000L
        } catch (e: Exception) {
            0xFF0070D1L
        }
    }

    private fun getDemoConsoleEntries(): List<AppEntry> {
        return listOf(
            AppEntry(
                packageName = "com.console.stellar_odyssey",
                label = "Stellar Odyssey",
                category = AppCategory.GAME,
                ambientColorLong = 0xFF00E5FFL,
                isFavorite = true,
                playTimeMinutes = 1420L
            ),
            AppEntry(
                packageName = "com.console.cyber_velocity",
                label = "Cyber Velocity GT",
                category = AppCategory.GAME,
                ambientColorLong = 0xFFE50914L,
                isFavorite = true,
                playTimeMinutes = 890L
            ),
            AppEntry(
                packageName = "com.console.emerald_horizon",
                label = "Emerald Horizon",
                category = AppCategory.GAME,
                ambientColorLong = 0xFF00C9A7L,
                isFavorite = false,
                playTimeMinutes = 610L
            ),
            AppEntry(
                packageName = "com.console.valkyrie_chronicles",
                label = "Valkyrie Chronicles X",
                category = AppCategory.GAME,
                ambientColorLong = 0xFF845EC2L,
                isFavorite = true,
                playTimeMinutes = 2150L
            ),
            AppEntry(
                packageName = "com.console.apex_circuit",
                label = "Apex Circuit 2088",
                category = AppCategory.GAME,
                ambientColorLong = 0xFFD65DB1L,
                isFavorite = false,
                playTimeMinutes = 340L
            ),
            AppEntry(
                packageName = "com.android.chrome",
                label = "Web Browser",
                category = AppCategory.APP,
                ambientColorLong = 0xFF4D80E4L,
                isFavorite = false,
                playTimeMinutes = 120L
            ),
            AppEntry(
                packageName = "com.google.android.youtube",
                label = "Media Studio",
                category = AppCategory.APP,
                ambientColorLong = 0xFFFF0055L,
                isFavorite = false,
                playTimeMinutes = 450L
            )
        )
    }

    suspend fun launchApp(packageName: String): Boolean = withContext(Dispatchers.Main) {
        try {
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                launcherDao.recordPlay(packageName, System.currentTimeMillis())
                true
            } else {
                launcherDao.recordPlay(packageName, System.currentTimeMillis())
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun updateCustomBanner(packageName: String, bannerUri: String?) = withContext(Dispatchers.IO) {
        val existing = launcherDao.getGameMetadata(packageName)
        if (existing == null) {
            launcherDao.insertOrUpdateMetadata(
                GameMetadataEntity(
                    packageName = packageName,
                    customBannerUri = bannerUri
                )
            )
        } else {
            launcherDao.updateCustomBanner(packageName, bannerUri)
        }
    }

    suspend fun toggleFavorite(packageName: String, currentFavorite: Boolean) = withContext(Dispatchers.IO) {
        val existing = launcherDao.getGameMetadata(packageName)
        if (existing == null) {
            launcherDao.insertOrUpdateMetadata(
                GameMetadataEntity(
                    packageName = packageName,
                    isFavorite = !currentFavorite
                )
            )
        } else {
            launcherDao.updateFavorite(packageName, !currentFavorite)
        }
    }

    suspend fun toggleHidden(packageName: String, currentHidden: Boolean) = withContext(Dispatchers.IO) {
        val existing = launcherDao.getGameMetadata(packageName)
        if (existing == null) {
            launcherDao.insertOrUpdateMetadata(
                GameMetadataEntity(
                    packageName = packageName,
                    isHidden = !currentHidden
                )
            )
        } else {
            launcherDao.updateHidden(packageName, !currentHidden)
        }
    }

    suspend fun updateSortOrder(packageName: String, newOrder: Int) = withContext(Dispatchers.IO) {
        val existing = launcherDao.getGameMetadata(packageName)
        if (existing == null) {
            launcherDao.insertOrUpdateMetadata(
                GameMetadataEntity(
                    packageName = packageName,
                    sortOrder = newOrder
                )
            )
        } else {
            launcherDao.updateSortOrder(packageName, newOrder)
        }
    }

    suspend fun assignAppToFolder(packageName: String, folderId: String?) = withContext(Dispatchers.IO) {
        val existing = launcherDao.getGameMetadata(packageName)
        if (existing == null) {
            launcherDao.insertOrUpdateMetadata(
                GameMetadataEntity(
                    packageName = packageName,
                    folderId = folderId
                )
            )
        } else {
            launcherDao.updateFolderId(packageName, folderId)
        }
    }
}
