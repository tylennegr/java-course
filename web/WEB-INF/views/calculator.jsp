<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Планирование инвестиций</p>
    <h1>Сколько вы накопите?</h1>
    <p>Оцените будущую стоимость накоплений и влияние инфляции.</p>
</section>
<div class="calculator-layout">
    <section class="card">
        <h2>Параметры расчёта</h2>
        <form action="${pageContext.request.contextPath}/calculator" method="post" class="form-grid">
            <input type="hidden" name="csrf" value="${csrf}">
            <label>Начальный капитал, ₽
                <input name="capital" inputmode="decimal" required maxlength="26" value="<c:out value='${empty param.capital ? "100000" : param.capital}' />">
            </label>
            <label>Ежемесячное пополнение, ₽
                <input name="contribution" inputmode="decimal" required maxlength="26" value="<c:out value='${empty param.contribution ? "10000" : param.contribution}' />">
            </label>
            <label>Срок, месяцев
                <input name="months" type="number" min="1" max="1200" required value="<c:out value='${empty param.months ? "120" : param.months}' />">
            </label>
            <label>Ожидаемая доходность, % годовых
                <input name="returnRate" inputmode="decimal" required maxlength="26" value="<c:out value='${empty param.returnRate ? "10" : param.returnRate}' />">
            </label>
            <label>Предполагаемая инфляция, % годовых
                <input name="inflationRate" inputmode="decimal" required maxlength="26" value="<c:out value='${empty param.inflationRate ? "5" : param.inflationRate}' />">
            </label>
            <div class="full-width"><button type="submit">Рассчитать накопления</button></div>
        </form>
        <p class="hint">Проценты начисляются ежемесячно по ставке «годовая / 12», пополнение — в конце месяца. Инфляция учитывается по той же схеме. Срок — до 100 лет.</p>
    </section>
    <section class="card results" aria-live="polite">
        <h2>Результат расчёта</h2>
        <c:choose>
            <c:when test="${not empty plan}">
                <p class="hint">Будущая стоимость накоплений</p>
                <p class="large-number"><fmt:formatNumber value="${plan.nominal}" minFractionDigits="2" maxFractionDigits="2" /> ₽</p>
                <dl>
                    <dt>С учётом инфляции, в сегодняшних ценах</dt>
                    <dd><fmt:formatNumber value="${plan.real}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                    <dt>Всего собственных вложений</dt>
                    <dd><fmt:formatNumber value="${invested}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                </dl>
                <p class="hint">Расчёт предполагает постоянные ставки; налоги и комиссии не учитываются.</p>
            </c:when>
            <c:otherwise><p class="empty-state">Укажите параметры и нажмите «Рассчитать накопления».</p></c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="fragments/footer.jspf" %>
