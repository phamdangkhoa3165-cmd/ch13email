<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Murach's Java Servlets and JSP</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css">
</head>
<body>
    <h1>Thanks for joining our email list</h1>
    <p>Here is the information that you entered:</p>
    <c:if test="${not empty mailMessage}">
        <p class="message" role="status"><c:out value="${mailMessage}"/></p>
    </c:if>

    <dl class="email-details">
        <dt>Email:</dt>
        <dd><c:out value="${user.email}"/></dd>
        <dt>First Name:</dt>
        <dd><c:out value="${user.firstName}"/></dd>
        <dt>Last Name:</dt>
        <dd><c:out value="${user.lastName}"/></dd>
    </dl>

    <p>To enter another email address, click on the Back
    button in your browser or the Return button shown below.</p>
    <form action="${pageContext.request.contextPath}/emailList" method="get">
        <input type="hidden" name="action" value="join">
        <input type="submit" value="Return">
    </form>

    <c:import url="footer.jsp"/>
</body>
</html>