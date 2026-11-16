<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Инвестиции</p>
    <h1>Инвестиционный портфель</h1>
    <p>Активы, вложенные средства и результат по сохранённым котировкам.</p>
</section>
<c:if test="${empty error}">
    <c:choose>
        <c:when test="${param.created == '1'}"><div class="alert success" role="status">Актив создан. Укажите количество и среднюю цену покупки, чтобы добавить его в портфель.</div></c:when>
        <c:when test="${param.saved == 'position'}"><div class="alert success" role="status">Позиция сохранена</div></c:when>
        <c:when test="${param.saved == 'deleted'}"><div class="alert success" role="status">Позиция удалена</div></c:when>
        <c:when test="${param.saved == 'quote'}"><div class="alert success" role="status">Котировка сохранена. Для оценки используется цена с самой поздней датой.</div></c:when>
    </c:choose>
</c:if>
<section class="card">
    <h2>Оценка портфеля</h2>
    <div class="summary">
        <div><span>Всего вложено</span><strong><fmt:formatNumber value="${summary.invested}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Стоимость позиций с котировками</span><strong><fmt:formatNumber value="${summary.currentValue}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Прибыль / убыток по оценённым позициям</span><strong class="${summary.profit < 0 ? 'expense' : 'income'}"><fmt:formatNumber value="${summary.profit}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
    </div>
    <p class="hint">Котировки MOEX запрашиваются при каждом открытии страницы. Данные могут поступать с задержкой. Вне торгов используется последняя доступная цена. Все суммы — в рублях; облигации оцениваются по чистой цене без НКД, купоны, комиссии и налоги не учитываются.</p>
    <form method="post" action="${pageContext.request.contextPath}/portfolio/refresh">
        <input type="hidden" name="csrf" value="${csrf}">
        <button type="submit" ${empty positions ? 'disabled' : ''}>Обновить котировки MOEX</button>
    </form>
    <c:if test="${not empty quoteRefresh}">
        <p class="hint">Проверено: <c:out value="${quoteRefresh.checkedAt.toString().replace('T', ' ')}" /> (Москва). Получено котировок: ${quoteRefresh.updated}.</p>
        <c:forEach var="message" items="${quoteRefresh.messages}"><p class="expense"><c:out value="${message}" /></p></c:forEach>
    </c:if>
    <c:if test="${summary.withoutQuote > 0}"><p class="expense">Позиций без котировки: ${summary.withoutQuote}. Их стоимость и прибыль не включены в оценку. Вложения в оценённые позиции: <fmt:formatNumber value="${summary.pricedInvested}" minFractionDigits="2" maxFractionDigits="2" /> ₽.</p></c:if>
</section>
<section class="card">
    <h2>Мои позиции</h2>
    <c:choose>
        <c:when test="${empty positions}"><p class="empty-state">Портфель пуст. Выберите актив и сохраните позицию ниже.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Актив</th><th scope="col">Количество</th><th scope="col">Средняя цена, ₽</th><th scope="col">Котировка, ₽</th><th scope="col">Вложено, ₽</th><th scope="col">Стоимость, ₽</th><th scope="col">Прибыль / убыток, ₽</th><th scope="col">Действия</th></tr></thead>
                    <tbody>
                    <c:forEach var="position" items="${positions}">
                        <c:set var="asset" value="${assetDetails[position.assetId]}" />
                        <tr>
                            <td><strong><c:out value="${asset.ticker}" /></strong> · <c:out value="${asset.board}" /><br><c:out value="${asset.name}" /><br><small>${asset.type == 'STOCK' ? 'Акция' : (asset.type == 'BOND' ? 'Облигация' : 'Фонд')}</small></td>
                            <td class="money"><fmt:formatNumber value="${position.quantity}" maxFractionDigits="6" /></td>
                            <td class="money"><fmt:formatNumber value="${position.averagePrice}" minFractionDigits="2" maxFractionDigits="4" /></td>
                            <td class="money"><c:choose><c:when test="${position.latestPrice != null}"><fmt:formatNumber value="${position.latestPrice}" minFractionDigits="2" maxFractionDigits="4" /><br><small><c:out value="${position.quotedAt.toString().replace('T', ' ')}" /> (Москва)</small></c:when><c:otherwise>Нет котировки</c:otherwise></c:choose></td>
                            <td class="money"><fmt:formatNumber value="${position.invested}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money"><c:choose><c:when test="${position.currentValue != null}"><fmt:formatNumber value="${position.currentValue}" minFractionDigits="2" maxFractionDigits="2" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                            <td class="money ${position.profit < 0 ? 'expense' : 'income'}"><c:choose><c:when test="${position.profit != null}"><fmt:formatNumber value="${position.profit}" minFractionDigits="2" maxFractionDigits="2" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                            <td><div class="actions">
                                <c:url var="editUrl" value="/portfolio"><c:param name="edit" value="${position.assetId}" /></c:url>
                                <a class="button secondary small" href="<c:out value='${editUrl}' />#position-form">Изменить</a>
                                <form method="post" action="${pageContext.request.contextPath}/portfolio/delete" data-confirm="Удалить позицию из портфеля?">
                                    <input type="hidden" name="csrf" value="${csrf}">
                                    <input type="hidden" name="assetId" value="${position.assetId}">
                                    <button type="submit" class="danger small">Удалить</button>
                                </form>
                            </div></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<section class="card">
    <h2>Структура портфеля</h2>
    <p class="hint">Доли рассчитаны по текущей стоимости позиций с котировками. Неоценённые позиции указаны отдельно; если цен нет, все доли равны нулю.</p>
    <div class="table-scroll">
        <table>
            <thead><tr><th scope="col">Тип активов</th><th scope="col">Стоимость, ₽</th><th scope="col">Доля</th><th scope="col">Позиций без котировки</th></tr></thead>
            <tbody>
            <c:forEach var="slice" items="${allocation}">
                <c:set var="typeName" value="${slice.type == 'STOCK' ? 'Акции' : (slice.type == 'BOND' ? 'Облигации' : 'Фонды')}" />
                <tr>
                    <td><c:out value="${typeName}" /></td>
                    <td class="money"><fmt:formatNumber value="${slice.value}" minFractionDigits="2" maxFractionDigits="2" /></td>
                    <td><progress max="100" value="${slice.share}" aria-label="<c:out value='${typeName}' />"></progress> <fmt:formatNumber value="${slice.share}" maxFractionDigits="2" />%</td>
                    <td>${slice.withoutQuote}</td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</section>
<div class="two-columns">
    <section class="card" id="position-form">
        <h2>${empty editing ? 'Добавить или изменить позицию' : 'Редактирование позиции'}</h2>
        <p class="hint">Сохранение заменяет количество и среднюю цену выбранного актива в вашем портфеле.</p>
        <c:set var="selectedAsset" value="${positionSubmitted or empty editing ? param.assetId : editing.assetId}" />
        <form method="post" action="${pageContext.request.contextPath}/portfolio/positions" class="stack">
            <input type="hidden" name="csrf" value="${csrf}">
            <label>Актив
                <select name="assetId" required>
                    <option value="">Выберите актив</option>
                    <c:forEach var="asset" items="${assets}">
                        <option value="${asset.id}" ${selectedAsset == asset.id.toString() ? 'selected' : ''}><c:out value="${asset.ticker}" /> · <c:out value="${asset.board}" /> — <c:out value="${asset.name}" /></option>
                    </c:forEach>
                </select>
            </label>
            <label>Количество<input name="quantity" required inputmode="decimal" maxlength="19" value="<c:out value='${positionSubmitted ? param.quantity : editing.quantity}' />"></label>
            <label>Средняя цена покупки за бумагу, ₽ (для облигаций — без НКД)<input name="averagePrice" required inputmode="decimal" maxlength="19" value="<c:out value='${positionSubmitted ? param.averagePrice : editing.averagePrice}' />"></label>
            <div class="actions">
                <button type="submit" ${empty assets ? 'disabled' : ''}>Сохранить позицию</button>
                <c:if test="${not empty editing}"><a class="button secondary" href="${pageContext.request.contextPath}/portfolio">Отменить</a></c:if>
            </div>
        </form>
        <details ${assetSubmitted or empty assets ? 'open' : ''}>
            <summary>Создать новый актив</summary>
            <p class="hint">Справочник активов общий. Если актив уже есть в списке выше, выберите его.</p>
            <form method="post" action="${pageContext.request.contextPath}/portfolio/assets" class="stack">
                <input type="hidden" name="csrf" value="${csrf}">
                <label>Тикер<input name="ticker" required maxlength="30" placeholder="SBER" value="<c:out value='${param.ticker}' />"></label>
                <label>Режим торгов<input name="board" required maxlength="20" placeholder="TQBR" value="<c:out value='${param.board}' />"></label>
                <label>Название<input name="assetName" required maxlength="255" value="<c:out value='${param.assetName}' />"></label>
                <label>Тип
                    <select name="assetType" required>
                        <option value="STOCK" ${param.assetType == 'STOCK' ? 'selected' : ''}>Акция</option>
                        <option value="BOND" ${param.assetType == 'BOND' ? 'selected' : ''}>Облигация</option>
                        <option value="FUND" ${param.assetType == 'FUND' ? 'selected' : ''}>Фонд</option>
                    </select>
                </label>
                <button type="submit">Создать актив</button>
            </form>
        </details>
    </section>
    <section class="card">
        <h2>Ввести котировку вручную</h2>
        <p class="hint">Выберите актив из своего портфеля. Котировки общие для всех портфелей; сохранение цены на ту же дату и время заменяет прежнюю запись.</p>
        <c:if test="${empty positions}"><p class="empty-state">Сначала добавьте позицию в портфель.</p></c:if>
        <form method="post" action="${pageContext.request.contextPath}/portfolio/quotes" class="stack">
            <input type="hidden" name="csrf" value="${csrf}">
            <label>Актив
                <select name="quoteAssetId" required>
                    <option value="">Выберите актив</option>
                    <c:forEach var="position" items="${positions}">
                        <option value="${position.assetId}" ${param.quoteAssetId == position.assetId.toString() ? 'selected' : ''}><c:out value="${position.ticker}" /> · <c:out value="${assetDetails[position.assetId].board}" /></option>
                    </c:forEach>
                </select>
            </label>
            <label>Дата и время котировки<input type="datetime-local" name="quotedAt" required step="1" min="1000-01-01T00:00" max="9999-12-31T23:59:59" value="<c:out value='${quoteSubmitted ? param.quotedAt : now}' />"></label>
            <label>Цена за бумагу, ₽ (для облигаций — без НКД)<input name="price" required inputmode="decimal" maxlength="19" value="<c:out value='${param.price}' />"></label>
            <button type="submit" ${empty positions ? 'disabled' : ''}>Сохранить котировку</button>
        </form>
    </section>
</div>
<%@ include file="fragments/footer.jspf" %>
