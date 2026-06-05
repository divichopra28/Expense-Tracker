# 💰 Expense Tracker

A desktop-based Expense Tracker built using Java Swing and SQLite. This project was developed to make personal expense management easier by allowing users to record expenses, set budgets, and view spending summaries in a simple and user-friendly interface.

## Features

### User Management

* User registration and login system
* Passwords stored securely using SHA-256 hashing
* Separate expense records for each user

### Expense Management

* Add new expenses
* Edit existing expenses
* Delete expenses
* View all recorded transactions

### Budget Management

* Set budgets for different categories
* Track spending against budgets
* Progress bars to show budget usage

### Dashboard

* Total expenses overview
* Current month spending summary
* Quick snapshot of active budgets

### Search & Filter

* Search expenses by keyword
* Filter by category
* Filter by date range
* Filter by amount

### Export & Reports

* Export expense records to CSV format
* Print monthly expense summaries

## Technologies Used

* Java (JDK 17+)
* Java Swing
* SQLite Database
* JDBC
* FlatLaf UI Library

## Project Structure

```text
src/
├── model/       -> Data models
├── service/     -> Business logic
├── storage/     -> Database operations
├── db/          -> Database connection management
└── ui/          -> User Interface components
```

## How to Run

### Prerequisites

* Java JDK 11 or higher installed

### Steps

1. Clone the repository

```bash
git clone <repository-url>
```

2. Compile the project

```bash
compile.bat
```

3. Run the application

```bash
run.bat
```

## Screenshots

You can add screenshots of:

* Login Page
* Dashboard
* Expense Management Screen
* Budget Tracking Screen

## Learning Outcomes

While developing this project, I gained practical experience with:

* Java Swing GUI development
* SQLite database integration
* JDBC connectivity
* Object-Oriented Programming concepts
* User authentication and password hashing
* CRUD operations
* Project structuring and modular design

## Future Improvements

* Dark mode support
* Charts and spending analytics
* Recurring expenses
* Backup and restore functionality
* PDF report generation

## License

This project was created for educational purposes as part of the OOPJ curriculum.
