package org.example.controller;

import jakarta.mail.MessagingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.model.business.User;
import org.example.model.data.UserDB;
import org.example.util.MailUtil;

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
                        "This email address already exists.\nPlease enter another email address.");
                forward(request, response, "/index.jsp");
                return;
            }

            UserDB.insert(user);
            try {
                MailUtil.sendWelcomeEmail(user);
                request.setAttribute("mailMessage",
                        "A welcome email has been sent to " + user.getEmail().trim() + ".");
            } catch (MessagingException | IllegalStateException exception) {
                getServletContext().log("Unable to send the welcome email.", exception);
                System.err.println("Unable to send the welcome email: " + exception.getMessage());
                exception.printStackTrace(System.err);
                request.setAttribute("mailMessage",
                        "Your registration was saved, but we could not send the confirmation email.");
            }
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
