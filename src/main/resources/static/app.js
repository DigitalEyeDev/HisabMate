// Talks to the Java backend (TransactionController) and updates the page.

let editingId = null; // null = adding a new transaction, a number = editing that id

const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });

// Sends a request and returns the JSON reply. Throws an Error with the server's message on failure.
async function request(url, options = {}) {
    const response = await fetch(url, {
        headers: { 'Content-Type': 'application/json' },
        ...options
    });
    if (!response.ok) {
        let message = 'Request failed (' + response.status + ')';
        try {
            const body = await response.json();
            message = body.error || message;
        } catch (e) {
            // reply had no JSON body; keep the default message
        }
        throw new Error(message);
    }
    return response.status === 204 ? null : response.json();
}

function showMessage(text, type) {
    const box = document.getElementById('message');
    box.textContent = text;
    box.className = 'message ' + type;
    setTimeout(() => box.classList.add('hidden'), 4000);
}

// Today's date as yyyy-mm-dd in the user's own timezone
function today() {
    const d = new Date();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    return d.getFullYear() + '-' + mm + '-' + dd;
}

// textContent (not innerHTML) so a description like "<script>" is shown as text, never run
function cell(text, className) {
    const td = document.createElement('td');
    td.textContent = text;
    if (className) td.className = className;
    return td;
}

async function loadCategories() {
    const categories = await request('/api/categories');
    for (const name of categories) {
        document.getElementById('category').add(new Option(name, name));
        document.getElementById('filter-category').add(new Option(name, name));
    }
}

async function loadSummary() {
    const month = document.getElementById('summary-month').value;
    const s = await request('/api/summary?month=' + month);

    document.getElementById('total-income').textContent = money.format(s.totalIncome);
    document.getElementById('total-expense').textContent = money.format(s.totalExpense);
    const balance = document.getElementById('balance');
    balance.textContent = money.format(s.balance);
    balance.className = s.balance < 0 ? 'expense' : 'income';
    document.getElementById('top-category').textContent = s.highestSpendingCategory || '-';

    const body = document.getElementById('category-body');
    body.innerHTML = '';
    for (const [category, total] of Object.entries(s.expenseByCategory)) {
        const tr = document.createElement('tr');
        tr.append(cell(category), cell(money.format(total), 'num'));
        body.append(tr);
    }
    if (body.children.length === 0) {
        const tr = document.createElement('tr');
        tr.append(cell('No expenses this month'), cell(''));
        body.append(tr);
    }
}

async function loadTransactions() {
    // Only send the filters the user actually filled in
    const params = new URLSearchParams();
    const filters = { from: 'filter-from', to: 'filter-to', category: 'filter-category', type: 'filter-type' };
    for (const [param, inputId] of Object.entries(filters)) {
        const value = document.getElementById(inputId).value;
        if (value) params.append(param, value);
    }

    const transactions = await request('/api/transactions?' + params);
    const body = document.getElementById('transaction-body');
    body.innerHTML = '';

    for (const t of transactions) {
        const tr = document.createElement('tr');
        const amountClass = t.type === 'INCOME' ? 'num income' : 'num expense';
        tr.append(
            cell(t.id),
            cell(t.date),
            cell(t.type === 'INCOME' ? 'Income' : 'Expense'),
            cell(t.category),
            cell(money.format(t.amount), amountClass),
            cell(t.description || '')
        );

        const actions = document.createElement('td');
        const editBtn = document.createElement('button');
        editBtn.textContent = 'Edit';
        editBtn.className = 'small';
        editBtn.onclick = () => openForm(t);
        const deleteBtn = document.createElement('button');
        deleteBtn.textContent = 'Delete';
        deleteBtn.className = 'small danger';
        deleteBtn.onclick = () => deleteTransaction(t);
        actions.append(editBtn, ' ', deleteBtn);
        tr.append(actions);

        body.append(tr);
    }
    document.getElementById('empty-note').classList.toggle('hidden', transactions.length > 0);
}

// Opens the form empty (add) or filled with an existing transaction (edit)
function openForm(t) {
    editingId = t ? t.id : null;
    document.getElementById('form-title').textContent = t ? 'Edit Transaction #' + t.id : 'Add Transaction';
    document.getElementById('type').value = t ? t.type : 'EXPENSE';
    document.getElementById('amount').value = t ? t.amount : '';
    document.getElementById('category').value = t ? t.category : 'Food';
    document.getElementById('date').value = t ? t.date : today();
    document.getElementById('description').value = t ? (t.description || '') : '';
    document.getElementById('form-section').classList.remove('hidden');
    document.getElementById('amount').focus();
}

function closeForm() {
    document.getElementById('form-section').classList.add('hidden');
    document.getElementById('transaction-form').reset();
    editingId = null;
}

async function saveTransaction(event) {
    event.preventDefault(); // stop the browser from reloading the page
    const transaction = {
        type: document.getElementById('type').value,
        amount: document.getElementById('amount').value, // sent as text so no decimals are lost
        category: document.getElementById('category').value,
        date: document.getElementById('date').value,
        description: document.getElementById('description').value.trim()
    };

    try {
        if (editingId === null) {
            await request('/api/transactions', { method: 'POST', body: JSON.stringify(transaction) });
            showMessage('Transaction added', 'success');
        } else {
            await request('/api/transactions/' + editingId, { method: 'PUT', body: JSON.stringify(transaction) });
            showMessage('Transaction updated', 'success');
        }
        closeForm();
        await refresh();
    } catch (e) {
        showMessage(e.message, 'error');
    }
}

async function deleteTransaction(t) {
    if (!confirm('Delete transaction #' + t.id + ' (' + t.category + ', ' + money.format(t.amount) + ')?')) {
        return;
    }
    try {
        await request('/api/transactions/' + t.id, { method: 'DELETE' });
        showMessage('Transaction deleted', 'success');
        await refresh();
    } catch (e) {
        showMessage(e.message, 'error');
    }
}

async function refresh() {
    await Promise.all([loadSummary(), loadTransactions()]);
}

// Runs any async function and shows its error on the page instead of failing silently
function safely(fn) {
    return () => fn().catch(e => showMessage(e.message, 'error'));
}

// Wire up buttons and load the data when the page opens
document.getElementById('summary-month').value = today().slice(0, 7);
document.getElementById('view-summary-btn').onclick = safely(loadSummary);
document.getElementById('add-btn').onclick = () => openForm(null);
document.getElementById('cancel-btn').onclick = closeForm;
document.getElementById('transaction-form').onsubmit = saveTransaction;
document.getElementById('filter-btn').onclick = safely(loadTransactions);
document.getElementById('clear-btn').onclick = () => {
    for (const id of ['filter-from', 'filter-to', 'filter-category', 'filter-type']) {
        document.getElementById(id).value = '';
    }
    safely(loadTransactions)();
};

safely(async () => {
    await loadCategories();
    await refresh();
})();
