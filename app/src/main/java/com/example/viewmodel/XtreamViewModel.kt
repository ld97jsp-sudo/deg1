package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ChannelRepository
import com.example.data.FavoriteChannel
import com.example.data.RecentChannel
import com.example.models.LiveCategory
import com.example.models.LiveStream
import com.example.network.XtreamApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class XtreamViewModel(application: Application) : AndroidViewModel(application) {

    // Default Credentials
    var baseUrl = MutableStateFlow("http://toytcl.xyz:8080")
    var username = MutableStateFlow("357643467990765")
    var password = MutableStateFlow("Ofgo3yz8CH")
    
    private val _isProxyEnabled = MutableStateFlow(true)
    val isProxyEnabled: StateFlow<Boolean> = _isProxyEnabled.asStateFlow()

    private val _aspectRatioMode = MutableStateFlow(0) // 0: Fit, 1: Fill, 2: Zoom (16:9), 3: Stretch
    val aspectRatioMode: StateFlow<Int> = _aspectRatioMode.asStateFlow()

    private val db = AppDatabase.getDatabase(application)
    private var repository: ChannelRepository

    init {
        val api = XtreamApiService.create(baseUrl.value)
        repository = ChannelRepository(api, db.channelDao())
    }

    private val _categories = MutableStateFlow<List<LiveCategory>>(emptyList())
    val categories: StateFlow<List<LiveCategory>> = _categories.asStateFlow()

    private val _streams = MutableStateFlow<List<LiveStream>>(emptyList())
    val streams: StateFlow<List<LiveStream>> = _streams.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String>("all") // "all", "favorites", "recents", or specific categoryId
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _currentPlayingChannel = MutableStateFlow<LiveStream?>(null)
    val currentPlayingChannel: StateFlow<LiveStream?> = _currentPlayingChannel.asStateFlow()

    // Favorites & Recents from DB
    val favoriteChannels = repository.favorites.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentChannels = repository.recents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Combine streams, favorites, recents, query and selected Category
    val filteredStreams: StateFlow<List<LiveStream>> = combine(
        _streams,
        _selectedCategoryId,
        _searchQuery,
        favoriteChannels,
        recentChannels
    ) { streamsList, categoryId, query, favoritesList, recentsList ->
        // 1. Filter by Main Category Selected
        val categoryFiltered = when (categoryId) {
            "all" -> streamsList
            "favorites" -> {
                val favIds = favoritesList.map { it.streamId }.toSet()
                streamsList.filter { it.streamId in favIds }
            }
            "recents" -> {
                val recIds = recentsList.map { it.streamId }.toSet()
                // Sort according to recent list timestamp
                val posMap = recentsList.associateBy { it.streamId }
                streamsList.filter { it.streamId in recIds }
                    .sortedByDescending { posMap[it.streamId]?.timestamp ?: 0L }
            }
            else -> streamsList.filter { it.categoryId == categoryId }
        }

        // 2. Filter by Search Query
        if (query.isEmpty()) {
            categoryFiltered
        } else {
            categoryFiltered.filter {
                it.name?.contains(query, ignoreCase = true) == true
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        loadData()
    }

    fun updateCredentials(host: String, u: String, p: String) {
        baseUrl.value = host
        username.value = u
        password.value = p
        
        // Recreate API Service & Repository
        val api = XtreamApiService.create(host)
        repository = ChannelRepository(api, db.channelDao())
        
        loadData()
    }

    fun loadData() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // Fetch Categories
                val categoryList = repository.getLiveCategories(username.value, password.value)
                _categories.value = categoryList

                // Fetch Streams (only Live channels)
                val streamList = repository.getLiveStreams(username.value, password.value)
                _streams.value = streamList
                
                Log.d("XtreamVM", "Loaded ${categoryList.size} categories and ${streamList.size} streams")
            } catch (e: Exception) {
                Log.e("XtreamVM", "Error loading data", e)
                _errorMessage.value = "فشل في تحميل القنوات: ${e.localizedMessage ?: "تأكد من الاتصال بالإنترنت"}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectCategory(categoryId: String) {
        _selectedCategoryId.value = categoryId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectChannel(stream: LiveStream?) {
        _currentPlayingChannel.value = stream
        if (stream != null) {
            // Save to playback history
            viewModelScope.launch(Dispatchers.IO) {
                repository.addRecent(
                    RecentChannel(
                        streamId = stream.streamId,
                        name = stream.name ?: "Unknown Channel",
                        streamIcon = stream.streamIcon,
                        categoryId = stream.categoryId
                    )
                )
            }
        }
    }

    fun toggleFavorite(stream: LiveStream) {
        viewModelScope.launch(Dispatchers.IO) {
            val isFav = repository.isFavorite(stream.streamId)
            if (isFav) {
                repository.removeFavorite(stream.streamId)
            } else {
                repository.addFavorite(
                    FavoriteChannel(
                        streamId = stream.streamId,
                        name = stream.name ?: "Unknown Channel",
                        streamIcon = stream.streamIcon,
                        categoryId = stream.categoryId
                    )
                )
            }
        }
    }

    fun isChannelFavorite(streamId: Int): Boolean {
        // Fallback checks from currently active flow list
        return favoriteChannels.value.any { it.streamId == streamId }
    }

    fun toggleProxy() {
        _isProxyEnabled.value = !_isProxyEnabled.value
    }

    fun cycleAspectRatio() {
        // Cycle aspect ratio mode (0 -> 1 -> 2 -> 3 -> 0)
        _aspectRatioMode.value = (_aspectRatioMode.value + 1) % 4
    }

    fun getStreamUrl(streamId: Int): String {
        val cleanBaseUrl = baseUrl.value.trim().removeSuffix("/")
        val rawUrlDoubleSlash = "$cleanBaseUrl/live//${username.value}/${password.value}/$streamId.ts"
        
        return if (_isProxyEnabled.value) {
            "http://194.60.93.157/proxy?url=$rawUrlDoubleSlash"
        } else {
            rawUrlDoubleSlash
        }
    }

    /**
     * TV remote control channel switching (Next channel / Previous channel in current filtered list)
     */
    fun playNextChannel() {
        val currentList = filteredStreams.value
        if (currentList.isEmpty()) return
        
        val current = _currentPlayingChannel.value ?: return
        val currentIndex = currentList.indexOfFirst { it.streamId == current.streamId }
        if (currentIndex != -1 && currentIndex < currentList.size - 1) {
            selectChannel(currentList[currentIndex + 1])
        } else if (currentIndex == currentList.size - 1) {
            selectChannel(currentList.first()) // wrap-around
        }
    }

    fun playPrevChannel() {
        val currentList = filteredStreams.value
        if (currentList.isEmpty()) return
        
        val current = _currentPlayingChannel.value ?: return
        val currentIndex = currentList.indexOfFirst { it.streamId == current.streamId }
        if (currentIndex > 0) {
            selectChannel(currentList[currentIndex - 1])
        } else if (currentIndex == 0) {
            selectChannel(currentList.last()) // wrap-around
        }
    }
}
