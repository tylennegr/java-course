<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Личные финансы</p>
    <h1>Учёт операций</h1>
    <p>Доходы, расходы и история движения денег по вашим счетам.</p>
</section>
<c:if test="${param.saved == '1' and empty error}"><div class="alert success" role="status">Изменения сохранены</div></c:if>
<section class="card">
    <form method="get" action="${pageContext.request.contextPath}/operations" class="period-form">
        <label>С даты<input type="date" name="from" required value="${from}"></label>
        <label>По дату<input type="date" name="to" required value="${to}"></label>
        <button type="submit">Показать период</button>
    </form>
    <div class="summary">
        <div><span>Доходы за период</span><strong class="income"><fmt:formatNumber value="${totals.income}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Расходы за период</span><strong class="expense"><fmt:formatNumber value="${totals.expense}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Разница</span><strong><fmt:formatNumber value="${balance}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
    </div>
</section>
<section class="card">
    <h2>Новая операция</h2>
    <c:if test="${empty accounts or empty categories}">
        <p class="hint">Для добавления операции сначала создайте счёт и категорию ниже.</p>
    </c:if>
    <form method="post" action="${pageContext.request.contextPath}/operations/save" class="form-grid" id="entry-form" data-operation-form>
        <%@ include file="fragments/hidden-fields.jspf" %>
        <c:set var="operationFormSubmitted" value="${submitted and empty editing}" />
        <%@ include file="fragments/operation-fields.jspf" %>
        <div class="actions full-width">
            <button type="submit" ${empty accounts or empty categories ? 'disabled' : ''}>Добавить операцию</button>
        </div>
    </form>
</section>
<section class="card">
    <h2>История операций</h2>
    <c:choose>
        <c:when test="${empty entries}"><p class="empty-state">За выбранный период операций нет.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Дата</th><th scope="col">Тип</th><th scope="col">Счёт / категория</th><th scope="col">Сумма</th><th scope="col">Примечание</th><th scope="col">Действия</th></tr></thead>
                    <tbody>
                    <c:forEach var="entry" items="${entries}">
                        <tr>
                            <td><c:out value="${entry.date}" /></td>
                            <td><span class="badge ${entry.kind == 'INCOME' ? 'income' : 'expense'}">${entry.kind == 'INCOME' ? 'Доход' : 'Расход'}</span></td>
                            <td><c:out value="${accountNames[entry.accountId]}" /><br><small><c:out value="${categoryNames[entry.categoryId]}" /></small></td>
                            <td class="money"><fmt:formatNumber value="${entry.amount}" minFractionDigits="2" maxFractionDigits="2" /> ₽</td>
                            <td class="note"><c:out value="${entry.note}" /></td>
                            <td>
                                <div class="actions row-actions">
                                    <c:url var="editUrl" value="/operations"><c:param name="edit" value="${entry.id}" /><c:param name="from" value="${from}" /><c:param name="to" value="${to}" /></c:url>
                                    <a class="button secondary small" href="<c:out value='${editUrl}' />#operation-edit-dialog"
                                       aria-label="Изменить операцию" title="Изменить" aria-haspopup="dialog" aria-controls="operation-edit-dialog"
                                       data-id="${entry.id}" data-kind="${entry.kind}" data-amount="${entry.amount.toPlainString()}"
                                       data-account-id="${entry.accountId}" data-category-id="${entry.categoryId}" data-date="${entry.date}"
                                       data-note="<c:out value='${entry.note}' />">
                                        <svg aria-hidden="true" focusable="false"><use href="${pageContext.request.contextPath}/assets/action-icons.svg#pencil" /></svg>
                                    </a>
                                    <form method="post" action="${pageContext.request.contextPath}/operations/delete" data-confirm="Удалить эту операцию?">
                                        <%@ include file="fragments/hidden-fields.jspf" %>
                                        <input type="hidden" name="id" value="${entry.id}">
                                        <button type="submit" class="delete-button small" aria-label="Удалить операцию" title="Удалить">
                                            <svg aria-hidden="true" focusable="false"><use href="${pageContext.request.contextPath}/assets/action-icons.svg#close" /></svg>
                                        </button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<div class="two-columns">
    <section class="card">
        <h2>Счета</h2>
        <c:forEach var="account" items="${accounts}">
            <div class="list-row"><span><c:out value="${account.name}" /></span><strong><fmt:formatNumber value="${account.balance}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        </c:forEach>
        <p class="hint">Остатки по счетам учитывают все операции, независимо от выбранного периода.</p>
        <details ${empty accounts ? 'open' : ''}>
            <summary>Добавить счёт</summary>
            <form method="post" action="${pageContext.request.contextPath}/operations/accounts" class="stack">
                <%@ include file="fragments/hidden-fields.jspf" %>
                <label>Название<input name="accountName" required maxlength="100" value="<c:out value='${param.accountName}' />"></label>
                <label>Начальный баланс, ₽<input name="initialBalance" required inputmode="decimal" maxlength="20" value="<c:out value='${empty param.initialBalance ? "0" : param.initialBalance}' />"></label>
                <button type="submit">Создать счёт</button>
            </form>
        </details>
    </section>
    <section class="card">
        <h2>Категории</h2>
        <div class="category-list">
            <c:forEach var="category" items="${categories}">
                <div class="category-row">
                    <span class="badge ${category.kind == 'INCOME' ? 'income' : 'expense'}"><c:out value="${category.name}" /> · ${category.kind == 'INCOME' ? 'доход' : 'расход'}</span>
                    <details class="category-editor" ${not empty error and param.managedCategoryId == category.id.toString() ? 'open' : ''}>
                        <summary>Изменить категорию</summary>
                        <form method="post" action="${pageContext.request.contextPath}/operations/categories/rename" class="stack">
                            <%@ include file="fragments/hidden-fields.jspf" %>
                            <input type="hidden" name="managedCategoryId" value="${category.id}">
                            <label>Название<input name="managedCategoryName" required maxlength="100" value="<c:out value='${not empty error and param.managedCategoryId == category.id.toString() and param.managedCategoryName != null ? param.managedCategoryName : category.name}' />"></label>
                            <c:set var="managedCategoryKind" value="${not empty error and param.managedCategoryId == category.id.toString() and param.managedCategoryKind != null ? param.managedCategoryKind : category.kind}" />
                            <label>Тип
                                <select name="managedCategoryKind" required>
                                    <option value="EXPENSE" ${managedCategoryKind == 'EXPENSE' ? 'selected' : ''}>Расход</option>
                                    <option value="INCOME" ${managedCategoryKind == 'INCOME' ? 'selected' : ''}>Доход</option>
                                </select>
                            </label>
                            <button type="submit" class="small">Сохранить изменения</button>
                        </form>
                        <form method="post" action="${pageContext.request.contextPath}/operations/categories/delete" data-confirm="Удалить категорию? Удаление возможно только при отсутствии операций и бюджетов.">
                            <%@ include file="fragments/hidden-fields.jspf" %>
                            <input type="hidden" name="managedCategoryId" value="${category.id}">
                            <button type="submit" class="delete-button small">Удалить категорию</button>
                        </form>
                    </details>
                </div>
            </c:forEach>
        </div>
        <p class="hint">Изменить тип или удалить категорию можно только при отсутствии операций и истории бюджетов. Название можно менять у любой категории.</p>
        <details ${empty categories ? 'open' : ''}>
            <summary>Добавить категорию</summary>
            <form method="post" action="${pageContext.request.contextPath}/operations/categories" class="stack">
                <%@ include file="fragments/hidden-fields.jspf" %>
                <label>Название<input name="categoryName" required maxlength="100" value="<c:out value='${param.categoryName}' />"></label>
                <label>Тип<select name="categoryKind"><option value="EXPENSE" ${param.categoryKind == 'EXPENSE' ? 'selected' : ''}>Расход</option><option value="INCOME" ${param.categoryKind == 'INCOME' ? 'selected' : ''}>Доход</option></select></label>
                <button type="submit">Создать категорию</button>
            </form>
        </details>
    </section>
</div>
<c:url var="operationEditAction" value="/operations/save">
    <c:param name="from" value="${from}" />
    <c:param name="to" value="${to}" />
</c:url>
<c:url var="cancelOperationEditUrl" value="/operations"><c:param name="from" value="${from}" /><c:param name="to" value="${to}" /></c:url>
<dialog id="operation-edit-dialog" class="card edit-dialog" data-row-editor aria-labelledby="operation-edit-heading" ${not empty editing ? 'open' : ''}>
    <h2 id="operation-edit-heading">Редактирование операции</h2>
    <c:if test="${not empty editing and not empty error}">
        <div class="alert error" data-edit-error role="alert"><c:out value="${error}" /></div>
    </c:if>
    <form method="post" action="<c:out value='${operationEditAction}' />" class="form-grid" data-operation-form>
        <input type="hidden" name="csrf" value="${csrf}">
        <input type="hidden" name="id" data-edit-field="id" value="${editing.id}">
        <c:set var="operationEditForm" value="${true}" />
        <c:set var="operationFormSubmitted" value="${submitted and not empty editing}" />
        <c:set var="operationFormEntry" value="${editing}" />
        <%@ include file="fragments/operation-fields.jspf" %>
        <div class="actions full-width">
            <button type="submit">Сохранить изменения</button>
            <a href="<c:out value='${cancelOperationEditUrl}' />" class="button secondary" data-edit-cancel>Отменить</a>
        </div>
    </form>
</dialog>
<%@ include file="fragments/footer.jspf" %>
