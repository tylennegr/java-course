<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<c:set var="selectedMode" value="${param.mode == null ? 'FUTURE' : param.mode}" />
<c:set var="selectedFrequency" value="${param.frequency == null ? '1' : param.frequency}" />
<section class="page-heading">
    <p class="eyebrow">Планирование инвестиций</p>
    <h1>Рассчитайте путь к финансовой цели</h1>
    <p>Узнайте будущую сумму или найдите необходимое пополнение, капитал, срок и доходность.</p>
</section>
<div class="calculator-layout">
    <section class="card">
        <h2>Параметры расчёта</h2>
        <form action="${pageContext.request.contextPath}/calculator" method="post" class="form-grid" id="investment-calculator">
            <input type="hidden" name="csrf" value="${csrf}">
            <label class="full-width">Что рассчитать
                <select name="mode" id="calculator-mode">
                    <option value="FUTURE" ${selectedMode == 'FUTURE' ? 'selected' : ''}>Будущую сумму</option>
                    <option value="CONTRIBUTION" ${selectedMode == 'CONTRIBUTION' ? 'selected' : ''}>Необходимое пополнение за период</option>
                    <option value="CAPITAL" ${selectedMode == 'CAPITAL' ? 'selected' : ''}>Необходимый начальный капитал</option>
                    <option value="TERM" ${selectedMode == 'TERM' ? 'selected' : ''}>Срок достижения цели</option>
                    <option value="RETURN" ${selectedMode == 'RETURN' ? 'selected' : ''}>Необходимую годовую доходность</option>
                </select>
            </label>
            <label data-unused-mode="CAPITAL">Начальный капитал, ₽
                <input name="capital" inputmode="decimal" maxlength="26" ${selectedMode == 'CAPITAL' ? 'disabled' : 'required'} value="<c:out value='${param.capital == null ? "100000" : param.capital}' />">
            </label>
            <label data-unused-mode="CONTRIBUTION">Пополнение за выбранный период, ₽
                <input name="contribution" inputmode="decimal" maxlength="26" ${selectedMode == 'CONTRIBUTION' ? 'disabled' : 'required'} value="<c:out value='${param.contribution == null ? "10000" : param.contribution}' />">
            </label>
            <label>Периодичность пополнений
                <select name="frequency" required>
                    <option value="1" ${selectedFrequency == '1' ? 'selected' : ''}>Ежемесячно</option>
                    <option value="3" ${selectedFrequency == '3' ? 'selected' : ''}>Ежеквартально</option>
                    <option value="12" ${selectedFrequency == '12' ? 'selected' : ''}>Ежегодно</option>
                </select>
            </label>
            <label data-unused-mode="TERM">Срок, месяцев (1–1200)
                <input name="months" type="number" min="1" max="1200" ${selectedMode == 'TERM' ? 'disabled' : 'required'} value="<c:out value='${param.months == null ? "120" : param.months}' />">
            </label>
            <label data-unused-mode="RETURN">Доходность, % годовых (−100…1000)
                <input name="returnRate" inputmode="decimal" maxlength="26" ${selectedMode == 'RETURN' ? 'disabled' : 'required'} value="<c:out value='${param.returnRate == null ? "10" : param.returnRate}' />">
            </label>
            <label>Инфляция, % годовых (−100…1000)
                <input name="inflationRate" inputmode="decimal" required maxlength="26" value="<c:out value='${param.inflationRate == null ? "5" : param.inflationRate}' />">
            </label>
            <label data-unused-mode="FUTURE">Целевая сумма, ₽ (больше нуля)
                <input name="target" inputmode="decimal" maxlength="26" ${selectedMode == 'FUTURE' ? 'disabled' : 'required'} value="<c:out value='${param.target == null ? "1000000" : param.target}' />">
            </label>
            <label data-unused-mode="FUTURE">В каких ценах задана цель
                <select name="basis" ${selectedMode == 'FUTURE' ? 'disabled' : 'required'}>
                    <option value="nominal" ${param.basis != 'real' ? 'selected' : ''}>Номинальная сумма в будущем</option>
                    <option value="real" ${param.basis == 'real' ? 'selected' : ''}>Покупательная способность сегодня</option>
                </select>
            </label>
            <div class="full-width"><button type="submit">Рассчитать</button></div>
        </form>
        <p class="hint">Проценты и инфляция начисляются ежемесячно по ставке «годовая / 12». Пополнения поступают в конце каждого 1-го, 3-го или 12-го месяца; неполный период не пополняется. Укажите сумму одного пополнения, а не месячный эквивалент.</p>
        <p class="hint">Поддерживаются суммы до 10 000 000 000 000 000 ₽, срок до 1200 месяцев и ставки от −100 до 1000% годовых. Если цель уже достигнута начальным капиталом, необходимый срок — 0 месяцев. Отрицательная ставка уменьшает баланс ежемесячно по указанной формуле.</p>
    </section>
    <section class="card results" aria-live="polite">
        <h2>Результат расчёта</h2>
        <c:choose>
            <c:when test="${not empty result}">
                <c:if test="${result.solved != null}">
                    <c:choose>
                        <c:when test="${selectedMode == 'CONTRIBUTION'}"><h3>Необходимое пополнение за период</h3></c:when>
                        <c:when test="${selectedMode == 'CAPITAL'}"><h3>Необходимый начальный капитал</h3></c:when>
                        <c:when test="${selectedMode == 'TERM'}"><h3>Срок достижения цели</h3></c:when>
                        <c:otherwise><h3>Необходимая годовая доходность</h3></c:otherwise>
                    </c:choose>
                    <p class="large-number"><fmt:formatNumber value="${result.solved}" maxFractionDigits="${selectedMode == 'RETURN' ? 6 : (selectedMode == 'TERM' ? 0 : 2)}" />
                        <c:choose><c:when test="${selectedMode == 'TERM'}">мес.</c:when><c:when test="${selectedMode == 'RETURN'}">% годовых</c:when><c:otherwise>₽</c:otherwise></c:choose>
                    </p>
                    <p class="hint">Цель: <c:out value="${param.target}" /> ₽ — ${param.basis == 'real' ? 'в сегодняшних ценах' : 'номинальная сумма в будущем'}.</p>
                    <p class="hint"><c:out value="${result.note}" /></p>
                </c:if>
                <p class="hint">Будущая стоимость накоплений</p>
                <p class="large-number"><fmt:formatNumber value="${result.plan.nominal}" minFractionDigits="2" maxFractionDigits="2" /> ₽</p>
                <dl>
                    <dt>С учётом инфляции, в сегодняшних ценах</dt>
                    <dd><fmt:formatNumber value="${result.plan.real}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                    <dt>Всего собственных вложений</dt>
                    <dd><fmt:formatNumber value="${result.invested}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                    <dt>Срок расчёта</dt>
                    <dd><c:out value="${result.months}" /> мес.</dd>
                </dl>
                <p class="hint">Расчёт предполагает постоянные ставки; налоги и комиссии не учитываются. Результаты не гарантируют инвестиционную доходность.</p>
            </c:when>
            <c:otherwise><p class="empty-state">Выберите режим, укажите параметры и нажмите «Рассчитать».</p></c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="fragments/footer.jspf" %>
