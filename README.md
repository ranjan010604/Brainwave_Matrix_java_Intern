# Java ATM System

A fully functional, console-based ATM system implemented in Java with file-based persistence, modular design, concurrency-safe banking operations, logging, and admin utilities. Includes a modern web interface.

## Features

### Core Banking Features
- **Account Management**: Create new accounts, login, and manage user credentials
- **Transaction Processing**: Deposit, withdraw, and transfer funds between accounts
- **Balance Inquiry**: Check current account balance
- **Admin Utilities**: View all accounts and transaction logs (admin access only)

### Technical Features
- **File-based Persistence**: All account data is stored in JSON format
- **Concurrency Safety**: Thread-safe operations using `ReentrantLock`
- **Comprehensive Logging**: Transaction and error logging with Log4j2
- **Modular Design**: Separated into banking, persistence, console UI, and web components
- **RESTful API**: Web interface with SparkJava backend
- **Modern Web UI**: Cyberpunk-styled responsive web interface

## Project Structure

```
java-atm-project/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── banking/          # Core banking components
│   │   │   │   ├── Account.java
│   │   │   │   └── Transaction.java
│   │   │   ├── persistence/      # Data storage handling
│   │   │   │   ├── DataStorage.java
│   │   │   │   └── FileDataStorage.java
│   │   │   ├── consoleui/        # Console interface
│   │   │   │   └── ATM.java
│   │   │   ├── web/              # Web server components
│   │   │   │   ├── WebServer.java
│   │   │   │   ├── ATMService.java
│   │   │   │   └── dto/
│   │   │   │       ├── TransactionRequest.java
│   │   │   │       └── AccountResponse.java
│   │   │   └── util/             # Utility classes
│   │   │       ├── LocalDateTimeAdapter.java
│   │   │       └── SecurityUtil.java
│   │   └── resources/
│   │       ├── log4j2.xml        # Logging configuration
│   │       └── web/              # Frontend files
│   │           ├── index.html
│   │           ├── styles.css
│   │           └── script.js
│   └── test/
│       └── java/                 # Unit tests
├── data/                         # Account data storage
├── logs/                         # Transaction logs
└── pom.xml                      # Maven configuration
```

## Installation & Setup

### Prerequisites
- Java JDK 11 or higher
- Apache Maven
- Web browser (for web interface)

### Building the Project
```bash
# Clone or download the project
cd java-atm-project

# Compile the project
mvn compile

# Run the console application
mvn exec:java -Dexec.mainClass="consoleui.ATM"

# Run the web server
mvn exec:java -Dexec.mainClass="web.WebServer"
```

## Usage

### Console Interface
1. Run the console application
2. Choose from the main menu:
   - **Login**: Access your account with account number and PIN
   - **Create Account**: Register a new bank account
   - **Admin Utilities**: Administrative functions (admin/admin)
   - **Exit**: Close the application

3. Once logged in, you can:
   - Check your balance
   - Deposit funds
   - Withdraw funds
   - Transfer funds to other accounts
   - View transaction history

### Web Interface
1. Start the web server:
   ```bash
   mvn exec:java -Dexec.mainClass="web.WebServer"
   ```
2. Open your browser and navigate to:
   ```
   http://localhost:4567
   ```
   (Note: The server will automatically find an available port if 4567 is busy)

3. Use the web interface to perform all banking operations with a modern UI.

### Default Accounts
The system includes these demo accounts for testing:

| Account Number | PIN    | Balance  |
|----------------|--------|----------|
| 123456         | 1234   | $2500.00 |
| 654321         | 4321   | $1500.00 |
| 111111         | 1111   | $5000.00 |
| 999999         | 9999   | $10000.00 |
| admin          | admin  | $0.00    |

## API Endpoints

The web server provides these REST API endpoints:

- `POST /api/login` - Authenticate user
- `POST /api/accounts` - Create new account
- `GET /api/accounts/:accountNumber/balance` - Get account balance
- `POST /api/accounts/:accountNumber/deposit` - Deposit funds
- `POST /api/accounts/:accountNumber/withdraw` - Withdraw funds
- `POST /api/accounts/:accountNumber/transfer` - Transfer funds
- `GET /api/admin/accounts` - Get all accounts (admin only)
- `DELETE /api/admin/accounts/:accountNumber` - Delete account (admin only)
- `GET /api/health` - Server health check

## Technical Details

### Concurrency Handling
The system uses `ReentrantLock` to ensure thread-safe operations, particularly important for:
- Balance updates during transactions
- Transfer operations between accounts
- Concurrent access to account data

### Data Persistence
- Accounts are stored in `data/accounts.json`
- Uses GSON for JSON serialization/deserialization
- Includes custom adapters for LocalDateTime serialization

### Logging
- Comprehensive logging with Log4j2
- Logs stored in `logs/atm.log`
- Includes transaction records, errors, and system events

### Security Features
- PIN validation
- Session management for web interface
- Input validation and sanitization
- Admin authentication

## Development

### Adding New Features
1. Add new API endpoints in `WebServer.java`
2. Implement business logic in `ATMService.java`
3. Update frontend JavaScript for new UI functionality
4. Add tests in the test directory

### Testing
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=AccountTest
```

### Code Style
The project follows Java coding conventions with:
- Proper package organization
- Descriptive method and variable names
- Comprehensive comments
- Consistent formatting

## Troubleshooting

### Common Issues

**Port already in use error:**
```
java.io.IOException: Failed to bind to /0.0.0.0:4567
```
Solution: The server will automatically try other ports (8080, 8081, etc.)

**Data file issues:**
- Ensure the `data/` directory exists and is writable
- Check file permissions for `data/accounts.json`

**Web interface not loading:**
- Verify the web server is running
- Check browser console for JavaScript errors

### Logs
Check `logs/atm.log` for detailed error information and transaction history.

## License

This project is for educational purposes. Feel free to use and modify as needed.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for new functionality
5. Submit a pull request

## Future Enhancements

Potential improvements for this project:
- Database integration (MySQL, PostgreSQL)
- Enhanced security (password hashing, SSL)
- Mobile app interface
- Email notifications
- Transaction limits and fraud detection
- Multi-currency support
- Interest calculation
- Check deposit functionality

---

**Developed by Ranjan Kumar** 