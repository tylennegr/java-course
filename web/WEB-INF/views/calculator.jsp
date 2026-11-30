<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<c:set var="selectedMode" value="${param.mode == null ? 'FUTURE' : param.mode}" />
<c:set var="selectedFrequency" value="${param.frequency == null ? '1' : param.frequency}" />
<c:set var="taxEnabled" value="${param.taxEnabled == 'on'}" />
<section class="page-heading">
    <p class="eyebrow">Планирование инвестиций</p>
    <h1>Рассчитайте путь к финансовой цели</h1>
    <p>Узнайте будущую сумму или найдите необходимое пополнение, капитал, срок и доходность.</p>
</section>
<div class="calculator-layout">
    <section class="card">
        <div class="calculator-card-heading">
            <h2>Параметры расчёта</h2>
            <div class="calculator-help">
                <button type="button" class="calculator-help-button" aria-label="Пояснения к параметрам"
                        aria-describedby="calculator-parameters-help">?</button>
                <div id="calculator-parameters-help" class="calculator-tooltip" role="tooltip">
                    <p>Проценты и инфляция начисляются ежемесячно по ставке «годовая / 12». Пополнения поступают в конце каждого 1-го, 3-го или 12-го месяца; неполный период не пополняется. Укажите сумму одного пополнения, а не месячный эквивалент.</p>
                    <p><c:out value="${moneyFormat}" />. Срок — до 1200 месяцев, ставки — от −100 до 1000% годовых. Если цель уже достигнута начальным капиталом, необходимый срок — 0 месяцев. Отрицательная ставка уменьшает баланс ежемесячно по указанной формуле.</p>
                </div>
            </div>
        </div>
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
            <label data-unused-mode="CAPITAL" ${selectedMode == 'CAPITAL' ? 'hidden' : ''}>Начальный капитал, ₽
                <input name="capital" inputmode="decimal" maxlength="${moneyMaxLength}" pattern="${moneyPattern}" title="${moneyFormat}" ${selectedMode == 'CAPITAL' ? 'disabled' : 'required'} value="<c:out value='${param.capital == null ? "100000" : param.capital}' />">
            </label>
            <label data-unused-mode="CONTRIBUTION" ${selectedMode == 'CONTRIBUTION' ? 'hidden' : ''}>Пополнение за выбранный период, ₽
                <input name="contribution" inputmode="decimal" maxlength="${moneyMaxLength}" pattern="${moneyPattern}" title="${moneyFormat}" ${selectedMode == 'CONTRIBUTION' ? 'disabled' : 'required'} value="<c:out value='${param.contribution == null ? "10000" : param.contribution}' />">
            </label>
            <label>Периодичность пополнений
                <select name="frequency" required>
                    <option value="1" ${selectedFrequency == '1' ? 'selected' : ''}>Ежемесячно</option>
                    <option value="3" ${selectedFrequency == '3' ? 'selected' : ''}>Ежеквартально</option>
                    <option value="12" ${selectedFrequency == '12' ? 'selected' : ''}>Ежегодно</option>
                </select>
            </label>
            <label data-unused-mode="TERM" ${selectedMode == 'TERM' ? 'hidden' : ''}>Срок, месяцев (1–1200)
                <input name="months" type="number" min="1" max="1200" ${selectedMode == 'TERM' ? 'disabled' : 'required'} value="<c:out value='${param.months == null ? "120" : param.months}' />">
            </label>
            <label data-unused-mode="RETURN" ${selectedMode == 'RETURN' ? 'hidden' : ''}>Доходность, % годовых (−100…1000)
                <input name="returnRate" inputmode="decimal" maxlength="26" ${selectedMode == 'RETURN' ? 'disabled' : 'required'} value="<c:out value='${param.returnRate == null ? "10" : param.returnRate}' />">
            </label>
            <label>Инфляция, % годовых (−100…1000)
                <input name="inflationRate" inputmode="decimal" required maxlength="26" value="<c:out value='${param.inflationRate == null ? "5" : param.inflationRate}' />">
            </label>
            <label data-unused-mode="FUTURE" ${selectedMode == 'FUTURE' ? 'hidden' : ''}>Целевая сумма, ₽ (больше нуля)
                <input name="target" inputmode="decimal" maxlength="${moneyMaxLength}" pattern="${moneyPattern}" title="${moneyFormat}" ${selectedMode == 'FUTURE' ? 'disabled' : 'required'} value="<c:out value='${param.target == null ? "1000000" : param.target}' />">
            </label>
            <label data-unused-mode="FUTURE" ${selectedMode == 'FUTURE' ? 'hidden' : ''}>В каких ценах задана цель
                <select name="basis" ${selectedMode == 'FUTURE' ? 'disabled' : 'required'}>
                    <option value="nominal" ${param.basis != 'real' ? 'selected' : ''}>Номинальная сумма в будущем</option>
                    <option value="real" ${param.basis == 'real' ? 'selected' : ''}>Покупательная способность сегодня</option>
                </select>
            </label>
            <label class="calculator-tax-toggle">
                <input type="checkbox" name="taxEnabled" ${taxEnabled ? 'checked' : ''} aria-controls="calculator-tax-rate">
                Учитывать налог
            </label>
            <label id="calculator-tax-rate">Ставка налога
                <select name="taxRate" required>
                    <c:forEach items="${taxRates}" var="taxRate">
                        <option value="${taxRate.name()}" ${param.taxRate == taxRate.name() ? 'selected' : ''}>${taxRate.percent}%</option>
                    </c:forEach>
                </select>
            </label>
            <p class="hint full-width" data-tax-hint>В этой модели налог удерживается в конце срока с положительного дохода сверх собственных вложений.</p>
            <div class="full-width"><button type="submit">Рассчитать</button></div>
        </form>
    </section>
    <section class="card results" aria-live="polite">
        <div class="calculator-card-heading">
            <h2>Результат расчёта</h2>
            <c:if test="${not empty result}">
                <div class="calculator-help">
                    <button type="button" class="calculator-help-button" aria-label="Пояснение к результату"
                            aria-describedby="calculator-result-help">?</button>
                    <div id="calculator-result-help" class="calculator-tooltip" role="tooltip">
                        <p>Расчёт предполагает постоянные ставки. Комиссии не учитываются. Результаты не гарантируют инвестиционную доходность.</p>
                    </div>
                </div>
            </c:if>
        </div>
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
                <p class="hint">Будущая стоимость накоплений${taxEnabled ? ' после налога' : ''}</p>
                <p class="large-number"><fmt:formatNumber value="${result.plan.nominal}" minFractionDigits="2" maxFractionDigits="2" /> ₽</p>
                <dl>
                    <dt>С учётом инфляции, в сегодняшних ценах</dt>
                    <dd><fmt:formatNumber value="${result.plan.real}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                    <dt>Всего собственных вложений</dt>
                    <dd><fmt:formatNumber value="${result.invested}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                    <c:if test="${taxEnabled}">
                        <dt>Расчётный налог (${result.taxRate.percent}%)</dt>
                        <dd><fmt:formatNumber value="${result.tax}" minFractionDigits="2" maxFractionDigits="2" /> ₽</dd>
                    </c:if>
                    <dt>Срок расчёта</dt>
                    <dd><c:out value="${result.months}" /> мес.</dd>
                </dl>
            </c:when>
            <c:otherwise><p class="empty-state">Выберите режим, укажите параметры и нажмите «Рассчитать».</p></c:otherwise>
        </c:choose>
    </section>
</div>
<c:if test="${not empty result.years}">
    <section class="card" aria-labelledby="projection-heading">
        <h2 id="projection-heading">Промежуточные расчёты</h2>
        <p class="hint">Раскройте год, чтобы увидеть расчёт по месяцам. Суммы в рублях без поправки на инфляцию${taxEnabled ? ', до удержания налога' : ''}.</p>
        <div class="table-scroll" role="region" aria-labelledby="projection-heading" tabindex="0">
            <table id="calculator-projection">
                <thead>
                    <tr>
                        <th scope="col">Период</th>
                        <th scope="col">На начало</th>
                        <th scope="col">Внесено</th>
                        <th scope="col">Доход от инвестиций</th>
                        <th scope="col">На конец</th>
                    </tr>
                </thead>
                <c:forEach items="${result.years}" var="year" varStatus="yearStatus">
                    <tbody class="projection-year">
                        <tr>
                            <th scope="row">
                                <button type="button" class="projection-toggle" aria-expanded="false" aria-controls="projection-months-${yearStatus.count}">Год ${yearStatus.count}</button>
                            </th>
                            <c:forEach items="${year.total().roundedAmounts()}" var="amount">
                                <td class="money"><fmt:formatNumber value="${amount}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            </c:forEach>
                        </tr>
                    </tbody>
                    <tbody id="projection-months-${yearStatus.count}" hidden>
                        <c:forEach items="${year.months()}" var="month" varStatus="monthStatus">
                            <tr>
                                <th scope="row">Месяц ${monthStatus.count}</th>
                                <c:forEach items="${month.roundedAmounts()}" var="amount">
                                    <td class="money"><fmt:formatNumber value="${amount}" minFractionDigits="2" maxFractionDigits="2" /></td>
                                </c:forEach>
                            </tr>
                        </c:forEach>
                    </tbody>
                </c:forEach>
            </table>
        </div>
    </section>
</c:if>
<%@ include file="fragments/footer.jspf" %>
