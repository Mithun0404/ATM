<%@ page contentType="text/html; charset=UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Transaction Result - SecureBank ATM</title>
  <link rel="stylesheet" href="<%=request.getContextPath()%>/styles.css">
  <link href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.0.0/css/all.min.css" rel="stylesheet">
</head>
<body>
  <div class="container">
    <!-- Header Section -->
    <header class="header">
      <div class="bank-logo">
        <i class="fas fa-university"></i>
        <span>SecureBank ATM</span>
      </div>
      <div class="security-indicator">
        <i class="fas fa-shield-alt"></i>
        <span>Secure Connection</span>
      </div>
    </header>

    <!-- Main Result Interface -->
    <div class="atm-interface">
      <div class="atm-screen">
        <div class="screen-header">
          <h1><i class="fas fa-check-circle"></i> Transaction Result</h1>
          <div class="status-indicator">
            <div class="status-dot"></div>
            <span>Completed</span>
          </div>
        </div>

        <div class="transaction-form-container">
          <div class="result-container">
            <div class="result-icon">
              <i class="fas fa-receipt"></i>
            </div>
            <div class="result-message">
              <h2>Transaction Details</h2>
              <div class="result-text">
                <%= request.getAttribute("message") %>
              </div>
            </div>
            <div class="result-actions">
              <a href="<%=request.getContextPath()%>/index.html" class="back-button">
                <i class="fas fa-arrow-left"></i>
                <span>New Transaction</span>
              </a>
            </div>
          </div>
        </div>

        <!-- Footer Info -->
        <div class="sample-data">
          <div class="sample-header">
            <i class="fas fa-info-circle"></i>
            <span>Transaction Complete</span>
          </div>
          <div class="transaction-info">
            <p>Thank you for using SecureBank ATM. Your transaction has been processed securely.</p>
            <p><strong>Note:</strong> Please keep your receipt for your records.</p>
          </div>
        </div>
      </div>
    </div>

    <!-- Footer -->
    <footer class="footer">
      <div class="footer-content">
        <div class="footer-item">
          <i class="fas fa-phone"></i>
          <span>24/7 Support: 1800-123-4567</span>
        </div>
        <div class="footer-item">
          <i class="fas fa-globe"></i>
          <span>www.securebank.com</span>
        </div>
        <div class="footer-item">
          <i class="fas fa-shield-alt"></i>
          <span>Your transactions are secure</span>
        </div>
      </div>
    </footer>
  </div>

  <style>
    .result-container {
      text-align: center;
      padding: 2rem 0;
    }

    .result-icon {
      font-size: 4rem;
      color: #4CAF50;
      margin-bottom: 1.5rem;
      animation: bounce 1s ease-in-out;
    }

    @keyframes bounce {
      0%, 20%, 50%, 80%, 100% {
        transform: translateY(0);
      }
      40% {
        transform: translateY(-20px);
      }
      60% {
        transform: translateY(-10px);
      }
    }

    .result-message h2 {
      color: #2E7D32;
      margin-bottom: 1rem;
      font-size: 1.5rem;
    }

    .result-text {
      background: #f1f8e9;
      border: 1px solid #C8E6C9;
      border-radius: 10px;
      padding: 1.5rem;
      margin-bottom: 2rem;
      font-size: 1.1rem;
      color: #2E7D32;
      line-height: 1.6;
    }

    .result-actions {
      margin-top: 2rem;
    }

    .back-button {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      background: linear-gradient(135deg, #4CAF50, #66BB6A);
      color: white;
      text-decoration: none;
      padding: 1rem 2rem;
      border-radius: 10px;
      font-weight: 600;
      transition: all 0.3s ease;
    }

    .back-button:hover {
      transform: translateY(-2px);
      box-shadow: 0 8px 25px rgba(76, 175, 80, 0.3);
      text-decoration: none;
      color: white;
    }

    .transaction-info {
      text-align: center;
      color: #6c757d;
      font-size: 0.9rem;
    }

    .transaction-info p {
      margin-bottom: 0.5rem;
    }
  </style>
</body>
</html>
