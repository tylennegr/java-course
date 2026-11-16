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
<section class="card">
    <h2>Итоги по категориям</h2>
    <c:choose>
        <c:when test="${empty categoryTotals}"><p class="empty-state">За выбранный период операций нет.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Категория</th><th scope="col">Тип</th><th scope="col">Сумма, ₽</th></tr></thead>
                    <tbody>
                    <c:forEach var="total" items="${categoryTotals}">
                        <tr>
                            <td><c:out value="${total.category}" /></td>
                            <td><span class="badge ${total.kind == 'INCOME' ? 'income' : 'expense'}">${total.kind == 'INCOME' ? 'Доход' : 'Расход'}</span></td>
                            <td class="money"><fmt:formatNumber value="${total.amount}" minFractionDigits="2" maxFractionDigits="2" /></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="fragments/footer.jspf" %>
