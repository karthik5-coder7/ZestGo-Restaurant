
package com.Food.utility;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
            "jdbc:mysql://gateway01.ap-southeast-1.prod.aws.tidbcloud.com:4000/food_delivery_application"
            + "?sslMode=VERIFY_IDENTITY&serverTimezone=UTC";

    private static final String USERNAME =
            System.getenv().getOrDefault(
                    "DB_USERNAME",
                    "2P7qrzPAVQ8nFyj.root"
            );

    private static final String PASSWORD =
            System.getenv("DB_PASSWORD");

    public static Connection getConnection() {

        try {

            Class.forName("com.mysql.cj.jdbc.Driver");

            if (PASSWORD == null || PASSWORD.isEmpty()) {

                System.out.println(
                        "DB ERROR: DB_PASSWORD environment variable is missing"
                );

                return null;
            }

            System.out.println("===== DB CONNECTION TEST =====");
            System.out.println("DB USERNAME = " + USERNAME);
            System.out.println("DB PASSWORD SET = true");

            Connection con = DriverManager.getConnection(
                    URL,
                    USERNAME,
                    PASSWORD
            );

            System.out.println("=================================");
            System.out.println("TIDB DATABASE CONNECTED SUCCESSFULLY");
            System.out.println("=================================");

            return con;

        } catch (ClassNotFoundException e) {

            System.out.println("MYSQL JDBC DRIVER NOT FOUND");
            e.printStackTrace();

        } catch (SQLException e) {

            System.out.println("===== TIDB DATABASE ERROR =====");
            System.out.println("Error Code: " + e.getErrorCode());
            System.out.println("SQL State: " + e.getSQLState());
            System.out.println("Message: " + e.getMessage());

            e.printStackTrace();
        }

        return null;
    }
}
