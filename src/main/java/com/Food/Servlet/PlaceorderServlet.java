package com.Food.Servlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.Food.Model.Cart;
import com.Food.Model.CartItem;
import com.Food.Model.Menu;
import com.Food.utility.DBConnection;

@WebServlet("/placeOrderServlet")
public class PlaceorderServlet extends HttpServlet {

    private static final String[] PAYMENT_METHODS = {
        "Cash On Delivery",
        "UPI",
        "Credit Card",
        "Debit Card"
    };

    @Override
    protected void doPost(
            HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        HttpSession session = req.getSession();

        String email =
                (String) session.getAttribute("userName");

        // ==============================
        // LOGIN CHECK
        // ==============================
        if (email == null || email.trim().isEmpty()) {

            resp.sendRedirect(
                    req.getContextPath() + "/login.jsp"
            );

            return;
        }

        // ==============================
        // CART CHECK
        // ==============================
        Cart cart =
                (Cart) session.getAttribute("cart");

        if (cart == null ||
                cart.getItems() == null ||
                cart.getItems().isEmpty()) {

            resp.sendRedirect(
                    req.getContextPath() + "/cart.jsp"
            );

            return;
        }

        // ==============================
        // GET AND CHECK CUSTOMER DETAILS
        // ==============================
        String customerName =
                trim(req.getParameter("name"));

        String mobile =
                trim(req.getParameter("mobile"));

        String address =
                trim(req.getParameter("address"));

        String paymentMethod =
                trim(req.getParameter("paymentMethod"));

        if (customerName.isEmpty()) {
            forwardError(req, resp, "Please enter your full name.");
            return;
        }

        if (customerName.length() > 100) {
            forwardError(req, resp, "Full name is too long.");
            return;
        }

        String mobileDigits =
                mobile.replaceAll("[^0-9]", "");

        if (mobileDigits.length() == 12 &&
                mobileDigits.startsWith("91")) {
            mobileDigits = mobileDigits.substring(2);
        }

        if (!mobileDigits.matches("[0-9]{10}")) {
            forwardError(
                    req, resp,
                    "Please enter a valid 10-digit mobile number."
            );
            return;
        }

        mobile = mobileDigits;

        if (address.isEmpty()) {
            forwardError(req, resp, "Please enter your delivery address.");
            return;
        }

        if (address.length() > 500) {
            forwardError(req, resp, "Delivery address is too long.");
            return;
        }

        if (!isValidPaymentMethod(paymentMethod)) {
            forwardError(
                    req, resp,
                    "Please select a valid payment method."
            );
            return;
        }

        // ==============================
        // CHECK CART AGAINST MENU DATABASE
        // ==============================
        Integer sessionRestaurantId =
                (Integer) session.getAttribute(
                        "restaurantId"
                );

        int restaurantId = 0;
        int itemTotal = 0;
        boolean priceChanged = false;
        boolean itemRemoved = false;

        Map<Integer, Menu> menus =
                new HashMap<>();

        String restaurantName = null;

        try (Connection checkCon =
                     DBConnection.getConnection()) {

            if (checkCon == null) {
                throw new Exception(
                        "Database connection failed."
                );
            }

            for (CartItem item :
                    cart.getItems().values()) {

                if (item.getQuantity() <= 0 ||
                        item.getQuantity() > 99) {

                    forwardError(
                            req, resp,
                            "Invalid item quantity. Please update your cart."
                    );
                    return;
                }

                Menu menu = null;

                try (PreparedStatement ps =
                             checkCon.prepareStatement(
                                     "SELECT MenuID, RestaurantID, ItemName, "
                                     + "Price, ImagePath FROM menu "
                                     + "WHERE MenuID=?"
                             )) {

                    ps.setInt(1, item.getMenuId());

                    try (ResultSet rs = ps.executeQuery()) {

                        if (rs.next()) {
                            menu = new Menu();
                            menu.setMenuId(rs.getInt("MenuID"));
                            menu.setRestaurantId(rs.getInt("RestaurantID"));
                            menu.setItemName(rs.getString("ItemName"));
                            menu.setPrice(rs.getInt("Price"));
                            menu.setImagePath(rs.getString("ImagePath"));
                        }
                    }
                }

                if (menu == null) {

                    cart.removeItem(item.getMenuId());
                    itemRemoved = true;
                    continue;
                }

                if (restaurantId == 0) {
                    restaurantId = menu.getRestaurantId();
                } else if (restaurantId != menu.getRestaurantId()) {

                    forwardError(
                            req, resp,
                            "Your cart has items from more than one restaurant. Please review your cart."
                    );
                    return;
                }

                if (sessionRestaurantId != null &&
                        sessionRestaurantId != restaurantId) {

                    forwardError(
                            req, resp,
                            "Your cart has changed. Please review your cart and try again."
                    );
                    return;
                }

                if (Math.abs(item.getPrice() - menu.getPrice()) > 0.001f) {

                    item.setPrice(menu.getPrice());
                    item.setName(menu.getItemName());
                    item.setImagePath(menu.getImagePath());
                    priceChanged = true;
                }

                menus.put(menu.getMenuId(), menu);

                itemTotal += menu.getPrice() * item.getQuantity();
            }

            if (itemRemoved) {

                if (cart.getItems().isEmpty()) {

                    session.removeAttribute("cart");
                    resp.sendRedirect(
                            req.getContextPath() + "/cart.jsp"
                    );
                    return;
                }

                forwardError(
                        req, resp,
                        "Some items in your cart are no longer available and were removed. Please review your cart."
                );
                return;
            }

            if (priceChanged) {

                session.setAttribute("cart", cart);

                forwardError(
                        req, resp,
                        "Prices for some items changed. Please check the new total and place the order again."
                );
                return;
            }

            try (PreparedStatement ps =
                         checkCon.prepareStatement(
                                 "SELECT Name FROM food_app "
                                 + "WHERE RestaurantID=?"
                         )) {

                ps.setInt(1, restaurantId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        restaurantName = rs.getString("Name");
                    }
                }
            }

            if (restaurantName == null) {

                forwardError(
                        req, resp,
                        "This restaurant is no longer available. Please choose another restaurant."
                );
                return;
            }

        } catch (Exception e) {

            e.printStackTrace();

            forwardError(
                    req, resp,
                    "Could not check your cart. Please try again."
            );
            return;
        }

        // ==============================
        // CALCULATE TOTAL FROM DATABASE PRICES
        // ==============================
        int deliveryFee =
                itemTotal >= 199 ? 0 : 40;

        int platformFee = 5;

        double totalAmount =
                itemTotal +
                deliveryFee +
                platformFee;

        Connection con = null;
        PreparedStatement orderStmt = null;
        PreparedStatement itemStmt = null;
        ResultSet rs = null;

        try {

            // ==============================
            // GET DATABASE CONNECTION
            // ==============================
            con = DBConnection.getConnection();

            if (con == null) {

                throw new Exception(
                        "Database connection failed."
                );
            }

            /*
             * IMPORTANT:
             *
             * One transaction means:
             *
             * orders INSERT
             * +
             * orders_items INSERTS
             *
             * are treated as one operation.
             */
            con.setAutoCommit(false);

            // ==============================
            // INSERT ORDER
            // ==============================
            String orderQuery =
                    "INSERT INTO orders "
                    + "(customerName,mobile,address,"
                    + "paymentMethod,totalAmount,"
                    + "restaurantId,restaurantName,email) "
                    + "VALUES (?,?,?,?,?,?,?,?)";

            orderStmt =
                    con.prepareStatement(
                            orderQuery,
                            Statement.RETURN_GENERATED_KEYS
                    );

            orderStmt.setString(
                    1,
                    customerName
            );

            orderStmt.setString(
                    2,
                    mobile
            );

            orderStmt.setString(
                    3,
                    address
            );

            orderStmt.setString(
                    4,
                    paymentMethod
            );

            orderStmt.setDouble(
                    5,
                    totalAmount
            );

            orderStmt.setInt(
                    6,
                    restaurantId
            );

            orderStmt.setString(
                    7,
                    restaurantName
            );

            orderStmt.setString(
                    8,
                    email
            );

            orderStmt.executeUpdate();

            // ==============================
            // GET GENERATED ORDER ID
            // ==============================
            rs =
                    orderStmt.getGeneratedKeys();

            int orderId = 0;

            if (rs.next()) {

                orderId =
                        rs.getInt(1);
            }

            if (orderId <= 0) {

                throw new Exception(
                        "Unable to create order ID."
                );
            }

            // ==============================
            // INSERT ORDER ITEMS FROM DATABASE VALUES
            // ==============================
            String itemQuery =
                    "INSERT INTO orders_items "
                    + "(orderId,menuId,itemName,"
                    + "price,quantity,total,imagePath) "
                    + "VALUES (?,?,?,?,?,?,?)";

            itemStmt =
                    con.prepareStatement(itemQuery);

            for (CartItem item :
                    cart.getItems().values()) {

                Menu menu = menus.get(item.getMenuId());

                itemStmt.setInt(
                        1,
                        orderId
                );

                itemStmt.setInt(
                        2,
                        menu.getMenuId()
                );

                itemStmt.setString(
                        3,
                        menu.getItemName()
                );

                itemStmt.setDouble(
                        4,
                        menu.getPrice()
                );

                itemStmt.setInt(
                        5,
                        item.getQuantity()
                );

                itemStmt.setDouble(
                        6,
                        menu.getPrice() * item.getQuantity()
                );

                itemStmt.setString(
                        7,
                        menu.getImagePath()
                );

                itemStmt.addBatch();
            }

            // Execute all item inserts together
            itemStmt.executeBatch();

            // ==============================
            // COMMIT
            // ==============================
            con.commit();

            System.out.println(
                    "ORDER SUCCESS - Order ID: "
                    + orderId
            );

            // ==============================
            // CLEAR CART
            // ==============================
            session.removeAttribute("cart");

            session.removeAttribute(
                    "restaurantId"
            );

            session.removeAttribute(
                    "restaurantName"
            );

            // ==============================
            // SUCCESS PAGE
            // ==============================
            session.setAttribute("lastOrderId", orderId);

            resp.sendRedirect(
                    req.getContextPath()
                    + "/orderSuccess.jsp"
            );

        } catch (Exception e) {

            e.printStackTrace();

            // ==============================
            // ROLLBACK
            // ==============================
            if (con != null) {

                try {

                    con.rollback();

                    System.out.println(
                            "ORDER ROLLED BACK"
                    );

                } catch (Exception rollbackError) {

                    rollbackError.printStackTrace();
                }
            }

            forwardError(
                    req, resp,
                    "Order could not be saved. Please try again."
            );

        } finally {

            // ==============================
            // CLOSE RESOURCES
            // ==============================

            try {
                if (rs != null) {
                    rs.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            try {
                if (itemStmt != null) {
                    itemStmt.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            try {
                if (orderStmt != null) {
                    orderStmt.close();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            try {
                if (con != null) {

                    /*
                     * Restore default state before
                     * closing the connection.
                     */
                    con.setAutoCommit(true);

                    con.close();
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean isValidPaymentMethod(String value) {

        for (String allowed : PAYMENT_METHODS) {
            if (allowed.equals(value)) {
                return true;
            }
        }

        return false;
    }

    private static void forwardError(
            HttpServletRequest req,
            HttpServletResponse resp,
            String message)
            throws ServletException, IOException {

        req.setAttribute("error", message);

        req.getRequestDispatcher("/checkout.jsp")
                .forward(req, resp);
    }
}
