<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Личные финансы</p>
    <h1>Финансовая статистика</h1>
    <p>Доходы и расходы за выбранный период с разбивкой по категориям.</p>
</section>
<section class="card">
    <form method="get" action="${pageContext.request.contextPath}/statistics" class="period-form">
        <label>С даты<input type="date" name="from" required value="${from}"></label>
        <label>По дату<input type="date" name="to" required value="${to}"></label>
        <button type="submit">Сформировать отчёт</button>
    </form>
    <div class="summary">
        <div><span>Доходы</span><strong class="income"><fmt:formatNumber value="${totals.income}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Расходы</span><strong class="expense"><fmt:formatNumber value="${totals.expense}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Разница</span><strong><fmt:formatNumber value="${balance}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
    </div>
</section>
<section class="card" id="statistics-flow">
    <h2 id="statistics-flow-heading">Доходы и расходы ${report.monthly() ? 'по месяцам' : 'по неделям'}</h2>
    <c:choose>
        <c:when test="${empty report.chart()}"><p class="empty-state">За выбранный период операций нет.</p></c:when>
        <c:otherwise>
            <div class="statistics-chart-legend">
                <span class="statistics-chart-income">Доходы</span>
                <span class="statistics-chart-expense">Расходы</span>
            </div>
            <div class="statistics-chart-scroll" role="region" aria-labelledby="statistics-flow-heading" tabindex="0">
                <div class="statistics-chart-track">
                    <c:forEach var="period" items="${report.chart()}">
                        <fmt:formatNumber value="${period.income()}" minFractionDigits="2" maxFractionDigits="2" var="periodIncome" />
                        <fmt:formatNumber value="${period.expense()}" minFractionDigits="2" maxFractionDigits="2" var="periodExpense" />
                        <div class="statistics-chart-period">
                            <div class="statistics-chart-bars">
                                <span class="statistics-bar statistics-chart-income" style="--bar-height: ${period.incomeHeight()}%"
                                      role="img" tabindex="0" aria-label="Доходы ${periodIncome} ₽, ${period.range()}">
                                    <span class="statistics-bar-tooltip" aria-hidden="true">
                                        <strong>Доходы ${periodIncome} ₽</strong><span>${period.range()}</span>
                                    </span>
                                </span>
                                <span class="statistics-bar statistics-chart-expense" style="--bar-height: ${period.expenseHeight()}%"
                                      role="img" tabindex="0" aria-label="Расходы ${periodExpense} ₽, ${period.range()}">
                                    <span class="statistics-bar-tooltip" aria-hidden="true">
                                        <strong>Расходы ${periodExpense} ₽</strong><span>${period.range()}</span>
                                    </span>
                                </span>
                            </div>
                            <span class="statistics-chart-label"><c:out value="${period.label()}" /></span>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<section class="card" id="statistics-comparison">
    <h2>Сравнение с предыдущим периодом</h2>
    <c:choose>
        <c:when test="${empty report.comparison()}"><p class="empty-state">Предыдущий период выходит за поддерживаемый диапазон дат.</p></c:when>
        <c:otherwise>
            <p class="hint">Предыдущий период ${report.previousRange()}</p>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Показатель</th><th scope="col">Выбранный период, ₽</th><th scope="col">Предыдущий период, ₽</th><th scope="col">Изменение, ₽</th><th scope="col">Изменение, %</th></tr></thead>
                    <tbody>
                    <c:forEach var="row" items="${report.comparison()}">
                        <tr>
                            <th scope="row">${row.label()}</th>
                            <td class="money"><fmt:formatNumber value="${row.current()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><fmt:formatNumber value="${row.previous()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money">${row.difference().signum() > 0 ? '+' : ''}<fmt:formatNumber value="${row.difference()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><c:choose>
                                <c:when test="${row.change() == null}">—</c:when>
                                <c:otherwise>${row.change().signum() > 0 ? '+' : ''}<fmt:formatNumber value="${row.change()}" maxFractionDigits="2" />%</c:otherwise>
                            </c:choose></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<section class="card" id="statistics-expenses">
    <h2>Расходы по категориям</h2>
    <c:choose>
        <c:when test="${empty report.expenses()}"><p class="empty-state">За выбранный период расходов нет.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table class="statistics-categories statistics-chart-expense">
                    <thead><tr><th scope="col">Категория</th><th scope="col">Сумма, ₽</th><th scope="col">Доля расходов</th></tr></thead>
                    <tbody>
                    <c:forEach var="category" items="${report.expenses()}">
                        <tr>
                            <td><c:out value="${category.label()}" /></td>
                            <td class="money"><fmt:formatNumber value="${category.amount()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td>
                                <div class="allocation-share">
                                    <progress max="100" value="${category.share()}" aria-label="<c:out value='${category.label()}' />"></progress>
                                    <span class="money"><fmt:formatNumber value="${category.share()}" maxFractionDigits="2" />%</span>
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
<section class="card" id="statistics-income">
    <h2>Доходы по категориям</h2>
    <c:choose>
        <c:when test="${empty report.income()}"><p class="empty-state">За выбранный период доходов нет.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table class="statistics-categories statistics-chart-income">
                    <thead><tr><th scope="col">Категория</th><th scope="col">Сумма, ₽</th><th scope="col">Доля доходов</th></tr></thead>
                    <tbody>
                    <c:forEach var="category" items="${report.income()}">
                        <tr>
                            <td><c:out value="${category.label()}" /></td>
                            <td class="money"><fmt:formatNumber value="${category.amount()}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td>
                                <div class="allocation-share">
                                    <progress max="100" value="${category.share()}" aria-label="<c:out value='${category.label()}' />"></progress>
                                    <span class="money"><fmt:formatNumber value="${category.share()}" maxFractionDigits="2" />%</span>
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
<%@ include file="fragments/footer.jspf" %>
