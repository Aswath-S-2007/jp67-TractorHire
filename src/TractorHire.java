import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Properties;
import java.util.Scanner;

public class TractorHire{
    private static Connection getConnection(Properties props) throws java.sql.SQLException {
        String url = props.getProperty("db.url");
        String username = props.getProperty("db.username");
        String password = props.getProperty("db.password");

        if(url == null || username == null || password == null){
            throw new java.sql.SQLException("Please configure db.url, db.username and db.password in db.connections.");
        }

        return DriverManager.getConnection(url, username, password);
    }
    public static void main(String args[]){
        Scanner sc = new Scanner(System.in);
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream("src/db.connections")) {
            props.load(fis);
        } catch (IOException e) {
            System.out.println("Configuration file db.connections not found.");
            return;
        }
        try{
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = getConnection(props);
            int choice = 0;
            do{
                System.out.println("==================== Hiring Log ====================");
                System.out.println( "1. Add Hire\r\n" +
                                    "2. View All Hires\r\n" +
                                    "3. View Hire by ID\r\n" +
                                    "4. Search Hires by Farmer Name\r\n" +
                                    "5. Filter Hires\r\n" +
                                    "6. Sort Hires\r\n" +
                                    "7. Update Hire Details\r\n" +
                                    "8. Complete Hire\r\n" +
                                    "9. Record Payment\r\n" +
                                    "10. Unpaid Hires\r\n" +
                                    "11. Hiring Summary\r\n" +
                                    "12. Delete Hire\r\n" +
                                    "13. Exit\r\n" +
                                    "===================================================\r\n" +
                                    "Enter your choice: ");
                try{
                    String input = sc.nextLine().trim();
                    while(input.isEmpty()){
                        input = sc.nextLine().trim();
                    }
                    choice = Integer.parseInt(input);

                    switch(choice){
                        case 1: {   // Add Hire
                            System.out.println("Enter Farmer Name: ");
                            String name = sc.nextLine().trim();
                            if(!name.matches("[A-Za-z ]{3,60}")){
                                System.out.println("Farmer name must be 3-60 letters.");
                                break;
                            }
                            System.out.println("Enter Phone: ");
                            String phone = sc.nextLine().trim();

                            if(!phone.matches("[6-9][0-9]{9}")){
                                System.out.println("Enter a valid 10-digit mobile number.");
                                break;
                            }
                            System.out.println("Enter Implement (Rotavator/Cultivator/Trailer): ");
                            String implement = sc.nextLine().trim();
                            if(implement.equalsIgnoreCase("Rotavator")) implement = "Rotavator";
                            else if(implement.equalsIgnoreCase("Cultivator")) implement = "Cultivator";
                            else if(implement.equalsIgnoreCase("Trailer")) implement = "Trailer";
                            else{
                                System.out.println("Please enter a valid implement.");
                                break;
                            }
                            System.out.println("Enter Start Date and Time (YYYY-MM-DD HH:MM): ");
                            DateTimeFormatter format = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                                    .withResolverStyle(ResolverStyle.STRICT);
                            LocalDateTime start = LocalDateTime.parse(sc.nextLine().trim(), format);
                            int minutes = start.getHour() * 60 + start.getMinute();
                            if(minutes < 6 * 60 || minutes > 18 * 60 || !start.isAfter(LocalDateTime.now())){
                                System.out.println("Start must be in the future, between 06:00 and 18:00.");
                                break;
                            }
                            System.out.println("Enter Estimated Hours (1-10): ");
                            int hours = Integer.parseInt(sc.nextLine().trim());
                            if(hours < 1 || hours > 10){
                                System.out.println("Estimated hours must be between 1 and 10.");
                                break;
                            }

                            // Check whether the tractor is already booked
                            boolean overlap = false;
                            String check = "SELECT start_at, est_hours FROM hires WHERE status = 'BOOKED' AND start_at >= ? AND start_at < ?";
                            try(PreparedStatement pst = con.prepareStatement(check)){
                                pst.setTimestamp(1, Timestamp.valueOf(start.toLocalDate().atStartOfDay()));
                                pst.setTimestamp(2, Timestamp.valueOf(start.toLocalDate().plusDays(1).atStartOfDay()));
                                ResultSet rs = pst.executeQuery();
                                while(rs.next()){
                                    LocalDateTime oldStart = rs.getTimestamp("start_at").toLocalDateTime();
                                    LocalDateTime oldEnd = oldStart.plusHours(rs.getInt("est_hours"));
                                    if(start.isBefore(oldEnd) && oldStart.isBefore(start.plusHours(hours))){
                                        System.out.println("Tractor is booked from " + oldStart.toLocalTime()
                                                + " to " + oldEnd.toLocalTime() + " on " + oldStart.toLocalDate() + ".");
                                        overlap = true;
                                        break;
                                    }
                                }
                            }
                            if(overlap) break;

                            //Query
                            String insert = "INSERT INTO hires (farmer_name, phone, implement, start_at, est_hours) VALUES (?, ?, ?, ?, ?)";
                            //Prepare to insert
                            try(PreparedStatement pst = con.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)){
                                //Set values to placeholder
                                pst.setString(1, name);
                                pst.setString(2, phone);
                                pst.setString(3, implement);
                                pst.setTimestamp(4, Timestamp.valueOf(start));
                                pst.setInt(5, hours);
                                //Update the DB
                                pst.executeUpdate();
                                ResultSet keys = pst.getGeneratedKeys();
                                keys.next();
                                System.out.println("Hire added successfully. Hire ID: " + keys.getInt(1));
                            }
                            break;
                        }

                        case 2: {   // View All Hires, 5 per page
                            int page = 1;
                            while(true){
                                int total;
                                try(PreparedStatement pst = con.prepareStatement("SELECT COUNT(*) AS total FROM hires")){
                                    ResultSet rs = pst.executeQuery();
                                    rs.next();
                                    total = rs.getInt("total");
                                }
                                if(total == 0){
                                    System.out.println("No hires found. Please add hires first.");
                                    break;
                                }
                                int pages = (total + 4) / 5;

                                try(PreparedStatement pst = con.prepareStatement("SELECT * FROM hires ORDER BY hire_id LIMIT 5 OFFSET ?")){
                                    pst.setInt(1, (page - 1) * 5);
                                    ResultSet rs = pst.executeQuery();
                                    System.out.println("ID \t Farmer \t Implement \t Start \t Est \t Status");
                                    while(rs.next()){
                                        System.out.println(
                                            rs.getInt("hire_id") + "\t" +
                                            rs.getString("farmer_name") + "\t" +
                                            rs.getString("implement") + "\t" +
                                            rs.getString("start_at") + "\t" +
                                            rs.getInt("est_hours") + "\t" +
                                            rs.getString("status")
                                        );
                                    }
                                }
                                System.out.println("Page " + page + " of " + pages + " (" + total + " hires)");
                                System.out.println("Enter N (next), P (previous) or Q (quit): ");
                                String command = sc.nextLine().trim();
                                if(command.equalsIgnoreCase("Q")) break;
                                else if(command.equalsIgnoreCase("N") && page < pages) page++;
                                else if(command.equalsIgnoreCase("P") && page > 1) page--;
                                else System.out.println("That page is not available.");
                            }
                            break;
                        }

                        case 3: {   // View Hire by ID
                            System.out.println("Enter Hire ID: ");
                            int id = Integer.parseInt(sc.nextLine().trim());
                            try(PreparedStatement pst = con.prepareStatement("SELECT * FROM hires WHERE hire_id = ?")){
                                pst.setInt(1, id);
                                ResultSet rs = pst.executeQuery();
                                if(rs.next()){
                                    System.out.println("Hire ID     : " + rs.getInt("hire_id"));
                                    System.out.println("Farmer      : " + rs.getString("farmer_name"));
                                    System.out.println("Phone       : " + rs.getString("phone"));
                                    System.out.println("Implement   : " + rs.getString("implement"));
                                    System.out.println("Start       : " + rs.getString("start_at"));
                                    System.out.println("Est. Hours  : " + rs.getInt("est_hours"));
                                    System.out.println("Meter Start : " + rs.getString("meter_start"));
                                    System.out.println("Meter End   : " + rs.getString("meter_end"));
                                    System.out.println("Bill        : " + rs.getString("bill"));
                                    System.out.println("Status      : " + rs.getString("status"));
                                } else {
                                    System.out.println("No hire found with ID " + id + ".");
                                }
                            }
                            break;
                        }

                        case 4: {   // Search by Farmer Name
                            System.out.println("Enter farmer name to search: ");
                            String text = sc.nextLine().trim();
                            if(text.length() < 2 || text.length() > 50){
                                System.out.println("Search text must be 2-50 characters.");
                                break;
                            }
                            try(PreparedStatement pst = con.prepareStatement("SELECT * FROM hires WHERE farmer_name LIKE ? ORDER BY farmer_name")){
                                pst.setString(1, "%" + text + "%");
                                ResultSet rs = pst.executeQuery();
                                int count = 0;
                                while(rs.next()){
                                    System.out.println(
                                        rs.getInt("hire_id") + "\t" +
                                        rs.getString("farmer_name") + "\t" +
                                        rs.getString("implement") + "\t" +
                                        rs.getString("start_at") + "\t" +
                                        rs.getString("status")
                                    );
                                    count++;
                                }
                                if(count == 0) System.out.println("No hires match '" + text + "'.");
                                else System.out.println(count + " hire(s) found.");
                            }
                            break;
                        }

                        case 5: {   // Filter Hires
                            System.out.println("1. By Status\n2. By Implement\n3. On a Date\n4. Back to Main Menu");
                            System.out.println("Enter your choice: ");
                            int option = Integer.parseInt(sc.nextLine().trim());
                            String query;
                            String value1;
                            String value2 = null;

                            if(option == 1){
                                System.out.println("Enter status (BOOKED/COMPLETED/PAID): ");
                                value1 = sc.nextLine().trim().toUpperCase();
                                query = "SELECT * FROM hires WHERE status = ?";
                            } else if(option == 2){
                                System.out.println("Enter implement (Rotavator/Cultivator/Trailer): ");
                                value1 = sc.nextLine().trim();
                                query = "SELECT * FROM hires WHERE implement = ?";
                            } else if(option == 3){
                                System.out.println("Enter date (YYYY-MM-DD): ");
                                LocalDate date = LocalDate.parse(sc.nextLine().trim());
                                value1 = date + " 00:00:00";
                                value2 = date + " 23:59:59";
                                query = "SELECT * FROM hires WHERE start_at >= ? AND start_at <= ?";
                            } else {
                                if(option != 4) System.out.println("Invalid choice. Please enter 1 to 4.");
                                break;
                            }

                            try(PreparedStatement pst = con.prepareStatement(query)){
                                pst.setString(1, value1);
                                if(value2 != null) pst.setString(2, value2);
                                ResultSet rs = pst.executeQuery();
                                int count = 0;
                                while(rs.next()){
                                    System.out.println(
                                        rs.getInt("hire_id") + "\t" +
                                        rs.getString("farmer_name") + "\t" +
                                        rs.getString("implement") + "\t" +
                                        rs.getString("start_at") + "\t" +
                                        rs.getString("status")
                                    );
                                    count++;
                                }
                                if(count == 0) System.out.println("No hires match the given condition");
                                else System.out.println(count + " hire(s) found.");
                            }
                            break;
                        }

                        case 6: {   // Sort Hires
                            System.out.println("1. Start Time\n2. Bill\n3. Farmer Name\n4. Back to Main Menu");
                            System.out.println("Enter your choice: ");
                            int option = Integer.parseInt(sc.nextLine().trim());
                            String column;
                            if(option == 1) column = "start_at";
                            else if(option == 2) column = "bill";
                            else if(option == 3) column = "farmer_name";
                            else {
                                if(option != 4) System.out.println("Invalid sort option.");
                                break;
                            }
                            System.out.println("Enter order (A = Ascending, D = Descending): ");
                            String order = sc.nextLine().trim();
                            if(order.equalsIgnoreCase("A")) order = "ASC";
                            else if(order.equalsIgnoreCase("D")) order = "DESC";
                            else {
                                System.out.println("Please enter A or D.");
                                break;
                            }
                            // column and order are fixed words chosen by us, not typed by the user
                            String query = "SELECT * FROM hires ORDER BY " + column + " " + order + ", hire_id";
                            try(PreparedStatement pst = con.prepareStatement(query)){
                                ResultSet rs = pst.executeQuery();
                                while(rs.next()){
                                    System.out.println(
                                        rs.getInt("hire_id") + "\t" +
                                        rs.getString("farmer_name") + "\t" +
                                        rs.getString("start_at") + "\t" +
                                        rs.getString("bill") + "\t" +
                                        rs.getString("status")
                                    );
                                }
                            }
                            break;
                        }

                        case 7: {   // Update phone number
                            System.out.println("Enter Hire ID: ");
                            int id = Integer.parseInt(sc.nextLine().trim());
                            String oldPhone;
                            try(PreparedStatement pst = con.prepareStatement("SELECT * FROM hires WHERE hire_id = ?")){
                                pst.setInt(1, id);
                                ResultSet rs = pst.executeQuery();
                                if(!rs.next()){
                                    System.out.println("No hire found with ID " + id + ".");
                                    break;
                                }
                                if(!rs.getString("status").equals("BOOKED")){
                                    System.out.println("Only BOOKED hires can be updated.");
                                    break;
                                }
                                oldPhone = rs.getString("phone");
                                System.out.println(rs.getString("farmer_name") + ", current phone: " + oldPhone);
                            }
                            System.out.println("1. Phone\n2. Back to Main Menu");
                            if(!sc.nextLine().trim().equals("1")) break;

                            System.out.println("Enter new Phone: ");
                            String phone = sc.nextLine().trim();
                            if(!phone.matches("[6-9][0-9]{9}")){
                                System.out.println("Enter a valid 10-digit mobile number.");
                                break;
                            }
                            try(PreparedStatement pst = con.prepareStatement("UPDATE hires SET phone = ? WHERE hire_id = ?")){
                                pst.setString(1, phone);
                                pst.setInt(2, id);
                                pst.executeUpdate();
                                System.out.println("Hire ID " + id + " updated successfully. Phone: " + oldPhone + " -> " + phone);
                            }
                            break;
                        }

                        case 8: {   // Complete Hire
                            System.out.println("Enter Hire ID: ");
                            int id = Integer.parseInt(sc.nextLine().trim());
                            double rate;
                            try(PreparedStatement pst = con.prepareStatement("SELECT implement, status FROM hires WHERE hire_id = ?")){
                                pst.setInt(1, id);
                                ResultSet rs = pst.executeQuery();
                                if(!rs.next()){
                                    System.out.println("No hire found with ID " + id + ".");
                                    break;
                                }
                                if(!rs.getString("status").equals("BOOKED")){
                                    System.out.println("Hire " + id + " is already " + rs.getString("status") + ".");
                                    break;
                                }
                                String implement = rs.getString("implement");
                                if(implement.equals("Rotavator")) rate = 1100;
                                else if(implement.equals("Cultivator")) rate = 900;
                                else rate = 700;
                            }
                            System.out.println("Enter Meter Start: ");
                            double meterStart = Double.parseDouble(sc.nextLine().trim());
                            System.out.println("Enter Meter End: ");
                            double meterEnd = Double.parseDouble(sc.nextLine().trim());
                            if(!(meterStart >= 0 && meterEnd <= 99999.9)){
                                System.out.println("Meter readings must be between 0.0 and 99999.9.");
                                break;
                            }
                            if(!(meterEnd > meterStart)){
                                System.out.println("Meter end must be greater than meter start.");
                                break;
                            }
                            // Work in tenths of an hour to avoid decimal errors (5 tenths = half an hour)
                            long tenths = Math.round(meterEnd * 10) - Math.round(meterStart * 10);
                            double hours = ((tenths + 4) / 5) / 2.0;   // round up to next 0.5
                            if(hours < 1) hours = 1;                   // minimum charge
                            double bill = hours * rate;

                            String query = "UPDATE hires SET meter_start = ?, meter_end = ?, bill = ?, status = 'COMPLETED' WHERE hire_id = ? AND status = 'BOOKED'";
                            try(PreparedStatement pst = con.prepareStatement(query)){
                                pst.setDouble(1, meterStart);
                                pst.setDouble(2, meterEnd);
                                pst.setBigDecimal(3, BigDecimal.valueOf(bill));
                                pst.setInt(4, id);
                                pst.executeUpdate();
                                System.out.printf("Hire %d completed: %.1f h x %.2f = Rs. %,.2f.%n", id, hours, rate, bill);
                            }
                            break;
                        }

                        case 9: {   // Record Payment
                            System.out.println("Enter Hire ID: ");
                            int id = Integer.parseInt(sc.nextLine().trim());
                            BigDecimal bill;
                            String name;
                            try(PreparedStatement pst = con.prepareStatement("SELECT farmer_name, bill, status FROM hires WHERE hire_id = ?")){
                                pst.setInt(1, id);
                                ResultSet rs = pst.executeQuery();
                                if(!rs.next()){
                                    System.out.println("No hire found with ID " + id + ".");
                                    break;
                                }
                                if(rs.getString("status").equals("PAID")){
                                    System.out.println("Hire " + id + " is already PAID.");
                                    break;
                                }
                                if(rs.getString("status").equals("BOOKED")){
                                    System.out.println("Hire " + id + " is not completed yet.");
                                    break;
                                }
                                name = rs.getString("farmer_name");
                                bill = rs.getBigDecimal("bill");
                            }
                            System.out.println("Enter Amount: ");
                            BigDecimal amount = new BigDecimal(sc.nextLine().trim());
                            if(amount.compareTo(bill) != 0){
                                System.out.printf("Amount must be Rs. %,.2f.%n", bill);
                                break;
                            }
                            try(PreparedStatement pst = con.prepareStatement("UPDATE hires SET status = 'PAID' WHERE hire_id = ? AND status = 'COMPLETED'")){
                                pst.setInt(1, id);
                                pst.executeUpdate();
                                System.out.printf("Rs. %,.2f received from %s. Hire %d PAID.%n", amount, name, id);
                            }
                            break;
                        }

                        case 10: {   // Unpaid Hires
                            int count = 0;
                            try(PreparedStatement pst = con.prepareStatement("SELECT * FROM hires WHERE status = 'COMPLETED' ORDER BY start_at")){
                                ResultSet rs = pst.executeQuery();
                                while(rs.next()){
                                    System.out.println(
                                        rs.getInt("hire_id") + "\t" +
                                        rs.getString("farmer_name") + "\t" +
                                        rs.getString("implement") + "\t" +
                                        rs.getString("start_at") + "\t" +
                                        rs.getString("bill")
                                    );
                                    count++;
                                }
                            }
                            if(count == 0){
                                System.out.println("No unpaid hires.");
                                break;
                            }
                            try(PreparedStatement pst = con.prepareStatement("SELECT SUM(bill) AS due FROM hires WHERE status = 'COMPLETED'")){
                                ResultSet rs = pst.executeQuery();
                                rs.next();
                                System.out.printf("%d hire(s) unpaid. Total due: Rs. %,.2f%n", count, rs.getDouble("due"));
                            }
                            break;
                        }

                        case 11: {   // Hiring Summary
                            int total;
                            double billed;
                            try(PreparedStatement pst = con.prepareStatement("SELECT COUNT(*) AS total, SUM(bill) AS billed FROM hires")){
                                ResultSet rs = pst.executeQuery();
                                rs.next();
                                total = rs.getInt("total");
                                billed = rs.getDouble("billed");
                            }
                            if(total == 0){
                                System.out.println("No hires found. Nothing to summarise.");
                                break;
                            }
                            System.out.println("--- HIRING SUMMARY ---");
                            System.out.println("Total hires : " + total);
                            try(PreparedStatement pst = con.prepareStatement("SELECT COUNT(*) AS booked FROM hires WHERE status = 'BOOKED'")){
                                ResultSet rs = pst.executeQuery();
                                rs.next();
                                System.out.println("Booked : " + rs.getInt("booked"));
                            }
                            System.out.printf("Amount billed : %.2f%n", billed);
                            try(PreparedStatement pst = con.prepareStatement("SELECT SUM(bill) AS due FROM hires WHERE status = 'COMPLETED'")){
                                ResultSet rs = pst.executeQuery();
                                rs.next();
                                System.out.printf("Amount due (completed, unpaid) : %.2f%n", rs.getDouble("due"));
                            }
                            String[] implementList = {"Rotavator", "Cultivator", "Trailer"};
                            for(String item : implementList){
                                try(PreparedStatement pst = con.prepareStatement("SELECT COUNT(*) AS item_count FROM hires WHERE implement = ?")){
                                    pst.setString(1, item);
                                    ResultSet rs = pst.executeQuery();
                                    rs.next();
                                    System.out.println(item + " hires : " + rs.getInt("item_count"));
                                }
                            }
                            break;
                        }

                        case 12: {   // Delete Hire
                            System.out.println("Enter Hire ID: ");
                            int id = Integer.parseInt(sc.nextLine().trim());
                            try(PreparedStatement pst = con.prepareStatement("SELECT * FROM hires WHERE hire_id = ?")){
                                pst.setInt(1, id);
                                ResultSet rs = pst.executeQuery();
                                if(!rs.next()){
                                    System.out.println("No hire found with ID " + id + ".");
                                    break;
                                }
                                if(!rs.getString("status").equals("BOOKED")){
                                    System.out.println("Completed or paid hires cannot be deleted.");
                                    break;
                                }
                                System.out.println(rs.getString("farmer_name") + ", " + rs.getString("implement") + ", " + rs.getString("start_at"));
                            }
                            System.out.println("Are you sure? (Y/N): ");
                            if(!sc.nextLine().trim().equalsIgnoreCase("Y")){
                                System.out.println("Delete cancelled");
                                break;
                            }
                            try(PreparedStatement pst = con.prepareStatement("DELETE FROM hires WHERE hire_id = ?")){
                                pst.setInt(1, id);
                                pst.executeUpdate();
                                System.out.println("Hire ID " + id + " deleted successfully.");
                            }
                            break;
                        }

                        case 13: {   // Exit
                            System.out.println("Do you want to exit? (Y/N): ");
                            if(sc.nextLine().trim().equalsIgnoreCase("Y")){
                                System.out.println("Thank you for using TractorHire. Goodbye!");
                            } else {
                                choice = 0;
                            }
                            break;
                        }

                        default:
                            System.out.println("Invalid choice. Please enter a number between 1 and 13.");
                    }
                }
                catch(NumberFormatException e){
                    System.out.println("Please enter a valid number.");
                }
                catch(java.time.format.DateTimeParseException e){
                    System.out.println("Wrong date format. Please follow the format shown.");
                }
                catch(java.sql.SQLException e){
                    System.out.println("Database error: " + e.getMessage());
                }

                if(choice != 13 && sc.hasNextLine()){
                    System.out.println("Press Enter to continue...");
                    sc.nextLine();
                }
            }while(choice != 13 && sc.hasNextLine());
            con.close();
        }
        catch(Exception e){
            System.out.println(e);
        }
        sc.close();
    }
}