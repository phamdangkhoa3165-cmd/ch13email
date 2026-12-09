package org.example.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.model.business.User;
import org.example.model.data.UserDB;

import java.io.IOException;

@WebServlet("/emailList")
public class EmailListServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("message", "");
        forward(request, response, "/index.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if (action == null) {
            action = "join";
        }

        if ("join".equals(action)) {
            request.setAttribute("message", "");
            forward(request, response, "/index.jsp");
            return;
        }

        String email = request.getParameter("email");
        String firstName = request.getParameter("firstName");
        String lastName = request.getParameter("lastName");

        User user = new User();
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        request.setAttribute("user", user);

        try {
            if (UserDB.emailExists(email)) {
                request.setAttribute("message",
                        "This email address already exists.<br>Please enter another email address.");
                forward(request, response, "/index.jsp");
                return;
            }

            UserDB.insert(user);
            request.setAttribute("message", "");
            forward(request, response, "/thanks.jsp");
        } catch (RuntimeException exception) {
            request.setAttribute("message", "Database error: " + exception.getMessage());
            forward(request, response, "/index.jsp");
        }
    }

    private void forward(HttpServletRequest request, HttpServletResponse response, String url)
            throws ServletException, IOException {
        getServletContext().getRequestDispatcher(url).forward(request, response);
    }
}
