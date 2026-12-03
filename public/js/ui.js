/* Shared UI helpers: toasts, confirm dialogs and formatting. */
(function (window) {
    const STATUS = {
        PENDING: { label: 'Na čekanju', className: 'status-pending', icon: 'fa-hourglass-half' },
        CONFIRMED: { label: 'Potvrđeno', className: 'status-confirmed', icon: 'fa-circle-check' },
        COMPLETED: { label: 'Završeno', className: 'status-completed', icon: 'fa-flag-checkered' },
        CANCELLED: { label: 'Otkazano', className: 'status-cancelled', icon: 'fa-ban' },
        NO_SHOW: { label: 'Nije se pojavio', className: 'status-no_show', icon: 'fa-user-slash' }
    };

    const SERVICE = {
        BASIC: { label: 'Basic detailing', price: 5000 },
        STANDARD: { label: 'Standard detailing', price: 8000 },
        PREMIUM: { label: 'Premium detailing', price: 12000 }
    };

    function escapeHtml(value) {
        const div = document.createElement('div');
        div.textContent = value == null ? '' : String(value);
        return div.innerHTML;
    }

    function toastContainer() {
        let container = document.getElementById('siteToastContainer');
        if (!container) {
            container = document.createElement('div');
            container.id = 'siteToastContainer';
            container.className = 'toast-container position-fixed top-0 end-0 p-3';
            document.body.appendChild(container);
        }
        return container;
    }

    function toast(message, type = 'info', timeout = 4500) {
        const icons = {
            success: 'fa-circle-check text-success',
            danger: 'fa-circle-xmark text-danger',
            warning: 'fa-triangle-exclamation text-warning',
            info: 'fa-circle-info text-info'
        };
        const element = document.createElement('div');
        element.className = 'toast site-toast';
        element.setAttribute('role', 'alert');
        element.setAttribute('aria-live', 'assertive');
        element.setAttribute('aria-atomic', 'true');
        element.innerHTML = `
            <div class="toast-body">
                <i class="fa-solid ${icons[type] || icons.info}"></i>
                <span class="flex-grow-1"></span>
                <button type="button" class="btn-close btn-close-white ms-2" data-bs-dismiss="toast" aria-label="Zatvori"></button>
            </div>`;
        element.querySelector('span').textContent = message;
        toastContainer().appendChild(element);

        if (window.bootstrap && window.bootstrap.Toast) {
            const instance = new window.bootstrap.Toast(element, { delay: timeout });
            element.addEventListener('hidden.bs.toast', () => element.remove());
            instance.show();
        } else {
            element.classList.add('show');
            window.setTimeout(() => element.remove(), timeout);
        }
    }

    function confirmDialog(options) {
        const opts = typeof options === 'string' ? { message: options } : (options || {});
        const title = opts.title || 'Potvrda';
        const message = opts.message || 'Da li ste sigurni?';
        const confirmLabel = opts.confirmLabel || 'Potvrdi';
        const variant = opts.variant || 'danger';

        return new Promise(resolve => {
            const wrapper = document.createElement('div');
            wrapper.className = 'modal fade';
            wrapper.tabIndex = -1;
            wrapper.setAttribute('aria-hidden', 'true');
            wrapper.innerHTML = `
                <div class="modal-dialog modal-dialog-centered">
                    <div class="modal-content">
                        <div class="modal-header border-0 pb-0">
                            <h5 class="modal-title"></h5>
                            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Zatvori"></button>
                        </div>
                        <div class="modal-body text-secondary"></div>
                        <div class="modal-footer border-0 pt-0">
                            <button type="button" class="btn btn-dark-soft" data-bs-dismiss="modal">Odustani</button>
                            <button type="button" class="btn btn-${variant} confirm-action"></button>
                        </div>
                    </div>
                </div>`;
            wrapper.querySelector('.modal-title').textContent = title;
            wrapper.querySelector('.modal-body').textContent = message;
            wrapper.querySelector('.confirm-action').textContent = confirmLabel;
            document.body.appendChild(wrapper);

            let confirmed = false;
            const modal = new window.bootstrap.Modal(wrapper);
            wrapper.querySelector('.confirm-action').addEventListener('click', () => {
                confirmed = true;
                modal.hide();
            });
            wrapper.addEventListener('hidden.bs.modal', () => {
                wrapper.remove();
                resolve(confirmed);
            });
            modal.show();
        });
    }

    function parseDate(value) {
        if (!value) return null;
        const date = new Date(value.length === 10 ? value + 'T00:00:00' : value);
        return Number.isNaN(date.getTime()) ? null : date;
    }

    function formatDate(value) {
        const date = parseDate(value);
        return date ? date.toLocaleDateString('sr-RS', { day: '2-digit', month: '2-digit', year: 'numeric' }) : '—';
    }

    function formatDateTime(value) {
        const date = parseDate(value);
        return date ? date.toLocaleString('sr-RS', {
            day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit'
        }) : '—';
    }

    function formatTime(value) {
        if (!value) return '—';
        return String(value).slice(0, 5);
    }

    function currency(value) {
        return new Intl.NumberFormat('sr-RS').format(value || 0) + ' RSD';
    }

    function serviceLabel(service) {
        return (SERVICE[service] || {}).label || service || '—';
    }

    function servicePrice(service) {
        return (SERVICE[service] || {}).price || 0;
    }

    function statusBadge(status) {
        const meta = STATUS[status] || { label: status || '—', className: 'status-no_show', icon: 'fa-circle' };
        return `<span class="badge status-badge ${meta.className}"><i class="fa-solid ${meta.icon}"></i>${escapeHtml(meta.label)}</span>`;
    }

    function setButtonLoading(button, loading, loadingText) {
        if (!button) return;
        const spinner = button.querySelector('.spinner-border');
        const label = button.querySelector('[data-button-label]');
        if (spinner) spinner.classList.toggle('d-none', !loading);
        if (label) {
            if (!label.dataset.originalText) label.dataset.originalText = label.textContent;
            label.textContent = loading ? (loadingText || 'Molimo sačekajte...') : label.dataset.originalText;
        }
        button.disabled = loading;
    }

    window.UI = {
        toast,
        confirm: confirmDialog,
        escapeHtml,
        formatDate,
        formatDateTime,
        formatTime,
        currency,
        serviceLabel,
        servicePrice,
        statusBadge,
        setButtonLoading
    };
})(window);
