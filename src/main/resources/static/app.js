const state = {
    token: localStorage.getItem('club_token'),
    user: null,
    zones: [],
    tariffs: [],
    workstations: [],
    sessions: []
};

async function api(url, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.token) headers['Authorization'] = 'Bearer ' + state.token;
    const res = await fetch(url, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || 'Ошибка запроса');
    return data;
}

function showToast(msg, isError = false) {
    const t = document.getElementById('toast');
    t.textContent = msg;
    t.className = 'toast' + (isError ? ' error' : '');
    setTimeout(() => t.classList.add('hidden'), 3500);
}

function toInputLocalDateTime(date) {
    const pad = n => String(n).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function initDefaultTimes() {
    const now = new Date();
    const end = new Date(now.getTime() + 60 * 60000);
    document.getElementById('s-start').value = toInputLocalDateTime(now);
    document.getElementById('s-end').value = toInputLocalDateTime(end);
}

function formatTime(iso) {
    if (!iso) return '';
    return iso.replace('T', ' ').slice(0, 16);
}

async function init() {
    if (!state.token) return showLogin();
    try {
        state.user = await api('/api/auth/me');
        showApp();
    } catch {
        localStorage.removeItem('club_token');
        state.token = null;
        showLogin();
    }
}

function showLogin() {
    document.getElementById('login-view').classList.remove('hidden');
    document.getElementById('app-view').classList.add('hidden');
}

async function showApp() {
    document.getElementById('login-view').classList.add('hidden');
    document.getElementById('app-view').classList.remove('hidden');
    document.getElementById('current-user').textContent = `${state.user.username} (${state.user.role})`;
    document.querySelectorAll('.admin-only').forEach(el => {
        el.classList.toggle('hidden', state.user.role !== 'ADMIN');
    });
    initDefaultTimes();
    await refreshAll();
}

async function refreshAll() {
    await loadZones();
    await loadTariffs();
    await loadWorkstations();
    await loadSessions();
}

async function loadZones() {
    state.zones = await api('/api/zones');
    const isAdmin = state.user.role === 'ADMIN';
    document.getElementById('zones-tbody').innerHTML = state.zones.map(z => `
        <tr>
            <td><b>${z.name}</b></td>
            <td>${z.description || ''}</td>
            <td class="admin-only ${isAdmin ? '' : 'hidden'}">
                <button class="btn secondary sm" onclick="editZone(${z.id})">Изменить</button>
                <button class="btn danger sm" onclick="deleteZone(${z.id})">Удалить</button>
            </td>
        </tr>
    `).join('');

    const opts = state.zones.map(z => `<option value="${z.id}">${z.name}</option>`).join('');
    document.getElementById('ws-zone').innerHTML = opts;
    document.getElementById('f-zone').innerHTML = '<option value="">Все зоны</option>' + opts;
}

async function loadTariffs() {
    state.tariffs = await api('/api/tariffs');
    const isAdmin = state.user.role === 'ADMIN';
    document.getElementById('tariffs-tbody').innerHTML = state.tariffs.map(t => `
        <tr>
            <td><b>${t.name}</b></td>
            <td>${Number(t.hourlyRate).toFixed(2)}</td>
            <td>${t.description || ''}</td>
            <td class="admin-only ${isAdmin ? '' : 'hidden'}">
                <button class="btn secondary sm" onclick="editTariff(${t.id})">Изменить</button>
                <button class="btn danger sm" onclick="deleteTariff(${t.id})">Удалить</button>
            </td>
        </tr>
    `).join('');

    const opts = state.tariffs.map(t => `<option value="${t.id}">${t.name} (${Number(t.hourlyRate).toFixed(2)} BYN/ч)</option>`).join('');
    document.getElementById('s-tariff').innerHTML = opts;
    document.getElementById('f-tariff').innerHTML = '<option value="">Все тарифы</option>' + opts;
}

async function loadWorkstations() {
    state.workstations = await api('/api/workstations');
    const isAdmin = state.user.role === 'ADMIN';
    document.getElementById('workstations-tbody').innerHTML = state.workstations.map(w => `
        <tr>
            <td><b>${w.seatNumber}</b></td>
            <td>${w.zoneName}</td>
            <td>${w.specs}</td>
            <td><span class="pill ${w.status}">${w.status}</span></td>
            <td class="admin-only ${isAdmin ? '' : 'hidden'}">
                <button class="btn secondary sm" onclick="setWsStatus(${w.id}, 'AVAILABLE')">Свободно</button>
                <button class="btn secondary sm" onclick="setWsStatus(${w.id}, 'OCCUPIED')">Занято</button>
                <button class="btn secondary sm" onclick="setWsStatus(${w.id}, 'MAINTENANCE')">ТО</button>
                <button class="btn danger sm" onclick="deleteWs(${w.id})">Удалить</button>
            </td>
        </tr>
    `).join('');

    document.getElementById('s-workstation').innerHTML = state.workstations
        .map(w => `<option value="${w.id}">${w.seatNumber} (${w.zoneName} — ${w.status})</option>`)
        .join('');
}

async function loadSessions() {
    const params = new URLSearchParams();
    const search = document.getElementById('f-search').value;
    const zoneId = document.getElementById('f-zone').value;
    const tariffId = document.getElementById('f-tariff').value;
    const paymentStatus = document.getElementById('f-payment').value;
    const sortBy = document.getElementById('f-sort').value;
    if (search) params.set('search', search);
    if (zoneId) params.set('zoneId', zoneId);
    if (tariffId) params.set('tariffId', tariffId);
    if (paymentStatus) params.set('paymentStatus', paymentStatus);
    if (sortBy) params.set('sortBy', sortBy);

    state.sessions = await api('/api/sessions?' + params.toString());
    document.getElementById('sessions-tbody').innerHTML = state.sessions.map(s => `
        <tr>
            <td><b>${s.seatNumber}</b><br><span class="muted">${s.zoneName}</span></td>
            <td>${s.clientName}</td>
            <td>${s.tariffName}<br><span class="muted">${Number(s.hourlyRate).toFixed(2)} BYN/ч</span></td>
            <td><span class="muted">${formatTime(s.startTime)}<br>${formatTime(s.endTime)}</span></td>
            <td><b>${s.remainingMinutes > 0 ? s.remainingMinutes + ' мин' : 'Завершена'}</b></td>
            <td><b>${Number(s.totalCost).toFixed(2)}</b></td>
            <td><span class="pill ${s.paymentStatus}">${s.paymentStatus}</span></td>
            <td>
                <button class="btn success sm" onclick="togglePayment(${s.id})">${s.paymentStatus === 'PAID' ? 'Снять оплату' : 'Оплатить'}</button>
                <button class="btn secondary sm" onclick="extendSession(${s.id})">+30м</button>
                <button class="btn danger sm" onclick="deleteSession(${s.id})">Удалить</button>
            </td>
        </tr>
    `).join('');
}

window.togglePayment = async (id) => {
    const s = state.sessions.find(x => x.id === id);
    if (!s) return;
    const nextStatus = s.paymentStatus === 'PAID' ? 'UNPAID' : 'PAID';
    try {
        await api(`/api/sessions/${id}`, {
            method: 'PUT',
            body: JSON.stringify({ clientName: s.clientName, endTime: s.endTime, paymentStatus: nextStatus })
        });
        showToast('Статус оплаты обновлен');
        await loadSessions();
    } catch (e) { showToast(e.message, true); }
};

window.extendSession = async (id) => {
    const s = state.sessions.find(x => x.id === id);
    if (!s) return;
    const endDate = new Date(s.endTime);
    endDate.setMinutes(endDate.getMinutes() + 30);
    const newEnd = toInputLocalDateTime(endDate) + ':00';
    try {
        await api(`/api/sessions/${id}`, {
            method: 'PUT',
            body: JSON.stringify({ clientName: s.clientName, endTime: newEnd, paymentStatus: s.paymentStatus })
        });
        showToast('Сессия продлена на 30 минут');
        await loadSessions();
    } catch (e) { showToast(e.message, true); }
};

window.deleteSession = async (id) => {
    try {
        await api(`/api/sessions/${id}`, { method: 'DELETE' });
        showToast('Сессия удалена');
        await refreshAll();
    } catch (e) { showToast(e.message, true); }
};

window.setWsStatus = async (id, status) => {
    const w = state.workstations.find(x => x.id === id);
    if (!w) return;
    try {
        await api(`/api/workstations/${id}`, {
            method: 'PUT',
            body: JSON.stringify({ zoneId: w.zoneId, seatNumber: w.seatNumber, specs: w.specs, status })
        });
        showToast('Статус места обновлен');
        await loadWorkstations();
    } catch (e) { showToast(e.message, true); }
};

window.deleteWs = async (id) => {
    try {
        await api(`/api/workstations/${id}`, { method: 'DELETE' });
        showToast('Место удалено');
        await loadWorkstations();
    } catch (e) { showToast(e.message, true); }
};

window.editTariff = async (id) => {
    const t = state.tariffs.find(x => x.id === id);
    if (!t) return;
    const rate = prompt(`Новая цена за час для «${t.name}» (BYN):`, t.hourlyRate);
    if (rate === null) return;
    try {
        await api(`/api/tariffs/${id}`, {
            method: 'PUT',
            body: JSON.stringify({ name: t.name, hourlyRate: Number(rate), description: t.description })
        });
        showToast('Тариф обновлен');
        await refreshAll();
    } catch (e) { showToast(e.message, true); }
};

window.deleteTariff = async (id) => {
    try {
        await api(`/api/tariffs/${id}`, { method: 'DELETE' });
        showToast('Тариф удален');
        await loadTariffs();
    } catch (e) { showToast(e.message, true); }
};

window.editZone = async (id) => {
    const z = state.zones.find(x => x.id === id);
    if (!z) return;
    const desc = prompt(`Новое описание для зоны «${z.name}»:`, z.description || '');
    if (desc === null) return;
    try {
        await api(`/api/zones/${id}`, {
            method: 'PUT',
            body: JSON.stringify({ name: z.name, description: desc })
        });
        showToast('Зона обновлена');
        await loadZones();
    } catch (e) { showToast(e.message, true); }
};

window.deleteZone = async (id) => {
    try {
        await api(`/api/zones/${id}`, { method: 'DELETE' });
        showToast('Зона удалена');
        await loadZones();
    } catch (e) { showToast(e.message, true); }
};

document.getElementById('login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const err = document.getElementById('login-error');
    err.classList.add('hidden');
    try {
        const res = await api('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({
                username: document.getElementById('login-username').value,
                password: document.getElementById('login-password').value
            })
        });
        state.token = res.token;
        state.user = { username: res.username, role: res.role };
        localStorage.setItem('club_token', res.token);
        showApp();
    } catch (ex) {
        err.textContent = ex.message;
        err.classList.remove('hidden');
    }
});

document.getElementById('logout-btn').addEventListener('click', async () => {
    await api('/api/auth/logout', { method: 'POST' }).catch(() => {});
    localStorage.removeItem('club_token');
    state.token = null;
    state.user = null;
    showLogin();
});

document.getElementById('session-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        const startVal = document.getElementById('s-start').value;
        const endVal = document.getElementById('s-end').value;
        await api('/api/sessions', {
            method: 'POST',
            body: JSON.stringify({
                workstationId: Number(document.getElementById('s-workstation').value),
                tariffId: Number(document.getElementById('s-tariff').value),
                clientName: document.getElementById('s-client').value,
                startTime: startVal.length === 16 ? startVal + ':00' : startVal,
                endTime: endVal.length === 16 ? endVal + ':00' : endVal,
                paymentStatus: document.getElementById('s-payment').value
            })
        });
        document.getElementById('s-client').value = '';
        initDefaultTimes();
        showToast('Сессия создана');
        await refreshAll();
    } catch (ex) { showToast(ex.message, true); }
});

document.getElementById('ws-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('/api/workstations', {
            method: 'POST',
            body: JSON.stringify({
                zoneId: Number(document.getElementById('ws-zone').value),
                seatNumber: document.getElementById('ws-seat').value,
                specs: document.getElementById('ws-specs').value
            })
        });
        e.target.reset();
        showToast('Игровое место добавлено');
        await loadWorkstations();
    } catch (ex) { showToast(ex.message, true); }
});

document.getElementById('tariff-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('/api/tariffs', {
            method: 'POST',
            body: JSON.stringify({
                name: document.getElementById('t-name').value,
                hourlyRate: Number(document.getElementById('t-rate').value),
                description: document.getElementById('t-desc').value
            })
        });
        e.target.reset();
        showToast('Тариф добавлен');
        await loadTariffs();
    } catch (ex) { showToast(ex.message, true); }
});

document.getElementById('zone-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
        await api('/api/zones', {
            method: 'POST',
            body: JSON.stringify({
                name: document.getElementById('z-name').value,
                description: document.getElementById('z-desc').value
            })
        });
        e.target.reset();
        showToast('Зона добавлена');
        await loadZones();
    } catch (ex) { showToast(ex.message, true); }
});

document.getElementById('f-apply').addEventListener('click', loadSessions);

document.querySelectorAll('.tab').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
        document.querySelectorAll('.tab-content').forEach(c => c.classList.add('hidden'));
        btn.classList.add('active');
        document.getElementById('tab-' + btn.dataset.tab).classList.remove('hidden');
    });
});

init();
