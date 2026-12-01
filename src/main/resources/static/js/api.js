/**
 * Academic Intelligence Platform - API Client & Session Manager
 */

const API_BASE = window.location.origin;

const AuthManager = {
    getToken() {
        return localStorage.getItem('ai_token');
    },
    getUser() {
        try {
            return JSON.parse(localStorage.getItem('ai_user')) || null;
        } catch (e) {
            return null;
        }
    },
    saveSession(jwtResponse) {
        localStorage.setItem('ai_token', jwtResponse.token);
        localStorage.setItem('ai_user', JSON.stringify({
            id: jwtResponse.id,
            username: jwtResponse.username,
            email: jwtResponse.email,
            role: jwtResponse.role,
            studentId: jwtResponse.studentId || jwtResponse.username,
            name: jwtResponse.name || jwtResponse.username
        }));
    },
    clearSession() {
        localStorage.removeItem('ai_token');
        localStorage.removeItem('ai_user');
    },
    isAuthenticated() {
        return !!this.getToken();
    },
    requireAuth(allowedRoles = []) {
        if (!this.isAuthenticated()) {
            window.location.href = '/login.html';
            return false;
        }
        const user = this.getUser();
        if (allowedRoles.length > 0 && user && !allowedRoles.includes(user.role)) {
            alert("Access Restricted: Your account does not have permission for this portal.");
            this.redirectByRole();
            return false;
        }
        return true;
    },
    redirectByRole() {
        const user = this.getUser();
        if (!user) {
            window.location.href = '/login.html';
            return;
        }
        if (user.role === 'STUDENT') {
            window.location.href = '/student.html';
        } else if (user.role === 'FACULTY') {
            window.location.href = '/faculty.html';
        } else if (user.role === 'ADMIN') {
            window.location.href = '/admin.html';
        } else {
            window.location.href = '/login.html';
        }
    }
};

async function apiRequest(endpoint, options = {}) {
    const headers = options.headers || {};
    const token = AuthManager.getToken();

    if (token && !headers['Authorization']) {
        headers['Authorization'] = `Bearer ${token}`;
    }

    if (!headers['Content-Type'] && !(options.body instanceof FormData)) {
        headers['Content-Type'] = 'application/json';
    }

    options.headers = headers;

    try {
        const response = await fetch(`${API_BASE}${endpoint}`, options);

        if (response.status === 401) {
            AuthManager.clearSession();
            if (!window.location.pathname.endsWith('login.html') && !window.location.pathname.endsWith('index.html')) {
                window.location.href = '/login.html';
            }
            throw new Error("Session expired. Please log in again.");
        }

        if (response.status === 403) {
            throw new Error("Access Denied: You do not have permission to view or modify this record.");
        }

        if (response.status === 204) {
            return null;
        }

        const contentType = response.headers.get("content-type");
        if (contentType && contentType.includes("text/csv")) {
            return await response.text();
        }

        const data = await response.json();
        if (!response.ok) {
            const errorMsg = data.message || data.error || (data.errors ? Object.values(data.errors).join(', ') : `HTTP Error ${response.status}`);
            throw new Error(errorMsg);
        }

        return data;
    } catch (err) {
        console.error(`API Error on ${endpoint}:`, err);
        throw err;
    }
}

// REST API Methods
const API = {
    // Auth
    async login(username, password) {
        const res = await apiRequest('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password })
        });
        AuthManager.saveSession(res);
        return res;
    },
    async register(username, email, password) {
        const res = await apiRequest('/api/auth/register', {
            method: 'POST',
            body: JSON.stringify({ username, email, password })
        });
        AuthManager.saveSession(res);
        return res;
    },
    logout() {
        AuthManager.clearSession();
        window.location.href = '/login.html';
    },

    // Student Data
    async getStudent(identifier) {
        return await apiRequest(`/api/students/${identifier}`);
    },
    async getAllStudents() {
        return await apiRequest('/api/students');
    },
    async getAcademicRecords(studentId) {
        return await apiRequest(`/api/academics/${studentId}`);
    },
    async getSubjectMarks(studentId) {
        return await apiRequest(`/api/academics/${studentId}/subject-marks`);
    },
    async getAttendance(studentId) {
        return await apiRequest(`/api/attendance/${studentId}`);
    },
    async getBacklogs(studentId) {
        return await apiRequest(`/api/backlogs/${studentId}`);
    },
    async getSkills(studentId) {
        return await apiRequest(`/api/skills/${studentId}`);
    },
    async addSkill(studentId, skillName, certificationName) {
        return await apiRequest(`/api/skills/${studentId}`, {
            method: 'POST',
            body: JSON.stringify({
                skillName,
                certificationName,
                certificationDate: new Date().toISOString().split('T')[0]
            })
        });
    },

    // Analytics & Machine Learning
    async getAdvisoryPrediction(studentId) {
        return await apiRequest(`/api/predictions/${studentId}/advisory`);
    },
    async recalculatePrediction(studentId) {
        return await apiRequest(`/api/predictions/${studentId}/recalculate`, {
            method: 'POST'
        });
    },
    async saveCounselingNote(studentId, counselingNote) {
        return await apiRequest(`/api/students/${studentId}/counseling-note`, {
            method: 'PUT',
            body: JSON.stringify({ counselingNote })
        });
    },
    async getPredictionHistory(studentId) {
        return await apiRequest(`/api/predictions/${studentId}/history`);
    },
    async getWeakSubjects(studentId) {
        return await apiRequest(`/api/analytics/weak-subjects/${studentId}`);
    },
    async getCorrelation() {
        return await apiRequest('/api/analytics/correlation');
    },
    async getEarlyWarningQueue(riskLevel, maxAttendance, minBacklogs) {
        const params = new URLSearchParams();
        if (riskLevel && riskLevel !== 'ALL') params.append('riskLevel', riskLevel);
        if (maxAttendance) params.append('maxAttendance', maxAttendance);
        if (minBacklogs) params.append('minBacklogs', minBacklogs);
        return await apiRequest(`/api/analytics/early-warning-queue?${params.toString()}`);
    },
    async getOverview() {
        return await apiRequest('/api/analytics/overview');
    },

    // Bulk Ingestion
    async getCsvTemplate() {
        return await apiRequest('/api/ingestion/template');
    },
    async previewCsv(file) {
        const formData = new FormData();
        formData.append('file', file);
        return await apiRequest('/api/ingestion/preview', {
            method: 'POST',
            body: formData
        });
    },
    async commitBatch(rows) {
        return await apiRequest('/api/ingestion/commit', {
            method: 'POST',
            body: JSON.stringify({ rowsToCommit: rows })
        });
    },

    // Admin Account Provisioning (Admin Only)
    async provisionAccount(accountData) {
        return await apiRequest('/api/admin/accounts', {
            method: 'POST',
            body: JSON.stringify(accountData)
        });
    },
    async listAccounts() {
        return await apiRequest('/api/admin/accounts');
    }
};

// UI Feedback Toast
function showToast(message, type = 'info') {
    let container = document.getElementById('toast-container');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toast-container';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.innerHTML = `<span>${message}</span>`;
    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        setTimeout(() => toast.remove(), 200);
    }, 3500);
}
