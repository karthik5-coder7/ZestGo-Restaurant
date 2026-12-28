package com.Food.Servlet;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

import com.Food.DAOimpl.OrderDAOimpl;

@WebServlet("/deleteOrder")
public class DeleteOrderServlet extends HttpServlet {

    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession();

        String email =
                (String) session.getAttribute("userName");

        if (email == null || email.trim().isEmpty()) {

            resp.sendRedirect(
                    req.getContextPath() + "/login.jsp"
            );
            return;
        }

        int orderId;

        try {
            orderId = Integer.parseInt(
                    req.getParameter("orderId")
            );
        } catch (NumberFormatException e) {
            resp.sendRedirect(
                    req.getContextPath() + "/orderHistory"
            );
            return;
        }

        OrderDAOimpl dao =
                new OrderDAOimpl();

        dao.deleteOrder(orderId, email);

        resp.sendRedirect("orderHistory");
    }
}