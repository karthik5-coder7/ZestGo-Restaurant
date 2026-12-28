package com.Food.Servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.Food.DAOimpl.MenuDAOimpl;
import com.Food.DAOimpl.UserDAOimpl;
import com.Food.Model.Menu;
import com.Food.Model.User;

@WebServlet("/menu")
public class MenuServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String restaurantIdStr = req.getParameter("restaurantId");

        if (restaurantIdStr == null || restaurantIdStr.trim().isEmpty()) {
            resp.getWriter().println("Restaurant ID is missing.");
            return;
        }

        int restaurantID;

        try {
            restaurantID = Integer.parseInt(restaurantIdStr);
        } catch (NumberFormatException e) {
            resp.getWriter().println("Invalid Restaurant ID.");
            return;
        }

        HttpSession session = req.getSession();

        session.setAttribute("restaurantId", restaurantID);

        MenuDAOimpl menuDAOimpl = new MenuDAOimpl();

        List<Menu> allMenusByRestaurant =
                menuDAOimpl.getAllMenusByRestaurant(restaurantID);

        req.setAttribute("allMenusByRestaurant", allMenusByRestaurant);

        // Load restaurant details from the database so the header is
        // correct even when the menu is opened without query parameters
        // (for example from the favorites page).
        User restaurant =
                new UserDAOimpl().getUser(restaurantID);

        if (restaurant != null) {

            session.setAttribute(
                    "Name",
                    restaurant.getName()
            );

            session.setAttribute(
                    "restaurantName",
                    restaurant.getName()
            );

            session.setAttribute(
                    "CuisineType",
                    restaurant.getCuisineType()
            );

            session.setAttribute(
                    "Rating",
                    String.valueOf(restaurant.getRating())
            );
        }

        RequestDispatcher rd = req.getRequestDispatcher("/menu.jsp");
        rd.forward(req, resp);
    }
}