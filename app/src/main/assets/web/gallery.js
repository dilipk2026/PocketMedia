const Gallery = {
    mediaItems: [],
    currentIndex: -1,
    activeVideoElement: null,
    historySaveTimeout: null,

    async loadMedia(type = '', query = '', folderId = '') {
        const token = Auth.getToken();
        let url = `/api/media?limit=200`;
        if (type) url += `&type=${type}`;
        if (query) url += `&query=${encodeURIComponent(query)}`;
        if (folderId) url += `&folderId=${folderId}`;

        try {
            const res = await fetch(url, {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (!res.ok) return [];
            const data = await res.json();
            const payload = data.data || data;
            this.mediaItems = payload.items || [];
            return this.mediaItems;
        } catch (e) {
            console.error('Failed to load media', e);
            return [];
        }
    },

    async loadFavorites() {
        const token = Auth.getToken();
        try {
            const res = await fetch('/api/favorites', {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (!res.ok) return [];
            const data = await res.json();
            const payload = data.data || data;
            this.mediaItems = payload.items || [];
            return this.mediaItems;
        } catch (e) {
            return [];
        }
    },

    async loadHistory() {
        const token = Auth.getToken();
        try {
            const res = await fetch('/api/history/recent', {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (!res.ok) return [];
            const data = await res.json();
            const payload = data.data || data;
            this.mediaItems = payload.items || [];
            return this.mediaItems;
        } catch (e) {
            return [];
        }
    },

    async loadDuplicates() {
        const token = Auth.getToken();
        try {
            const res = await fetch('/api/duplicates', {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (!res.ok) return [];
            const data = await res.json();
            const payload = data.data || data;
            return payload.groups || [];
        } catch (e) {
            return [];
        }
    },

    renderDuplicates(containerId, groups) {
        const container = document.getElementById(containerId);
        if (!container) return;
        container.innerHTML = '';

        if (!groups || groups.length === 0) return;

        groups.forEach(group => {
            const box = document.createElement('div');
            box.className = 'info-card';
            box.style.maxWidth = '100%';
            box.style.marginBottom = '20px';

            const header = document.createElement('h3');
            header.style.marginBottom = '12px';
            header.style.fontSize = '16px';
            header.textContent = `Group (${group.items.length} files) - ${this.formatSize(group.size)}`;
            box.appendChild(header);

            const grid = document.createElement('div');
            grid.className = 'media-grid';
            box.appendChild(grid);

            this.renderGridElements(grid, group.items, false);
            container.appendChild(box);
        });
    },

    renderGridElements(container, items, isSelectMode = false) {
        if (!container || !items) return;
        const token = Auth.getToken();

        items.forEach((item, index) => {
            const card = document.createElement('div');
            card.className = 'media-card';
            if (Downloads.selectedIds.has(item.id)) card.classList.add('selected');

            const isVideo = item.mediaType === 'VIDEO';
            const isAudio = item.mediaType === 'AUDIO';
            const thumbUrl = `/api/thumbnail?id=${item.id}&token=${token}`;
            const ext = item.displayName.split('.').pop().toUpperCase();

            card.innerHTML = `
                <div class="thumbnail-wrapper">
                    <img src="${thumbUrl}" alt="${item.displayName}" loading="lazy" onerror="this.src='data:image/svg+xml;utf8,<svg xmlns=\\'http://www.w3.org/2000/svg\\' width=\\'100\\' height=\\'100\\'><rect width=\\'100\\' height=\\'100\\' fill=\\'%231e293b\\'/></svg>'">
                    ${isVideo ? '<div class="play-overlay">▶</div>' : ''}
                    ${isAudio ? '<div class="play-overlay">🎵</div>' : ''}
                    <span class="media-badge">${ext}</span>
                </div>
                <div class="media-info">
                    <div class="media-title">${item.displayName}</div>
                    <div class="media-sub">${this.formatSize(item.size)}</div>
                </div>
            `;

            card.addEventListener('click', () => {
                this.currentIndex = index;
                this.openPreview(item);
            });

            container.appendChild(card);
        });
    },

    renderGrid(containerId, items, isSelectMode = false) {
        const container = document.getElementById(containerId);
        if (!container) return;
        container.innerHTML = '';

        if (!items || items.length === 0) {
            return;
        }

        const token = Auth.getToken();

        items.forEach((item, index) => {
            const card = document.createElement('div');
            card.className = 'media-card';
            if (Downloads.selectedIds.has(item.id)) {
                card.classList.add('selected');
            }

            const isVideo = item.mediaType === 'VIDEO';
            const isAudio = item.mediaType === 'AUDIO';
            const thumbUrl = `/api/thumbnail?id=${item.id}&token=${token}`;
            const ext = item.displayName.split('.').pop().toUpperCase();

            card.innerHTML = `
                <div class="thumbnail-wrapper">
                    <img src="${thumbUrl}" alt="${item.displayName}" loading="lazy" onerror="this.src='data:image/svg+xml;utf8,<svg xmlns=\\'http://www.w3.org/2000/svg\\' width=\\'100\\' height=\\'100\\'><rect width=\\'100\\' height=\\'100\\' fill=\\'%231e293b\\'/></svg>'">
                    ${isVideo ? '<div class="play-overlay">▶</div>' : ''}
                    ${isAudio ? '<div class="play-overlay">🎵</div>' : ''}
                    <span class="media-badge">${ext}</span>
                    ${isSelectMode ? `<input type="checkbox" class="checkbox-select" ${Downloads.selectedIds.has(item.id) ? 'checked' : ''}>` : ''}
                </div>
                <div class="media-info">
                    <div class="media-title">${item.displayName}</div>
                    <div class="media-sub">${this.formatSize(item.size)}</div>
                </div>
            `;

            card.addEventListener('click', () => {
                if (isSelectMode) {
                    Downloads.toggleSelection(item.id);
                    card.classList.toggle('selected', Downloads.selectedIds.has(item.id));
                    const chk = card.querySelector('.checkbox-select');
                    if (chk) chk.checked = Downloads.selectedIds.has(item.id);
                } else {
                    this.currentIndex = index;
                    this.openPreview(item);
                }
            });

            container.appendChild(card);
        });
    },

    openPreview(item) {
        if (!item) return;
        const modal = document.getElementById('preview-modal');
        const modalBody = document.getElementById('modal-body');
        const modalTitle = document.getElementById('modal-title');
        const downloadBtn = document.getElementById('modal-download-btn');
        const favBtn = document.getElementById('modal-fav-btn');
        const speedSelect = document.getElementById('modal-speed-select');
        const token = Auth.getToken();

        modalTitle.textContent = item.displayName;
        downloadBtn.href = `/api/download?id=${item.id}&token=${token}`;
        downloadBtn.setAttribute('download', item.displayName);

        if (favBtn) {
            favBtn.textContent = item.isFavorite ? '❤️' : '🤍';
            favBtn.onclick = () => this.toggleFavorite(item);
        }

        modalBody.innerHTML = '';
        this.activeVideoElement = null;

        if (item.mediaType === 'VIDEO') {
            if (speedSelect) speedSelect.classList.remove('hidden');

            const streamUrl = `/api/stream?id=${item.id}&token=${token}`;
            const video = document.createElement('video');
            video.controls = true;
            video.autoplay = true;
            video.src = streamUrl;

            video.addEventListener('loadedmetadata', () => {
                if (item.lastPositionMs && item.lastPositionMs > 1000) {
                    video.currentTime = item.lastPositionMs / 1000;
                }
            });

            video.addEventListener('timeupdate', () => {
                clearTimeout(this.historySaveTimeout);
                this.historySaveTimeout = setTimeout(() => {
                    this.savePlaybackProgress(item.id, Math.floor(video.currentTime * 1000), Math.floor(video.duration * 1000));
                }, 3000);
            });

            if (speedSelect) {
                speedSelect.value = '1';
                speedSelect.onchange = (e) => {
                    video.playbackRate = parseFloat(e.target.value);
                };
            }

            modalBody.appendChild(video);
            this.activeVideoElement = video;
        } else if (item.mediaType === 'AUDIO') {
            if (speedSelect) speedSelect.classList.remove('hidden');

            const streamUrl = `/api/stream?id=${item.id}&token=${token}`;
            const audioContainer = document.createElement('div');
            audioContainer.style.display = 'flex';
            audioContainer.style.flexDirection = 'column';
            audioContainer.style.alignItems = 'center';
            audioContainer.style.justifyContent = 'center';
            audioContainer.style.padding = '32px';
            audioContainer.style.width = '100%';

            audioContainer.innerHTML = `
                <div style="font-size: 64px; margin-bottom: 20px;">🎵</div>
                <audio controls autoplay src="${streamUrl}" style="width: 100%; max-width: 500px;"></audio>
            `;

            const audioEl = audioContainer.querySelector('audio');
            if (speedSelect && audioEl) {
                speedSelect.value = '1';
                speedSelect.onchange = (e) => {
                    audioEl.playbackRate = parseFloat(e.target.value);
                };
            }

            modalBody.appendChild(audioContainer);
        } else {
            if (speedSelect) speedSelect.classList.add('hidden');
            const streamUrl = `/api/stream?id=${item.id}&token=${token}`;
            modalBody.innerHTML = `<img src="${streamUrl}" alt="${item.displayName}">`;
        }

        modal.classList.remove('hidden');
    },

    async toggleFavorite(item) {
        const token = Auth.getToken();
        try {
            const res = await fetch(`/api/favorites/toggle?mediaId=${item.id}`, {
                method: 'POST',
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (res.ok) {
                const resJson = await res.json();
                const payload = resJson.data || resJson;
                item.isFavorite = payload.isFavorite;
                const favBtn = document.getElementById('modal-fav-btn');
                if (favBtn) favBtn.textContent = item.isFavorite ? '❤️' : '🤍';
            }
        } catch (e) {}
    },

    async savePlaybackProgress(mediaId, positionMs, durationMs) {
        const token = Auth.getToken();
        try {
            await fetch(`/api/history/update?mediaId=${mediaId}&positionMs=${positionMs}&durationMs=${durationMs}`, {
                method: 'POST',
                headers: { 'Authorization': 'Bearer ' + token }
            });
        } catch (e) {}
    },

    navigatePreview(direction) {
        if (!this.mediaItems || this.mediaItems.length === 0) return;
        this.currentIndex += direction;
        if (this.currentIndex < 0) this.currentIndex = this.mediaItems.length - 1;
        if (this.currentIndex >= this.mediaItems.length) this.currentIndex = 0;
        this.openPreview(this.mediaItems[this.currentIndex]);
    },

    formatSize(bytes) {
        if (!bytes || bytes === 0) return '0 B';
        const k = 1024;
        const sizes = ['B', 'KB', 'MB', 'GB', 'TB'];
        const i = Math.floor(Math.log(bytes) / Math.log(k));
        return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
    }
};
