package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.models.LiveCategory
import com.example.viewmodel.XtreamViewModel

@Composable
fun IPTVDashboard(
    viewModel: XtreamViewModel,
    modifier: Modifier = Modifier
) {
    val categories by viewModel.categories.collectAsState()
    val filteredStreams by viewModel.filteredStreams.collectAsState()
    val selectedCategory by viewModel.selectedCategoryId.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val currentChannel by viewModel.currentPlayingChannel.collectAsState()
    val favorites by viewModel.favoriteChannels.collectAsState()

    var showSettings by remember { mutableStateOf(false) }

    // Surface design framework (Deep dark cinemaphilic vibe)
    val appBgGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF0F1016), Color(0xFF131522))
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(appBgGradient)
    ) {
        // Adapt screen layouts by matching sizes (TV/Tablet horizontal vs Phone compact portrait)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTVOrWide = maxWidth >= 600.dp || maxHeight < 480.dp

            if (isTVOrWide) {
                // TV CINEMA SPLIT LAYOUT
                IPTVTVLayout(
                    viewModel = viewModel,
                    categories = categories,
                    filteredStreams = filteredStreams,
                    selectedCatId = selectedCategory,
                    query = searchQuery,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    favorites = favorites.map { it.streamId }.toSet(),
                    onOpenSettings = { showSettings = true }
                )
            } else {
                // COMPACT MOBILE PHONE LAYOUT
                IPTVMobileLayout(
                    viewModel = viewModel,
                    categories = categories,
                    filteredStreams = filteredStreams,
                    selectedCatId = selectedCategory,
                    query = searchQuery,
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    favorites = favorites.map { it.streamId }.toSet(),
                    onOpenSettings = { showSettings = true }
                )
            }
        }

        // Dedicated Landscape Fullscreen Player layer
        currentChannel?.let { channel ->
            IPTVPlayer(
                channel = channel,
                viewModel = viewModel,
                onClose = { viewModel.selectChannel(null) },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Modal Credentials and Proxy settings Panel
        if (showSettings) {
            SettingsDialog(
                viewModel = viewModel,
                onDismiss = { showSettings = false }
            )
        }
    }
}

@Composable
fun IPTVTVLayout(
    viewModel: XtreamViewModel,
    categories: List<LiveCategory>,
    filteredStreams: List<com.example.models.LiveStream>,
    selectedCatId: String,
    query: String,
    isLoading: Boolean,
    errorMessage: String?,
    favorites: Set<Int>,
    onOpenSettings: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // TV Sidebar Categories panel
        Column(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight()
                .background(Color(0xFF0A0B10))
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            // App Title Logo inside Sidebar
            val uriHandler = LocalUriHandler.current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LiveTv,
                    contentDescription = "Logo icon",
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Loop Live",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        IconButton(
                            onClick = {
                                try {
                                    uriHandler.openUri("https://t.me/+zFTWopL4zedlNTJi")
                                } catch (e: Exception) {
                                    // Fallback
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_telegram),
                                contentDescription = "Telegram Channel",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "Smart TV Edition",
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Virtual lists controllers inside Sidebar (All, Favs, History/Recents)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    TVSidebarItem(
                        label = "جميع القنوات المباشرة",
                        icon = Icons.Default.LiveTv,
                        isSelected = selectedCatId == "all",
                        onSelect = { viewModel.selectCategory("all") }
                    )
                }
                item {
                    TVSidebarItem(
                        label = "القنوات المفضلة",
                        icon = Icons.Default.Favorite,
                        isSelected = selectedCatId == "favorites",
                        onSelect = { viewModel.selectCategory("favorites") }
                    )
                }
                item {
                    TVSidebarItem(
                        label = "السجل والمشاهدة مؤخراً",
                        icon = Icons.Default.History,
                        isSelected = selectedCatId == "recents",
                        onSelect = { viewModel.selectCategory("recents") }
                    )
                }

                // Header Separator for dynamic TV categories loaded
                item {
                    Text(
                        text = "الفئات والمجموعات",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                items(categories) { cat ->
                    TVSidebarItem(
                        label = cat.categoryName,
                        icon = Icons.Default.Category,
                        isSelected = selectedCatId == cat.categoryId,
                        onSelect = { viewModel.selectCategory(cat.categoryId) }
                    )
                }
            }

            // Sidebar Settings and Refresh buttons bottom
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.loadData() },
                    modifier = Modifier.background(Color(0xFF1F1F2F), RoundedCornerShape(8.dp))
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh lists", tint = Color.LightGray)
                }
                
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.background(Color(0xFF1F1F2F), RoundedCornerShape(8.dp))
                ) {
                    Icon(imageVector = Icons.Default.Settings, contentDescription = "Configure connection", tint = Color.LightGray)
                }
            }
        }

        // TV Category Content panel
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(16.dp)
        ) {
            // Header Search / Filter Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (selectedCatId) {
                        "all" -> "البث المباشر (الكل)"
                        "favorites" -> "المشغلات المفضلة"
                        "recents" -> "أحدث القنوات تشغيلاً"
                        else -> categories.firstOrNull { it.categoryId == selectedCatId }?.categoryName ?: "قنوات البث المباشر"
                    },
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Search bar
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("بحث عن قناة...", fontSize = 13.sp, color = Color.Gray) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedContainerColor = Color(0xFF1E1E2E),
                            unfocusedContainerColor = Color(0xFF151522),
                            focusedBorderColor = Color(0xFFFF9800),
                            unfocusedBorderColor = Color(0xFF333344)
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(280.dp)
                            .height(48.dp)
                    )

                    // Refresh
                    IconButton(onClick = { viewModel.loadData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }

                    // Settings Icon
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Channel display list
            ChannelContentList(
                isLoading = isLoading,
                errorMessage = errorMessage,
                streams = filteredStreams,
                favorites = favorites,
                gridCells = GridCells.Adaptive(minSize = 160.dp),
                viewModel = viewModel
            )
        }
    }
}

@Composable
fun TVSidebarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    
    val bg = when {
        isSelected -> Color(0xFFFF9800).copy(alpha = 0.8f)
        isFocused -> Color.White.copy(alpha = 0.1f)
        else -> Color.Transparent
    }
    
    val textColor = when {
        isSelected -> Color.White
        isFocused -> Color(0xFFFF9800)
        else -> Color.LightGray
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable { onSelect() }
            .onFocusChanged { state -> isFocused = state.isFocused }
            .focusable()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IPTVMobileLayout(
    viewModel: XtreamViewModel,
    categories: List<LiveCategory>,
    filteredStreams: List<com.example.models.LiveStream>,
    selectedCatId: String,
    query: String,
    isLoading: Boolean,
    errorMessage: String?,
    favorites: Set<Int>,
    onOpenSettings: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0B10))
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 8.dp)
            ) {
                // Title and config
                val uriHandler = LocalUriHandler.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LiveTv,
                            contentDescription = "App logo",
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Loop Live",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                try {
                                    uriHandler.openUri("https://t.me/+zFTWopL4zedlNTJi")
                                } catch (e: Exception) {
                                    // Fallback
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_telegram),
                                contentDescription = "Telegram Channel",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = { viewModel.loadData() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh data", tint = Color.White)
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Config credentials", tint = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar Input
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("بحث عن قناة...", fontSize = 14.sp, color = Color.Gray) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search icon", tint = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.LightGray,
                        focusedContainerColor = Color(0xFF1E1E2E),
                        unfocusedContainerColor = Color(0xFF12121A),
                        focusedBorderColor = Color(0xFFFF9800),
                        unfocusedBorderColor = Color(0xFF2D2D3D)
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Horizontal scrollable categories row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    item {
                        MobileCategoryTab(
                            label = "الكل",
                            isSelected = selectedCatId == "all",
                            onSelect = { viewModel.selectCategory("all") }
                        )
                    }
                    item {
                        MobileCategoryTab(
                            label = "المفضلة",
                            isSelected = selectedCatId == "favorites",
                            onSelect = { viewModel.selectCategory("favorites") }
                        )
                    }
                    item {
                        MobileCategoryTab(
                            label = "المشاهدة مؤخراً",
                            isSelected = selectedCatId == "recents",
                            onSelect = { viewModel.selectCategory("recents") }
                        )
                    }
                    items(categories) { category ->
                        MobileCategoryTab(
                            label = category.categoryName,
                            isSelected = selectedCatId == category.categoryId,
                            onSelect = { viewModel.selectCategory(category.categoryId) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            ChannelContentList(
                isLoading = isLoading,
                errorMessage = errorMessage,
                streams = filteredStreams,
                favorites = favorites,
                gridCells = GridCells.Fixed(2),
                viewModel = viewModel
            )
        }
    }
}

@Composable
fun MobileCategoryTab(
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val bg = if (isSelected) Color(0xFFFF9800) else Color(0xFF1E1E2E)
    val textColor = if (isSelected) Color.White else Color.LightGray

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable { onSelect() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ChannelContentList(
    isLoading: Boolean,
    errorMessage: String?,
    streams: List<com.example.models.LiveStream>,
    favorites: Set<Int>,
    gridCells: GridCells,
    viewModel: XtreamViewModel
) {
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color(0xFFFF9800))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "جاري تحميل قائمة البث...",
                    color = Color.LightGray,
                    fontSize = 14.sp
                )
            }
        }
    } else if (errorMessage != null && streams.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = errorMessage,
                    color = Color.Red,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.loadData() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800))
                ) {
                    Text("إعادة المحاولة")
                }
            }
        }
    } else if (streams.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.LiveTv,
                    contentDescription = "Empty television",
                    tint = Color.DarkGray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "لا توجد قنوات متاحة في هذه الفئة",
                    color = Color.Gray,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = gridCells,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(streams, key = { it.streamId }) { stream ->
                ChannelCard(
                    stream = stream,
                    isFavorite = favorites.contains(stream.streamId),
                    onSelect = { viewModel.selectChannel(stream) },
                    onToggleFavorite = { viewModel.toggleFavorite(stream) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    viewModel: XtreamViewModel,
    onDismiss: () -> Unit
) {
    val isProxy by viewModel.isProxyEnabled.collectAsState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2E)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "إعدادات التطبيق العامة",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Toggle proxy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تشغيل من خلال البروكسي الداخلي",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "يفضل إبقائه مفعلاً في حال حجب البث في دولتك",
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = isProxy,
                        onCheckedChange = { viewModel.toggleProxy() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFFFF9800),
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = Color.DarkGray
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إغلاق الإعدادات", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
