/**
 * FinFlow — Real-Time Distributed Event & Fraud Analytics
 * Interactive Frontend Client
 */

// Configuration State
let config = {
    txApiUrl: localStorage.getItem('finflow_tx_url') || 'https://finflow-transaction-service-cva1.onrender.com',
    fraudApiUrl: localStorage.getItem('finflow_fraud_url') || 'https://finflow-fraud-service.onrender.com'
};

// Application State
let state = {
    token: localStorage.getItem('finflow_jwt') || null,
    currentUser: localStorage.getItem('finflow_user') || null,
    isAnalystAuthenticated: localStorage.getItem('finflow_analyst_auth') === 'true',
    activeTab: 'user',
    fraudFilter: 'ALL',
    userTransactions: [],
    fraudAlerts: []
};

// Polling interval IDs
let healthPollInterval = null;
let dataPollInterval = null;

// Initialize on DOM load
document.addEventListener('DOMContentLoaded', () => {
    initApp();
});

function initApp() {
    updateSessionUI();
    updateAnalystPortalUI();
    checkSystemHealth();
    healthPollInterval = setInterval(checkSystemHealth, 8000);

    if (state.token) {
        loadUserTransactions();
    }
    loadFraudAlerts();
    loadFraudKPIs();

    // Auto-refresh transaction ledger and fraud alerts every 3.5 seconds
    dataPollInterval = setInterval(() => {
        if (state.token) {
            loadUserTransactions(true); // silent refresh
        }
        if (state.isAnalystAuthenticated) {
            loadFraudAlerts(true); // silent refresh
        }
        loadFraudKPIs();
    }, 3500);
}

// =============================================================================
// 1. Navigation & View Switching
// =============================================================================

function switchTab(tabName) {
    state.activeTab = tabName;

    document.querySelectorAll('.nav-tab').forEach(el => el.classList.remove('active'));
    document.querySelectorAll('.tab-view').forEach(el => el.classList.remove('active'));

    if (tabName === 'user') {
        document.getElementById('tab-btn-user').classList.add('active');
        document.getElementById('view-user-portal').classList.add('active');
        if (state.token) {
            loadUserTransactions();
        }
    } else {
        document.getElementById('tab-btn-fraud').classList.add('active');
        document.getElementById('view-fraud-portal').classList.add('active');
        updateAnalystPortalUI();
        if (state.isAnalystAuthenticated) {
            loadFraudAlerts();
        }
        loadFraudKPIs();
    }
}

function updateAnalystPortalUI() {
    const authCard = document.getElementById('fraud-auth-card');
    const authContent = document.getElementById('fraud-authenticated-content');

    if (!authCard || !authContent) return;

    if (state.isAnalystAuthenticated) {
        authCard.style.display = 'none';
        authContent.style.display = 'block';
    } else {
        authCard.style.display = 'block';
        authContent.style.display = 'none';
    }
}

function handleFraudAnalystLogin(e) {
    e.preventDefault();
    const analystId = document.getElementById('analyst-id').value.trim();
    const passcode = document.getElementById('analyst-passcode').value;

    if (passcode.length >= 4) {
        state.isAnalystAuthenticated = true;
        localStorage.setItem('finflow_analyst_auth', 'true');
        updateAnalystPortalUI();
        loadFraudAlerts();
        loadFraudKPIs();
        showToast(`Security Clearance Granted for ${analystId || 'Analyst'}`, 'success');
    } else {
        showToast('Invalid security passcode. Must be at least 4 characters.', 'error');
    }
}

function quickUnlockAnalyst() {
    state.isAnalystAuthenticated = true;
    localStorage.setItem('finflow_analyst_auth', 'true');
    updateAnalystPortalUI();
    loadFraudAlerts();
    loadFraudKPIs();
    showToast('Analyst Portal unlocked via 1-Click Demo Clearance!', 'success');
}

function handleFraudAnalystLogout() {
    state.isAnalystAuthenticated = false;
    localStorage.removeItem('finflow_analyst_auth');
    updateAnalystPortalUI();
    showToast('Fraud Analyst Portal locked.', 'info');
}

function toggleAuthMode(mode) {
    const btnLogin = document.getElementById('btn-show-login');
    const btnRegister = document.getElementById('btn-show-register');
    const formLogin = document.getElementById('form-login');
    const formRegister = document.getElementById('form-register');

    if (mode === 'login') {
        btnLogin.classList.add('active');
        btnRegister.classList.remove('active');
        formLogin.style.display = 'block';
        formRegister.style.display = 'none';
    } else {
        btnRegister.classList.add('active');
        btnLogin.classList.remove('active');
        formRegister.style.display = 'block';
        formLogin.style.display = 'none';
    }
}

function updateSessionUI() {
    const authCard = document.getElementById('auth-card-container');
    const dashboardContent = document.getElementById('user-dashboard-content');
    const userDisplayName = document.getElementById('user-display-name');
    const userAvatar = document.getElementById('user-avatar-initial');
    const logoutBtn = document.getElementById('btn-logout');

    if (state.token && state.currentUser) {
        authCard.style.display = 'none';
        dashboardContent.style.display = 'grid';
        userDisplayName.textContent = state.currentUser;
        logoutBtn.style.display = 'inline-block';
    } else {
        authCard.style.display = 'block';
        dashboardContent.style.display = 'none';
        userDisplayName.textContent = 'Not logged in';
        logoutBtn.style.display = 'none';
    }
}

// =============================================================================
// 2. Health & Connectivity Monitoring
// =============================================================================

async function checkSystemHealth() {
    // 1. Transaction Engine (:8080)
    try {
        const txRes = await fetch(`${config.txApiUrl}/actuator/health`, { method: 'GET' });
        const txDot = document.getElementById('tx-status-dot');
        if (txRes.ok) {
            txDot.className = 'status-dot online pulsing';
        } else {
            txDot.className = 'status-dot pulsing';
        }
    } catch {
        document.getElementById('tx-status-dot').className = 'status-dot pulsing';
    }

    // 2. Fraud Service (:8081)
    try {
        let fraudRes = await fetch(`${config.fraudApiUrl}/actuator/health`, { method: 'GET' });
        if (!fraudRes.ok) {
            fraudRes = await fetch(`${config.fraudApiUrl}/fraud-alerts/count`, { method: 'GET' });
        }
        const fraudDot = document.getElementById('fraud-status-dot');
        if (fraudRes.ok) {
            fraudDot.className = 'status-dot online pulsing';
        } else {
            fraudDot.className = 'status-dot pulsing';
        }
    } catch {
        try {
            const fallbackRes = await fetch(`${config.fraudApiUrl}/fraud-alerts/count`, { method: 'GET' });
            const fraudDot = document.getElementById('fraud-status-dot');
            if (fallbackRes.ok) {
                fraudDot.className = 'status-dot online pulsing';
            } else {
                fraudDot.className = 'status-dot pulsing';
            }
        } catch {
            document.getElementById('fraud-status-dot').className = 'status-dot pulsing';
        }
    }
}

// =============================================================================
// 3. User Authentication
// =============================================================================

async function handleLogin(e) {
    e.preventDefault();
    const username = document.getElementById('login-username').value.trim();
    const password = document.getElementById('login-password').value;

    try {
        const res = await fetch(`${config.txApiUrl}/api/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });

        const data = await res.json();
        if (res.ok && data.data && data.data.token) {
            state.token = data.data.token;
            state.currentUser = data.data.username;
            localStorage.setItem('finflow_jwt', state.token);
            localStorage.setItem('finflow_user', state.currentUser);
            showToast(`Welcome back, ${state.currentUser}!`, 'success');
            updateSessionUI();
            loadUserTransactions();
        } else {
            showToast(data.message || 'Login failed. Check username and password.', 'error');
        }
    } catch (err) {
        showToast(`Connection error: ${err.message}`, 'error');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const username = document.getElementById('reg-username').value.trim();
    const email = document.getElementById('reg-email').value.trim();
    const password = document.getElementById('reg-password').value;

    try {
        const res = await fetch(`${config.txApiUrl}/api/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, email, password })
        });

        const data = await res.json();
        if (res.status === 201 && data.data && data.data.token) {
            state.token = data.data.token;
            state.currentUser = data.data.username;
            localStorage.setItem('finflow_jwt', state.token);
            localStorage.setItem('finflow_user', state.currentUser);
            showToast(`Account registered successfully as ${state.currentUser}!`, 'success');
            updateSessionUI();
            loadUserTransactions();
        } else {
            showToast(data.message || 'Registration failed.', 'error');
        }
    } catch (err) {
        showToast(`Connection error: ${err.message}`, 'error');
    }
}

function handleLogout() {
    state.token = null;
    state.currentUser = null;
    localStorage.removeItem('finflow_jwt');
    localStorage.removeItem('finflow_user');
    updateSessionUI();
    showToast('You have been logged out.', 'info');
}

// =============================================================================
// 4. Transaction Management (User Portal)
// =============================================================================

function setPresetAmount(val) {
    document.getElementById('tx-amount').value = val;
}

async function handleCreateTransaction(e) {
    e.preventDefault();
    const amountInput = document.getElementById('tx-amount');
    const amount = parseFloat(amountInput.value);

    if (!amount || amount <= 0) {
        showToast('Please enter a valid transaction amount', 'error');
        return;
    }

    try {
        const res = await fetch(`${config.txApiUrl}/transactions`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${state.token}`
            },
            body: JSON.stringify({ amount })
        });

        const data = await res.json();
        if (res.status === 201) {
            showToast(`Transaction #$${data.data.id} published ($${amount.toLocaleString()})! Processing via Kafka...`, 'info');
            amountInput.value = '';
            loadUserTransactions();
            loadFraudAlerts();
            loadFraudKPIs();
        } else {
            showToast(data.message || 'Failed to create transaction', 'error');
        }
    } catch (err) {
        showToast(`Error: ${err.message}`, 'error');
    }
}

async function loadUserTransactions(silent = false) {
    if (!state.token) return;

    try {
        const res = await fetch(`${config.txApiUrl}/transactions`, {
            headers: { 'Authorization': `Bearer ${state.token}` }
        });

        if (res.ok) {
            const data = await res.json();
            state.userTransactions = data.data || [];
            renderUserTransactions();
            updateUserStats();
        } else if (res.status === 403 || res.status === 401) {
            if (!silent) {
                handleLogout();
                showToast('Session expired. Please log in again.', 'warning');
            }
        }
    } catch (err) {
        if (!silent) console.error('Failed to load user transactions:', err);
    }
}

function renderUserTransactions() {
    const tbody = document.getElementById('user-tx-tbody');
    if (!state.userTransactions || state.userTransactions.length === 0) {
        tbody.innerHTML = `<tr><td colspan="5" class="empty-state">No transactions created yet. Send your first payment!</td></tr>`;
        return;
    }

    // Sort newest first
    const sorted = [...state.userTransactions].sort((a, b) => b.id - a.id);

    tbody.innerHTML = sorted.map(tx => {
        const statusClass = tx.status || 'PENDING';
        const formattedAmount = `₹${parseFloat(tx.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`;
        const createdDate = tx.createdAt ? new Date(tx.createdAt).toLocaleTimeString() : 'Just now';

        return `
            <tr>
                <td><strong class="code-pill">#${tx.id}</strong></td>
                <td><strong style="font-family: var(--font-mono); font-size: 1rem;">${formattedAmount}</strong></td>
                <td>
                    <span class="status-chip ${statusClass}">
                        ${statusClass}
                    </span>
                </td>
                <td><span style="color: var(--text-secondary);">${tx.userId}</span></td>
                <td><span class="text-muted" style="font-size: 0.82rem;">${createdDate}</span></td>
            </tr>
        `;
    }).join('');

    // Summary stats
    const total = state.userTransactions.length;
    const approved = state.userTransactions.filter(t => t.status === 'APPROVED').length;
    const flagged = state.userTransactions.filter(t => t.status === 'FLAGGED').length;

    document.getElementById('user-stat-total-tx').textContent = total;
    document.getElementById('user-stat-approved').textContent = approved;
    document.getElementById('user-stat-flagged').textContent = flagged;
}

function updateUserStats() {
    const total = state.userTransactions.length;
    const approved = state.userTransactions.filter(t => t.status === 'APPROVED' || t.status === 'SUCCESS').length;
    const flagged = state.userTransactions.filter(t => t.status === 'FLAGGED').length;

    document.getElementById('user-stat-total-tx').textContent = total;
    document.getElementById('user-stat-approved').textContent = approved;
    document.getElementById('user-stat-flagged').textContent = flagged;
}

// =============================================================================
// 5. Fraud Analyst Portal
// =============================================================================

function setFraudFilter(filter) {
    state.fraudFilter = filter;
    document.querySelectorAll('.filter-tab').forEach(btn => {
        btn.classList.toggle('active', btn.textContent.includes(filter) || (filter === 'ALL' && btn.textContent === 'All'));
    });
    loadFraudAlerts();
}

async function loadFraudAlerts(silent = false) {
    try {
        let url = `${config.fraudApiUrl}/fraud-alerts`;
        if (state.fraudFilter && state.fraudFilter !== 'ALL') {
            url += `?status=${state.fraudFilter}`;
        }

        const res = await fetch(url);
        if (res.ok) {
            const data = await res.json();
            state.fraudAlerts = data.data || [];
            renderFraudAlerts();
        }
    } catch (err) {
        if (!silent) console.error('Failed to load fraud alerts:', err);
    }
}

async function loadFraudKPIs() {
    try {
        // Total alerts
        const totalRes = await fetch(`${config.fraudApiUrl}/fraud-alerts/count`);
        if (totalRes.ok) {
            const totalData = await totalRes.json();
            document.getElementById('kpi-total-count').textContent = totalData.data || 0;
        }

        // Flagged count
        const flaggedRes = await fetch(`${config.fraudApiUrl}/fraud-alerts/count?status=FLAGGED`);
        if (flaggedRes.ok) {
            const flaggedData = await flaggedRes.json();
            const count = flaggedData.data || 0;
            document.getElementById('kpi-flagged-count').textContent = count;
            document.getElementById('fraud-badge-counter').textContent = count;
        }

        // Under Review count
        const reviewRes = await fetch(`${config.fraudApiUrl}/fraud-alerts/count?status=UNDER_REVIEW`);
        if (reviewRes.ok) {
            const reviewData = await reviewRes.json();
            document.getElementById('kpi-review-count').textContent = reviewData.data || 0;
        }

        // Resolved count
        const resolvedRes = await fetch(`${config.fraudApiUrl}/fraud-alerts/count?status=RESOLVED`);
        if (resolvedRes.ok) {
            const resolvedData = await resolvedRes.json();
            document.getElementById('kpi-resolved-count').textContent = resolvedData.data || 0;
        }
    } catch (err) {
        // Silently fail if fraud service is offline
    }
}

function renderFraudAlerts() {
    const container = document.getElementById('fraud-alerts-feed');
    if (!state.fraudAlerts || state.fraudAlerts.length === 0) {
        container.innerHTML = `<div class="empty-state">No fraud alerts found for filter: ${state.fraudFilter}</div>`;
        return;
    }

    // Sort newest first
    const sorted = [...state.fraudAlerts].sort((a, b) => b.id - a.id);

    container.innerHTML = sorted.map(alert => {
        const formattedAmount = `₹${parseFloat(alert.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`;
        const timestamp = alert.createdAt ? new Date(alert.createdAt).toLocaleString() : 'Just now';

        return `
            <div class="alert-item-card ${alert.status}">
                <div class="alert-main-info">
                    <div class="alert-header-line">
                        <span class="alert-tx-id">Txn #${alert.transactionId}</span>
                        <span class="alert-amount">${formattedAmount}</span>
                        <span class="status-chip ${alert.status}">${alert.status}</span>
                    </div>
                    <div class="alert-meta">
                        <span>User: <strong>${alert.userId}</strong></span>
                        <span>Logged: ${timestamp}</span>
                        <span>Alert ID: #${alert.id}</span>
                    </div>
                </div>
                <div class="alert-actions">
                    ${alert.status === 'FLAGGED' ? `
                        <button class="btn btn-sm btn-secondary" onclick="updateAlertStatus(${alert.id}, 'UNDER_REVIEW')">
                            Review
                        </button>
                        <button class="btn btn-sm btn-primary" onclick="updateAlertStatus(${alert.id}, 'RESOLVED')">
                            Resolve
                        </button>
                    ` : (alert.status === 'UNDER_REVIEW' ? `
                        <button class="btn btn-sm btn-primary" onclick="updateAlertStatus(${alert.id}, 'RESOLVED')">
                            Mark Resolved
                        </button>
                    ` : `
                        <span class="status-chip RESOLVED">Resolved</span>
                    `)}
                </div>
            </div>
        `;
    }).join('');
}

async function updateAlertStatus(alertId, newStatus) {
    try {
        const res = await fetch(`${config.fraudApiUrl}/fraud-alerts/${alertId}/status?status=${newStatus}`, {
            method: 'PATCH'
        });

        if (res.ok) {
            showToast(`Alert #${alertId} updated to ${newStatus}`, 'success');
            loadFraudAlerts();
            loadFraudKPIs();
        } else {
            showToast('Failed to update alert status', 'error');
        }
    } catch (err) {
        showToast(`Error: ${err.message}`, 'error');
    }
}

/**
 * Export Fraud Compliance Audit Report as CSV.
 * Fetches all evaluated fraud alerts from the backend, formats standard compliance headers,
 * and triggers an instant client-side download with a timestamped filename.
 */
async function exportFraudAuditReport() {
    try {
        showToast('Generating compliance audit report...', 'info');

        // Fetch full fraud alerts list
        const res = await fetch(`${config.fraudApiUrl}/fraud-alerts`);
        if (!res.ok) {
            showToast('Failed to fetch fraud alerts for export', 'error');
            return;
        }

        const json = await res.json();
        const alerts = json.data || [];

        if (alerts.length === 0) {
            showToast('No fraud records available to export', 'error');
            return;
        }

        // CSV Headers for Compliance Auditing
        const headers = [
            'Alert ID',
            'Transaction ID',
            'User ID',
            'Amount (INR)',
            'Status',
            'Risk Score (0-100)',
            'Rule Triggered',
            'Evaluation Reason',
            'Logged Timestamp'
        ];

        // Format and escape CSV rows
        const rows = alerts.map(a => [
            a.id,
            a.transactionId,
            `"${(a.userId || '').replace(/"/g, '""')}"`,
            Number(a.amount || 0).toFixed(2),
            a.status || 'FLAGGED',
            a.riskScore != null ? a.riskScore : 'N/A',
            `"${(a.ruleTriggered || '').replace(/"/g, '""')}"`,
            `"${(a.fraudReason || '').replace(/"/g, '""')}"`,
            `"${a.createdAt ? new Date(a.createdAt).toISOString() : ''}"`
        ]);

        const csvContent = [
            headers.join(','),
            ...rows.map(r => r.join(','))
        ].join('\r\n');

        // Create downloadable Blob
        const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        const dateStr = new Date().toISOString().slice(0, 10);

        link.setAttribute('href', url);
        link.setAttribute('download', `finflow_fraud_compliance_report_${dateStr}.csv`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);

        showToast(`Exported ${alerts.length} fraud audit records successfully!`, 'success');
    } catch (err) {
        console.error('Export audit report failed:', err);
        showToast('Error generating export report', 'error');
    }
}

// =============================================================================
// 6. Multi-Rule Attack Scenario Triggers & Live Simulation
// =============================================================================

// Trigger: Rapid-Fire Velocity Burst (4x $450 in 1 second)
async function triggerVelocitySpamAttack() {
    if (!state.token) {
        showToast('Please log in first to test Velocity Attack', 'error');
        return;
    }

    showToast('⚡ Launching Rapid-Fire Velocity Burst (4 rapid payments)...', 'info');

    for (let i = 1; i <= 4; i++) {
        try {
            await fetch(`${config.txApiUrl}/transactions`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${state.token}`
                },
                body: JSON.stringify({ amount: 450.00 })
            });
            showToast(`[Velocity ${i}/4] $450.00 published via Kafka`, i >= 4 ? 'error' : 'info');
        } catch (err) {
            console.error(err);
        }
        await new Promise(r => setTimeout(r, 250)); // Fast 250ms gap
    }

    loadUserTransactions(true);
    loadFraudAlerts(true);
    loadFraudKPIs();
}

// Trigger: Cumulative Smurfing Attack (3x $7,500 = $22,500 in 1 hour)
async function triggerCumulativeSmurfingAttack() {
    if (!state.token) {
        showToast('Please log in first to test Smurfing Attack', 'error');
        return;
    }

    showToast('🌊 Launching Cumulative Smurfing Attack (3x $7,500)...', 'info');

    for (let i = 1; i <= 3; i++) {
        try {
            await fetch(`${config.txApiUrl}/transactions`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${state.token}`
                },
                body: JSON.stringify({ amount: 7500.00 })
            });
            showToast(`[Smurf ${i}/3] $7,500.00 published (Total: $${(i * 7500).toLocaleString()})`, i >= 3 ? 'error' : 'info');
        } catch (err) {
            console.error(err);
        }
        await new Promise(r => setTimeout(r, 500));
    }

    loadUserTransactions(true);
    loadFraudAlerts(true);
    loadFraudKPIs();
}

// Full Multi-Rule Live Simulation
async function runLiveSimulation() {
    const simBtn = document.getElementById('btn-simulate-stream');
    simBtn.disabled = true;
    simBtn.textContent = '⏳ Running Multi-Attack Simulation...';

    showToast('Starting multi-rule Kafka transaction stream...', 'info');

    // Ensure we have a token
    if (!state.token) {
        try {
            const demoUser = `demo_user_${Math.floor(Math.random() * 1000)}`;
            const regRes = await fetch(`${config.txApiUrl}/api/auth/register`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    username: demoUser,
                    email: `${demoUser}@fintech.com`,
                    password: 'password123'
                })
            });
            const regData = await regRes.json();
            if (regData.data && regData.data.token) {
                state.token = regData.data.token;
                state.currentUser = demoUser;
                localStorage.setItem('finflow_jwt', state.token);
                localStorage.setItem('finflow_user', state.currentUser);
                updateSessionUI();
            }
        } catch (e) {
            showToast('Could not create demo user. Ensure Transaction service is running on :8080', 'error');
            simBtn.disabled = false;
            simBtn.textContent = '⚡ Run Multi-Attack Simulation';
            return;
        }
    }

    // Sequence of multi-rule attack vectors
    const simulationBatches = [
        { amount: 250.0, note: '🛒 Normal coffee & lunch ($250.00 -> APPROVED)' },
        { amount: 1500.0, note: '💻 Normal laptop purchase ($1,500.00 -> APPROVED)' },
        { amount: 18500.0, note: '🚨 Single High-Value Wire ($18,500.00 -> FLAGGED)' },
        { amount: 7500.0, note: '🌊 Smurfing Chunk #1 ($7,500.00)' },
        { amount: 7500.0, note: '🌊 Smurfing Chunk #2 ($7,500.00)' },
        { amount: 7500.0, note: '🚨 Smurfing Chunk #3 ($7,500 -> Total $22.5k -> FLAGGED)' }
    ];

    for (let i = 0; i < simulationBatches.length; i++) {
        const item = simulationBatches[i];
        try {
            await fetch(`${config.txApiUrl}/transactions`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${state.token}`
                },
                body: JSON.stringify({ amount: item.amount })
            });
            showToast(`[Stream] ${item.note}`, item.amount > 10000 || i === 5 ? 'error' : 'success');
        } catch (err) {
            console.error('Simulation error:', err);
        }

        loadUserTransactions(true);
        loadFraudAlerts(true);
        loadFraudKPIs();

        // Pause 1 second between transactions
        await new Promise(r => setTimeout(r, 1100));
    }

    simBtn.disabled = false;
    simBtn.textContent = '⚡ Run Multi-Attack Simulation';
    showToast('Multi-Attack simulation complete! Check Fraud tab for triage breakdown.', 'success');
}

// =============================================================================
// 7. Settings Modal & Toasts
// =============================================================================

function openConfigModal() {
    document.getElementById('config-tx-url').value = config.txApiUrl;
    document.getElementById('config-fraud-url').value = config.fraudApiUrl;
    document.getElementById('config-modal').style.display = 'flex';
}

function closeConfigModal() {
    document.getElementById('config-modal').style.display = 'none';
}

function saveConfig() {
    config.txApiUrl = document.getElementById('config-tx-url').value.trim();
    config.fraudApiUrl = document.getElementById('config-fraud-url').value.trim();
    localStorage.setItem('finflow_tx_url', config.txApiUrl);
    localStorage.setItem('finflow_fraud_url', config.fraudApiUrl);
    closeConfigModal();
    checkSystemHealth();
    showToast('API Configuration saved.', 'info');
}

function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;

    const icon = type === 'success' ? '✅' : (type === 'error' ? '🚨' : 'ℹ️');
    toast.innerHTML = `<span>${icon}</span> <span>${message}</span>`;

    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateX(50px)';
        setTimeout(() => toast.remove(), 300);
    }, 4000);
}
