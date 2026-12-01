const Downloads = {
    selectedIds: new Set(),

    toggleSelection(id) {
        if (this.selectedIds.has(id)) {
            this.selectedIds.delete(id);
        } else {
            this.selectedIds.add(id);
        }
        this.updateUi();
    },

    clearSelection() {
        this.selectedIds.clear();
        this.updateUi();
    },

    updateUi() {
        const countSpan = document.getElementById('selected-count');
        const dlBtn = document.getElementById('download-selected-btn');
        if (countSpan) countSpan.textContent = `${this.selectedIds.size} items selected`;
        if (dlBtn) dlBtn.disabled = this.selectedIds.size === 0;
    },

    downloadSelectedZip() {
        if (this.selectedIds.size === 0) return;
        const token = Auth.getToken();
        const idsArray = Array.from(this.selectedIds).join(',');
        const zipUrl = `/api/download-zip?ids=${idsArray}&token=${token}`;
        window.location.href = zipUrl;
    }
};
