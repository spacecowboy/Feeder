package com.nononsenseapps.feeder.archmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.paging.PagingData
import com.nononsenseapps.feeder.ApplicationCoroutineScope
import com.nononsenseapps.feeder.background.runOnceBlocklistUpdate
import com.nononsenseapps.feeder.background.runOnceRssSync
import com.nononsenseapps.feeder.background.runOnceSyncChainSendRead
import com.nononsenseapps.feeder.background.schedulePeriodicRssSync
import com.nononsenseapps.feeder.db.room.Feed
import com.nononsenseapps.feeder.db.room.FeedDisplayItem
import com.nononsenseapps.feeder.db.room.FeedForSettings
import com.nononsenseapps.feeder.db.room.FeedItem
import com.nononsenseapps.feeder.db.room.FeedItemCursor
import com.nononsenseapps.feeder.db.room.FeedItemForReadMark
import com.nononsenseapps.feeder.db.room.FeedItemIdWithLink
import com.nononsenseapps.feeder.db.room.FeedItemWithFeed
import com.nononsenseapps.feeder.db.room.FeedTitle
import com.nononsenseapps.feeder.db.room.Folder
import com.nononsenseapps.feeder.db.room.FolderDisplayItem
import com.nononsenseapps.feeder.db.room.ID_ALL_FEEDS
import com.nononsenseapps.feeder.db.room.ID_SAVED_ARTICLES
import com.nononsenseapps.feeder.db.room.ID_UNSET
import com.nononsenseapps.feeder.db.room.RemoteFeed
import com.nononsenseapps.feeder.db.room.SelectableFolder
import com.nononsenseapps.feeder.db.room.SyncDevice
import com.nononsenseapps.feeder.db.room.SyncRemote
import com.nononsenseapps.feeder.model.FeedUnreadCount
import com.nononsenseapps.feeder.model.ThumbnailImage
import com.nononsenseapps.feeder.sync.DeviceListResponse
import com.nononsenseapps.feeder.sync.ErrorResponse
import com.nononsenseapps.feeder.sync.SyncRestClient
import com.nononsenseapps.feeder.ui.compose.feed.FeedListItem
import com.nononsenseapps.feeder.ui.compose.feedarticle.FeedListFilter
import com.nononsenseapps.feeder.ui.compose.feedarticle.emptyFeedListFilter
import com.nononsenseapps.feeder.ui.compose.settings.FontSelection
import com.nononsenseapps.feeder.util.Either
import com.nononsenseapps.feeder.util.addDynamicShortcutToFeed
import com.nononsenseapps.feeder.util.reportShortcutToFeedUsed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.net.URL
import java.time.Instant
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class Repository(
    override val di: DI,
) : DIAware {
    private val settingsStore: SettingsStore by instance()
    private val sessionStore: SessionStore by instance()
    private val feedItemStore: FeedItemStore by instance()
    private val feedStore: FeedStore by instance()
    private val androidSystemStore: AndroidSystemStore by instance()
    private val applicationCoroutineScope: ApplicationCoroutineScope by instance()
    private val application: Application by instance()
    private val syncRemoteStore: SyncRemoteStore by instance()
    private val syncClient: SyncRestClient by instance()
    private val fontStore: FontStore by instance()
    private val folderStore: FolderStore by instance()

    init {
        addFeederNewsIfInitialStart()
    }

    private fun addFeederNewsIfInitialStart() {
        if (!settingsStore.addedFeederNews.value) {
            applicationCoroutineScope.launch {
                val feedId =
                    feedStore.upsertFeed(
                        Feed(
                            title = "Feeder News",
                            url = URL("https://news.nononsenseapps.com/index.atom"),
                        ),
                    )
                settingsStore.setAddedFeederNews(true)
                runOnceRssSync(
                    di = di,
                    feedId = feedId,
                    triggeredByUser = false,
                )
            }
        }
    }

    val minReadTime: StateFlow<Instant> = settingsStore.minReadTime

    fun setMinReadTime(value: Instant) = settingsStore.setMinReadTime(value)

    val currentFeedAndFolder: StateFlow<Pair<Long, Long>> = settingsStore.currentFeedAndFolder

    val currentWidgetFeedAndFolder: StateFlow<Pair<Long, Long>> = settingsStore.currentWidgetFeedAndFolder

    fun getUnreadCount(
        feedId: Long,
        folderId: Long = ID_UNSET,
    ) = feedItemStore.getFeedItemCountRaw(
        feedId = feedId,
        folderId = folderId,
        minReadTime = Instant.now(),
        filter = emptyFeedListFilter,
        search = "",
    )

    fun setCurrentFeedAndFolder(
        feedId: Long,
        folderId: Long,
    ) {
        if (feedId > ID_UNSET) {
            applicationCoroutineScope.launch {
                application.apply {
                    addDynamicShortcutToFeed(
                        feedStore.getDisplayTitle(feedId) ?: "",
                        feedId,
                        null,
                    )
                    // Report shortcut usage
                    reportShortcutToFeedUsed(feedId)
                }
            }
        }
        if (settingsStore.setCurrentFeedAndFolder(feedId, folderId)) {
            setMinReadTime(Instant.now())
        }
    }

    fun setCurrentWidgetFeedAndFolder(
        feedId: Long,
        folderId: Long,
    ) {
        settingsStore.setCurrentWidgetFeedAndFolder(feedId, folderId)
    }

    val isArticleOpen: StateFlow<Boolean> = settingsStore.isArticleOpen

    fun setIsArticleOpen(open: Boolean) {
        settingsStore.setIsArticleOpen(open)
    }

    val isMarkAsReadOnScroll: StateFlow<Boolean> = settingsStore.isMarkAsReadOnScroll

    fun setIsMarkAsReadOnScroll(value: Boolean) {
        settingsStore.setIsMarkAsReadOnScroll(value)
    }

    val maxLines: StateFlow<Int> = settingsStore.maxLines

    fun setMaxLines(value: Int) {
        settingsStore.setMaxLines(value.coerceAtLeast(1))
    }

    val showOnlyTitle: StateFlow<Boolean> = settingsStore.showOnlyTitle

    fun setShowOnlyTitles(value: Boolean) {
        settingsStore.setShowOnlyTitles(value)
    }

    val feedListFilter: StateFlow<FeedListFilter> = settingsStore.feedListFilter

    fun setFeedListFilterSaved(value: Boolean) {
        settingsStore.setFeedListFilterSaved(value)
    }

    fun setFeedListFilterRecentlyRead(value: Boolean) {
        settingsStore.setFeedListFilterRecentlyRead(value)
        // Implies read too
        if (!value) {
            settingsStore.setFeedListFilterRead(false)
        }
    }

    fun setFeedListFilterRead(value: Boolean) {
        settingsStore.setFeedListFilterRead(value)
        // Implies recently read too
        if (value) {
            settingsStore.setFeedListFilterRecentlyRead(true)
        }
    }

    val search: MutableStateFlow<String> = MutableStateFlow("")

    fun searchFor(value: String) = search.update { value }

    val currentArticleId: StateFlow<Long> = settingsStore.currentArticleId

    fun setCurrentArticle(articleId: Long) = settingsStore.setCurrentArticle(articleId)

    suspend fun getCurrentArticle() = feedItemStore.getArticle(currentArticleId.value)

    fun getArticleFlow(itemId: Long): Flow<Article?> =
        feedItemStore
            .getFeedItem(itemId)
            .map { Article(it) }

    val currentTheme: StateFlow<ThemeOptions> = settingsStore.currentTheme

    fun setCurrentTheme(value: ThemeOptions) = settingsStore.setCurrentTheme(value)

    val preferredDarkTheme: StateFlow<DarkThemePreferences> = settingsStore.darkThemePreference

    fun setPreferredDarkTheme(value: DarkThemePreferences) = settingsStore.setDarkThemePreference(value)

    val blockList: Flow<List<String>> = settingsStore.blockListPreference

    suspend fun addBlocklistPattern(pattern: String) {
        settingsStore.addBlocklistPattern(pattern)
        runOnceBlocklistUpdate(di)
    }

    suspend fun removeBlocklistPattern(pattern: String) {
        settingsStore.removeBlocklistPattern(pattern)
        runOnceBlocklistUpdate(di)
    }

    val applyBlocklistToSummaries: StateFlow<Boolean> = settingsStore.applyBlocklistToSummaries

    fun setApplyBlocklistToSummaries(value: Boolean) {
        settingsStore.setApplyBlocklistToSummaries(value)
        runOnceBlocklistUpdate(di)
    }

    val applyBlocklistToLinks: StateFlow<Boolean> = settingsStore.applyBlocklistToLinks

    fun setApplyBlocklistToLinks(value: Boolean) {
        settingsStore.setApplyBlocklistToLinks(value)
        runOnceBlocklistUpdate(di)
    }

    suspend fun setBlockStatusForNewInFeed(
        feedId: Long,
        blockTime: Instant,
    ) {
        feedItemStore.setBlockStatusForNewInFeed(feedId, blockTime)
    }

    val currentSorting: StateFlow<SortingOptions> = settingsStore.currentSorting

    fun setCurrentSorting(value: SortingOptions) = settingsStore.setCurrentSorting(value)

    val showFab: StateFlow<Boolean> = settingsStore.showFab

    fun setShowFab(value: Boolean) = settingsStore.setShowFab(value)

    val feedItemStyle: StateFlow<FeedItemStyle> = settingsStore.feedItemStyle

    fun setFeedItemStyle(value: FeedItemStyle) = settingsStore.setFeedItemStyle(value)

    val swipeAsRead: StateFlow<SwipeAsRead> = settingsStore.swipeAsRead

    fun setSwipeAsRead(value: SwipeAsRead) = settingsStore.setSwipeAsRead(value)

    val syncOnResume: StateFlow<Boolean> = settingsStore.syncOnResume

    fun setSyncOnResume(value: Boolean) = settingsStore.setSyncOnResume(value)

    val syncOnlyOnWifi: StateFlow<Boolean> = settingsStore.syncOnlyOnWifi

    fun setSyncOnlyOnWifi(value: Boolean) = settingsStore.setSyncOnlyOnWifi(value)

    val syncOnlyWhenCharging: StateFlow<Boolean> = settingsStore.syncOnlyWhenCharging

    fun setSyncOnlyWhenCharging(value: Boolean) = settingsStore.setSyncOnlyWhenCharging(value)

    val loadImageOnlyOnWifi = settingsStore.loadImageOnlyOnWifi

    fun setLoadImageOnlyOnWifi(value: Boolean) = settingsStore.setLoadImageOnlyOnWifi(value)

    val showThumbnails = settingsStore.showThumbnails

    fun setShowThumbnails(value: Boolean) = settingsStore.setShowThumbnails(value)

    val useDetectLanguage = settingsStore.useDetectLanguage

    fun setUseDetectLanguage(value: Boolean) = settingsStore.setUseDetectLanguage(value)

    val useDynamicTheme = settingsStore.useDynamicTheme

    fun setUseDynamicTheme(value: Boolean) = settingsStore.setUseDynamicTheme(value)

    val textScale = settingsStore.textScale

    fun setTextScale(value: Float) = settingsStore.setTextScale(value)

    val justifyText = settingsStore.justifyText

    fun setJustifyText(value: Boolean) = settingsStore.setJustifyText(value)

    val font = settingsStore.font

    fun setFont(value: FontSelection) = settingsStore.setFont(value)

    suspend fun addFont(uri: Uri): Either<AddFontError, Unit> =
        Either.catching(
            onCatch = { e ->
                Log.e(LOG_TAG, "Failed to add user font", e)
                AddFontError(e)
            },
        ) {
            // Add font to the system
            val userFont = fontStore.addFont(uri)

            // Make it the selected font
            setFont(userFont)
        }

    suspend fun removeFont(font: FontSelection): Either<RemoveFontError, Unit> =
        Either.catching(
            onCatch = { e ->
                Log.e(LOG_TAG, "Failed to remove user font", e)
                RemoveFontError(e)
            },
        ) {
            if (font is FontSelection.UserFont) {
                // Set font to default
                setFont(defaultFont)

                // Now remove the font
                fontStore.removeFont(font)
            }
        }

    val fontOptions = fontStore.fontOptions

    val maximumCountPerFeed = settingsStore.maximumCountPerFeed

    fun setMaxCountPerFeed(value: Int) = settingsStore.setMaxCountPerFeed(value)

    val itemOpener
        get() = settingsStore.itemOpener

    fun setItemOpener(value: ItemOpener) = settingsStore.setItemOpener(value)

    val linkOpener = settingsStore.linkOpener

    fun setLinkOpener(value: LinkOpener) = settingsStore.setLinkOpener(value)

    val useInAppAudioPlayer = settingsStore.useInAppAudioPlayer

    fun setUseInAppAudioPlayer(value: Boolean) = settingsStore.setUseInAppAudioPlayer(value)

    val syncFrequency = settingsStore.syncFrequency

    fun setSyncFrequency(value: SyncFrequency) = settingsStore.setSyncFrequency(value)

    val resumeTime: StateFlow<Instant> = sessionStore.resumeTime

    fun setResumeTime(value: Instant) {
        sessionStore.setResumeTime(value)
    }

    val openAISettings = settingsStore.openAiSettings

    fun setOpenAiSettings(value: OpenAISettings) = settingsStore.setOpenAiSettings(value)

    val translationApiSettings = settingsStore.translationApiSettings

    fun setTranslationApiSettings(value: TranslationApiSettings) = settingsStore.setTranslationApiSettings(value)

    val preferredTranslationLanguage = settingsStore.preferredTranslationLanguage

    fun setPreferredTranslationLanguage(value: String) = settingsStore.setPreferredTranslationLanguage(value)

    val translateArticlePreviewsByDefault = settingsStore.translateArticlePreviewsByDefault

    fun setTranslateArticlePreviewsByDefault(value: Boolean) = settingsStore.setTranslateArticlePreviewsByDefault(value)

    val translateArticlesByDefault = settingsStore.translateArticlesByDefault

    fun setTranslateArticlesByDefault(value: Boolean) = settingsStore.setTranslateArticlesByDefault(value)

    val showTitleUnreadCount = settingsStore.showTitleUnreadCount

    fun setShowTitleUnreadCount(value: Boolean) = settingsStore.setShowTitleUnreadCount(value)

    val isOpenDrawerOnFab = settingsStore.openDrawerOnFab

    fun setOpenDrawerOnFab(value: Boolean) = settingsStore.setOpenDrawerOnFab(value)

    val forceSingleColumn = settingsStore.forceSingleColumn

    fun setForceSingleColumn(value: Boolean) = settingsStore.setForceSingleColumn(value)

    /**
     * Returns true if the latest sync timestamp is within the last 10 seconds
     */
    val currentlySyncing: Flow<Boolean>
        get() =
            feedStore
                .getCurrentlySyncingLatestTimestamp()
                .mapLatest { value ->
                    (value ?: Instant.EPOCH).isAfter(Instant.now().minusSeconds(10))
                }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getCurrentFeedListItems(): Flow<PagingData<FeedListItem>> =
        combine(
            currentFeedAndFolder,
            minReadTime,
            currentSorting,
            feedListFilter,
            search,
        ) { feedAndFolder, minReadTime, currentSorting, feedListFilter, search ->
            val (feedId, folderId) = feedAndFolder
            FeedListArgs(
                feedId = feedId,
                folderId = folderId,
                minReadTime =
                    when (feedId) {
                        ID_SAVED_ARTICLES -> Instant.EPOCH
                        else -> minReadTime
                    },
                newestFirst = currentSorting == SortingOptions.NEWEST_FIRST,
                filter = feedListFilter,
                search = search,
            )
        }.flatMapLatest {
            feedItemStore.getPagedFeedItemsRaw(
                feedId = it.feedId,
                folderId = it.folderId,
                minReadTime = it.minReadTime,
                newestFirst = it.newestFirst,
                filter = it.filter,
                search = it.search,
            )
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getCurrentWidgetFeedListItems(): Flow<List<FeedListItem>> =
        currentWidgetFeedAndFolder.flatMapLatest { (feedId, folderId) ->
            feedItemStore.getWidgetFeedListItems(feedId = feedId, folderId = folderId)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getCurrentFeedListVisibleItemCount(): Flow<Int> =
        combine(
            currentFeedAndFolder,
            minReadTime,
            feedListFilter,
            search,
        ) { feedAndFolder, minReadTime, feedListFilter, search ->
            val (feedId, folderId) = feedAndFolder
            FeedListArgs(
                feedId = feedId,
                folderId = folderId,
                minReadTime =
                    when (feedId) {
                        ID_SAVED_ARTICLES -> Instant.EPOCH
                        else -> minReadTime
                    },
                newestFirst = false,
                filter = feedListFilter,
                search = search,
            )
        }.flatMapLatest {
            feedItemStore.getFeedItemCountRaw(
                feedId = it.feedId,
                folderId = it.folderId,
                minReadTime = it.minReadTime,
                filter = it.filter,
                search = it.search,
            )
        }

    val currentArticle: Flow<Article> =
        currentArticleId
            .flatMapLatest { itemId ->
                feedItemStore.getFeedItem(itemId)
            }.mapLatest { item ->
                Article(item = item)
            }

    suspend fun getFeed(feedId: Long): Feed? = feedStore.getFeed(feedId)

    suspend fun getFeed(url: URL): Feed? = feedStore.getFeed(url)

    suspend fun saveFeed(feed: Feed): Long = feedStore.saveFeed(feed)

    suspend fun setBookmarked(
        itemId: Long,
        bookmarked: Boolean,
    ) = feedItemStore.setBookmarked(itemId = itemId, bookmarked = bookmarked)

    suspend fun markAsNotified(itemIds: List<Long>) = feedItemStore.markAsNotified(itemIds)

    suspend fun toggleNotifications(
        feedId: Long,
        value: Boolean,
    ) = feedStore.toggleNotifications(feedId, value)

    val feedNotificationSettings: Flow<List<FeedForSettings>> = feedStore.feedForSettings

    suspend fun markAsReadAndNotified(
        itemId: Long,
        readTimeBeforeMinReadTime: Boolean = false,
    ) {
        minReadTime.value.let { minReadTimeValue ->
            if (readTimeBeforeMinReadTime && minReadTimeValue.isAfter(Instant.EPOCH)) {
                // If read time is not EPOCH, one second before so swipe can get rid of it
                feedItemStore.markAsReadAndNotifiedAndOverwriteReadTime(
                    itemId,
                    minReadTimeValue.minusSeconds(1),
                )
            } else {
                feedItemStore.markAsReadAndNotified(itemId)
            }
        }
        runOnceSyncChainSendRead(di)
    }

    suspend fun markAsUnread(itemId: Long) {
        feedItemStore.markAsUnread(itemId)
        syncRemoteStore.setNotSynced(itemId)
    }

    suspend fun shouldDisplayFullTextForItemByDefault(itemId: Long): Boolean = feedItemStore.getFullTextByDefault(itemId)

    suspend fun getLink(itemId: Long): String? = feedItemStore.getLink(itemId)

    suspend fun getArticleOpener(itemId: Long): ItemOpener =
        when (feedItemStore.getArticleOpener(itemId)) {
            PREF_VAL_OPEN_WITH_BROWSER -> ItemOpener.DEFAULT_BROWSER
            PREF_VAL_OPEN_WITH_CUSTOM_TAB -> ItemOpener.CUSTOM_TAB
            PREF_VAL_OPEN_WITH_READER -> ItemOpener.READER
            else -> itemOpener.value // Global default
        }

    fun getScreenTitleForFeedOrFolder(
        feedId: Long,
        folderId: Long,
    ) = combine(
        getUnreadCount(feedId, folderId),
        when {
            feedId > ID_UNSET -> feedStore.getDisplayTitleFlow(feedId)
            folderId > ID_UNSET -> folderStore.getFolderNameFlow(folderId)
            else -> flowOf(null)
        },
    ) { unreadCount, title ->
        ScreenTitle(
            title = title,
            type =
                when (feedId) {
                    ID_UNSET -> FeedType.FOLDER
                    ID_ALL_FEEDS -> FeedType.ALL_FEEDS
                    ID_SAVED_ARTICLES -> FeedType.SAVED_ARTICLES
                    else -> FeedType.FEED
                },
            unreadCount = unreadCount,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getScreenTitleForCurrentFeedOrFolder(): Flow<ScreenTitle> =
        currentFeedAndFolder.flatMapLatest { (feedId, folderId) ->
            combine(
                getUnreadCount(feedId, folderId),
                when {
                    feedId > ID_UNSET -> feedStore.getDisplayTitleFlow(feedId)
                    folderId > ID_UNSET -> folderStore.getFolderNameFlow(folderId)
                    else -> flowOf(null)
                },
            ) { unreadCount, title ->
                ScreenTitle(
                    title = title,
                    type =
                        when {
                            folderId > ID_UNSET -> FeedType.FOLDER
                            feedId == ID_UNSET || feedId == ID_ALL_FEEDS -> FeedType.ALL_FEEDS
                            feedId == ID_SAVED_ARTICLES -> FeedType.SAVED_ARTICLES
                            else -> FeedType.FEED
                        },
                    unreadCount = unreadCount,
                )
            }
        }

    suspend fun deleteFeeds(feedIds: List<Long>) {
        feedStore.deleteFeeds(feedIds)
        androidSystemStore.removeDynamicShortcuts(feedIds)
        if (currentFeedAndFolder.value.first in feedIds) {
            setCurrentFeedAndFolder(ID_ALL_FEEDS, ID_UNSET)
        }
    }

    suspend fun markAllAsReadInFeedOrFolder(
        feedId: Long,
        folderId: Long,
    ) {
        when {
            feedId > ID_UNSET -> feedItemStore.markAllAsReadInFeed(feedId)
            folderId > ID_UNSET -> feedItemStore.markAllAsReadInFolder(folderId)
            else -> feedItemStore.markAllAsRead()
        }
        runOnceSyncChainSendRead(di)
        setMinReadTime(Instant.now())
    }

    suspend fun markBeforeAsRead(
        cursor: FeedItemCursor,
        feedId: Long,
        folderId: Long,
    ) {
        feedItemStore.markAsReadRaw(
            feedId = feedId,
            folderId = folderId,
            filter = feedListFilter.value,
            search = search.value,
            minReadTime = minReadTime.value,
            descending = SortingOptions.NEWEST_FIRST != currentSorting.value,
            cursor = cursor,
        )
        runOnceSyncChainSendRead(di)
    }

    suspend fun markAfterAsRead(
        cursor: FeedItemCursor,
        feedId: Long,
        folderId: Long,
    ) {
        feedItemStore.markAsReadRaw(
            feedId = feedId,
            folderId = folderId,
            filter = feedListFilter.value,
            search = search.value,
            minReadTime = minReadTime.value,
            descending = SortingOptions.NEWEST_FIRST == currentSorting.value,
            cursor = cursor,
        )
        runOnceSyncChainSendRead(di)
    }

    fun getPagedNavDrawerItems(): Flow<PagingData<FeedUnreadCount>> = feedStore.getPagedNavDrawerItems()

    val getUnreadBookmarksCount
        get() =
            feedItemStore.getFeedItemCountRaw(
                feedId = ID_SAVED_ARTICLES,
                folderId = ID_UNSET,
                minReadTime = Instant.EPOCH,
                filter = emptyFeedListFilter,
                search = "",
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getCurrentlyVisibleFeedTitles(): Flow<List<FeedTitle>> =
        currentFeedAndFolder.flatMapLatest { (feedId, folderId) ->
            feedStore.getFeedTitles(feedId, folderId)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getCurrentFolderId(): Flow<Long?> =
        currentFeedAndFolder.flatMapLatest { (feedId, folderId) ->
            when {
                feedId > ID_UNSET -> feedStore.getFolderIdFlow(feedId)
                folderId > ID_UNSET -> flowOf(folderId)
                else -> flowOf(ID_UNSET)
            }
        }

    fun getFeedTitlesInFolders(folderIds: List<Long>): Flow<List<FeedTitle>> = feedStore.getFeedTitlesInFolders(folderIds)

    fun getFeedDisplayItemsInFolder(folderId: Long): Flow<List<FeedDisplayItem>> = feedStore.getFeedDisplayItemsInFolder(folderId)

    suspend fun setFeedsFolderId(
        feedIds: List<Long>,
        folderId: Long,
        whenModified: Instant = Instant.now(),
    ) {
        feedStore.setFeedsFolderId(feedIds, folderId, whenModified)
        setMinReadTime(Instant.now())
    }

    val allFolders: Flow<List<SelectableFolder>> = folderStore.allFolders

    suspend fun deleteFolder(folderId: Long): Int {
        val subfolders = folderStore.getAllSubfolderIds(folderId)
        val result = folderStore.deleteFolder(folderId)
        if (result > 0 && currentFeedAndFolder.value.second in subfolders) {
            setCurrentFeedAndFolder(ID_ALL_FEEDS, ID_UNSET)
        }
        return result
    }

    suspend fun getFolder(folderId: Long): Folder? = folderStore.getFolder(folderId)

    suspend fun insertOrIgnoreFolder(
        name: String,
        parentId: Long,
    ): Long? = folderStore.insertOrIgnoreFolder(name, parentId)

    fun getFolderNameFlow(folderId: Long): Flow<String?> = folderStore.getFolderNameFlow(folderId)

    suspend fun renameFolder(
        folderId: Long,
        name: String,
    ): Int {
        val result = folderStore.renameFolder(folderId, name)
        if (result > 0) {
            // Update feed modification time so the folder path is updated on synced devices
            feedStore.updateFeedsModDateInFolder(folderId, Instant.now())
        }
        return result
    }

    suspend fun moveFolder(
        folderId: Long,
        targetFolderId: Long,
    ): Int {
        val result = folderStore.moveFolder(folderId, targetFolderId)
        if (result > 0) {
            // Update feed modification time so the folder path is updated on synced devices
            feedStore.updateFeedsModDateInFolder(folderId, Instant.now())
            setMinReadTime(Instant.now())
        }
        return result
    }

    suspend fun toggleFolderExpansion(folderId: Long) = folderStore.toggleFolderExpansion(folderId)

    suspend fun getFolderPathStringList(folderId: Long): List<String> = folderStore.getFolderPathStringList(folderId)

    suspend fun folderPathStringToFolderId(folderPath: List<String>): Long = folderStore.folderPathStringToFolderId(folderPath)

    fun getFolderDisplayItemsPath(folderId: Long): Flow<List<FolderDisplayItem>> = folderStore.getFolderDisplayItemsPath(folderId)

    fun getFolderDisplayItemsInFolder(folderId: Long): Flow<List<FolderDisplayItem>> = folderStore.getFolderDisplayItemsInFolder(folderId)

    fun getFolderNamesFolderCannotBeRenamedTo(folderId: Long): Flow<List<String>> = folderStore.getFolderNamesFolderCannotBeRenamedTo(folderId)

    fun getFolderIdsFoldersCannotBeMovedInto(folderIds: List<Long>): Flow<List<Long>> = folderStore.getFolderIdsFoldersCannotBeMovedInto(folderIds)

    fun ensurePeriodicSyncConfigured() {
        schedulePeriodicRssSync(di = di, replace = false)
    }

    fun getFeedsItemsWithDefaultFullTextNeedingDownload(): Flow<List<FeedItemIdWithLink>> = feedItemStore.getFeedsItemsWithDefaultFullTextNeedingDownload()

    suspend fun markAsFullTextDownloaded(feedItemId: Long) = feedItemStore.markAsFullTextDownloaded(feedItemId)

    fun getFeedItemsNeedingNotifying(): Flow<List<Long>> = feedItemStore.getFeedItemsNeedingNotifying()

    suspend fun remoteMarkAsRead(
        feedUrl: URL,
        articleGuid: String,
    ) {
        // Always write a remoteReadMark - this is part of concurrency mitigation
        syncRemoteStore.addRemoteReadMark(feedUrl = feedUrl, articleGuid = articleGuid)
        // But also try to get an existing ID and set
        feedItemStore.getFeedItemId(feedUrl = feedUrl, articleGuid = articleGuid)?.let { itemId ->
            syncRemoteStore.setSynced(itemId)
            feedItemStore.markAsReadAndNotified(itemId = itemId)
        }
    }

    fun getSyncRemoteFlow(): Flow<SyncRemote?> = syncRemoteStore.getSyncRemoteFlow()

    suspend fun getSyncRemote(): SyncRemote = syncRemoteStore.getSyncRemote()

    suspend fun updateSyncRemote(syncRemote: SyncRemote) {
        syncRemoteStore.updateSyncRemote(syncRemote)
    }

    suspend fun updateSyncRemoteMessageTimestamp(timestamp: Instant) {
        syncRemoteStore.updateSyncRemoteMessageTimestamp(timestamp)
    }

    suspend fun getFeedItemsWithoutSyncedReadMark(): List<FeedItemForReadMark> = syncRemoteStore.getFeedItemsWithoutSyncedReadMark()

    suspend fun setSynced(feedItemId: Long) {
        syncRemoteStore.setSynced(feedItemId)
    }

    suspend fun upsertFeed(feedSql: Feed) = feedStore.upsertFeed(feedSql)

    suspend fun loadFeedItem(
        guid: String,
        feedId: Long,
    ): FeedItem? = feedItemStore.loadFeedItem(guid = guid, feedId = feedId)

    suspend fun loadFeedItems(
        feedId: Long,
        guids: List<String>,
    ): List<FeedItem> = feedItemStore.loadFeedItems(feedId, guids)

    suspend fun upsertFeedItems(
        itemsWithText: List<Pair<FeedItem, String>>,
        block: suspend (FeedItem, String) -> Unit,
    ) {
        feedItemStore.upsertFeedItems(itemsWithText, block)
    }

    suspend fun getItemsToBeCleanedFromFeed(
        feedId: Long,
        keepCount: Int,
    ) = feedItemStore.getItemsToBeCleanedFromFeed(feedId = feedId, keepCount = keepCount)

    suspend fun deleteFeedItems(ids: List<Long>) {
        feedItemStore.deleteFeedItems(ids)
    }

    suspend fun deleteStaleRemoteReadMarks() {
        syncRemoteStore.deleteStaleRemoteReadMarks(Instant.now())
    }

    suspend fun getGuidsWhichAreSyncedAsReadInFeed(feed: Feed) = syncRemoteStore.getGuidsWhichAreSyncedAsReadInFeed(feed.url)

    suspend fun applyRemoteReadMarks() {
        val toBeApplied = syncRemoteStore.getRemoteReadMarksReadyToBeApplied()
        val itemIds = toBeApplied.map { it.feedItemId }
        feedItemStore.markAsRead(itemIds)
        for (itemId in itemIds) {
            syncRemoteStore.setSynced(itemId)
        }
        syncRemoteStore.deleteAppliedRemoteReadMarks(toBeApplied.map { it.id })
        // Remove stale marks for items that are already read so they don't override a
        // deliberate "mark as unread" on the next sync.
        syncRemoteStore.deleteRemoteReadMarksForReadItems()
    }

    suspend fun replaceWithDefaultSyncRemote() {
        syncRemoteStore.replaceWithDefaultSyncRemote()
    }

    fun getDevices(): Flow<List<SyncDevice>> = syncRemoteStore.getDevices()

    suspend fun replaceDevices(devices: List<SyncDevice>) {
        syncRemoteStore.replaceDevices(devices)
    }

    suspend fun getFeedsOrderedByUrl(): List<Feed> = feedStore.getFeedsOrderedByUrl()

    suspend fun getRemotelySeenFeeds(): List<URL> = syncRemoteStore.getRemotelySeenFeeds()

    suspend fun deleteFeed(url: URL) {
        feedStore.deleteFeed(url)
    }

    suspend fun replaceRemoteFeedsWith(remoteFeeds: List<RemoteFeed>) {
        syncRemoteStore.replaceRemoteFeedsWith(remoteFeeds)
    }

    suspend fun updateDeviceList(): Either<ErrorResponse, DeviceListResponse> = syncClient.getDevices()

    suspend fun joinSyncChain(
        syncCode: String,
        secretKey: String,
    ): Either<ErrorResponse, String> =
        syncClient
            .join(syncCode = syncCode, remoteSecretKey = secretKey)
            .onRight {
                syncClient.getDevices()
            }

    suspend fun leaveSyncChain() {
        syncClient
            .leave()
            .onLeft {
                Log.e(LOG_TAG, "leaveSyncChain: ${it.code}, ${it.body}", it.throwable)
            }
    }

    suspend fun removeDevice(deviceId: Long) {
        syncClient
            .removeDevice(deviceId = deviceId)
            .onLeft {
                Log.e(LOG_TAG, "removeDevice: ${it.code}, ${it.body}", it.throwable)
            }
    }

    suspend fun startNewSyncChain(): Either<ErrorResponse, Pair<String, String>> =
        syncClient
            .create()
            .onRight {
                updateDeviceList()
            }.map { syncCode ->
                syncCode to getSyncRemote().secretKey
            }

    suspend fun syncLoadFeedIfStale(
        feedId: Long,
        staleTime: Long,
        retryAfter: Instant,
    ) = feedStore.syncLoadFeedIfStale(feedId = feedId, staleTime = staleTime, retryAfter = retryAfter)

    suspend fun syncLoadFeed(
        feedId: Long,
        retryAfter: Instant,
    ): Feed? = feedStore.syncLoadFeed(feedId = feedId, retryAfter = retryAfter)

    suspend fun syncLoadFeedsIfStale(
        folderId: Long,
        staleTime: Long,
        retryAfter: Instant,
    ) = feedStore.syncLoadFeedsIfStale(folderId = folderId, staleTime = staleTime, retryAfter = retryAfter)

    suspend fun syncLoadFeedsIfStale(
        staleTime: Long,
        retryAfter: Instant,
    ) = feedStore.syncLoadFeedsIfStale(staleTime = staleTime, retryAfter = retryAfter)

    suspend fun syncLoadFeeds(
        folderId: Long,
        retryAfter: Instant,
    ): List<Feed> = feedStore.syncLoadFeeds(folderId = folderId, retryAfter = retryAfter)

    suspend fun syncLoadFeeds(retryAfter: Instant): List<Feed> = feedStore.syncLoadFeeds(retryAfter = retryAfter)

    suspend fun setCurrentlySyncingOn(
        feedId: Long,
        syncing: Boolean,
        lastSync: Instant? = null,
    ) = feedStore.setCurrentlySyncingOn(feedId = feedId, syncing = syncing, lastSync = lastSync)

    val isOpenAdjacent: StateFlow<Boolean> = settingsStore.openAdjacent

    fun setOpenAdjacent(value: Boolean) {
        settingsStore.setOpenAdjacent(value)
    }

    val isPagingMode: StateFlow<Boolean> = settingsStore.isPagingMode

    fun setIsPagingMode(value: Boolean) {
        settingsStore.setIsPagingMode(value)
    }

    val isAnimatedPaging: StateFlow<Boolean> = settingsStore.isAnimatedPaging

    fun setIsAnimatedPaging(value: Boolean) {
        settingsStore.setIsAnimatedPaging(value)
    }

    val showReadingTime: StateFlow<Boolean> = settingsStore.showReadingTime

    fun setShowReadingTime(value: Boolean) {
        settingsStore.setShowReadingTime(value)
    }

    suspend fun updateWordCountFull(
        id: Long,
        wordCount: Int,
    ) {
        feedItemStore.updateWordCountFull(id, wordCount)
    }

    suspend fun duplicateStoryExists(
        id: Long,
        title: String,
        link: String?,
    ): Boolean = feedItemStore.duplicateStoryExists(id = id, title = title, link = link)

    val syncWorkerRunning: StateFlow<Boolean> = sessionStore.syncWorkerRunning

    fun setSyncWorkerRunning(running: Boolean) {
        sessionStore.setSyncWorkerRunning(running)
    }

    val lastSyncOutcome: StateFlow<SyncOutcome?> = sessionStore.lastSyncOutcome

    fun setLastSyncOutcome(outcome: SyncOutcome?) {
        sessionStore.setLastSyncOutcome(outcome)
    }

    val isSyncChainConfigured: Boolean
        get() = syncClient.isConfigured

    /**
     * Set the retry after time for feeds with the given base URL.
     *
     * If a retry after time is already set, the new time will only be set if it is later than the
     * current value.
     */
    suspend fun setRetryAfterForFeedsWithBaseUrl(
        host: String,
        retryAfter: Instant,
    ) {
        feedStore.setRetryAfterForFeedsWithBaseUrl(host = host, retryAfter = retryAfter)
    }

    companion object {
        private const val LOG_TAG = "FEEDER_REPO"
    }
}

private data class FeedListArgs(
    val feedId: Long,
    val folderId: Long,
    val newestFirst: Boolean,
    val minReadTime: Instant,
    val filter: FeedListFilter,
    val search: String,
)

// Wrapper class because flow combine doesn't like nulls
@Immutable
data class ScreenTitle(
    val title: String?,
    val type: FeedType,
    val unreadCount: Int,
)

enum class FeedType {
    FEED,
    FOLDER,
    SAVED_ARTICLES,
    ALL_FEEDS,
}

@Immutable
data class Enclosure(
    val present: Boolean = false,
    val link: String = "",
    val name: String = "",
    val type: String = "",
)

val Enclosure.isImage: Boolean
    get() = type.startsWith("image/")

@Immutable
data class Article(
    val item: FeedItemWithFeed?,
) {
    val id: Long = item?.id ?: ID_UNSET
    val link: String? = item?.link
    val feedDisplayTitle: String = item?.feedDisplayTitle ?: ""
    val title: String = item?.plainTitle ?: ""
    val snippet: String = item?.plainSnippet ?: ""
    val enclosure: Enclosure =
        item?.enclosureLink?.let { link ->
            Enclosure(
                present = true,
                link = link,
                name = item.enclosureFilename ?: "",
                type = item.enclosureType ?: "",
            )
        } ?: Enclosure(
            present = false,
        )
    val author: String? = item?.author
    val pubDate: ZonedDateTime? = item?.pubDate
    val feedId: Long = item?.feedId ?: ID_UNSET
    val feedUrl: String? = item?.feedUrl?.toString()
    val bookmarked: Boolean = item?.bookmarked ?: false
    val fullTextByDefault: Boolean = item?.fullTextByDefault ?: false
    val wordCount: Int = item?.wordCount ?: 0
    val wordCountFull: Int = item?.wordCountFull ?: 0
    val image: ThumbnailImage? = item?.thumbnailImage
    val isUnread: Boolean = item?.readTime == null
}

enum class TextToDisplay {
    CONTENT,
    LOADING_FULLTEXT,
    FAILED_TO_LOAD_FULLTEXT,
    FAILED_MISSING_BODY,
    FAILED_MISSING_LINK,
    FAILED_NOT_HTML,
    FAILED_FULLTEXT_TOO_LARGE,
}
