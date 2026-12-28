package com.Food.Servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.Food.DAOimpl.LoginDAOimpl;
import com.Food.Model.Login;
import com.Food.utility.LoginAttemptLimiter;

@WebServlet("/callLoginServlet")
public class LoginServlet extends HttpServlet {

    @Override
    protected void doPost(
            HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (email == null ||
                email.trim().isEmpty() ||
                password == null ||
                password.isEmpty()) {

            resp.sendRedirect(
                    req.getContextPath() + "/login.jsp"
            );
            return;
        }

        String trimmedEmail = email.trim();

        String attemptKey =
                trimmedEmail.toLowerCase()
                + "|" + req.getRemoteAddr();

        if (LoginAttemptLimiter.isLocked(attemptKey)) {

            resp.sendRedirect(
                    req.getContextPath()
                    + "/login.jsp?error=locked"
            );
            return;
        }

        LoginDAOimpl loginDAO =
                new LoginDAOimpl();

        Login user =
                loginDAO.validateUser(
                        trimmedEmail,
                        password
                );

        if (user != null) {

            LoginAttemptLimiter.recordSuccess(attemptKey);

            /*
             * Create/reuse the user's session.
             */
            HttpSession session =
                    req.getSession(true);

            session.setAttribute(
                    "userName",
                    user.getEmail()
            );

            session.setAttribute(
                    "user",
                    user
            );

            /*
             * Redirect to Home.
             */
            resp.sendRedirect(
                    req.getContextPath()
                    + "/callRestaurantServlet"
            );

        } else {

            boolean locked =
                    LoginAttemptLimiter.recordFailure(
                            attemptKey
                    );

            resp.sendRedirect(
                    req.getContextPath()
                    + "/login.jsp?error="
                    + (locked ? "locked" : "invalid")
            );
        }
    }
}
