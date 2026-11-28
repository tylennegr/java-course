<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="page-heading">
    <p class="eyebrow">Инвестиции</p>
    <h1>Инвестиционный портфель</h1>
</section>
<c:if test="${empty error}">
    <c:choose>
        <c:when test="${param.saved == 'position'}"><div class="alert success" role="status">Позиция сохранена</div></c:when>
        <c:when test="${param.saved == 'deleted'}"><div class="alert success" role="status">Позиция удалена</div></c:when>
    </c:choose>
</c:if>
<section class="card">
    <h2>Оценка портфеля</h2>
    <div class="summary">
        <div><span>Стоимость портфеля</span><strong><c:choose><c:when test="${summary.currentValue != null}"><fmt:formatNumber value="${summary.currentValue}" minFractionDigits="2" maxFractionDigits="2" /> ₽</c:when><c:otherwise>—</c:otherwise></c:choose></strong></div>
        <div><span>Всего вложено</span><strong><fmt:formatNumber value="${summary.invested}" minFractionDigits="2" maxFractionDigits="2" /> ₽</strong></div>
        <div><span>Прибыль / убыток</span><strong class="${summary.profit == null ? '' : (summary.profit < 0 ? 'expense' : 'income')}"><c:choose><c:when test="${summary.profit != null}"><fmt:formatNumber value="${summary.profit}" minFractionDigits="2" maxFractionDigits="2" /> ₽</c:when><c:otherwise>—</c:otherwise></c:choose></strong></div>
    </div>
    <c:if test="${summary.currentValue == null}">
        <p class="hint">Для общей оценки нужны котировки всех позиций. Доли рассчитаны по позициям с котировками.</p>
    </c:if>
    <p class="hint">Вне торгов используется последняя доступная цена. Все суммы — в рублях; облигации оцениваются по чистой цене без НКД, купоны, комиссии и налоги не учитываются.</p>
    <form method="post" action="${pageContext.request.contextPath}/portfolio/refresh">
        <input type="hidden" name="csrf" value="${csrf}">
        <button type="submit" ${empty positions ? 'disabled' : ''}>Обновить котировки MOEX</button>
    </form>
    <c:if test="${not empty quoteRefresh}">
        <p class="hint">Котировки проверены <c:out value="${quoteRefreshTime}" /> (Москва).</p>
        <c:forEach var="message" items="${quoteRefresh.messages}"><p class="expense"><c:out value="${message}" /></p></c:forEach>
    </c:if>
</section>
<section class="card">
    <h2>Мои позиции</h2>
    <c:choose>
        <c:when test="${empty positions}"><p class="empty-state">Портфель пуст. Выберите актив и сохраните позицию ниже.</p></c:when>
        <c:otherwise>
            <div class="table-scroll">
                <table>
                    <thead><tr><th scope="col">Актив</th><th scope="col">Количество</th><th scope="col">Средняя цена, ₽</th><th scope="col">Котировка, ₽</th><th scope="col">Стоимость, ₽</th><th scope="col">Вложено, ₽</th><th scope="col">Прибыль / убыток, ₽</th><th scope="col">Действия</th></tr></thead>
                    <tbody>
                    <c:forEach var="position" items="${positions}">
                        <c:set var="asset" value="${assetDetails[position.assetId]}" />
                        <tr>
                            <td><strong><c:out value="${asset.ticker}" /></strong><br><c:out value="${asset.name}" /><br><small>${asset.type == 'STOCK' ? 'Акция или ДР' : (asset.type == 'BOND' ? 'Облигация' : 'Фонд')}</small></td>
                            <td class="money"><fmt:formatNumber value="${position.quantity}" maxFractionDigits="6" /></td>
                            <td class="money"><fmt:formatNumber value="${position.averagePrice}" minFractionDigits="2" maxFractionDigits="4" /></td>
                            <td class="money"><c:choose>
                                <c:when test="${position.latestPrice != null}"><fmt:formatNumber value="${position.latestPrice}" minFractionDigits="2" maxFractionDigits="4" /><br><small><c:out value="${position.quotedAt.toString().replace('T', ' ')}" /> (Москва)</small></c:when>
                                <c:otherwise>Нет котировки</c:otherwise>
                            </c:choose></td>
                            <td class="money"><c:choose><c:when test="${position.currentValue != null}"><fmt:formatNumber value="${position.currentValue}" minFractionDigits="2" maxFractionDigits="2" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                            <td class="money"><fmt:formatNumber value="${position.invested}" minFractionDigits="2" maxFractionDigits="2" /></td>
                            <td class="money ${position.profit == null ? '' : (position.profit < 0 ? 'expense' : 'income')}"><c:choose><c:when test="${position.profit != null}"><fmt:formatNumber value="${position.profit}" minFractionDigits="2" maxFractionDigits="2" /></c:when><c:otherwise>—</c:otherwise></c:choose></td>
                            <td><div class="actions row-actions">
                                <c:url var="editUrl" value="/portfolio"><c:param name="edit" value="${position.assetId}" /></c:url>
                                <a class="button secondary small" href="<c:out value='${editUrl}' />#position-edit-dialog"
                                   aria-label="Изменить позицию" title="Изменить" aria-haspopup="dialog" aria-controls="position-edit-dialog"
                                   data-label="<c:out value='${asset.ticker} — ${asset.name}' />"
                                   data-quantity="${position.quantity.toPlainString()}"
                                   data-price="${position.averagePrice.toPlainString()}">
                                    <svg aria-hidden="true" focusable="false"><use href="${pageContext.request.contextPath}/assets/action-icons.svg#pencil" /></svg>
                                </a>
                                <form method="post" action="${pageContext.request.contextPath}/portfolio/delete" data-confirm="Удалить позицию из портфеля?">
                                    <input type="hidden" name="csrf" value="${csrf}">
                                    <input type="hidden" name="assetId" value="${position.assetId}">
                                    <button type="submit" class="delete-button small" aria-label="Удалить позицию" title="Удалить">
                                        <svg aria-hidden="true" focusable="false"><use href="${pageContext.request.contextPath}/assets/action-icons.svg#close" /></svg>
                                    </button>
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
    <div class="table-scroll">
        <table class="portfolio-allocation">
            <thead><tr><th scope="col">Тип активов</th><th scope="col">Стоимость, ₽</th><th scope="col">Доля</th></tr></thead>
            <tbody>
            <c:forEach var="slice" items="${allocation}">
                <c:set var="typeName" value="${slice.type == 'STOCK' ? 'Акции и ДР' : (slice.type == 'BOND' ? 'Облигации' : 'Фонды')}" />
                <tr>
                    <td><c:out value="${typeName}" /></td>
                    <td class="money"><fmt:formatNumber value="${slice.value}" minFractionDigits="2" maxFractionDigits="2" /></td>
                    <td>
                        <div class="allocation-share">
                            <progress max="100" value="${slice.share}" aria-label="<c:out value='${typeName}' />"></progress>
                            <span class="money"><fmt:formatNumber value="${slice.share}" maxFractionDigits="2" />%</span>
                        </div>
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
</section>
<section class="card" id="position-form">
    <h2>Добавить покупку</h2>
    <form method="post" action="${pageContext.request.contextPath}/portfolio/positions" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Актив
            <select name="assetId" required>
                <option value="">Выберите актив</option>
                <c:forEach var="asset" items="${assets}">
                    <option value="${asset.id}" ${param.assetId == asset.id.toString() ? 'selected' : ''}><c:out value="${asset.ticker}" /> · <c:out value="${asset.board}" /> — <c:out value="${asset.name}" /></option>
                </c:forEach>
            </select>
        </label>
        <label>Количество<input name="quantity" required inputmode="decimal" maxlength="19" value="<c:out value='${empty editing and positionSubmitted ? param.quantity : ""}' />"></label>
        <label>Цена покупки за бумагу, ₽ (для облигаций — без НКД)<input name="averagePrice" required inputmode="decimal" maxlength="19" value="<c:out value='${empty editing and positionSubmitted ? param.averagePrice : ""}' />"></label>
        <div class="actions"><button type="submit" ${empty assets ? 'disabled' : ''}>Добавить покупку</button></div>
    </form>
</section>
<section class="card" id="asset-form">
    <h2>Добавить актив</h2>
    <form method="post" action="${pageContext.request.contextPath}/portfolio/assets" class="stack"
          data-moex-picker="${pageContext.request.contextPath}/portfolio/instruments">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Тип инструмента
            <select name="board" required>
                <option value="">Выберите тип инструмента</option>
                <c:forEach var="board" items="${moexBoards}">
                    <option value="${board.name()}" ${param.board == board.name() ? 'selected' : ''}>${board.label} (${board.name()})</option>
                </c:forEach>
            </select>
        </label>
        <p class="hint" data-moex-status role="status" hidden></p>
        <button type="button" class="secondary" data-moex-retry hidden>Повторить загрузку</button>
        <div class="moex-instruments" hidden>
            <label>Поиск по тикеру или названию
                <input type="search" data-moex-search autocomplete="off" role="combobox"
                       aria-autocomplete="list" aria-expanded="false" aria-controls="moex-options" disabled>
            </label>
            <input type="hidden" name="ticker" data-selected="<c:out value='${param.ticker}' />">
            <div class="custom-select-menu moex-menu" data-moex-instruments hidden>
                <div id="moex-options" role="listbox" aria-label="Инструменты Московской биржи"></div>
                <p class="hint" data-moex-empty role="status" hidden>По вашему запросу ничего не найдено.</p>
            </div>
        </div>
        <label>Количество единиц актива<input name="quantity" required inputmode="decimal" maxlength="19" value="<c:out value='${assetSubmitted ? param.quantity : ""}' />"></label>
        <label>Средняя цена покупки за бумагу, ₽ (для облигаций — без НКД)<input name="averagePrice" required inputmode="decimal" maxlength="19" value="<c:out value='${assetSubmitted ? param.averagePrice : ""}' />"></label>
        <div class="actions"><button type="submit" disabled>Добавить позицию</button></div>
    </form>
</section>
<c:set var="editedAsset" value="${assetDetails[editing.assetId]}" />
<c:url var="positionEditAction" value="/portfolio/positions">
    <c:if test="${not empty editing}"><c:param name="edit" value="${editing.assetId}" /></c:if>
</c:url>
<dialog id="position-edit-dialog" class="card edit-dialog" data-row-editor aria-labelledby="position-edit-heading" ${not empty editing ? 'open' : ''}>
    <h2 id="position-edit-heading">Редактирование позиции</h2>
    <p data-edit-label><c:if test="${not empty editing}"><c:out value="${editedAsset.ticker} — ${editedAsset.name}" /></c:if></p>
    <c:if test="${not empty editing and not empty error}">
        <div class="alert error" data-edit-error role="alert"><c:out value="${error}" /></div>
    </c:if>
    <form method="post" action="<c:out value='${positionEditAction}' />" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Количество<input name="quantity" data-edit-field="quantity" required inputmode="decimal" maxlength="19" autofocus value="<c:out value='${not empty editing and positionSubmitted ? param.quantity : editing.quantity}' />"></label>
        <label>Средняя цена покупки за бумагу, ₽ (для облигаций — без НКД)<input name="averagePrice" data-edit-field="price" required inputmode="decimal" maxlength="19" value="<c:out value='${not empty editing and positionSubmitted ? param.averagePrice : editing.averagePrice}' />"></label>
        <div class="actions">
            <button type="submit">Сохранить изменения</button>
            <a class="button secondary" href="${pageContext.request.contextPath}/portfolio" data-edit-cancel>Отменить</a>
        </div>
    </form>
</dialog>
<%@ include file="fragments/footer.jspf" %>
