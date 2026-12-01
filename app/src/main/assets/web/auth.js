const Auth = {
    getToken() {
        return localStorage.getItem('pocketmedia_token');
    },

    setToken(token) {
        if (token) {
            localStorage.setItem('pocketmedia_token', token);
        } else {
            localStorage.removeItem('pocketmedia_token');
        }
    },

    async checkAuth() {
        const token = this.getToken();
        if (!token) return null;
        try {
            const res = await fetch('/api/user/info', {
                headers: { 'Authorization': 'Bearer ' + token }
            });
            if (res.ok) {
                const resJson = await res.json();
                return resJson.data || resJson;
            } else {
                this.setToken(null);
                return null;
            }
        } catch (e) {
            return null;
        }
    },

    async getStatus() {
        try {
            const res = await fetch('/api/status');
            if (res.ok) {
                const resJson = await res.json();
                return resJson.data || resJson;
            }
        } catch (e) {}
        return { hasPassword: true };
    },

    async login(credentials) {
        try {
            const res = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(credentials)
            });
            const data = await res.json();
            const token = (data.data && data.data.token) ? data.data.token : data.token;
            if (data.success && token) {
                this.setToken(token);
                return { success: true };
            }
            return { success: false, message: data.message || 'Login failed' };
        } catch (e) {
            return { success: false, message: 'Server connection failed' };
        }
    },

    async logout() {
        const token = this.getToken();
        if (token) {
            try {
                await fetch('/api/auth/logout', {
                    method: 'POST',
                    headers: { 'Authorization': 'Bearer ' + token }
                });
            } catch (e) {}
        }
        this.setToken(null);
        window.location.href = 'login.html';
    }
};
