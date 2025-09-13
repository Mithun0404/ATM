// ATM Transaction Management System - Complete Backend (No External Dependencies)
// Save this as ATMApplication.java

package com.wipro.atm;

import com.mongodb.client.*;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;
import java.util.Date;

// Bean Package
class ATMTransactionBean {
    private String cardNumber;
    private String pin;
    private double balance;
    private double amount;
    private String transactionType;
    
    // Default constructor
    public ATMTransactionBean() {}
    
    // Parameterized constructor
    public ATMTransactionBean(String cardNumber, String pin, double balance, double amount, String transactionType) {
        this.cardNumber = cardNumber;
        this.pin = pin;
        this.balance = balance;
        this.amount = amount;
        this.transactionType = transactionType;
    }
    
    // Getters and Setters
    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }
    
    public String getPin() { return pin; }
    public void setPin(String pin) { this.pin = pin; }
    
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
    
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    
    public String getTransactionType() { return transactionType; }
    public void setTransactionType(String transactionType) { this.transactionType = transactionType; }
}

// Util Package - Custom Exception
class InvalidPINException extends Exception {
    public InvalidPINException(String message) {
        super(message);
    }
    
    @Override
    public String toString() {
        return "InvalidPINException: " + getMessage();
    }
}

// Simple JSON Parser for basic operations
class SimpleJSON {
    public static Map<String, String> parseJSON(String json) {
        Map<String, String> result = new HashMap<>();
        
        // Remove outer braces and split by commas
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        
        String[] pairs = json.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        
        for (String pair : pairs) {
            String[] keyValue = pair.split(":", 2);
            if (keyValue.length == 2) {
                String key = keyValue[0].trim().replaceAll("\"", "");
                String value = keyValue[1].trim().replaceAll("\"", "");
                result.put(key, value);
            }
        }
        
        return result;
    }
    
    public static String createJSON(Map<String, String> data) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        
        for (Map.Entry<String, String> entry : data.entrySet()) {
            if (!first) json.append(",");
            json.append("\"").append(entry.getKey()).append("\":\"").append(entry.getValue()).append("\"");
            first = false;
        }
        
        json.append("}");
        return json.toString();
    }
}

// DAO Package
class ATMDAO {
    private MongoClient mongoClient;
    private MongoDatabase database;
    private MongoCollection<Document> accountCollection;
    private MongoCollection<Document> transactionCollection;
    
    public ATMDAO() {
        try {
            // Connect to MongoDB (make sure MongoDB is running on localhost:27017)
            mongoClient = MongoClients.create("mongodb://localhost:27017");
            database = mongoClient.getDatabase("atmdb");
            accountCollection = database.getCollection("accounts");
            transactionCollection = database.getCollection("transactions");
            
            // Initialize sample data if collection is empty
            initializeSampleData();
        } catch (Exception e) {
            System.err.println("Error connecting to MongoDB: " + e.getMessage());
        }
    }
    
    private void initializeSampleData() {
        if (accountCollection.countDocuments() == 0) {
            // Add sample accounts
            Document account1 = new Document("cardNumber", "1234567890123456")
                    .append("pin", "1234")
                    .append("balance", 5000.0)
                    .append("holderName", "John Doe");
            
            Document account2 = new Document("cardNumber", "2345678901234567")
                    .append("pin", "5678")
                    .append("balance", 10000.0)
                    .append("holderName", "Jane Smith");
            
            accountCollection.insertOne(account1);
            accountCollection.insertOne(account2);
            System.out.println("Sample data initialized!");
        }
    }
    
    public boolean validatePIN(String cardNumber, String pin) {
        try {
            Document account = accountCollection.find(
                Filters.and(
                    Filters.eq("cardNumber", cardNumber),
                    Filters.eq("pin", pin)
                )
            ).first();
            
            return account != null;
        } catch (Exception e) {
            System.err.println("Error validating PIN: " + e.getMessage());
            return false;
        }
    }
    
    public double getBalance(String cardNumber) {
        try {
            Document account = accountCollection.find(Filters.eq("cardNumber", cardNumber)).first();
            if (account != null) {
                return account.getDouble("balance");
            }
        } catch (Exception e) {
            System.err.println("Error getting balance: " + e.getMessage());
        }
        return 0.0;
    }
    
    public String updateBalance(String cardNumber, double newBalance) {
        try {
            accountCollection.updateOne(
                Filters.eq("cardNumber", cardNumber),
                Updates.set("balance", newBalance)
            );
            return "Balance updated successfully";
        } catch (Exception e) {
            System.err.println("Error updating balance: " + e.getMessage());
            return "Error updating balance";
        }
    }
    
    public void recordTransaction(String cardNumber, String transactionType, double amount, double newBalance) {
        try {
            Document transaction = new Document("cardNumber", cardNumber)
                    .append("transactionType", transactionType)
                    .append("amount", amount)
                    .append("newBalance", newBalance)
                    .append("timestamp", new Date());
            
            transactionCollection.insertOne(transaction);
        } catch (Exception e) {
            System.err.println("Error recording transaction: " + e.getMessage());
        }
    }
    
    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
        }
    }
}

// Service Package
class ATMService {
    private ATMDAO atmDAO;
    
    public ATMService() {
        this.atmDAO = new ATMDAO();
    }
    
    public String performTransaction(ATMTransactionBean bean) throws InvalidPINException {
        // Validate PIN first
        if (!atmDAO.validatePIN(bean.getCardNumber(), bean.getPin())) {
            throw new InvalidPINException("Invalid PIN entered for card: " + bean.getCardNumber());
        }
        
        // Get current balance
        double currentBalance = atmDAO.getBalance(bean.getCardNumber());
        double newBalance = currentBalance;
        String result = "";
        
        switch (bean.getTransactionType().toLowerCase()) {
            case "withdraw":
                if (bean.getAmount() > currentBalance) {
                    return "Insufficient Balance. Current Balance: ₹" + currentBalance;
                }
                newBalance = currentBalance - bean.getAmount();
                atmDAO.updateBalance(bean.getCardNumber(), newBalance);
                atmDAO.recordTransaction(bean.getCardNumber(), "WITHDRAW", bean.getAmount(), newBalance);
                result = "Withdrawal Successful: ₹" + newBalance;
                break;
                
            case "deposit":
                newBalance = currentBalance + bean.getAmount();
                atmDAO.updateBalance(bean.getCardNumber(), newBalance);
                atmDAO.recordTransaction(bean.getCardNumber(), "DEPOSIT", bean.getAmount(), newBalance);
                result = "Deposit Successful: Updated Balance ₹" + newBalance;
                break;
                
            case "balance":
                result = "Current Balance: ₹" + currentBalance;
                break;
                
            default:
                result = "Invalid transaction type";
        }
        
        return result;
    }
    
    public void closeConnection() {
        atmDAO.close();
    }
}

// HTTP Server Handler for API endpoints
class ATMHandler implements HttpHandler {
    private ATMService atmService;
    
    public ATMHandler() {
        this.atmService = new ATMService();
    }
    
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        // Enable CORS
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        if ("POST".equals(exchange.getRequestMethod())) {
            // Read request body
            InputStreamReader isr = new InputStreamReader(exchange.getRequestBody());
            BufferedReader br = new BufferedReader(isr);
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            
            try {
                // Parse JSON request using simple parser
                Map<String, String> jsonRequest = SimpleJSON.parseJSON(sb.toString());
                
                // Create transaction bean
                ATMTransactionBean bean = new ATMTransactionBean();
                bean.setCardNumber(jsonRequest.get("cardNumber"));
                bean.setPin(jsonRequest.get("pin"));
                bean.setTransactionType(jsonRequest.get("transactionType"));
                
                if (jsonRequest.containsKey("amount")) {
                    bean.setAmount(Double.parseDouble(jsonRequest.get("amount")));
                }
                
                // Perform transaction
                String result = atmService.performTransaction(bean);
                
                // Send response
                Map<String, String> response = new HashMap<>();
                response.put("success", "true");
                response.put("message", result);
                
                String responseJson = SimpleJSON.createJSON(response);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, responseJson.length());
                
                OutputStream os = exchange.getResponseBody();
                os.write(responseJson.getBytes());
                os.close();
                
            } catch (InvalidPINException e) {
                // Handle invalid PIN
                Map<String, String> response = new HashMap<>();
                response.put("success", "false");
                response.put("message", e.toString());
                
                String responseJson = SimpleJSON.createJSON(response);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(400, responseJson.length());
                
                OutputStream os = exchange.getResponseBody();
                os.write(responseJson.getBytes());
                os.close();
                
            } catch (Exception e) {
                // Handle other errors
                Map<String, String> response = new HashMap<>();
                response.put("success", "false");
                response.put("message", "Error: " + e.getMessage());
                
                String responseJson = SimpleJSON.createJSON(response);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(500, responseJson.length());
                
                OutputStream os = exchange.getResponseBody();
                os.write(responseJson.getBytes());
                os.close();
            }
        } else {
            // Method not allowed
            exchange.sendResponseHeaders(405, -1);
        }
    }
}

// Static File Handler for serving HTML/CSS
class StaticFileHandler implements HttpHandler {
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        
        if (path.equals("/") || path.equals("/index.html")) {
            serveHTMLFile(exchange);
        } else if (path.equals("/style.css")) {
            serveCSSFile(exchange);
        } else {
            exchange.sendResponseHeaders(404, -1);
        }
    }
    
    private void serveHTMLFile(HttpExchange exchange) throws IOException {
        String htmlContent = getHTMLContent();
        exchange.getResponseHeaders().add("Content-Type", "text/html");
        exchange.sendResponseHeaders(200, htmlContent.length());
        
        OutputStream os = exchange.getResponseBody();
        os.write(htmlContent.getBytes());
        os.close();
    }
    
    private void serveCSSFile(HttpExchange exchange) throws IOException {
        String cssContent = getCSSContent();
        exchange.getResponseHeaders().add("Content-Type", "text/css");
        exchange.sendResponseHeaders(200, cssContent.length());
        
        OutputStream os = exchange.getResponseBody();
        os.write(cssContent.getBytes());
        os.close();
    }
    
    private String getHTMLContent() {
        return """
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>ATM Transaction System</title>
    <link rel="stylesheet" href="style.css">
</head>
<body>
    <div class="atm-container">
        <div class="atm-screen">
            <h1>ATM Transaction System</h1>
            <div id="message" class="message"></div>
            
            <form id="atmForm">
                <div class="input-group">
                    <label for="cardNumber">Card Number:</label>
                    <input type="text" id="cardNumber" name="cardNumber" placeholder="Enter 16-digit card number" maxlength="16" required>
                </div>
                
                <div class="input-group">
                    <label for="pin">PIN:</label>
                    <input type="password" id="pin" name="pin" placeholder="Enter 4-digit PIN" maxlength="4" required>
                </div>
                
                <div class="input-group">
                    <label for="transactionType">Transaction Type:</label>
                    <select id="transactionType" name="transactionType" required>
                        <option value="">Select Transaction</option>
                        <option value="balance">Check Balance</option>
                        <option value="withdraw">Withdraw</option>
                        <option value="deposit">Deposit</option>
                    </select>
                </div>
                
                <div class="input-group" id="amountGroup" style="display: none;">
                    <label for="amount">Amount (₹):</label>
                    <input type="number" id="amount" name="amount" placeholder="Enter amount" min="1" step="0.01">
                </div>
                
                <button type="submit" class="submit-btn">Process Transaction</button>
            </form>
            
            
        </div>
    </div>

    <script>
        const form = document.getElementById('atmForm');
        const messageDiv = document.getElementById('message');
        const transactionTypeSelect = document.getElementById('transactionType');
        const amountGroup = document.getElementById('amountGroup');
        const amountInput = document.getElementById('amount');

        // Show/hide amount field based on transaction type
        transactionTypeSelect.addEventListener('change', function() {
            if (this.value === 'withdraw' || this.value === 'deposit') {
                amountGroup.style.display = 'block';
                amountInput.required = true;
            } else {
                amountGroup.style.display = 'none';
                amountInput.required = false;
            }
        });

        form.addEventListener('submit', async function(e) {
            e.preventDefault();
            
            const formData = new FormData(form);
            const data = {
                cardNumber: formData.get('cardNumber'),
                pin: formData.get('pin'),
                transactionType: formData.get('transactionType')
            };
            
            if (formData.get('amount')) {
                data.amount = parseFloat(formData.get('amount'));
            }
            
            try {
                showMessage('Processing transaction...', 'info');
                
                const response = await fetch('/api/transaction', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                    },
                    body: JSON.stringify(data)
                });
                
                const result = await response.json();
                
                if (result.success === 'true') {
                    showMessage(result.message, 'success');
                } else {
                    showMessage(result.message, 'error');
                }
                
            } catch (error) {
                showMessage('Network error: ' + error.message, 'error');
            }
        });

        function showMessage(text, type) {
            messageDiv.textContent = text;
            messageDiv.className = 'message ' + type;
            
            // Clear message after 5 seconds
            setTimeout(() => {
                messageDiv.textContent = '';
                messageDiv.className = 'message';
            }, 5000);
        }
    </script>
</body>
</html>
        """;
    }
    
private String getCSSContent() {
    return """
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Segoe UI', 'Roboto', sans-serif;
  background: linear-gradient(135deg, #0d0d0d, #1a001a);
  color: #eee;
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
}

.atm-container {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
}

.atm-screen {
  background: #1a1a1a;
  border: 2px solid #6a0dad;
  border-radius: 15px;
  padding: 2rem;
  width: 100%;
  max-width: 400px;
  box-shadow: 0 0 25px rgba(106, 13, 173, 0.6);
}

.atm-screen h1 {
  text-align: center;
  color: #c77dff;
  margin-bottom: 1.5rem;
}

.input-group {
  margin-bottom: 1rem;
}

label {
  display: block;
  margin-bottom: 0.5rem;
  font-weight: bold;
  color: #d9b3ff;
}

input, select {
  width: 100%;
  padding: 0.8rem;
  border-radius: 8px;
  border: 1px solid #6a0dad;
  background: #0d0d0d;
  color: #eee;
  font-size: 1rem;
}

input:focus, select:focus {
  outline: none;
  border-color: #c77dff;
  box-shadow: 0 0 10px #6a0dad;
}

.submit-btn {
  width: 100%;
  padding: 1rem;
  margin-top: 1rem;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, #6a0dad, #c77dff);
  color: white;
  font-weight: bold;
  font-size: 1.1rem;
  cursor: pointer;
  transition: 0.3s;
}

.submit-btn:hover {
  background: linear-gradient(135deg, #c77dff, #6a0dad);
  transform: scale(1.03);
}

.message {
  margin-bottom: 1rem;
  padding: 0.8rem;
  border-radius: 8px;
  text-align: center;
}

.message.info { background: #222; color: #c77dff; }
.message.success { background: #0a0; color: #fff; }
.message.error { background: #a00; color: #fff; }

.sample-data {
  margin-top: 1.5rem;
  padding: 1rem;
  border-top: 1px solid #6a0dad;
  font-size: 0.9rem;
  color: #bbb;
}
    """;
}

}

// Main Application Class
public class ATMApplication {
    private static HttpServer server;
    private static ATMService atmService;
    
    public static void main(String[] args) {
        try {
            // Test the system first
            testATMSystem();
            
            // Start HTTP server
            startServer();
            
        } catch (Exception e) {
            System.err.println("Error starting application: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void testATMSystem() {
        System.out.println("=== Testing ATM Transaction System ===");
        
        ATMService service = new ATMService();
        
        try {
            // Test Case 1: Valid withdrawal
            ATMTransactionBean bean1 = new ATMTransactionBean("1234567890123456", "1234", 0, 2000, "withdraw");
            String result1 = service.performTransaction(bean1);
            System.out.println("Test 1 - Withdraw ₹2000: " + result1);
            
            // Test Case 2: Invalid PIN
            try {
                ATMTransactionBean bean2 = new ATMTransactionBean("1234567890123456", "9999", 0, 1000, "withdraw");
                String result2 = service.performTransaction(bean2);
                System.out.println("Test 2 - Wrong PIN: " + result2);
            } catch (InvalidPINException e) {
                System.out.println("Test 2 - Wrong PIN: " + e.toString());
            }
            
            // Test Case 3: Valid deposit
            ATMTransactionBean bean3 = new ATMTransactionBean("1234567890123456", "1234", 0, 1000, "deposit");
            String result3 = service.performTransaction(bean3);
            System.out.println("Test 3 - Deposit ₹1000: " + result3);
            
            // Test Case 4: Check balance
            ATMTransactionBean bean4 = new ATMTransactionBean("1234567890123456", "1234", 0, 0, "balance");
            String result4 = service.performTransaction(bean4);
            System.out.println("Test 4 - Check Balance: " + result4);
            
        } catch (Exception e) {
            System.err.println("Test error: " + e.getMessage());
        }
        
        System.out.println("=== Test Complete ===\n");
    }
    
    public static void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(8081), 0);
        
        // Add handlers
        server.createContext("/api/transaction", new ATMHandler());
        server.createContext("/", new StaticFileHandler());
        
        // Start server
        server.setExecutor(null);
        server.start();
        
        System.out.println("ATM Server started successfully!");
        System.out.println("Access the application at: http://localhost:8081");
        System.out.println("API endpoint: http://localhost:8081/api/transaction");
        System.out.println("\nPress Ctrl+C to stop the server");
        
        // Add shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down server...");
            server.stop(0);
            if (atmService != null) {
                atmService.closeConnection();
            }
            System.out.println("Server stopped.");
        }));
    }
}