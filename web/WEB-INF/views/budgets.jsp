<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Личные финансы</p>
    <h1>Бюджеты</h1>
    <p>Лимиты расходов по категориям и контроль их соблюдения.</p>
</section>
<c:if test="${param.saved == '1' and empty error}"><div class="alert success" role="status">Лимит сохранён. Он действует с сегодняшнего дня; расходы сравниваются с лимитом за весь выбранный месяц.</div></c:if>
<c:if test="${param.cancelled == '1' and empty error}"><div class="alert success" role="status">Лимит отменён с сегодняшнего дня. Данные предыдущих месяцев сохранены.</div></c:if>
<section class="card">
    <form method="get" action="${pageContext.request.contextPath}/budgets" class="period-form">
        <label>Месяц<input type="month" name="month" required min="1000-01" max="9998-12" value="${month}"></label>
        <button type="submit">Показать бюджеты</button>
    </form>
    <c:choose>
        <c:when test="${empty budgets}"><p class="empty-state">На выбранный месяц лимиты не установлены.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Категория</th><th scope="col">Лимит, ₽</th><th scope="col">Потрачено, ₽</th><th scope="col">Остаток, ₽</th><th scope="col">Состояние</th></tr></thead>
                    <tbody>
                    <c:forEach var="budget" items="${budgets}">
                        <tr>
                            <td><c:out value="${budget.category}" /></td>
                            <td class="money"><fmt:formatNumber value="${budget.limit}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><fmt:formatNumber value="${budget.spent}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><fmt:formatNumber value="${budget.remaining()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td><span class="badge ${budget.spent > budget.limit ? 'expense' : 'income'}">${budget.spent > budget.limit ? 'Лимит превышен' : 'В пределах лимита'}</span></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<section class="card">
    <h2>Установить или изменить лимит</h2>
    <p class="hint">Новый лимит действует с ${today} и сохраняется для следующих месяцев до следующего изменения. Выбор месяца выше меняет только просмотр.</p>
    <c:if test="${empty categories}"><p class="empty-state">Сначала создайте категорию расходов на странице <a href="${pageContext.request.contextPath}/operations">учёта операций</a>.</p></c:if>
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
        <label>Лимит, ₽<input name="limit" required inputmode="decimal" maxlength="19" value="<c:out value='${param.limit}' />"></label>
        <div class="full-width"><button type="submit" ${empty categories ? 'disabled' : ''}>Сохранить лимит</button></div>
    </form>
</section>
<section class="card">
    <h2>Отменить лимит</h2>
    <p class="hint">Отмена действует с ${today} для текущего и следующих месяцев. Лимиты предыдущих месяцев сохраняются. Выбор месяца выше меняет только просмотр.</p>
    <form method="post" action="${pageContext.request.contextPath}/budgets/cancel" class="form-grid" data-confirm="Отменить действующий лимит с сегодняшнего дня?">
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
        <div class="full-width"><button type="submit" class="danger" ${empty categories ? 'disabled' : ''}>Отменить лимит</button></div>
    </form>
</section>
<%@ include file="fragments/footer.jspf" %>
