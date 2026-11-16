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
            label.querySelectorAll('input, select').forEach(input => {
                input.disabled = unused;
                input.required = !unused;
            });
        });
    };
    calculatorMode.addEventListener('change', updateCalculatorFields);
    updateCalculatorFields();
}
