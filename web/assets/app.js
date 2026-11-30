'use strict';

document.querySelectorAll('nav a').forEach(link => {
    if (link.pathname === window.location.pathname) link.setAttribute('aria-current', 'page');
});

document.querySelectorAll('form[data-operation-form]').forEach(form => {
    const kind = form.elements.kind;
    const category = form.elements.categoryId;
    const updateCategories = () => {
        Array.from(category.options).forEach(option => {
            const mismatch = option.dataset.kind && option.dataset.kind !== kind.value;
            option.hidden = Boolean(mismatch);
            option.disabled = Boolean(mismatch);
        });
        if (category.selectedOptions[0]?.disabled) category.value = '';
    };
    kind.addEventListener('change', updateCategories);
    updateCategories();
});

document.querySelectorAll('form[data-confirm]').forEach(form => {
    form.addEventListener('submit', event => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
});

document.querySelectorAll('dialog[data-row-editor], dialog[data-create-dialog]').forEach(dialog => {
    if (!dialog.showModal) return;

    const form = dialog.querySelector('form');
    const label = dialog.querySelector('[data-edit-label]');
    const fields = form.querySelectorAll('[data-edit-field]');
    let opener;

    if (dialog.open) {
        dialog.removeAttribute('open');
        dialog.showModal();
    }

    document.querySelectorAll(`a[aria-controls="${dialog.id}"]`).forEach(link => {
        link.addEventListener('click', event => {
            if (event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
            event.preventDefault();

            const action = new URL(form.action);
            action.search = new URL(link.href).search;
            form.action = action.href;
            if (label) label.textContent = link.dataset.label;
            fields.forEach(field => field.value = link.dataset[field.dataset.editField]);
            fields.forEach(field => {
                if (field.tagName === 'SELECT') field.dispatchEvent(new Event('change', {bubbles: true}));
            });
            dialog.querySelector('[data-edit-error]')?.remove();
            opener = link;
            dialog.showModal();
        });
    });

    document.querySelectorAll(`button[aria-controls="${dialog.id}"]`).forEach(button => {
        button.addEventListener('click', () => {
            opener = button;
            dialog.showModal();
        });
    });

    dialog.querySelector('[data-edit-cancel]').addEventListener('click', event => {
        if (!opener) return;
        event.preventDefault();
        dialog.close();
    });

    const isBackdrop = event => {
        if (event.target !== dialog) return false;
        const {left, right, top, bottom} = dialog.getBoundingClientRect();
        return event.clientX < left || event.clientX >= right || event.clientY < top || event.clientY >= bottom;
    };
    let backdropPressed = false;
    dialog.addEventListener('pointerdown', event => {
        backdropPressed = isBackdrop(event);
    });
    dialog.addEventListener('click', event => {
        if (backdropPressed && isBackdrop(event)) dialog.close();
        backdropPressed = false;
    });
    dialog.addEventListener('close', () => opener?.focus());
});

const calculatorForm = document.getElementById('investment-calculator');
const calculatorMode = document.getElementById('calculator-mode');
if (calculatorForm && calculatorMode) {
    const updateCalculatorFields = () => {
        calculatorForm.querySelectorAll('[data-unused-mode]').forEach(label => {
            const unused = label.dataset.unusedMode === calculatorMode.value;
            label.hidden = unused;
            label.querySelectorAll('input, select').forEach(input => {
                input.disabled = unused;
                input.required = !unused;
            });
        });
    };
    calculatorMode.addEventListener('change', updateCalculatorFields);
    updateCalculatorFields();

    const taxEnabled = calculatorForm.elements.taxEnabled;
    const taxRate = calculatorForm.elements.taxRate;
    const taxRateField = taxRate.closest('label');
    const taxHint = calculatorForm.querySelector('[data-tax-hint]');
    const updateTaxFields = () => {
        taxRateField.hidden = !taxEnabled.checked;
        taxRate.disabled = !taxEnabled.checked;
        taxHint.hidden = !taxEnabled.checked;
    };
    taxEnabled.addEventListener('change', updateTaxFields);
    updateTaxFields();
}

document.querySelectorAll('.calculator-help').forEach(help => {
    const button = help.querySelector('button');
    const reset = () => help.removeAttribute('data-dismissed');
    const dismiss = () => {
        help.removeAttribute('data-pinned');
        help.setAttribute('data-dismissed', '');
    };
    help.addEventListener('pointerleave', reset);
    button.addEventListener('blur', reset);
    button.addEventListener('click', () => {
        if (help.hasAttribute('data-pinned')) {
            dismiss();
        } else {
            reset();
            help.setAttribute('data-pinned', '');
        }
    });
    document.addEventListener('click', event => {
        if (!help.contains(event.target) &&
                (help.hasAttribute('data-pinned') || button.matches(':focus-visible'))) {
            dismiss();
        }
    });
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape' && (help.hasAttribute('data-pinned') ||
                help.matches(':hover') || help.contains(document.activeElement))) {
            dismiss();
        }
    });
});

document.querySelectorAll('#calculator-projection .projection-toggle').forEach(button => {
    const months = document.getElementById(button.getAttribute('aria-controls'));
    button.addEventListener('click', () => {
        months.hidden = !months.hidden;
        button.setAttribute('aria-expanded', String(!months.hidden));
    });
});

const statisticsChart = document.querySelector('.statistics-chart-scroll');
if (statisticsChart) {
    const wheelPause = 200;
    let lastPageWheel = -Infinity;
    const isVerticalWheel = event => !event.ctrlKey && !event.metaKey && !event.shiftKey
        && Math.abs(event.deltaY) > Math.abs(event.deltaX);

    window.addEventListener('wheel', event => {
        if (!event.defaultPrevented && isVerticalWheel(event)) lastPageWheel = event.timeStamp;
    }, {passive: true});

    statisticsChart.addEventListener('wheel', event => {
        const mode = event.deltaMode;
        if (!event.cancelable || !isVerticalWheel(event) || event.timeStamp - lastPageWheel < wheelPause) return;

        const maxScroll = statisticsChart.scrollWidth - statisticsChart.clientWidth;
        if (maxScroll <= 0) return;

        event.preventDefault();
        const scale = mode === 1 ? 16 : mode === 2 ? statisticsChart.clientWidth : 1;
        statisticsChart.scrollLeft = Math.max(0, Math.min(maxScroll, statisticsChart.scrollLeft + event.deltaY * scale));
    }, {passive: false});
}

const moexPicker = document.querySelector('[data-moex-picker]');
if (moexPicker) {
    const board = moexPicker.elements.board;
    const ticker = moexPicker.elements.ticker;
    const dropdown = moexPicker.querySelector('[data-moex-instruments]');
    const options = dropdown.querySelector('[role="listbox"]');
    const search = moexPicker.querySelector('[data-moex-search]');
    const searchField = search.closest('.moex-instruments');
    const status = moexPicker.querySelector('[data-moex-status]');
    const empty = moexPicker.querySelector('[data-moex-empty]');
    const retry = moexPicker.querySelector('[data-moex-retry]');
    const submit = moexPicker.querySelector('[type="submit"]');
    let instruments = [];
    let matches = [];
    let activeIndex = -1;
    let pending;

    function showStatus(message) {
        status.textContent = message;
        status.hidden = !message;
    }

    function highlight(index) {
        options.children[activeIndex]?.setAttribute('aria-selected', 'false');
        activeIndex = index;
        const option = options.children[activeIndex];
        if (option) {
            option.setAttribute('aria-selected', 'true');
            search.setAttribute('aria-activedescendant', option.id);
            option.scrollIntoView({block: 'nearest'});
        } else {
            search.removeAttribute('aria-activedescendant');
        }
    }

    function renderSuggestions() {
        const terms = ticker.value ? [] : search.value.trim().toLowerCase().split(/\s+/);
        matches = instruments.filter(item => terms.every(term => item.searchText.includes(term)));
        highlight(-1);
        options.replaceChildren(...matches.map((item, index) => {
            const option = document.createElement('button');
            option.type = 'button';
            option.tabIndex = -1;
            option.id = `moex-option-${index}`;
            option.className = 'custom-select-option';
            option.dataset.index = index;
            option.setAttribute('role', 'option');
            option.setAttribute('aria-selected', 'false');
            option.textContent = item.label;
            return option;
        }));
        empty.hidden = matches.length > 0;
        dropdown.scrollTop = 0;
    }

    function openSuggestions() {
        if (search.disabled || !dropdown.hidden) return;
        renderSuggestions();
        const field = search.getBoundingClientRect();
        const below = window.innerHeight - field.bottom;
        dropdown.classList.toggle('moex-menu-above', below < 220 && field.top > below);
        dropdown.hidden = false;
        search.setAttribute('aria-expanded', 'true');
    }

    function closeSuggestions() {
        dropdown.hidden = true;
        search.setAttribute('aria-expanded', 'false');
        highlight(-1);
    }

    function selectInstrument(item) {
        ticker.value = item.ticker;
        search.value = item.label;
        submit.disabled = false;
        closeSuggestions();
    }

    async function loadInstruments(selected = '') {
        pending?.abort();
        closeSuggestions();
        searchField.hidden = !board.value;
        retry.hidden = true;
        search.value = '';
        search.disabled = true;
        ticker.value = '';
        submit.disabled = true;
        instruments = [];
        options.replaceChildren();
        showStatus('');
        if (!board.value) return;

        const controller = new AbortController();
        pending = controller;
        const url = new URL(moexPicker.dataset.moexPicker, window.location.href);
        url.searchParams.set('board', board.value);
        showStatus('Загрузка инструментов MOEX…');
        try {
            const response = await fetch(url, {signal: controller.signal, redirect: 'error'});
            if (!response.ok) throw new Error('MOEX catalog request failed');
            const xml = new DOMParser().parseFromString(await response.text(), 'application/xml');
            if (controller.signal.aborted) return;
            if (xml.documentElement.localName !== 'instruments') throw new Error('Invalid MOEX catalog');
            instruments = Array.from(xml.documentElement.children, row => {
                const ticker = row.getAttribute('ticker');
                const name = row.getAttribute('name');
                const shortName = row.getAttribute('shortName');
                const isin = row.getAttribute('isin');
                return {ticker, label: `${ticker} — ${name}`, searchText: `${ticker} ${name} ${shortName} ${isin}`.toLowerCase()};
            });
            search.disabled = instruments.length === 0;
            const instrument = instruments.find(item => item.ticker === selected);
            if (instrument) selectInstrument(instrument);
            showStatus(instruments.length ? '' : 'В этом режиме MOEX не вернула инструментов.');
        } catch (error) {
            if (controller.signal.aborted) return;
            showStatus('Не удалось загрузить инструменты MOEX.');
            retry.hidden = false;
        }
    }

    board.addEventListener('change', () => loadInstruments());
    retry.addEventListener('click', () => loadInstruments());
    search.addEventListener('focus', openSuggestions);
    search.addEventListener('click', openSuggestions);
    search.addEventListener('blur', closeSuggestions);
    search.addEventListener('input', () => {
        ticker.value = '';
        submit.disabled = true;
        if (dropdown.hidden) openSuggestions();
        else renderSuggestions();
    });
    options.addEventListener('mousedown', event => {
        if (event.target.closest('[role="option"]')) event.preventDefault();
    });
    options.addEventListener('click', event => {
        const option = event.target.closest('[role="option"]');
        if (option) selectInstrument(matches[option.dataset.index]);
    });
    search.addEventListener('keydown', event => {
        if (event.isComposing) return;
        if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
            event.preventDefault();
            openSuggestions();
            if (!matches.length) return;
            const step = event.key === 'ArrowDown' ? 1 : -1;
            const index = activeIndex < 0 && step < 0 ? matches.length - 1
                : (activeIndex + step + matches.length) % matches.length;
            highlight(index);
        } else if (event.key === 'Escape' && !dropdown.hidden) {
            event.preventDefault();
            closeSuggestions();
        } else if (event.key === 'Enter' && !dropdown.hidden) {
            event.preventDefault();
            const item = matches[activeIndex] ?? (matches.length === 1 ? matches[0] : null);
            if (item) selectInstrument(item);
        }
    });
    loadInstruments(ticker.dataset.selected);
}

document.querySelectorAll('select:not([multiple])').forEach((select, index) => {
    if (select.size > 1) return;

    const wrapper = document.createElement('div');
    wrapper.className = 'custom-select';
    select.before(wrapper);
    wrapper.append(select);
    select.classList.add('custom-select-native');
    select.tabIndex = -1;
    select.setAttribute('aria-hidden', 'true');

    const trigger = document.createElement('button');
    trigger.type = 'button';
    trigger.className = 'custom-select-trigger';
    trigger.id = `custom-select-trigger-${index}`;
    trigger.setAttribute('aria-haspopup', 'listbox');
    trigger.setAttribute('aria-expanded', 'false');

    const label = select.labels?.[0];
    if (label) {
        if (!label.id) label.id = `custom-select-label-${index}`;
        trigger.setAttribute('aria-labelledby', `${label.id} ${trigger.id}`);
        label.addEventListener('click', event => {
            if (event.target === label) {
                event.preventDefault();
                trigger.focus();
            }
        });
    } else {
        trigger.setAttribute('aria-label', select.getAttribute('aria-label') || select.name);
    }

    const menu = document.createElement('div');
    menu.className = 'custom-select-menu';
    menu.id = `custom-select-menu-${index}`;
    menu.setAttribute('role', 'listbox');
    menu.setAttribute('aria-labelledby', label?.id || trigger.id);
    trigger.setAttribute('aria-controls', menu.id);
    menu.hidden = true;
    const operationDialog = select.closest('#operation-edit-dialog');

    function setOpen(open, focusOption = false) {
        open = open && !select.disabled;
        wrapper.classList.toggle('is-open', open);
        trigger.setAttribute('aria-expanded', String(open));
        menu.hidden = !open;
        if (!open) return;

        const rect = wrapper.getBoundingClientRect();
        const dialogBounds = operationDialog?.getBoundingClientRect();
        const below = (dialogBounds?.bottom ?? window.innerHeight) - rect.bottom - 8;
        const above = rect.top - (dialogBounds?.top ?? 0) - 8;
        const maxHeight = operationDialog ? 144 : 220;
        const openAbove = below < Math.min(menu.scrollHeight, 96) && above > below;
        wrapper.classList.toggle('is-open-above', openAbove);
        menu.style.maxHeight = `${Math.max(0, Math.min(maxHeight, openAbove ? above : below))}px`;
        if (focusOption) {
            const option = menu.querySelector('[aria-selected="true"]:not(:disabled):not([hidden])')
                || menu.querySelector('button:not(:disabled):not([hidden])');
            option?.focus({ preventScroll: true });
            option?.scrollIntoView({ block: 'nearest' });
        }
    }

    function sync() {
        trigger.textContent = select.selectedOptions[0]?.textContent || 'Выберите значение';
        trigger.disabled = select.disabled;
        trigger.setAttribute('aria-required', String(select.required));
        menu.replaceChildren(...Array.from(select.options, option => {
            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'custom-select-option';
            button.tabIndex = -1;
            button.textContent = option.textContent;
            button.hidden = option.hidden;
            button.disabled = option.disabled || Boolean(option.parentElement.disabled);
            button.setAttribute('role', 'option');
            button.setAttribute('aria-selected', String(option.selected));
            button.addEventListener('click', () => {
                select.value = option.value;
                select.dispatchEvent(new Event('input', { bubbles: true }));
                select.dispatchEvent(new Event('change', { bubbles: true }));
                setOpen(false);
                trigger.focus();
            });
            return button;
        }));
        if (select.disabled) setOpen(false);
    }

    trigger.addEventListener('click', () => setOpen(menu.hidden));
    wrapper.addEventListener('keydown', event => {
        const options = Array.from(menu.querySelectorAll('button:not(:disabled):not([hidden])'));
        const current = options.indexOf(document.activeElement);
        if (event.key === 'Escape') {
            event.preventDefault();
            setOpen(false);
            trigger.focus();
        } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
            event.preventDefault();
            if (menu.hidden) {
                setOpen(true, true);
            } else {
                const next = current < 0 ? (event.key === 'ArrowDown' ? 0 : options.length - 1)
                    : (current + (event.key === 'ArrowDown' ? 1 : -1) + options.length) % options.length;
                options[next]?.focus();
            }
        } else if (!menu.hidden && (event.key === 'Home' || event.key === 'End')) {
            event.preventDefault();
            options[event.key === 'Home' ? 0 : options.length - 1]?.focus();
        } else if (event.target === trigger && (event.key === 'Enter' || event.key === ' ')) {
            event.preventDefault();
            setOpen(menu.hidden, true);
        } else if (event.key === 'Tab') {
            setOpen(false);
            // Continue tab navigation from the control, including Shift+Tab.
            trigger.focus();
        }
    });
    document.addEventListener('click', event => {
        if (!wrapper.contains(event.target)) setOpen(false);
    });
    wrapper.addEventListener('focusout', event => {
        if (!wrapper.contains(event.relatedTarget)) setOpen(false);
    });
    select.addEventListener('change', sync);
    select.addEventListener('invalid', event => {
        event.preventDefault();
        trigger.focus();
        setOpen(true, true);
    });
    select.form?.addEventListener('reset', () => setTimeout(() => {
        sync();
        setOpen(false);
    }, 0));
    new MutationObserver(sync).observe(select, {
        attributes: true,
        childList: true,
        characterData: true,
        subtree: true,
        attributeFilter: ['disabled', 'hidden', 'selected', 'required', 'label', 'value']
    });
    window.addEventListener('resize', () => setOpen(false));
    wrapper.prepend(trigger);
    wrapper.append(menu);
    sync();
});
