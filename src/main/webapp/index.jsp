<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Murach's Java Servlets and JSP</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=2">
</head>
<body>
    <h1>Join our email list</h1>
    <p class="email-intro">To join our email list, enter your name and email address below.</p>
    <c:if test="${not empty message}">
        <p class="message" role="status"><em><c:out value="${message}"/></em></p>
    </c:if>
    <form class="email-form" action="${pageContext.request.contextPath}/emailList" method="post">
        <input type="hidden" name="action" value="add">

        <label for="email">Email:</label>
        <input type="email" id="email" name="email" value="<c:out value='${user.email}'/>" required>

        <label for="firstName">First Name:</label>
        <input type="text" id="firstName" name="firstName" value="<c:out value='${user.firstName}'/>" required>

        <label for="lastName">Last Name:</label>
        <input type="text" id="lastName" name="lastName" value="<c:out value='${user.lastName}'/>" required>

        <div class="form-actions">
            <input type="submit" value="Join Now">
        </div>
    </form>

    <p class="page-link">
        <a href="${pageContext.request.contextPath}/sqlGateway">Database Gateway</a>
    </p>
</body>
</html>