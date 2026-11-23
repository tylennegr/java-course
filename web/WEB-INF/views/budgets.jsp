<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Личные финансы</p>
    <h1>Бюджеты</h1>
    <p>Лимиты расходов по категориям и контроль их соблюдения.</p>
</section>
<c:if test="${param.saved == '1' and empty error}"><div class="alert success" role="status">Лимит сохранён. Он действует с сегодняшнего дня; расходы сравниваются с лимитом за весь выбранный месяц.</div></c:if>
<c:if test="${param.cancelled == '1' and empty error}"><div class="alert success" role="status">Лимит отменён с сегодняшнего дня. Данные предыдущих месяцев сохранены.</div></c:if>
<section class="card" id="budget-summary">
    <form method="get" action="${pageContext.request.contextPath}/budgets" class="period-form">
        <label>Месяц<input type="month" name="month" required min="1000-01" max="9998-12" value="${month}"></label>
        <button type="submit">Показать бюджеты</button>
    </form>
    <div class="summary">
        <div><span>Общий лимит</span><strong><fmt:formatNumber value="${limitTotal}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Потрачено по лимитам</span><strong><fmt:formatNumber value="${spentTotal}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Остаток</span><strong class="${remainingTotal < 0 ? 'expense' : 'income'}"><fmt:formatNumber value="${remainingTotal}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
    </div>
</section>
<section class="card">
    <h2>Мои бюджеты</h2>
    <c:if test="${not editableMonth}"><p class="hint">Для изменения или отмены лимита откройте <a href="${pageContext.request.contextPath}/budgets">текущий месяц</a>.</p></c:if>
    <c:choose>
        <c:when test="${empty budgets}"><p class="empty-state">На выбранный месяц лимиты не установлены.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Категория</th><th scope="col">Лимит, ₽</th><th scope="col">Потрачено, ₽</th><th scope="col">Остаток, ₽</th><th scope="col">Состояние</th><c:if test="${editableMonth}"><th scope="col">Действия</th></c:if></tr></thead>
                    <tbody>
                    <c:forEach var="budget" items="${budgets}">
                        <tr>
                            <td><c:out value="${budget.category}" /></td>
                            <td class="money"><fmt:formatNumber value="${budget.limit}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><fmt:formatNumber value="${budget.spent}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><fmt:formatNumber value="${budget.remaining()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td><span class="badge ${budget.spent > budget.limit ? 'expense' : 'income'}">${budget.spent > budget.limit ? 'Лимит превышен' : 'В пределах лимита'}</span></td>
                            <c:if test="${editableMonth}">
                                <td><div class="actions row-actions">
                                    <c:url var="editUrl" value="/budgets"><c:param name="month" value="${month}" /><c:param name="edit" value="${budget.categoryId}" /></c:url>
                                    <a class="button secondary small" href="<c:out value='${editUrl}' />#budget-edit-dialog"
                                       aria-label="Изменить лимит" title="Изменить" aria-haspopup="dialog" aria-controls="budget-edit-dialog"
                                       data-label="<c:out value='${budget.category}' />" data-limit="${budget.limit.toPlainString()}">
                                        <svg aria-hidden="true" focusable="false"><use href="${pageContext.request.contextPath}/assets/action-icons.svg#pencil" /></svg>
                                    </a>
                                    <form method="post" action="${pageContext.request.contextPath}/budgets/cancel" data-confirm="Отменить лимит с сегодняшнего дня?">
                                        <input type="hidden" name="csrf" value="${csrf}">
                                        <input type="hidden" name="month" value="${month}">
                                        <input type="hidden" name="categoryId" value="${budget.categoryId}">
                                        <button type="submit" class="delete-button small" aria-label="Отменить лимит" title="Отменить лимит">
                                            <svg aria-hidden="true" focusable="false"><use href="${pageContext.request.contextPath}/assets/action-icons.svg#close" /></svg>
                                        </button>
                                    </form>
                                </div></td>
                            </c:if>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<section class="card">
    <h2>Добавить лимит</h2>
    <c:choose>
        <c:when test="${not hasExpenseCategories}"><p class="empty-state">Сначала создайте категорию расходов в <a href="${pageContext.request.contextPath}/operations">учёте операций</a>.</p></c:when>
        <c:when test="${empty categories}"><p class="empty-state">У всех категорий расходов уже есть действующие лимиты.</p></c:when>
        <c:otherwise>
            <p class="hint">Новый лимит действует с ${today} и сохраняется, пока вы его не измените или не отмените.</p>
            <form method="post" action="${pageContext.request.contextPath}/budgets/save" class="form-grid">
                <input type="hidden" name="csrf" value="${csrf}">
                <input type="hidden" name="month" value="${month}">
                <label>Категория расходов
                    <select name="categoryId" required>
                        <option value="">Выберите категорию</option>
                        <c:forEach var="category" items="${categories}">
                            <option value="${category.id}" ${param.categoryId == category.id.toString() ? 'selected' : ''}><c:out value="${category.name}" /></option>
                        </c:forEach>
                    </select>
                </label>
                <label>Лимит, ₽<input name="limit" required inputmode="decimal" maxlength="19" value="<c:out value='${empty param.edit ? param.limit : ""}' />"></label>
                <div class="full-width"><button type="submit">Добавить лимит</button></div>
            </form>
        </c:otherwise>
    </c:choose>
</section>
<c:url var="budgetEditAction" value="/budgets/save">
    <c:param name="month" value="${month}" />
    <c:if test="${not empty editingBudget}"><c:param name="edit" value="${editingBudget.categoryId}" /></c:if>
</c:url>
<c:url var="cancelEditUrl" value="/budgets"><c:param name="month" value="${month}" /></c:url>
<dialog id="budget-edit-dialog" class="card edit-dialog" data-row-editor aria-labelledby="budget-edit-heading" ${not empty editingBudget ? 'open' : ''}>
    <h2 id="budget-edit-heading">Редактирование лимита</h2>
    <p data-edit-label><c:out value="${editingBudget.category}" /></p>
    <p class="hint">Изменение действует с ${today}.</p>
    <c:if test="${not empty editingBudget and not empty error}">
        <div class="alert error" data-edit-error role="alert"><c:out value="${error}" /></div>
    </c:if>
    <form method="post" action="<c:out value='${budgetEditAction}' />" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Лимит, ₽<input name="limit" data-edit-field="limit" required inputmode="decimal" maxlength="19" autofocus value="<c:out value='${not empty error ? param.limit : editingBudget.limit}' />"></label>
        <div class="actions">
            <button type="submit">Сохранить изменения</button>
            <a class="button secondary" href="<c:out value='${cancelEditUrl}' />" data-edit-cancel>Отменить</a>
        </div>
    </form>
</dialog>
<%@ include file="fragments/footer.jspf" %>
