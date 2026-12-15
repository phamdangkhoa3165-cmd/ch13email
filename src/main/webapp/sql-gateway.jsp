<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Database Gateway</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/styles/main.css?v=2">
</head>
<body>
    <h1>The Database Gateway</h1>
    <p>Enter a JPQL statement and click the Execute button.</p>

    <form class="sql-form" action="${pageContext.request.contextPath}/sqlGateway" method="post">
        <label for="reportQuery">JPQL statement:</label>
        <textarea id="reportQuery" name="query" rows="5" cols="60"><c:out value="${query}"/></textarea>
        <button type="submit">Execute</button>
    </form>

    <c:if test="${not empty message}">
        <p class="message" role="status"><c:out value="${message}"/></p>
    </c:if>

    <c:if test="${not empty columns}">
        <div class="result-table">
            <table>
                <thead>
                <tr>
                    <c:forEach var="column" items="${columns}">
                        <th scope="col"><c:out value="${column}"/></th>
                    </c:forEach>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="row" items="${rows}">
                    <tr>
                        <c:forEach var="value" items="${row}">
                            <td><c:out value="${value}"/></td>
                        </c:forEach>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:if>

    <p class="page-link">
        <a href="${pageContext.request.contextPath}/emailList">Return to email list</a>
    </p>
</body>
</html>