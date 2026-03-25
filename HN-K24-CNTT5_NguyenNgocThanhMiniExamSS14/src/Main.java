import Util.DBConnection;

import java.sql.*;

public class Main {
    public static void main(String[] args) {
        String fromId = "ACC01";
        String toId = "ACC02";
        double amount = 1000;
        try (Connection conn = DBConnection.openConnection()) {
            conn.setAutoCommit(false);

            try {
                String checkSql = "SELECT Balance FROM Accounts WHERE AccountId = ?";
                double fromBalance = 0;
                try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                    ps.setString(1, fromId);
                    ResultSet rs = ps.executeQuery();

                    if (rs.next()) {
                        fromBalance = rs.getDouble("Balance");
                    } else {
                        throw new SQLException("Tài khoản gửi không tồn tại!");
                    }
                }

                if (fromBalance < amount) {
                    throw new SQLException("Không đủ số dư!");
                }

                String callSql = "{CALL sp_UpdateBalance(?, ?)}";

                try (CallableStatement cs = conn.prepareCall(callSql)) {
                    cs.setString(1, fromId);
                    cs.setDouble(2, -amount);
                    cs.execute();

                    cs.setString(1, toId);
                    cs.setDouble(2, amount);
                    cs.execute();
                }
                conn.commit();

                String resultSql = "SELECT * FROM Accounts WHERE AccountId IN (?, ?)";

                try (PreparedStatement ps = conn.prepareStatement(resultSql)) {
                    ps.setString(1, fromId);
                    ps.setString(2, toId);
                    ResultSet rs = ps.executeQuery();
                    System.out.println("Kết quả sau khi chuyển");
                    while (rs.next()) {
                        System.out.println(
                                rs.getString("AccountId") + " " +
                                        rs.getString("FullName") + " " +
                                        rs.getDouble("Balance")
                        );
                    }
                }

            } catch (Exception e) {
                conn.rollback();
                e.printStackTrace();
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }
}