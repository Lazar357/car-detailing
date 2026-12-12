(function (window) {
    const TOKEN_KEY = 'authToken';
    const USER_KEY = 'authUser';

    const scriptSrc = document.currentScript ? document.currentScript.getAttribute('src') || '' : '';
    const ROOT_PREFIX = scriptSrc.startsWith('../') ? '../' : './';

    const isLocalLiveServer =
        window.location.protocol === 'file:' ||
        ((window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1') &&
            ['5500', '5501', '63342', '63343', '3000', '5173'].includes(window.location.port));
    const metaApiBase = document.querySelector('meta[name="api-base"]');
    const configuredApiBase = (window.APP_CONFIG && window.APP_CONFIG.apiBase) ||
        (metaApiBase && metaApiBase.content) || '';
    const API_BASE = (configuredApiBase ||
        (isLocalLiveServer ? 'http://localhost:8080' : window.location.origin)).replace(/\/+$/, '');

    function getToken() {
        return localStorage.getItem(TOKEN_KEY);
    }

    function getStoredUser() {
        try {
            const raw = localStorage.getItem(USER_KEY);
            return raw ? JSON.parse(raw) : null;
        } catch {
            return null;
        }
    }

    function saveSession(authData) {
        if (authData && authData.token) {
            localStorage.setItem(TOKEN_KEY, authData.token);
        }
        if (authData) {
            const user = {
                id: authData.id,
                name: authData.name,
                email: authData.email,
                phone: authData.phone,
                role: authData.role
            };
            localStorage.setItem(USER_KEY, JSON.stringify(user));
        }
    }

    function clearSession() {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
    }

    function getHomeUrlForRole() {
        return ROOT_PREFIX + 'index.html';
    }

    function getSafeRedirectUrl(fallbackUrl) {
        const params = new URLSearchParams(window.location.search);
        const raw = params.get('redirect');
        if (!raw) return fallbackUrl;
        try {
            const parsed = new URL(raw, window.location.href);
            if (parsed.origin === window.location.origin) {
                return parsed.href;
            }
        } catch {
            // ignore invalid URL
        }
        return fallbackUrl;
    }

    function buildLoginRedirectUrl() {
        return ROOT_PREFIX + 'login.html?redirect=' + encodeURIComponent(window.location.href);
    }

    function logout() {
        clearSession();
        window.location.replace(ROOT_PREFIX + 'index.html');
    }

    function configureHttpClients() {
        const token = getToken();
        if (window.axios && token) {
            window.axios.defaults.headers.common['Authorization'] = 'Bearer ' + token;
        }
        if (!window.__authFetchPatched) {
            const originalFetch = window.fetch.bind(window);
            window.fetch = function (input, init) {
                const url = typeof input === 'string' ? input : (input && input.url ? input.url : '');
                if (url.includes('/api/')) {
                    const currentToken = getToken();
                    const nextInit = Object.assign({}, init || {});
                    const headers = new Headers(nextInit.headers || (input instanceof Request ? input.headers : undefined));
                    if (currentToken && !headers.has('Authorization')) {
                        headers.set('Authorization', 'Bearer ' + currentToken);
                    }
                    nextInit.headers = headers;
                    return originalFetch(input, nextInit).then(response => {
                        if (response.status === 401 && !url.includes('/api/auth/login')) {
                            clearSession();
                        }
                        return response;
                    });
                }
                return originalFetch(input, init);
            };
            window.__authFetchPatched = true;
        }
        if (window.axios && !window.__authAxiosPatched) {
            window.axios.interceptors.response.use(
                response => response,
                error => {
                    if (error?.response?.status === 401) {
                        clearSession();
                    }
                    return Promise.reject(error);
                }
            );
            window.__authAxiosPatched = true;
        }
    }

    async function fetchCurrentUser() {
        const token = getToken();
        if (!token) return null;

        try {
            const response = await fetch(API_BASE + '/api/auth/me', {
                headers: {
                    Authorization: 'Bearer ' + token
                }
            });
            if (!response.ok) {
                clearSession();
                return null;
            }
            const user = await response.json();
            saveSession(user);
            return user;
        } catch {
            return getStoredUser();
        }
    }

    function renderNavbarUser(user) {
        const navList = document.querySelector('#navbarNav .navbar-nav');
        if (!navList || document.getElementById('authNavUser')) return;

        const item = document.createElement('li');
        item.id = 'authNavUser';
        item.className = 'nav-item d-flex align-items-center ms-lg-3 my-2 my-lg-0';

        if (user) {
            const isAdmin = user.role === 'ADMIN';
            const roleLabel = isAdmin ? 'Admin' : 'Korisnik';
            const onMyBookings = window.location.pathname.endsWith('/my-bookings.html');
            const myBookingsLink = (!isAdmin && !onMyBookings) ? `
                <a href="${ROOT_PREFIX}my-bookings.html" class="btn btn-dark-soft btn-sm me-2 mb-2 mb-lg-0">
                    <i class="fa-solid fa-calendar-check me-1"></i>Moje rezervacije
                </a>` : '';
            item.innerHTML = `
                ${myBookingsLink}
                <span class="badge ${isAdmin ? 'bg-warning text-dark' : 'bg-info text-dark'} me-2">
                    ${roleLabel}
                </span>
                <span class="navbar-text text-light me-3 small">${escapeHtml(user.name || user.email)}</span>
                <button type="button" id="logoutBtn" class="btn btn-outline-warning btn-sm">
                    <i class="fa-solid fa-right-from-bracket me-1"></i>Odjavi se
                </button>
            `;
            navList.appendChild(item);

            const logoutBtn = document.getElementById('logoutBtn');
            if (logoutBtn) {
                logoutBtn.addEventListener('click', logout);
            }
        } else {
            item.className = 'nav-item d-flex align-items-center gap-2 ms-lg-3 my-2 my-lg-0';
            item.innerHTML = `
                <a href="${ROOT_PREFIX}login.html" class="btn btn-outline-light btn-sm">Prijava</a>
                <a href="${ROOT_PREFIX}register.html" class="btn btn-warning btn-sm">Registracija</a>
            `;
            navList.appendChild(item);
        }
    }

    function escapeHtml(text) {
        const div = document.createElement('div');
        div.textContent = text == null ? '' : String(text);
        return div.innerHTML;
    }

    function applyAdminVisibility(user) {
        const isAdmin = !!(user && user.role === 'ADMIN');
        if (isAdmin) {
            document.querySelectorAll('.admin-only').forEach(el => el.classList.remove('d-none'));
        } else {
            document.querySelectorAll('.admin-only').forEach(el => el.classList.add('d-none'));
        }
        // Hide public-facing nav links for admin users
        document.querySelectorAll('.user-nav-only').forEach(el => {
            el.classList.toggle('d-none', isAdmin);
        });
    }

    async function initPublicPage(options) {
        const opts = options || {};
        configureHttpClients();
        const user = await fetchCurrentUser();

        applyAdminVisibility(user);
        if (opts.onReady) {
            await opts.onReady(user);
        }
        renderNavbarUser(user);
        document.documentElement.style.visibility = 'visible';
        return user;
    }

    async function requireAuth(options) {
        const opts = options || {};
        const allowedRoles = opts.allowedRoles || ['USER', 'ADMIN'];

        configureHttpClients();
        const user = await fetchCurrentUser();

        if (!user || !getToken()) {
            clearSession();
            window.location.replace(buildLoginRedirectUrl());
            return null;
        }

        if (!allowedRoles.includes(user.role)) {
            window.location.replace(getHomeUrlForRole(user.role));
            return null;
        }

        applyAdminVisibility(user);

        if (opts.onReady) {
            await opts.onReady(user);
        }

        renderNavbarUser(user);
        document.documentElement.style.visibility = 'visible';
        return user;
    }

    async function redirectIfAuthenticated() {
        configureHttpClients();
        const user = await fetchCurrentUser();
        if (user && getToken()) {
            window.location.replace(getSafeRedirectUrl(getHomeUrlForRole(user.role)));
            return true;
        }
        document.documentElement.style.visibility = 'visible';
        return false;
    }

    configureHttpClients();

    window.Auth = {
        API_BASE,
        ROOT_PREFIX,
        getToken,
        getStoredUser,
        saveSession,
        clearSession,
        getHomeUrlForRole,
        getSafeRedirectUrl,
        logout,
        initPublicPage,
        requireAuth,
        redirectIfAuthenticated,
        renderNavbarUser
    };
})(window);
