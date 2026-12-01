const Folders = {
    folders: [],

    async loadFolders() {
        const token = Auth.getToken();
        try {
            const res = await fetch('/api/folders', {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (!res.ok) return [];
            const data = await res.json();
            const payload = data.data || data;
            this.folders = payload.folders || [];
            return this.folders;
        } catch (e) {
            console.error('Failed to load folders', e);
            return [];
        }
    },

    renderFolders(containerId) {
        const container = document.getElementById(containerId);
        if (!container) return;
        container.innerHTML = '';

        if (!this.folders || this.folders.length === 0) {
            return;
        }

        this.folders.forEach(folder => {
            const card = document.createElement('div');
            card.className = 'media-card';
            card.innerHTML = `
                <div class="thumbnail-wrapper" style="display:flex;align-items:center;justify-content:center;font-size:48px;background:#1e293b;">
                    📁
                </div>
                <div class="media-info">
                    <div class="media-title">${folder.displayName}</div>
                    <div class="media-sub">${folder.fileCount} items (${Gallery.formatSize(folder.totalSizeBytes)})</div>
                </div>
            `;
            card.addEventListener('click', async () => {
                const items = await Gallery.loadMedia('', '', folder.id);
                Gallery.renderGrid('photos-grid', items);
                document.querySelector('.nav-btn[data-tab="photos-tab"]').click();
            });
            container.appendChild(card);
        });
    }
};
