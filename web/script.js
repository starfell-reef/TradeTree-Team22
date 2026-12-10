const modal = document.getElementById('create-profile-modal');
const openButton = document.getElementById('open-create-profile');
const closeButton = document.getElementById('close-create-profile');

if (modal && openButton && closeButton) {
    openButton.addEventListener('click', function () {
        modal.hidden = false;
        modal.querySelector('input').focus();
    });

    closeButton.addEventListener('click', function () {
        modal.hidden = true;
        openButton.focus();
    });

    window.addEventListener('click', function (event) {
        if (event.target === modal) {
            modal.hidden = true;
            openButton.focus();
        }
    });

    window.addEventListener('keydown', function (event) {
        if (event.key === 'Escape' && !modal.hidden) {
            modal.hidden = true;
            openButton.focus();
        }
    });
}

const loginForm = document.getElementById('login-form');
const createProfileForm = document.getElementById('create-profile-form');

async function sendApiRequest(apiBaseUrl, path, options) {
    let response;
    try {
        response = await fetch(`${apiBaseUrl}${path}`, {
            ...options,
            credentials: options.credentials || 'omit',
            headers: {
                'Content-Type': 'application/json',
                ...options.headers
            }
        });
    } catch {
        throw new Error('Unable to connect to TradeTree. Make sure the backend is running.');
    }

    if (!response.ok) {
        let message = 'The request could not be completed.';
        try {
            const body = await response.json();
            message = body.error || body.detail || message;
        } catch {
            // Use the generic message if the server did not return JSON.
        }
        const error = new Error(message);
        error.status = response.status;
        throw error;
    }

    return response.status === 204 ? null : response.json();
}

function getApiBaseUrl() {
    const configuredUrl = document.querySelector('meta[name="api-base-url"]')?.content;
    const apiUrl = new URL(configuredUrl || `http://${window.location.hostname}:8080`);
    const localHosts = ['localhost', '127.0.0.1'];
    if (localHosts.includes(apiUrl.hostname) && localHosts.includes(window.location.hostname)) {
        apiUrl.hostname = window.location.hostname;
    }
    return apiUrl.origin;
}

function updateSignedInUser(username, role) {
    const signedInName = `@${username}`;
    document.querySelectorAll('.left-sidebar .display-name').forEach(function (element) {
        element.textContent = username;
    });
    document.querySelectorAll('.left-sidebar .username').forEach(function (element) {
        element.textContent = signedInName;
    });

    const loginLink = document.querySelector('.site-header nav a[href="login.html"]');
    if (loginLink) {
        loginLink.href = role === 'admin' ? 'adminProfile.html' : 'profile.html';
        loginLink.textContent = signedInName;
        loginLink.setAttribute('aria-label', `Signed in as ${signedInName}`);
    }
}

if (loginForm && createProfileForm) {
    const apiBaseUrl = getApiBaseUrl();
    const authStatus = document.getElementById('auth-status');
    const createProfileStatus = document.getElementById('create-profile-status');
    const loginPassword = document.getElementById('password');

    function setStatus(element, message, type) {
        element.textContent = message;
        element.dataset.status = type;
    }

    loginForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        const submitButton = loginForm.querySelector('button[type="submit"]');
        submitButton.disabled = true;
        setStatus(authStatus, 'Signing in...', 'info');
        try {
            const profile = await sendApiRequest(apiBaseUrl, '/api/users/login', {
                method: 'POST',
                credentials: 'include',
                body: JSON.stringify({
                    username: document.getElementById('username').value,
                    password: loginPassword.value
                })
            });
            loginPassword.value = '';
            updateSignedInUser(profile.username, 'user');
            setStatus(authStatus, `Sign-in successful. Welcome, ${profile.username}.`, 'success');
            window.location.href = 'marketplace.html';
        } catch (error) {
            setStatus(authStatus, error.message, 'error');
        } finally {
            submitButton.disabled = false;
        }
    });

    createProfileForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        const submitButton = createProfileForm.querySelector('button[type="submit"]');
        submitButton.disabled = true;
        setStatus(createProfileStatus, 'Creating your profile...', 'info');
        try {
            const profile = await sendApiRequest(apiBaseUrl, '/api/users', {
                method: 'POST',
                body: JSON.stringify({
                    username: document.getElementById('new-username').value,
                    name: document.getElementById('new-name').value,
                    email: document.getElementById('new-email').value,
                    password: document.getElementById('new-password').value
                })
            });
            document.getElementById('new-password').value = '';
            document.getElementById('username').value = profile.username;
            modal.hidden = true;
            createProfileForm.reset();
            setStatus(authStatus, 'Profile created successfully. Sign in with your username and password.', 'success');
            document.getElementById('password').focus();
        } catch (error) {
            setStatus(createProfileStatus, error.message, 'error');
        } finally {
            submitButton.disabled = false;
        }
    });

}

const adminPage = document.body.dataset.adminPage === 'true';

if (adminPage) {
    const apiBaseUrl = getApiBaseUrl();
    const gate = document.createElement('section');
    gate.className = 'admin-access-gate';
    gate.setAttribute('aria-labelledby', 'admin-access-title');
    gate.innerHTML = `
        <div class="admin-access-card">
            <h1 id="admin-access-title">Admin access required</h1>
            <p>Sign in with an administrator account to continue.</p>
            <form id="admin-access-form">
                <label for="admin-access-username">Admin username</label>
                <input id="admin-access-username" name="username" autocomplete="username"
                    maxlength="30" required>
                <label for="admin-access-password">Password</label>
                <input id="admin-access-password" name="password" type="password"
                    autocomplete="current-password" maxlength="128" required>
                <button type="submit">Sign in</button>
            </form>
            <p id="admin-access-status" role="status" aria-live="polite"></p>
            <a href="marketplace.html">Back to marketplace</a>
        </div>`;
    document.body.append(gate);

    const form = gate.querySelector('#admin-access-form');
    const usernameInput = gate.querySelector('#admin-access-username');
    const passwordInput = gate.querySelector('#admin-access-password');
    const accessStatus = gate.querySelector('#admin-access-status');
    usernameInput.focus();

    function setAccessStatus(message, type) {
        accessStatus.textContent = message;
        accessStatus.dataset.status = type;
    }

    function grantAdminAccess(username) {
        document.body.dataset.adminAuthorized = 'true';
        gate.hidden = true;
        updateSignedInUser(username, 'admin');
        const navigation = document.querySelector('.site-header nav ul')
            || document.querySelector('.site-header nav');
        if (navigation && !document.querySelector('.admin-logout')) {
            const logout = document.createElement('button');
            logout.type = 'button';
            logout.className = 'admin-logout';
            logout.textContent = `Sign out (${username})`;
            logout.addEventListener('click', async function () {
                logout.disabled = true;
                try {
                    await sendApiRequest(apiBaseUrl, '/api/admin/session', {
                        method: 'DELETE',
                        credentials: 'include'
                    });
                    document.body.dataset.adminAuthorized = 'false';
                    window.location.href = 'marketplace.html';
                } catch (error) {
                    logout.disabled = false;
                    window.alert(error.message);
                }
            });
            if (navigation.tagName === 'UL') {
                const item = document.createElement('li');
                item.append(logout);
                navigation.append(item);
            } else {
                navigation.append(logout);
            }
        }

        loadAdminAnalytics();
    }

    async function loadAdminAnalytics() {
        const status = document.getElementById('analytics-status');
        const results = document.getElementById('analytics-results');
        if (!status || !results) {
            return;
        }

        status.textContent = 'Loading analytics...';
        status.dataset.status = 'info';
        try {
            const analytics = await sendApiRequest(apiBaseUrl, '/api/admin/analytics', {
                method: 'GET',
                credentials: 'include'
            });
            for (const period of ['week', 'month', 'year']) {
                const values = analytics[period];
                document.getElementById(`${period}-accounts`).textContent = values.accountsCreated;
                document.getElementById(`${period}-active`).textContent = values.activeUsers;
                document.getElementById(`${period}-dates`).textContent =
                    `${values.startDate} through ${values.endDate} (UTC)`;
            }
            results.hidden = false;
            status.textContent = 'Analytics loaded.';
            status.dataset.status = 'success';
        } catch (error) {
            status.textContent = error.message;
            status.dataset.status = 'error';
            if (error.status === 401) {
                document.body.dataset.adminAuthorized = 'false';
                results.hidden = true;
                gate.hidden = false;
                passwordInput.value = '';
                setAccessStatus('Your admin session has expired. Please sign in again.', 'error');
            }
        }
    }

    form.addEventListener('submit', async function (event) {
        event.preventDefault();
        const submitButton = form.querySelector('button[type="submit"]');
        submitButton.disabled = true;
        setAccessStatus('Verifying administrator account...', 'info');

        try {
            await sendApiRequest(apiBaseUrl, '/api/admin/session', {
                method: 'POST',
                credentials: 'include',
                body: JSON.stringify({
                    username: usernameInput.value,
                    password: passwordInput.value
                })
            });
            passwordInput.value = '';
            window.location.href = 'marketplace.html';
        } catch (error) {
            passwordInput.value = '';
            setAccessStatus(error.status === 401
                ? 'Those credentials do not belong to an administrator account.'
                : error.message, 'error');
        } finally {
            submitButton.disabled = false;
        }
    });

    sendApiRequest(apiBaseUrl, '/api/admin/session', {
        method: 'GET',
        credentials: 'include'
    }).then(function (session) {
        grantAdminAccess(session.username);
    }).catch(function (error) {
        if (document.body.dataset.adminAuthorized === 'true') {
            return;
        }
        gate.hidden = false;
        setAccessStatus(error.status === 401
            ? 'Sign in with an administrator account to continue.'
            : error.message, error.status === 401 ? 'info' : 'error');
    });
}

if (!adminPage) {
    const apiBaseUrl = getApiBaseUrl();
    const loginLink = document.querySelector('.site-header nav a[href="login.html"]');
    sendApiRequest(apiBaseUrl, '/api/users/session', {
        method: 'GET',
        credentials: 'include'
    }).then(function (profile) {
        updateSignedInUser(profile.username, 'user');
    }).catch(function (error) {
        if (error.status === 401) {
            return sendApiRequest(apiBaseUrl, '/api/admin/session', {
                method: 'GET',
                credentials: 'include'
            }).then(function (session) {
                updateSignedInUser(session.username, 'admin');
            }).catch(function (adminError) {
                if (adminError.status !== 401 && loginLink) {
                    loginLink.textContent = 'Account unavailable';
                    loginLink.setAttribute('aria-label', 'Unable to load the signed-in account');
                }
            });
        }
        if (loginLink) {
            loginLink.textContent = 'Account unavailable';
            loginLink.setAttribute('aria-label', 'Unable to load the signed-in account');
        }
    });
}

const currentPage = window.location.pathname.split('/').pop() || 'index.html';

const reportDialog = document.querySelector('.report-dialog');
const reportForm = document.getElementById('report-form');

if (reportDialog && reportForm) {
    let reportOpener;
    const reportTitle = document.getElementById('report-dialog-title');
    const reportDetails = document.getElementById('report-details');
    const reportStatus = reportForm.querySelector('.report-status');
    const apiBaseUrl = getApiBaseUrl();

    document.querySelectorAll('[data-report-open]').forEach(function (button) {
        button.addEventListener('click', function () {
            reportOpener = button;
            const target = button.dataset.reportTarget;
            const targetElement = target === 'listing'
                ? document.querySelector('.listing-title h2')
                : document.querySelector('.profile-block .username, aside .username');
            reportForm.dataset.targetType = target;
            reportForm.dataset.targetName =
                targetElement?.textContent.trim().replace(/^@/, '') || target;
            reportForm.dataset.targetPath = target === 'listing' ? 'listing.html' : 'profile.html';
            reportTitle.textContent = `Report ${target}`;
            reportDetails.placeholder = `Explain why you are reporting this ${target}`;
            reportStatus.textContent = '';
            reportForm.reset();
            reportDialog.showModal();
            document.getElementById('report-reason').focus();
        });
    });

    reportForm.querySelector('.report-cancel').addEventListener('click', function () {
        reportDialog.close();
    });

    reportDialog.addEventListener('close', function () {
        if (reportOpener) {
            reportOpener.focus();
        }
    });

    reportForm.addEventListener('submit', async function (event) {
        event.preventDefault();
        const submitButton = reportForm.querySelector('button[type="submit"]');
        submitButton.disabled = true;
        reportStatus.textContent = 'Submitting report...';
        try {
            await sendApiRequest(apiBaseUrl, '/api/reports', {
                method: 'POST',
                credentials: 'include',
                body: JSON.stringify({
                    targetType: reportForm.dataset.targetType,
                    targetName: reportForm.dataset.targetName,
                    targetPath: reportForm.dataset.targetPath,
                    reason: document.getElementById('report-reason').value,
                    details: reportDetails.value
                })
            });
            reportForm.reset();
            reportStatus.textContent = 'Report submitted. You can view it under Tickets.';
        } catch (error) {
            reportStatus.textContent = error.status === 401
                ? 'Sign in to submit a report.'
                : error.message;
        } finally {
            submitButton.disabled = false;
        }
    });
}

const reportReasonLabels = {
    harassment: 'Harassment or bullying',
    scam: 'Scam or fraud',
    'inappropriate-content': 'Inappropriate content',
    'prohibited-item': 'Prohibited item',
    spam: 'Spam',
    other: 'Other'
};

function renderReportItems(reports, container, adminMode, currentUsername) {
    container.replaceChildren();
    if (reports.length === 0) {
        return;
    }

    reports.forEach(function (report) {
        const item = document.createElement('article');
        item.className = adminMode || container.id === 'tickets-list' ? 'ticket-item' : 'report-item';

        const statusText = report.status === 'RESOLVED' ? 'Resolved' : 'In progress';
        const ticketDetails = document.createElement('details');
        const summary = document.createElement('summary');
        summary.textContent =
            `Reported ${report.targetType.toLocaleLowerCase()}: ${report.targetName} — ${statusText}`;
        ticketDetails.append(summary);

        if (adminMode) {
            const expectedTargetPath = report.targetType === 'LISTING' ? 'listing.html' : 'profile.html';
            if (report.targetPath === expectedTargetPath) {
                const targetLink = document.createElement('a');
                targetLink.href = report.targetPath;
                targetLink.target = '_blank';
                targetLink.rel = 'noopener';
                targetLink.textContent = report.targetType === 'LISTING'
                    ? 'Open reported listing'
                    : 'Open reported user profile';
                ticketDetails.append(targetLink);
            }

            const reporter = document.createElement('p');
            reporter.textContent = `Submitted by: @${report.reporterUsername}`;
            ticketDetails.append(reporter);
        }

        const status = document.createElement('p');
        status.textContent = `Status: ${statusText}`;
        ticketDetails.append(status);

        const reason = document.createElement('p');
        reason.textContent = `Reason: ${reportReasonLabels[report.reason] || report.reason}`;
        ticketDetails.append(reason);

        const details = document.createElement('p');
        details.textContent = `Details: ${report.details}`;
        ticketDetails.append(details);

        if (adminMode && report.status !== 'RESOLVED') {
            const resolveButton = document.createElement('button');
            resolveButton.type = 'button';
            resolveButton.textContent = 'Mark resolved';
            resolveButton.dataset.reportAction = 'resolve';
            resolveButton.dataset.reportId = report.id;
            ticketDetails.append(resolveButton);
        }

        if (!adminMode || report.reporterUsername === currentUsername) {
            const deleteButton = document.createElement('button');
            deleteButton.type = 'button';
            deleteButton.textContent = 'Delete report';
            deleteButton.dataset.reportAction = 'delete';
            deleteButton.dataset.reportId = report.id;
            ticketDetails.append(deleteButton);
        }

        item.append(ticketDetails);
        container.append(item);
    });
}

function bindReportActions(container, status, reloadReports, apiBaseUrl) {
    container.addEventListener('click', async function (event) {
        if (!(event.target instanceof Element)) {
            return;
        }
        const button = event.target.closest('button[data-report-action]');
        if (!button) {
            return;
        }

        const action = button.dataset.reportAction;
        if (action === 'delete' && !window.confirm('Delete this report? This cannot be undone.')) {
            return;
        }

        button.disabled = true;
        status.textContent = action === 'resolve' ? 'Resolving ticket...' : 'Deleting report...';
        try {
            const ticketId = encodeURIComponent(button.dataset.reportId);
            await sendApiRequest(
                apiBaseUrl,
                action === 'resolve'
                    ? `/api/admin/reports/${ticketId}/resolve`
                    : `/api/reports/${ticketId}`,
                {
                    method: action === 'resolve' ? 'POST' : 'DELETE',
                    credentials: 'include'
                }
            );
            await reloadReports();
        } catch (error) {
            status.textContent = error.message;
            status.dataset.status = 'error';
        } finally {
            button.disabled = false;
        }
    });
}

const myReportsList = document.getElementById('my-reports-list');

if (myReportsList) {
    const apiBaseUrl = getApiBaseUrl();
    const status = document.getElementById('my-reports-status');

    async function loadMyReports() {
        try {
            const reports = await sendApiRequest(apiBaseUrl, '/api/reports/mine', {
                method: 'GET',
                credentials: 'include'
            });
            renderReportItems(reports, myReportsList, false);
            status.textContent = reports.length ? '' : 'You have not submitted any reports.';
        } catch (error) {
            status.textContent = error.status === 401
                ? 'Sign in to view your reports.'
                : error.message;
        }
    }

    bindReportActions(myReportsList, status, loadMyReports, apiBaseUrl);
    loadMyReports();
}

const ticketsList = document.getElementById('tickets-list');

if (ticketsList) {
    const apiBaseUrl = getApiBaseUrl();
    const status = document.getElementById('tickets-status');
    const signInPrompt = document.getElementById('tickets-sign-in');

    async function loadTickets() {
        status.textContent = 'Loading tickets...';
        signInPrompt.hidden = true;

        try {
            let session;
            let adminMode = false;
            try {
                session = await sendApiRequest(apiBaseUrl, '/api/users/session', {
                    method: 'GET',
                    credentials: 'include'
                });
            } catch (error) {
                if (error.status !== 401) {
                    throw error;
                }
                session = await sendApiRequest(apiBaseUrl, '/api/admin/session', {
                    method: 'GET',
                    credentials: 'include'
                });
                adminMode = true;
            }

            const reports = await sendApiRequest(
                apiBaseUrl,
                adminMode ? '/api/admin/reports' : '/api/reports/mine',
                { method: 'GET', credentials: 'include' }
            );
            renderReportItems(reports, ticketsList, adminMode, session.username);
            status.textContent = reports.length
                ? 'Tickets loaded.'
                : 'No tickets have been submitted.';
        } catch (error) {
            status.textContent = error.status === 401
                ? 'Sign in to view tickets.'
                : error.message;
            signInPrompt.hidden = error.status !== 401;
            status.dataset.status = 'error';
        }
    }

    bindReportActions(ticketsList, status, loadTickets, apiBaseUrl);
    loadTickets();
}

document.querySelectorAll('a[href]').forEach(function (link) {
    const destination = link.getAttribute('href').split(/[?#]/, 1)[0];
    if (destination === currentPage) {
        link.setAttribute('aria-current', 'page');
    }
});

const searchTargets = {
    'listing-search': '.listing-card',
    'profile-search': '.listing-card',
    'ticket-search': '.ticket-item',
    'conversation-search': '.conversation-item'
};

Object.entries(searchTargets).forEach(function ([inputId, targetSelector]) {
    const input = document.getElementById(inputId);
    if (!input) {
        return;
    }

    if (inputId === 'listing-search' && document.getElementById('marketplace-search-form')) {
        return;
    }

    input.addEventListener('input', function () {
        const query = input.value.trim().toLocaleLowerCase();
        Array.from(document.querySelectorAll(targetSelector)).forEach(function (item) {
            item.hidden = !item.textContent.toLocaleLowerCase().includes(query);
        });
    });
});

const marketplaceSearchForm = document.getElementById('marketplace-search-form');

if (marketplaceSearchForm) {
    const listingInput = document.getElementById('listing-search');
    const zipInput = document.getElementById('zip-search');
    const listings = Array.from(document.querySelectorAll('.listing-grid .listing-card'));
    const status = document.getElementById('marketplace-search-status');

    marketplaceSearchForm.addEventListener('submit', function (event) {
        event.preventDefault();
        const query = listingInput.value.trim().toLocaleLowerCase();
        const zip = zipInput.value.trim();
        let visibleCount = 0;

        listings.forEach(function (listing) {
            const matchesText = !query || listing.textContent.toLocaleLowerCase().includes(query);
            const matchesZip = !zip || listing.dataset.zip === zip;
            listing.hidden = !matchesText || !matchesZip;
            if (!listing.hidden) {
                visibleCount += 1;
            }
        });

        status.hidden = visibleCount > 0;
        status.textContent = zip && query
            ? `No listings match "${listingInput.value.trim()}" in ZIP code ${zip}.`
            : zip
                ? `No listings are currently available in ZIP code ${zip}.`
                : `No listings match "${listingInput.value.trim()}".`;
    });
}
