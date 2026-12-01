const Gallery = {
    mediaItems: [],
    currentIndex: -1,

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
            const thumbUrl = `/api/thumbnail?id=${item.id}&token=${token}`;
            const ext = item.displayName.split('.').pop().toUpperCase();

            card.innerHTML = `
                <div class="thumbnail-wrapper">
                    <img src="${thumbUrl}" alt="${item.displayName}" loading="lazy" onerror="this.src='data:image/svg+xml;utf8,<svg xmlns=\\'http://www.w3.org/2000/svg\\' width=\\'100\\' height=\\'100\\'><rect width=\\'100\\' height=\\'100\\' fill=\\'%231e293b\\'/></svg>'">
                    ${isVideo ? '<div class="play-overlay">▶</div>' : ''}
                    <span class="media-badge">${ext}</span>
                    ${isSelectMode ? `<input type="checkbox" class="checkbox-select" ${Downloads.selectedIds.has(item.id) ? 'checked' : ''}>` : ''}
                </div>
                <div class="media-info">
                    <div class="media-title">${item.displayName}</div>
                    <div class="media-sub">${this.formatSize(item.size)}</div>
                </div>
            `;

            card.addEventListener('click', (e) => {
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
        const token = Auth.getToken();

        modalTitle.textContent = item.displayName;
        downloadBtn.href = `/api/download?id=${item.id}&token=${token}`;
        downloadBtn.setAttribute('download', item.displayName);

        modalBody.innerHTML = '';

        if (item.mediaType === 'VIDEO') {
            const streamUrl = `/api/stream?id=${item.id}&token=${token}`;
            modalBody.innerHTML = `
                <video controls autoplay name="media">
                    <source src="${streamUrl}" type="${item.mimeType || 'video/mp4'}">
                    Your browser does not support video playback.
                </video>
            `;
        } else {
            const streamUrl = `/api/stream?id=${item.id}&token=${token}`;
            modalBody.innerHTML = `<img src="${streamUrl}" alt="${item.displayName}">`;
        }

        modal.classList.remove('hidden');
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
