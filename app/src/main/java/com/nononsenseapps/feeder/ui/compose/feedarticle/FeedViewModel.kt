package com.nononsenseapps.feeder.ui.compose.feedarticle

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.nononsenseapps.feeder.ApplicationCoroutineScope
import com.nononsenseapps.feeder.archmodel.FeedItemStyle
import com.nononsenseapps.feeder.archmodel.FeedType
import com.nononsenseapps.feeder.archmodel.ItemOpener
import com.nononsenseapps.feeder.archmodel.OpenAISettings
import com.nononsenseapps.feeder.archmodel.Repository
import com.nononsenseapps.feeder.archmodel.ScreenTitle
import com.nononsenseapps.feeder.archmodel.SwipeAsRead
import com.nononsenseapps.feeder.archmodel.SyncOutcome
import com.nononsenseapps.feeder.archmodel.ThemeOptions
import com.nononsenseapps.feeder.background.runOnceRssSync
import com.nononsenseapps.feeder.base.DIAwareViewModel
import com.nononsenseapps.feeder.blob.blobFullInputStream
import com.nononsenseapps.feeder.blob.blobInputStream
import com.nononsenseapps.feeder.db.room.FeedItemCursor
import com.nononsenseapps.feeder.db.room.FeedTitle
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.localtranslation.BergamotModelDownloadProgress
import com.nononsenseapps.feeder.localtranslation.BergamotModelManager
import com.nononsenseapps.feeder.localtranslation.LocalTranslator
import com.nononsenseapps.feeder.model.FeedUnreadCount
import com.nononsenseapps.feeder.model.LocaleOverride
import com.nononsenseapps.feeder.model.PlaybackStatus
import com.nononsenseapps.feeder.model.PodcastPlayerState
import com.nononsenseapps.feeder.model.PodcastPlayerStateHolder
import com.nononsenseapps.feeder.model.TTSStateHolder
import com.nononsenseapps.feeder.model.TranslationManager
import com.nononsenseapps.feeder.openai.canUseAsTranslationApi
import com.nononsenseapps.feeder.openai.isLocalTranslation
import com.nononsenseapps.feeder.ui.compose.feed.FeedListItem
import com.nononsenseapps.feeder.ui.compose.feed.FeedOrTag
import com.nononsenseapps.feeder.ui.compose.text.htmlToAnnotatedString
import com.nononsenseapps.feeder.util.Either
import com.nononsenseapps.feeder.util.FilePathProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kodein.di.DI
import org.kodein.di.instance
import java.io.FileNotFoundException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class FeedViewModel(
    di: DI,
    private val state: SavedStateHandle,
) : DIAwareViewModel(di),
    FeedListFilterCallback {
    private val repository: Repository by instance()
    private val ttsStateHolder: TTSStateHolder by instance()
    val readAloudProgress = ttsStateHolder.progress

    fun ttsFocusSpokenText(): Long? = ttsStateHolder.requestSpokenTextFocus()

    fun ttsSeekTo(positionMillis: Long) = ttsStateHolder.seekTo(positionMillis)

    private val podcastPlayerStateHolder: PodcastPlayerStateHolder by instance()
    private val filePathProvider: FilePathProvider by instance()
    private val translationManager: TranslationManager by instance()
    private val bergamotModelManager: BergamotModelManager by instance()
    private val localTranslator: LocalTranslator by instance()

    // Use this for actions which should complete even if app goes off screen
    private val applicationCoroutineScope: ApplicationCoroutineScope by instance()

    val currentFeedListItems: Flow<PagingData<FeedListItem>> =
        repository
            .getCurrentFeedListItems()
            .cachedIn(viewModelScope)

    private val translatedFeedCardEntries = MutableStateFlow<Map<FeedCardSource, FeedCardTranslationEntry>>(emptyMap())
    private val feedCardTranslationGeneration = MutableStateFlow(0)
    val translatedFeedCards: StateFlow<TranslatedFeedCards> =
        combine(translatedFeedCardEntries, feedCardTranslationGeneration) { entries, generation ->
            TranslatedFeedCards(
                generation = generation,
                items = entries.mapValues { it.value.item },
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            TranslatedFeedCards(),
        )
    private val inFlightFeedCardTranslations = ConcurrentHashMap.newKeySet<FeedCardTranslationRequest>()

    val pagedNavDrawerItems: Flow<PagingData<FeedUnreadCount>> =
        repository
            .getPagedNavDrawerItems()
            .cachedIn(viewModelScope)

    private val visibleFeedItemCount: StateFlow<Int> =
        repository
            .getCurrentFeedListVisibleItemCount()
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                // So we display an empty screen before data is loaded (less flicker)
                1,
            )

    private val screenTitleForCurrentFeedOrTag: StateFlow<ScreenTitle> =
        repository
            .getScreenTitleForCurrentFeedOrTag()
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                ScreenTitle("", FeedType.ALL_FEEDS, 0),
            )

    private val visibleFeeds: StateFlow<List<FeedTitle>> =
        repository
            .getCurrentlyVisibleFeedTitles()
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                emptyList(),
            )

    fun deleteFeeds(feedIds: List<Long>) =
        applicationCoroutineScope.launch {
            repository.deleteFeeds(feedIds)
        }

    private val renameTagTarget = MutableStateFlow<String?>(null)

    fun setRenameTagTarget(target: String?) {
        renameTagTarget.value = target
    }

    suspend fun renameTag(
        oldTag: String,
        newTag: String,
    ) {
        repository.renameTag(oldTag, newTag)
    }

    fun markAllAsRead() =
        applicationCoroutineScope.launch {
            val (feedId, feedTag) = repository.currentFeedAndTag.value
            repository.markAllAsReadInFeedOrTag(feedId, feedTag, search = repository.search.value)
        }

    fun markAsUnread(itemId: Long) =
        applicationCoroutineScope.launch {
            repository.markAsUnread(itemId)
        }

    fun markAsRead(itemId: Long) =
        applicationCoroutineScope.launch {
            repository.markAsReadAndNotified(itemId)
        }

    fun markAsReadOnSwipe(itemId: Long) =
        applicationCoroutineScope.launch {
            repository.markAsReadAndNotified(itemId = itemId, readTimeBeforeMinReadTime = true)
        }

    fun markBeforeAsRead(cursor: FeedItemCursor) =
        applicationCoroutineScope.launch {
            val (feedId, feedTag) = repository.currentFeedAndTag.value
            repository.markBeforeAsRead(cursor, feedId, feedTag)
        }

    fun markAfterAsRead(cursor: FeedItemCursor) =
        applicationCoroutineScope.launch {
            val (feedId, feedTag) = repository.currentFeedAndTag.value
            repository.markAfterAsRead(cursor, feedId, feedTag)
        }

    fun setBookmarked(
        itemId: Long,
        bookmarked: Boolean,
    ) = applicationCoroutineScope.launch {
        repository.setBookmarked(itemId, bookmarked)
    }

    fun requestImmediateSyncOfCurrentFeedOrTag() {
        val (feedId, feedTag) = repository.currentFeedAndTag.value
        runOnceRssSync(
            di = di,
            feedId = feedId,
            feedTag = feedTag,
            forceNetwork = true,
            triggeredByUser = true,
        )
    }

    fun requestImmediateSyncOfAll() {
        runOnceRssSync(
            di = di,
            forceNetwork = true,
            triggeredByUser = true,
        )
    }

    private val toolbarVisible: MutableStateFlow<Boolean> =
        MutableStateFlow(state["toolbarMenuVisible"] ?: false)

    init {
        viewModelScope.launch {
            combine(
                repository.translateArticlePreviewsByDefault,
                repository.translationApiSettings,
                repository.preferredTranslationLanguage,
            ) { shouldTranslate, settings, targetLanguage ->
                feedCardTranslationConfig(
                    enabled = shouldTranslate,
                    settings = settings,
                    targetLanguage = targetLanguage,
                )
            }.distinctUntilChanged()
                .collect {
                    inFlightFeedCardTranslations.clear()
                    translatedFeedCardEntries.value = emptyMap()
                    feedCardTranslationGeneration.update { it + 1 }
                }
        }
    }

    fun setToolbarMenuVisible(visible: Boolean) {
        state["toolbarMenuVisible"] = visible
        toolbarVisible.update { visible }
    }

    fun translateFeedCardIfNeeded(item: FeedListItem) {
        if (item.id == ID_UNSET) {
            return
        }

        val config = currentFeedCardTranslationConfig() ?: return
        val source = FeedCardSource.from(item)
        val existingEntry = translatedFeedCardEntries.value[source]
        if (existingEntry?.isComplete == true) {
            return
        }

        val request =
            FeedCardTranslationRequest(
                itemId = item.id,
                sourceTitle = item.title,
                sourceSnippet = item.snippet,
                settings = config.settings,
                targetLanguage = config.targetLanguage,
            )
        if (!inFlightFeedCardTranslations.add(request)) {
            return
        }

        viewModelScope.launch {
            try {
                val cached = translationManager.getCachedTranslatedFeedListItem(item, config.settings, config.targetLanguage)
                if (cached.hasCachedTranslation) {
                    updateTranslatedFeedCard(
                        source = source,
                        entry =
                            FeedCardTranslationEntry(
                                item = cached.item,
                                isComplete = cached.isFullyCached,
                            ),
                    )
                }

                if (cached.isFullyCached) {
                    return@launch
                }

                if (config.settings.isLocalTranslation) {
                    val text =
                        listOf(item.title, item.snippet)
                            .filter { it.isNotBlank() }
                            .joinToString(separator = " ")
                    if (!localTranslator.canTranslateWithoutBergamotDownload(
                            content = text,
                            targetLanguage = config.targetLanguage,
                            preserveHtml = false,
                        )
                    ) {
                        return@launch
                    }
                }

                val translatedItem =
                    translationManager.translateFeedListItem(
                        item = item,
                        settings = config.settings,
                        targetLanguage = config.targetLanguage,
                    )
                val updatedCached =
                    translationManager.getCachedTranslatedFeedListItem(
                        item = item,
                        settings = config.settings,
                        targetLanguage = config.targetLanguage,
                    )
                val displayItem =
                    when {
                        updatedCached.hasCachedTranslation -> updatedCached.item
                        translatedItem != item -> translatedItem
                        else -> null
                    }

                if (displayItem != null && currentFeedCardTranslationConfig() == config) {
                    updateTranslatedFeedCard(
                        source = source,
                        entry =
                            FeedCardTranslationEntry(
                                item = displayItem,
                                isComplete = updatedCached.isFullyCached,
                            ),
                    )
                }
            } finally {
                inFlightFeedCardTranslations.remove(request)
            }
        }
    }

    private fun currentFeedCardTranslationConfig(): FeedCardTranslationConfig? =
        feedCardTranslationConfig(
            enabled = repository.translateArticlePreviewsByDefault.value,
            settings = repository.translationApiSettings.value,
            targetLanguage = repository.preferredTranslationLanguage.value,
        ).takeIf(FeedCardTranslationConfig::isActive)

    private fun feedCardTranslationConfig(
        enabled: Boolean,
        settings: OpenAISettings,
        targetLanguage: String,
    ): FeedCardTranslationConfig =
        FeedCardTranslationConfig(
            enabled = enabled,
            settings = settings,
            targetLanguage = targetLanguage.trim(),
        )

    private fun updateTranslatedFeedCard(
        source: FeedCardSource,
        entry: FeedCardTranslationEntry,
    ) {
        translatedFeedCardEntries.update { current ->
            current
                .filterKeys { it.itemId != source.itemId } + (source to entry)
        }
    }

    private val filterMenuVisible: MutableStateFlow<Boolean> =
        MutableStateFlow(state["filterMenuVisible"] ?: false)

    fun setFilterMenuVisible(visible: Boolean) {
        state["filterMenuVisible"] = visible
        filterMenuVisible.update { visible }
    }

    val filterCallback: FeedListFilterCallback = this

    private val searchBarVisible: MutableStateFlow<Boolean> =
        MutableStateFlow(state["searchBarVisible"] ?: false)

    fun setSearchBarVisible(visible: Boolean) {
        state["searchBarVisible"] = visible
        searchBarVisible.update { visible }
    }

    fun searchCallback(search: String) {
        repository.searchFor(search)
    }

    fun toggleTagExpansion(tag: String) = repository.toggleTagExpansion(tag)

    private val editDialogVisible = MutableStateFlow(false)

    fun setShowEditDialog(visible: Boolean) {
        editDialogVisible.update { visible }
    }

    private val deleteDialogVisible = MutableStateFlow(false)

    fun setShowDeleteDialog(visible: Boolean) {
        deleteDialogVisible.update { visible }
    }

    private val renameTagDialogVisible = MutableStateFlow(false)

    fun setShowRenameTagDialog(visible: Boolean) {
        renameTagDialogVisible.update { visible }
    }

    private fun setCurrentArticle(itemId: Long) {
        repository.setCurrentArticle(itemId)
        repository.setIsArticleOpen(true)
    }

    fun openArticle(
        itemId: Long,
        openInCustomTab: (String) -> Unit,
        openInBrowser: (String) -> Unit,
        navigateToArticle: () -> Unit,
    ) = viewModelScope.launch {
        val itemOpener = repository.getArticleOpener(itemId = itemId)
        val articleLink = repository.getLink(itemId)
        when {
            ItemOpener.CUSTOM_TAB == itemOpener && articleLink != null -> {
                openInCustomTab(articleLink)
            }

            ItemOpener.DEFAULT_BROWSER == itemOpener && articleLink != null -> {
                openInBrowser(articleLink)
            }

            else -> {
                setCurrentArticle(itemId)
                navigateToArticle()
            }
        }
        markAsRead(itemId)
    }

    fun openArticleInCustomTab(
        itemId: Long,
        openInCustomTab: (String) -> Unit,
        onNoArticleLink: () -> Unit,
    ) = viewModelScope.launch {
        val articleLink = repository.getLink(itemId)
        if (articleLink != null) {
            openInCustomTab(articleLink)
        } else {
            onNoArticleLink()
        }
        markAsRead(itemId)
    }

    fun openArticleInBrowser(
        itemId: Long,
        openInBrowser: (String) -> Unit,
        onNoArticleLink: () -> Unit,
    ) = viewModelScope.launch {
        val articleLink = repository.getLink(itemId)
        if (articleLink != null) {
            openInBrowser(articleLink)
        } else {
            onNoArticleLink()
        }
        markAsRead(itemId)
    }

    fun openArticleInReader(
        itemId: Long,
        navigateToArticle: () -> Unit,
    ) {
        setCurrentArticle(itemId)
        navigateToArticle()
        markAsRead(itemId)
    }

    val viewState: StateFlow<FeedScreenViewState> =
        combine(
            // 0
            repository.showFab,
            repository.showThumbnails,
            repository.currentTheme,
            repository.currentlySyncing,
            repository.feedItemStyle,
            // 5
            repository.expandedTags,
            toolbarVisible,
            visibleFeedItemCount,
            screenTitleForCurrentFeedOrTag,
            editDialogVisible,
            // 10
            deleteDialogVisible,
            visibleFeeds,
            repository.isArticleOpen,
            repository.currentFeedAndTag.map { (feedId, tag) -> FeedOrTag(feedId, tag) },
            ttsStateHolder.ttsState,
            // 15
            repository.swipeAsRead,
            ttsStateHolder.availableLanguages,
            repository.isMarkAsReadOnScroll,
            repository.maxLines,
            filterMenuVisible,
            // 20
            repository.feedListFilter,
            searchBarVisible,
            repository.search,
            repository.showOnlyTitle,
            repository.showReadingTime,
            // 25
            repository.showTitleUnreadCount,
            repository.syncWorkerRunning,
            repository.isOpenDrawerOnFab,
            bergamotModelManager.downloadProgress,
            renameTagDialogVisible,
            podcastPlayerStateHolder.playerState,
            repository.forceSingleColumn,
            repository.lastSyncOutcome,
            // 33
            renameTagTarget,
        ) { params: Array<Any?> ->
            val haveVisibleFeedItems = (params[7] as Int) > 0
            val currentFeedOrTag = params[13] as FeedOrTag
            val ttsState = params[14] as PlaybackStatus
            val podcastPlayerState = params[30] as PodcastPlayerState

            @Suppress("UNCHECKED_CAST")
            FeedState(
                showFab = haveVisibleFeedItems && (params[0] as Boolean),
                showThumbnails = params[1] as Boolean,
                currentTheme = params[2] as ThemeOptions,
                currentlySyncing = (params[26] as Boolean) && (params[3] as Boolean),
                feedItemStyle = params[4] as FeedItemStyle,
                expandedTags = params[5] as Set<String>,
                showToolbarMenu = params[6] as Boolean,
                // 7
                haveVisibleFeedItems = haveVisibleFeedItems,
                feedScreenTitle = params[8] as ScreenTitle,
                showEditDialog = params[9] as Boolean,
                showDeleteDialog = params[10] as Boolean,
                showRenameTagDialog = params[29] as Boolean,
                visibleFeeds = params[11] as List<FeedTitle>,
                isArticleOpen = params[12] as Boolean,
                // 13
                currentFeedOrTag = currentFeedOrTag,
                // 14
                isTTSPlaying = ttsState == PlaybackStatus.PLAYING,
                podcastPlayerState = podcastPlayerState,
                isBottomBarVisible = ttsState != PlaybackStatus.STOPPED || podcastPlayerState.isVisible,
                swipeAsRead = params[15] as SwipeAsRead,
                ttsLanguages = params[16] as List<Locale>,
                markAsReadOnScroll = params[17] as Boolean,
                maxLines = params[18] as Int,
                showFilterMenu = params[19] as Boolean,
                filter = params[20] as FeedListFilter,
                searchBarVisible = (params[22] as String).isNotEmpty() || params[21] as Boolean,
                search = params[22] as String,
                showOnlyTitle = params[23] as Boolean,
                showReadingTime = params[24] as Boolean,
                showTitleUnreadCount = params[25] as Boolean,
                isOpenDrawerOnFab = params[27] as Boolean,
                translationModelDownloadProgress = params[28] as BergamotModelDownloadProgress?,
                forceSingleColumn = params[31] as Boolean,
                lastSyncOutcome = params[32] as SyncOutcome?,
                renameTagTarget = params[33] as String?,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            FeedState(),
        )

    fun ttsStop() {
        ttsStateHolder.stop()
    }

    fun podcastPlay() {
        podcastPlayerStateHolder.play()
    }

    fun podcastPause() {
        podcastPlayerStateHolder.pause()
    }

    fun hidePodcastControls() = podcastPlayerStateHolder.hideControls()

    fun podcastStop() {
        podcastPlayerStateHolder.stop()
    }

    fun podcastSeekBy(deltaMillis: Int) {
        podcastPlayerStateHolder.seekBy(deltaMillis)
    }

    fun podcastSeekTo(positionMillis: Int) {
        podcastPlayerStateHolder.seekTo(positionMillis)
    }

    fun ttsPause() {
        ttsStateHolder.pause()
    }

    fun ttsSkipNext() {
        ttsStateHolder.skipNext()
    }

    fun ttsOnSelectLanguage(lang: LocaleOverride) {
        ttsStateHolder.setLanguage(lang)
    }

    fun ttsPlay() {
        podcastPlayerStateHolder.stop()
        viewModelScope.launch(Dispatchers.IO) {
            val article =
                repository.getCurrentArticle()
                    ?: return@launch
            if (ttsStateHolder.resumeIfPausedOn(article.id)) {
                return@launch
            }
            val isFullText = repository.shouldDisplayFullTextForItemByDefault(article.id)
            val textToRead =
                when (isFullText) {
                    false ->
                        Either.catching(
                            onCatch = {
                                when (it) {
                                    is FileNotFoundException -> TTSFileNotFound
                                    else -> TTSUnknownError
                                }
                            },
                        ) {
                            blobInputStream(article.id, filePathProvider.articleDir).use {
                                htmlToAnnotatedString(
                                    inputStream = it,
                                    baseUrl = article.feedUrl.toString(),
                                )
                            }
                        }

                    true ->
                        Either.catching(
                            onCatch = {
                                when (it) {
                                    is FileNotFoundException -> TTSFileNotFound
                                    else -> TTSUnknownError
                                }
                            },
                        ) {
                            blobFullInputStream(
                                article.id,
                                filePathProvider.fullArticleDir,
                            ).use {
                                htmlToAnnotatedString(
                                    inputStream = it,
                                    baseUrl = article.feedUrl.toString(),
                                )
                            }
                        }
                }

            // TODO show error some message
            textToRead.onRight {
                ttsStateHolder.tts(
                    textArray = it,
                    useDetectLanguage = repository.useDetectLanguage.value,
                    articleId = article.id,
                    title = article.plainTitle,
                    author = article.author.orEmpty(),
                    feedTitle = article.feedDisplayTitle,
                )
            }
        }
    }

    override fun setSaved(value: Boolean) {
        repository.setFeedListFilterSaved(value)
    }

    override fun setRecentlyRead(value: Boolean) {
        repository.setFeedListFilterRecentlyRead(value)
    }

    override fun setRead(value: Boolean) {
        repository.setFeedListFilterRead(value)
    }
}

@Immutable
data class FeedState(
    override val currentFeedOrTag: FeedOrTag = FeedOrTag(ID_UNSET, ""),
    override val showFab: Boolean = true,
    override val showThumbnails: Boolean = true,
    override val currentTheme: ThemeOptions = ThemeOptions.SYSTEM,
    override val currentlySyncing: Boolean = false,
    // Defaults to empty string to avoid rendering until loading complete
    override val feedScreenTitle: ScreenTitle = ScreenTitle("", FeedType.FEED, 0),
    override val visibleFeeds: List<FeedTitle> = emptyList(),
    override val feedItemStyle: FeedItemStyle = FeedItemStyle.CARD,
    override val expandedTags: Set<String> = emptySet(),
    override val isBottomBarVisible: Boolean = false,
    override val isTTSPlaying: Boolean = false,
    override val podcastPlayerState: PodcastPlayerState = PodcastPlayerState(),
    override val ttsLanguages: List<Locale> = emptyList(),
    override val showToolbarMenu: Boolean = false,
    override val showDeleteDialog: Boolean = false,
    override val showEditDialog: Boolean = false,
    override val showRenameTagDialog: Boolean = false,
    // Defaults to true so empty screen doesn't appear before load
    override val haveVisibleFeedItems: Boolean = true,
    override val swipeAsRead: SwipeAsRead = SwipeAsRead.ONLY_FROM_END,
    override val markAsReadOnScroll: Boolean = false,
    override val maxLines: Int = 2,
    override val showOnlyTitle: Boolean = false,
    override val showReadingTime: Boolean = false,
    override val showFilterMenu: Boolean = false,
    override val filter: FeedListFilter = emptyFeedListFilter,
    val isArticleOpen: Boolean = false,
    override val searchBarVisible: Boolean = false,
    override val search: String = "",
    override val showTitleUnreadCount: Boolean = false,
    override val isOpenDrawerOnFab: Boolean = false,
    override val translationModelDownloadProgress: BergamotModelDownloadProgress? = null,
    override val forceSingleColumn: Boolean = false,
    override val lastSyncOutcome: SyncOutcome? = null,
    override val renameTagTarget: String? = null,
) : FeedScreenViewState

@Immutable
interface FeedScreenViewState {
    val currentFeedOrTag: FeedOrTag
    val showFab: Boolean
    val showThumbnails: Boolean
    val currentTheme: ThemeOptions
    val currentlySyncing: Boolean
    val feedScreenTitle: ScreenTitle
    val visibleFeeds: List<FeedTitle>
    val feedItemStyle: FeedItemStyle
    val expandedTags: Set<String>
    val isBottomBarVisible: Boolean
    val isTTSPlaying: Boolean
    val podcastPlayerState: PodcastPlayerState
    val ttsLanguages: List<Locale>
    val showToolbarMenu: Boolean
    val showDeleteDialog: Boolean
    val showEditDialog: Boolean
    val showRenameTagDialog: Boolean
    val haveVisibleFeedItems: Boolean
    val swipeAsRead: SwipeAsRead
    val markAsReadOnScroll: Boolean
    val maxLines: Int
    val showOnlyTitle: Boolean
    val showReadingTime: Boolean
    val filter: FeedListFilter
    val showFilterMenu: Boolean
    val searchBarVisible: Boolean
    val search: String
    val showTitleUnreadCount: Boolean
    val isOpenDrawerOnFab: Boolean
    val translationModelDownloadProgress: BergamotModelDownloadProgress?
    val forceSingleColumn: Boolean
    val lastSyncOutcome: SyncOutcome?
    val renameTagTarget: String?
}

private data class FeedCardTranslationConfig(
    val enabled: Boolean,
    val settings: OpenAISettings,
    val targetLanguage: String,
)

@Immutable
class TranslatedFeedCards internal constructor(
    val generation: Int = 0,
    private val items: Map<FeedCardSource, FeedListItem> = emptyMap(),
) {
    fun merge(item: FeedListItem): FeedListItem =
        items[FeedCardSource.from(item)]?.let { translatedItem ->
            item.copy(
                title = translatedItem.title.ifBlank { item.title },
                snippet = translatedItem.snippet.ifBlank { item.snippet },
            )
        } ?: item
}

private fun FeedCardTranslationConfig.isActive(): Boolean = enabled && settings.canUseAsTranslationApi && targetLanguage.isNotBlank()

private data class FeedCardTranslationRequest(
    val itemId: Long,
    val sourceTitle: String,
    val sourceSnippet: String,
    val settings: OpenAISettings,
    val targetLanguage: String,
)

private data class FeedCardTranslationEntry(
    val item: FeedListItem,
    val isComplete: Boolean,
)

internal data class FeedCardSource(
    val itemId: Long,
    val title: String,
    val snippet: String,
) {
    companion object {
        fun from(item: FeedListItem): FeedCardSource =
            FeedCardSource(
                itemId = item.id,
                title = item.title,
                snippet = item.snippet,
            )
    }
}

@Immutable
interface FeedListFilter {
    val unread: Boolean
    val saved: Boolean
    val recentlyRead: Boolean
    val read: Boolean
}

val emptyFeedListFilter =
    object : FeedListFilter {
        override val unread: Boolean = true
        override val saved: Boolean = false
        override val recentlyRead: Boolean = false
        override val read: Boolean = false
    }

@Immutable
interface FeedListFilterCallback {
    fun setSaved(value: Boolean)

    fun setRecentlyRead(value: Boolean)

    fun setRead(value: Boolean)
}

val FeedListFilter.onlyUnread: Boolean
    get() = unread && !saved && !recentlyRead && !read

val FeedListFilter.onlyUnreadAndSaved: Boolean
    get() = unread && saved && !recentlyRead && !read
