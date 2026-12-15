package org.example.controller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.model.data.DBUtil;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@WebServlet("/sqlGateway")
public class SqlGatewayServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("query", "SELECT u FROM User u");
        forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String queryString = request.getParameter("query");
        if (queryString == null) {
            queryString = "";
        }
        request.setAttribute("query", queryString);

        String trimmed = queryString.trim();
        if (trimmed.isEmpty()) {
            request.setAttribute("message", "Enter a JPQL statement.");
            forward(request, response);
            return;
        }

        EntityManager em = DBUtil.getEmFactory().createEntityManager();
        EntityTransaction trans = em.getTransaction();

        try {
            if (trimmed.regionMatches(true, 0, "select", 0, 6)) {
                Query query = em.createQuery(trimmed);
                List<?> results = query.getResultList();

                if (results.isEmpty()) {
                    request.setAttribute("message", "Query executed successfully. 0 row(s) returned.");
                } else {
                    populateTable(request, results);
                    request.setAttribute("message", "Query executed successfully.");
                }
            } else {
                trans.begin();
                int count = em.createQuery(trimmed).executeUpdate();
                trans.commit();
                request.setAttribute("message", "The statement executed successfully. "
                        + count + " row(s) affected.");
            }
        } catch (RuntimeException exception) {
            if (trans.isActive()) {
                trans.rollback();
            }
            request.setAttribute("message", "JPQL error: " + exception.getMessage());
        } finally {
            em.close();
        }

        forward(request, response);
    }

    private void populateTable(HttpServletRequest request, List<?> results) {
        Object first = results.get(0);
        List<String> columns = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        if (first instanceof Object[] firstArray) {
            for (int i = 1; i <= firstArray.length; i++) {
                columns.add("Column " + i);
            }
            for (Object item : results) {
                Object[] values = (Object[]) item;
                List<String> row = new ArrayList<>();
                for (Object val : values) {
                    row.add(val == null ? "NULL" : val.toString());
                }
                rows.add(row);
            }
        } else if (isScalar(first)) {
            columns.add("Result");
            for (Object item : results) {
                rows.add(List.of(item == null ? "NULL" : item.toString()));
            }
        } else {
            List<Field> fields = new ArrayList<>();
            for (Field field : first.getClass().getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    fields.add(field);
                    columns.add(field.getName());
                }
            }
            for (Object item : results) {
                List<String> row = new ArrayList<>();
                for (Field field : fields) {
                    try {
                        Object val = field.get(item);
                        row.add(val == null ? "NULL" : val.toString());
                    } catch (IllegalAccessException e) {
                        row.add("ERR");
                    }
                }
                rows.add(row);
            }
        }

        request.setAttribute("columns", columns);
        request.setAttribute("rows", rows);
    }

    private boolean isScalar(Object obj) {
        return obj == null
                || obj instanceof String
                || obj instanceof Number
                || obj instanceof Boolean
                || obj instanceof Character
                || obj instanceof Date
                || obj instanceof Temporal;
    }

    private void forward(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/sql-gateway.jsp").forward(request, response);
    }
}