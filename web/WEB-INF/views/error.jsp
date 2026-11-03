<%@ page pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<section class="card">
    <h1>Запрос не выполнен</h1>
    <p>Вернитесь на нужную страницу и повторите действие.</p>
    <div class="actions">
        <a class="button" href="${pageContext.request.contextPath}/calculator">Калькулятор</a>
        <a class="button secondary" href="${pageContext.request.contextPath}/operations">Учёт операций</a>
    </div>
</section>
<%@ include file="fragments/footer.jspf" %>
