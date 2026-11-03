<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="card auth-card">
    <p class="eyebrow">Учёт операций</p>
    <h1>Вход в личный кабинет</h1>
    <p class="hint">Войдите в существующую учётную запись или зарегистрируйтесь. Учётная запись общая с консольным приложением.</p>
    <form action="${pageContext.request.contextPath}/login" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Электронная почта
            <input type="email" name="email" required maxlength="255" autocomplete="username" value="<c:out value='${param.email}' />">
        </label>
        <label>Пароль
            <input type="password" name="password" required autocomplete="current-password">
        </label>
        <p class="hint">Для регистрации используйте пароль не короче 8 символов.</p>
        <div class="actions">
            <button type="submit" name="action" value="login">Войти</button>
            <button type="submit" name="action" value="register" class="secondary">Зарегистрироваться</button>
        </div>
    </form>
</section>
<%@ include file="fragments/footer.jspf" %>
