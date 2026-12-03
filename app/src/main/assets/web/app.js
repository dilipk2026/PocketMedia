document.addEventListener('DOMContentLoaded', async () => {
    // Auth Check
    const userInfo = await Auth.checkAuth();
    if (!userInfo) {
        window.location.href = 'login.html';
        return;
    }

    // Apply Website Settings Customization
    await applyWebsiteSettings();

    // Theme Toggle
    const themeBtn = document.getElementById('theme-toggle-btn');
    if (themeBtn) {
        const savedTheme = localStorage.getItem('pocketmedia_theme');
        if (savedTheme === 'light') {
            document.body.classList.remove('dark-theme');
            document.body.classList.add('light-theme');
            themeBtn.textContent = '☀️';
        }

        themeBtn.addEventListener('click', () => {
            if (document.body.classList.contains('light-theme')) {
                document.body.classList.remove('light-theme');
                document.body.classList.add('dark-theme');
                themeBtn.textContent = '🌙';
                localStorage.setItem('pocketmedia_theme', 'dark');
            } else {
                document.body.classList.remove('dark-theme');
                document.body.classList.add('light-theme');
                themeBtn.textContent = '☀️';
                localStorage.setItem('pocketmedia_theme', 'light');
            }
        });
    }

    // Populate user badge and info
    const badge = document.getElementById('user-badge');
    if (badge) badge.textContent = userInfo.displayName + ' (' + userInfo.role + ')';

    document.getElementById('stat-role').textContent = userInfo.role;
    document.getElementById('stat-device').textContent = userInfo.deviceLabel;

    // Logout
    document.getElementById('logout-btn').addEventListener('click', () => Auth.logout());

    // Navigation Tabs
    const navButtons = document.querySelectorAll('.nav-btn');
    const tabPanes = document.querySelectorAll('.tab-pane');

    navButtons.forEach(btn => {
        btn.addEventListener('click', () => {
            navButtons.forEach(b => b.classList.remove('active'));
            tabPanes.forEach(p => p.classList.add('hidden'));

            btn.classList.add('active');
            const targetId = btn.getAttribute('data-tab');
            const targetPane = document.getElementById(targetId);
            if (targetPane) targetPane.classList.remove('hidden');

            loadTabContent(targetId);
        });
    });

    // Select Mode Toggle
    let isSelectMode = false;
    const selectBtn = document.getElementById('select-mode-btn');
    if (selectBtn) {
        selectBtn.addEventListener('click', () => {
            isSelectMode = !isSelectMode;
            selectBtn.textContent = isSelectMode ? 'Cancel Selection' : 'Select Files';
            refreshCurrentTab();
        });
    }

    // Search Input
    const searchInput = document.getElementById('search-input');
    if (searchInput) {
        let debounceTimeout;
        searchInput.addEventListener('input', () => {
            clearTimeout(debounceTimeout);
            debounceTimeout = setTimeout(() => {
                refreshCurrentTab();
            }, 300);
        });
    }

    // Clear History Button
    const clearHistoryBtn = document.getElementById('clear-history-btn');
    if (clearHistoryBtn) {
        clearHistoryBtn.addEventListener('click', async () => {
            const token = Auth.getToken();
            await fetch('/api/history/clear', {
                method: 'POST',
                headers: { 'Authorization': 'Bearer ' + token }
            });
            loadTabContent('history-tab');
        });
    }

    // Modal Close & Navigation
    const modalClose = document.getElementById('modal-close');
    const modalPrev = document.getElementById('modal-prev');
    const modalNext = document.getElementById('modal-next');
    const modal = document.getElementById('preview-modal');

    if (modalClose && modal) {
        const closeModal = () => {
            modal.classList.add('hidden');
            const video = modal.querySelector('video');
            if (video) video.pause();
        };

        modalClose.addEventListener('click', closeModal);

        if (modalPrev) modalPrev.addEventListener('click', () => Gallery.navigatePreview(-1));
        if (modalNext) modalNext.addEventListener('click', () => Gallery.navigatePreview(1));

        document.addEventListener('keydown', (e) => {
            if (!modal.classList.contains('hidden')) {
                if (e.key === 'Escape') closeModal();
                if (e.key === 'ArrowLeft') Gallery.navigatePreview(-1);
                if (e.key === 'ArrowRight') Gallery.navigatePreview(1);
            }
        });
    }

    // Download ZIP
    const dlSelectedBtn = document.getElementById('download-selected-btn');
    if (dlSelectedBtn) {
        dlSelectedBtn.addEventListener('click', () => Downloads.downloadSelectedZip());
    }

    const clearSelBtn = document.getElementById('clear-selection-btn');
    if (clearSelBtn) {
        clearSelBtn.addEventListener('click', () => {
            Downloads.clearSelection();
            refreshCurrentTab();
        });
    }

    // Initial Load
    await loadTabContent('photos-tab');
    await loadSystemStats();

    async function applyWebsiteSettings() {
        try {
            const res = await fetch('/api/settings');
            if (res.ok) {
                const resJson = await res.json();
                const settings = resJson.data || resJson;
                if (settings.websiteTitle) {
                    const pageTitle = document.getElementById('page-title');
                    const headerTitle = document.getElementById('header-title');
                    if (pageTitle) pageTitle.textContent = settings.websiteTitle;
                    if (headerTitle) headerTitle.textContent = settings.websiteTitle;
                }
                if (settings.accentColor) {
                    document.documentElement.style.setProperty('--accent-color', settings.accentColor);
                }
            }
        } catch (e) {}
    }

    async function loadTabContent(tabId) {
        const query = searchInput ? searchInput.value.trim() : '';

        if (tabId === 'photos-tab') {
            const photos = await Gallery.loadMedia('IMAGE', query);
            const empty = document.getElementById('photos-empty');
            if (photos.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Gallery.renderGrid('photos-grid', photos, isSelectMode);
        } else if (tabId === 'videos-tab') {
            const videos = await Gallery.loadMedia('VIDEO', query);
            const empty = document.getElementById('videos-empty');
            if (videos.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Gallery.renderGrid('videos-grid', videos, isSelectMode);
        } else if (tabId === 'music-tab') {
            const music = await Gallery.loadMedia('AUDIO', query);
            const empty = document.getElementById('music-empty');
            if (music.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Gallery.renderGrid('music-grid', music, isSelectMode);
        } else if (tabId === 'favorites-tab') {
            const favorites = await Gallery.loadFavorites();
            const empty = document.getElementById('favorites-empty');
            if (favorites.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Gallery.renderGrid('favorites-grid', favorites, isSelectMode);
        } else if (tabId === 'history-tab') {
            const history = await Gallery.loadHistory();
            const empty = document.getElementById('history-empty');
            if (history.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Gallery.renderGrid('history-grid', history, isSelectMode);
        } else if (tabId === 'duplicates-tab') {
            const groups = await Gallery.loadDuplicates();
            const empty = document.getElementById('duplicates-empty');
            if (groups.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Gallery.renderDuplicates('duplicates-list', groups);
        } else if (tabId === 'folders-tab') {
            const folders = await Folders.loadFolders();
            const empty = document.getElementById('folders-empty');
            if (folders.length === 0) {
                if (empty) empty.classList.remove('hidden');
            } else {
                if (empty) empty.classList.add('hidden');
            }
            Folders.renderFolders('folders-list');
        } else if (tabId === 'downloads-tab') {
            Downloads.updateUi();
        } else if (tabId === 'info-tab') {
            await loadSystemStats();
        }
    }

    function refreshCurrentTab() {
        const activeNav = document.querySelector('.nav-btn.active');
        if (activeNav) {
            loadTabContent(activeNav.getAttribute('data-tab'));
        }
    }

    async function loadSystemStats() {
        const token = Auth.getToken();
        try {
            const res = await fetch('/api/stats', {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (res.ok) {
                const resJson = await res.json();
                const data = resJson.data || resJson;
                document.getElementById('stat-photos').textContent = data.totalPhotos || 0;
                document.getElementById('stat-videos').textContent = data.totalVideos || 0;
                document.getElementById('stat-speed').textContent = Gallery.formatSize(data.currentSpeedBytesPerSec || 0) + '/s';
                document.getElementById('stat-transferred').textContent = Gallery.formatSize(data.totalBytesTransferred || 0);
            }
        } catch (e) {}
    }
});
