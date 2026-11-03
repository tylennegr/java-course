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
