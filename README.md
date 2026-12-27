# Kimwanyi SACCO Management System

A Java EE / JSF web application for managing a community savings and credit cooperative.
Built with: **JSF 2.2 · Hibernate 5 · MySQL 8 · BCrypt · Maven · Tomcat**

---

## 1. Background

**Kimwanyi SACCO** is a community savings and credit cooperative based in **Kimwanyi, Kira Municipality, Wakiso District**. It was started in **2016** by a group of local traders, boda-boda riders and teachers who wanted a trusted place to save and borrow without going to a commercial bank.

---

## 2. How They Worked Before This System

Before this application, Kimwanyi SACCO ran almost entirely on paper — with one shared spreadsheet on the manager's laptop. A typical day looked like this:

1. A member arrives and gives their name or membership number to the cashier.
2. The cashier finds the member's physical passbook and the SACCO's ledger book to check their balance.
3. For a deposit, the cashier writes the amount in the passbook, in the ledger and on a carbon-copy receipt.
4. For a withdrawal, the cashier checks the ledger balance by hand before paying out.
5. Loan applications are filled on a paper form and left for a loan officer to review, sometimes days later.
6. At month end, the accountant manually adds up every ledger page to work out totals and interest.

---

## 3. The Problem Being Solved

> *"When the ledger book and the passbook disagree, we do not know which one is correct, and members get angry."*

Key problems this system addresses:

- Members could withdraw more than they have because the cashier misread a balance.
- It took almost a week after month-end to know how much money the SACCO actually held.
- Identifying overdue loans required going through every physical file by hand.
- If the manager's laptop was lost or the ledger book burned, everything was gone.
- Two different members with the same name would have their accounts mixed up.
- When a loan officer was away, nobody else could tell what stage a loan application was at.

---

## Tech Stack

| Layer      | Technology                        |
|------------|-----------------------------------|
| Frontend   | JSF 2.2 (Facelets), custom CSS    |
| Backend    | Java 17, JSF Managed Beans        |
| ORM        | Hibernate 5.6 (HQL)               |
| Database   | MySQL 8.x                         |
| Auth       | BCrypt password hashing           |
| Build      | Maven 3, WAR packaging            |
| Server     | Apache Tomcat 9/10                |

---

## Prerequisites

- **Java 17+**
- **Apache Maven 3.6+**
- **MySQL 8.x** running locally
- **Apache Tomcat 9** (or compatible)

---

## Setup Instructions

### 1. Create the Database

```sql
-- Run from the project root:
mysql -u root -p < kimwanyi_sacco/database/schema.sql
```

### 2. Configure Database Credentials

Edit `kimwanyi_sacco/src/main/resources/hibernate.cfg.xml` and set:

```xml
<property name="hibernate.connection.url">jdbc:mysql://localhost:3306/kimwanyi_sacco</property>
<property name="hibernate.connection.username">root</property>
<property name="hibernate.connection.password">your_password</property>
```

### 3. Seed the Default Admin Account

The system ships with no admin by default. Insert one manually:

```sql
-- Password: admin123  (BCrypt hash below)
INSERT INTO admins (username, full_name, password_hash, created_at, updated_at)
VALUES ('admin', 'System Administrator',
  '$2a$10$jyDYTP9WZV0Z3pDrP37T4eh25HtBKtwomiBcj68h4xKhNpQGXEbci',
  NOW(), NOW());
```

> To generate a different password hash: use `BCrypt.hashpw("yourpassword", BCrypt.gensalt())` or any online BCrypt generator.

### 4. Build the WAR

```bash
cd kimwanyi_sacco
mvn package -DskipTests
```

The WAR is produced at: `target/kimwanyi_sacco.war`

### 5. Deploy to Tomcat

Copy the WAR to Tomcat's webapps directory:

```bash
cp target/kimwanyi_sacco.war /path/to/tomcat/webapps/
```

Then start Tomcat. The app will be available at:

```
http://localhost:8080/kimwanyi_sacco/
```

---

## Application Pages

### Member Portal

| URL                              | Description                          |
|----------------------------------|--------------------------------------|
| `/login.xhtml`                   | Login page (admin & member)          |
| `/register.xhtml`                | Member self-registration             |
| `/member/dashboard.xhtml`        | Balance overview & transaction history |
| `/member/savings.xhtml`          | Deposit, withdraw, full statement    |
| `/member/loans.xhtml`            | Apply for loan, repay, view history  |
| `/member/profile.xhtml`          | View and update profile/password     |

### Admin Panel

| URL                              | Description                          |
|----------------------------------|--------------------------------------|
| `/admin/dashboard.xhtml`         | KPI summary (members, savings, loans)|
| `/admin/members.xhtml`           | Register & manage member accounts    |
| `/admin/loans.xhtml`             | Approve / reject loan applications   |
| `/admin/transactions.xhtml`      | View system-wide transaction history |
| `/admin/system-logs.xhtml`       | View comprehensive system audit logs |
| `/admin/my-profile.xhtml`        | Manage admin profile and password    |

---

## Business Rules Implemented

**Savings**
- Cannot withdraw below minimum balance of UGX 20,000
- 5% per annum interest applied monthly

**Loans**
- Maximum loan = 3× current savings balance
- Flat 10% interest on principal
- One active loan per member at a time
- Must repay fully before applying again
- Only admins can approve or reject

**System & Audit**
- Unique National ID and Membership Number enforced
- Accounts deactivated (not deleted) by admin to maintain history
- All major admin and member actions are securely logged in the system audit trail

---

## Project Structure

```
KimwanyiSacco/
├── README.md
├── LICENSE
└── kimwanyi_sacco/                         # Maven project root
    ├── pom.xml
    ├── database/
    │   └── schema.sql                      # Full MySQL schema
    └── src/main/
        ├── java/org/pahappa/kimwanyi/
        │   ├── bean/                       # JSF Managed Beans
        │   │   ├── AdminDashboardBean.java
        │   │   ├── AdminLoansBean.java
        │   │   ├── AdminMembersBean.java
        │   │   ├── AdminProfileBean.java
        │   │   ├── AdminTransactionsBean.java
        │   │   ├── CreditAccountBean.java
        │   │   ├── ForgotPasswordBean.java
        │   │   ├── LoanBean.java
        │   │   ├── LoginBean.java
        │   │   ├── MemberDashboardBean.java
        │   │   ├── ProfileBean.java
        │   │   ├── RegisterBean.java
        │   │   ├── SavingsBean.java
        │   │   ├── SystemLogsBean.java
        │   │   ├── SystemSettingsBean.java
        │   │   └── TransactionTypeBean.java
        │   ├── dao/                        # Data Access Objects (Hibernate)
        │   │   ├── LoanApplicationDAO.java
        │   │   ├── LoanDAO.java
        │   │   ├── LoanRepaymentDAO.java
        │   │   ├── SavingsAccountDAO.java
        │   │   ├── SystemLogDAO.java
        │   │   ├── TransactionDAO.java
        │   │   ├── TransactionTypeDAO.java
        │   │   └── UserDAO.java
        │   ├── model/                      # JPA Entity classes
        │   │   ├── Loan.java
        │   │   ├── LoanApplication.java
        │   │   ├── LoanRepayment.java
        │   │   ├── SavingsAccount.java
        │   │   ├── SystemLog.java
        │   │   ├── Transaction.java
        │   │   ├── TransactionType.java
        │   │   └── User.java
        │   ├── service/                    # Business logic & support services
        │   │   ├── AccountService.java
        │   │   ├── AuditLogService.java
        │   │   ├── AuthResult.java
        │   │   ├── AuthService.java
        │   │   ├── DashboardService.java
        │   │   ├── DashboardSummary.java
        │   │   ├── EmailService.java
        │   │   ├── LoanService.java
        │   │   └── UserService.java
        │   ├── util/
        │   │   └── HibernateUtil.java      # Session factory bootstrap
        │   └── web/                        # Filters & Lifecycle Listeners
        │       ├── AppLifecycleListener.java
        │       ├── AppStatusBean.java
        │       └── AuthFilter.java
        ├── resources/
        │   ├── hibernate.cfg.xml           # Database connection config
        │   └── logback.xml                 # Logging config
        └── webapp/
            ├── index.xhtml                 # Entry redirect
            ├── login.xhtml
            ├── register.xhtml
            ├── forgot-password.xhtml
            ├── admin/                      # Admin-only views
            │   ├── dashboard.xhtml
            │   ├── members.xhtml
            │   ├── loans.xhtml
            │   ├── transactions.xhtml
            │   ├── system-logs.xhtml
            │   └── my-profile.xhtml
            ├── member/                     # Member-only views
            │   ├── dashboard.xhtml
            │   ├── savings.xhtml
            │   ├── loans.xhtml
            │   └── profile.xhtml
            ├── resources/
            │   ├── css/
            │   │   └── sacco.css           # Global stylesheet
            │   └── images/                 # UI icons and logos
            └── WEB-INF/
                ├── web.xml
                └── faces-config.xml
```



