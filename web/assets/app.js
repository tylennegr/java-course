'use strict';

document.querySelectorAll('nav a').forEach(link => {
    if (link.pathname === window.location.pathname) link.setAttribute('aria-current', 'page');
});

const kind = document.getElementById('entry-kind');
const category = document.getElementById('entry-category');
if (kind && category) {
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
}

document.querySelectorAll('form[data-confirm]').forEach(form => {
    form.addEventListener('submit', event => {
        if (!window.confirm(form.dataset.confirm)) event.preventDefault();
    });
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
}

document.querySelectorAll('#calculator-projection .projection-toggle').forEach(button => {
    const months = document.getElementById(button.getAttribute('aria-controls'));
    button.addEventListener('click', () => {
        months.hidden = !months.hidden;
        button.setAttribute('aria-expanded', String(!months.hidden));
    });
});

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

    function setOpen(open, focusOption = false) {
        open = open && !select.disabled;
        wrapper.classList.toggle('is-open', open);
        trigger.setAttribute('aria-expanded', String(open));
        menu.hidden = !open;
        if (!open) return;

        const rect = wrapper.getBoundingClientRect();
        const below = window.innerHeight - rect.bottom - 8;
        const above = rect.top - 8;
        const openAbove = below < Math.min(menu.scrollHeight, 96) && above > below;
        wrapper.classList.toggle('is-open-above', openAbove);
        menu.style.maxHeight = `${Math.max(0, Math.min(220, openAbove ? above : below))}px`;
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
