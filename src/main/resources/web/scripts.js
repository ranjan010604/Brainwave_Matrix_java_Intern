document.addEventListener('DOMContentLoaded', function() {
    // View management
    const views = {
        login: document.getElementById('login-view'),
        create: document.getElementById('create-view'),
        menu: document.getElementById('menu-view'),
        transaction: document.getElementById('transaction-view')
    };

    const messageBox = document.getElementById('message-box');
    let currentSession = null;
    let currentAccount = null;
    let serverPort = 4567; // Default port, will be updated

    // Function to get the API base URL
    function getApiBaseUrl() {
        // Use the current hostname and detected port
        return `${window.location.protocol}//${window.location.hostname}:${serverPort}`;
    }

    // First, detect the server port
    detectServerPort();

    function detectServerPort() {
        // Try to detect the port from the health endpoint
        const portsToTry = [4567, 8080, 8081, 8082, 3000, 4568, 4569, 4570];

        const tryPort = (index = 0) => {
            if (index >= portsToTry.length) {
                console.warn('Could not detect server port, using default: 4567');
                initializeApp();
                return;
            }

            const port = portsToTry[index];
            fetch(`http://${window.location.hostname}:${port}/api/health`)
                .then(response => {
                    if (response.ok) {
                        return response.json();
                    }
                    throw new Error('Health check failed');
                })
                .then(data => {
                    serverPort = data.port || port;
                    console.log(`Detected server running on port: ${serverPort}`);
                    initializeApp();
                })
                .catch(() => {
                    // Try next port
                    tryPort(index + 1);
                });
        };

        tryPort();
    }

    function initializeApp() {
        // Create neural network lines
        createNeuralLines();

        // Set up all event listeners
        setupEventListeners();

        // Initialize with login view
        showView('login');

        console.log('Web ATM interface initialized. Server API at:', getApiBaseUrl());
    }

    function showView(viewName) {
        for (const key in views) {
            views[key].classList.remove('active');
        }
        views[viewName].classList.add('active');
        hideMessage();
    }

    function showMessage(message, isError = false) {
        messageBox.textContent = message;
        messageBox.classList.add('show');
        if (isError) {
            messageBox.classList.add('error');
        } else {
            messageBox.classList.remove('error');
        }

        setTimeout(() => {
            hideMessage();
        }, 5000);
    }

    function hideMessage() {
        messageBox.classList.remove('show');
    }

    // Function to update the displayed balance
    function updateDisplayedBalance(newBalance) {
        document.getElementById('current-balance').textContent = newBalance.toFixed(2);
        if (currentAccount) {
            currentAccount.balance = newBalance;
        }
    }

    // API calls
    async function apiCall(endpoint, options = {}) {
        const fullUrl = `${getApiBaseUrl()}${endpoint}`;
        const defaultOptions = {
            headers: {
                'Content-Type': 'application/json',
                'Authorization': currentSession
            }
        };

        const mergedOptions = {
            ...defaultOptions,
            ...options,
            headers: {
                ...defaultOptions.headers,
                ...options.headers
            }
        };

        if (mergedOptions.body) {
            mergedOptions.body = JSON.stringify(mergedOptions.body);
        }

        try {
            const response = await fetch(fullUrl, mergedOptions);

            // Handle non-JSON responses
            if (!response.ok) {
                const errorText = await response.text();
                let errorMessage = errorText || `HTTP ${response.status}: ${response.statusText}`;

                try {
                    const errorData = JSON.parse(errorText);
                    errorMessage = errorData.message || errorMessage;
                } catch (e) {
                    // Not JSON, use the text as is
                }

                throw new Error(errorMessage);
            }

            const data = await response.json();
            return data;
        } catch (error) {
            console.error('API call failed to', fullUrl, error);

            if (error.message.includes('Failed to fetch')) {
                throw new Error('Cannot connect to the server. Please make sure the backend is running.');
            }

            throw error;
        }
    }

    function setupEventListeners() {
        // Navigation
        document.getElementById('show-create').addEventListener('click', function(e) {
            e.preventDefault();
            showView('create');
        });

        document.getElementById('show-login').addEventListener('click', function(e) {
            e.preventDefault();
            showView('login');
        });

        // Login form
        document.getElementById('login-form').addEventListener('submit', async function(e) {
            e.preventDefault();
            const accountNumber = document.getElementById('account-number').value;
            const pin = document.getElementById('pin').value;

            try {
                const response = await apiCall('/api/login', {
                    method: 'POST',
                    body: { accountNumber, pin }
                });

                if (response.success) {
                    currentSession = response.sessionToken;
                    currentAccount = response.account;

                    document.getElementById('current-account').textContent = currentAccount.accountNumber;
                    updateDisplayedBalance(currentAccount.balance);

                    showView('menu');
                    showMessage('Access granted. Welcome to NeuralBank.');
                } else {
                    showMessage('Authentication failed. Please check your credentials.', true);
                }
            } catch (error) {
                showMessage('Login failed: ' + error.message, true);
            }
        });

        // Create account form
        document.getElementById('create-form').addEventListener('submit', async function(e) {
            e.preventDefault();
            const accountNumber = document.getElementById('new-account-number').value;
            const pin = document.getElementById('new-pin').value;

            // Validate inputs
            if (!accountNumber || !pin) {
                showMessage('Please fill in all fields', true);
                return;
            }

            if (pin.length < 4) {
                showMessage('PIN must be at least 4 characters', true);
                return;
            }

            try {
                const response = await apiCall('/api/accounts', {
                    method: 'POST',
                    body: { accountNumber, pin }
                });

                if (response.success) {
                    // Clear the form
                    document.getElementById('new-account-number').value = '';
                    document.getElementById('new-pin').value = '';

                    showView('login');
                    showMessage('Account created successfully. You can now login.');
                } else {
                    showMessage('Account creation failed: ' + response.message, true);
                }
            } catch (error) {
                showMessage('Account creation failed: ' + error.message, true);
            }
        });

        // Menu actions
        document.getElementById('check-balance').addEventListener('click', async function() {
            try {
                const response = await apiCall(`/api/accounts/${currentAccount.accountNumber}/balance`);
                // Update the local balance with the latest from server
                updateDisplayedBalance(response.balance);
                showMessage(`Current balance: $${response.balance.toFixed(2)}`);
            } catch (error) {
                showMessage('Failed to get balance: ' + error.message, true);
            }
        });

        document.getElementById('deposit-btn').addEventListener('click', function() {
            document.getElementById('transaction-title').textContent = 'Deposit';
            document.getElementById('amount-label').textContent = 'Deposit Amount:';
            document.getElementById('target-account-group').style.display = 'none';
            document.getElementById('amount').value = '';
            showView('transaction');
        });

        document.getElementById('withdraw-btn').addEventListener('click', function() {
            document.getElementById('transaction-title').textContent = 'Withdraw';
            document.getElementById('amount-label').textContent = 'Withdrawal Amount:';
            document.getElementById('target-account-group').style.display = 'none';
            document.getElementById('amount').value = '';
            showView('transaction');
        });

        document.getElementById('transfer-btn').addEventListener('click', function() {
            document.getElementById('transaction-title').textContent = 'Transfer';
            document.getElementById('amount-label').textContent = 'Transfer Amount:';
            document.getElementById('target-account-group').style.display = 'block';
            document.getElementById('amount').value = '';
            document.getElementById('target-account').value = '';
            showView('transaction');
        });

        document.getElementById('logout-btn').addEventListener('click', function() {
            currentSession = null;
            currentAccount = null;
            showView('login');
            showMessage('Logged out successfully. Thank you for banking with us.');
        });

        // Transaction form
        document.getElementById('transaction-form').addEventListener('submit', async function(e) {
            e.preventDefault();
            const amountInput = document.getElementById('amount').value;
            const targetAccount = document.getElementById('target-account').value;
            const transactionType = document.getElementById('transaction-title').textContent.toLowerCase();

            // Validate amount
            const amount = parseFloat(amountInput);
            if (isNaN(amount) || amount <= 0) {
                showMessage('Please enter a valid amount greater than 0', true);
                return;
            }

            try {
                let endpoint, body;

                if (transactionType.includes('deposit')) {
                    endpoint = `/api/accounts/${currentAccount.accountNumber}/deposit`;
                    body = { amount };
                } else if (transactionType.includes('withdraw')) {
                    endpoint = `/api/accounts/${currentAccount.accountNumber}/withdraw`;
                    body = { amount };

                    // Client-side validation for withdrawal
                    if (amount > currentAccount.balance) {
                        showMessage('Insufficient funds for this withdrawal', true);
                        return;
                    }
                } else if (transactionType.includes('transfer')) {
                    if (!targetAccount) {
                        showMessage('Please specify destination account', true);
                        return;
                    }

                    if (targetAccount === currentAccount.accountNumber) {
                        showMessage('Cannot transfer to your own account', true);
                        return;
                    }

                    endpoint = `/api/accounts/${currentAccount.accountNumber}/transfer`;
                    body = { amount, targetAccount };

                    // Client-side validation for transfer
                    if (amount > currentAccount.balance) {
                        showMessage('Insufficient funds for this transfer', true);
                        return;
                    }
                }

                const response = await apiCall(endpoint, {
                    method: 'POST',
                    body: body
                });

                if (response.success) {
                    // Update the displayed balance with the new balance from server
                    updateDisplayedBalance(response.newBalance);

                    showView('menu');

                    let message = '';
                    if (transactionType.includes('deposit')) {
                        message = `Successfully deposited $${amount.toFixed(2)}. New balance: $${response.newBalance.toFixed(2)}`;
                    } else if (transactionType.includes('withdraw')) {
                        message = `Successfully withdrew $${amount.toFixed(2)}. New balance: $${response.newBalance.toFixed(2)}`;
                    } else if (transactionType.includes('transfer')) {
                        message = `Successfully transferred $${amount.toFixed(2)} to account ${targetAccount}. New balance: $${response.newBalance.toFixed(2)}`;
                    }

                    showMessage(message);
                } else {
                    showMessage('Transaction failed: ' + response.message, true);
                }
            } catch (error) {
                showMessage('Transaction failed: ' + error.message, true);
            }

            // Clear form fields
            document.getElementById('amount').value = '';
            document.getElementById('target-account').value = '';
        });

        document.getElementById('cancel-transaction').addEventListener('click', function() {
            showView('menu');
            document.getElementById('amount').value = '';
            document.getElementById('target-account').value = '';
        });
    }

    // Function to create neural network lines
    function createNeuralLines() {
        const neuralContainer = document.createElement('div');
        neuralContainer.className = 'neural-lines';
        document.body.appendChild(neuralContainer);

        for (let i = 0; i < 15; i++) {
            const line = document.createElement('div');
            line.className = 'neural-line';

            // Random properties for each line
            const top = Math.random() * 100;
            const delay = Math.random() * 8;
            const duration = 5 + Math.random() * 5;
            const hueRotate = Math.random() * 360;

            line.style.top = `${top}%`;
            line.style.animationDelay = `${delay}s`;
            line.style.animationDuration = `${duration}s`;
            line.style.filter = `hue-rotate(${hueRotate}deg)`;

            neuralContainer.appendChild(line);
        }
    }
});