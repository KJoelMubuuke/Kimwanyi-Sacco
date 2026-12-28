# Kimwanyi SACCO Management System

[![CI](https://github.com/KJoelMubuuke/Kimwanyi-Sacco/actions/workflows/ci.yml/badge.svg)](https://github.com/KJoelMubuuke/Kimwanyi-Sacco/actions/workflows/ci.yml)

A web application that replaces the paper ledger of a savings and credit cooperative. Members save, withdraw, borrow and repay online; administrators review loans and manage accounts, with an audit trail of what happened.

**Java 17 · JSF 2.2 · Hibernate 5.6 · MySQL 8 · Tomcat 9**

## Background

**Kimwanyi SACCO** is a community savings and credit cooperative based in **Kimwanyi, Kira Municipality, Wakiso District**. It was started in **2016** by a group of local traders, boda-boda riders and teachers who wanted a trusted place to save and borrow without going to a commercial bank.

## How They Worked Before This System

Before this application, Kimwanyi SACCO ran almost entirely on paper — with one shared spreadsheet on the manager's laptop. A typical day looked like this:

1. A member arrives and gives their name or membership number to the cashier.
2. The cashier finds the member's physical passbook and the SACCO's ledger book to check their balance.
3. For a deposit, the cashier writes the amount in the passbook, in the ledger and on a carbon-copy receipt.
4. For a withdrawal, the cashier checks the ledger balance by hand before paying out.
5. Loan applications are filled on a paper form and left for a loan officer to review, sometimes days later.
6. At month end, the accountant manually adds up every ledger page to work out totals and interest.

## The Problem Being Solved

> *"When the ledger book and the passbook disagree, we do not know which one is correct, and members get angry."*

Key problems this system addresses:

- Members could withdraw more than they have because the cashier misread a balance.
- It took almost a week after month-end to know how much money the SACCO actually held.
- Identifying overdue loans required going through every physical file by hand.
- If the manager's laptop was lost or the ledger book burned, everything was gone.
- Two different members with the same name would have their accounts mixed up.
- When a loan officer was away, nobody else could tell what stage a loan application was at.

## Business Rules

**Savings**
- A withdrawal cannot take the balance below UGX 20,000.
- Interest is 5% a year, posted at most once per calendar month.

**Loans**
- A member can borrow up to 3 times their savings, at a flat 10% interest.
- A member can have only one pending application or active loan at a time.
- Only administrators approve or reject, and each application is reviewed once.
- Repayments come out of savings. The loan, the balance and the ledger change together or not at all.

**Accounts**
- National ID, membership number and email are unique.
- Accounts are deactivated, never deleted.
- Passwords need at least 8 characters, with letters and numbers.
- Password reset codes last 10 minutes, work once, and lock after 5 wrong answers.

## Architecture

Dependencies point inwards, and `ArchitectureTest` fails the build if they stop doing so.

```mermaid
flowchart LR
    web["web<br/>JSF beans, filters"] --> application["application<br/>use cases"]
    infrastructure["infrastructure<br/>Hibernate, SMTP, BCrypt"] --> application
    web -. "gets services from<br/>Application" .-> infrastructure
    application --> domain["domain<br/>rules and ports"]
    infrastructure --> domain
```

| Package | Responsibility |
|---|---|
| `domain.model` | Entities that enforce the business rules. They have no public setters. |
| `domain.port` | Interfaces the domain needs, such as `SavingsRepository` |
| `application` | One method per use case, each run as a single transaction |
| `infrastructure` | Implementations of the ports. `Application` connects everything. |
| `web` | Pages' backing beans, access control and CSV export |

Decisions worth knowing:

- **JPA annotations sit on the domain classes.** A separate set of persistence classes would be purer, but would double the model for little benefit at this size.
- **Optimistic locking** protects balances: if two requests change the same account at once, one is asked to try again.

### Data model

```mermaid
erDiagram
    users ||--o| savings_accounts : owns
    savings_accounts ||--o{ transactions : records
    users ||--o{ loan_applications : submits
    loan_applications ||--o| loans : becomes
    users ||--o{ loans : owes
    loans ||--o{ loan_repayments : "is repaid by"
```

The full definition is in [schema.sql](kimwanyi_sacco/database/schema.sql).

## Getting Started

You need Java 17, Maven, MySQL 8 and **Tomcat 9**. Tomcat 10 will not work, because it dropped the `javax` packages this project uses.

**1. Create the database**

```bash
mysql -u root -p < kimwanyi_sacco/database/schema.sql
```

**2. Set the environment variables**

| Variable | Purpose | Default |
|---|---|---|
| `DB_PASSWORD` | Database password | none |
| `DB_USER` | Database user | `root` |
| `DB_URL` | JDBC URL | `jdbc:mysql://localhost:3306/kimwanyi_sacco` |
| `SMTP_USER`, `SMTP_PASSWORD` | Email account. Without them no email is sent, so password reset will not work. | none |
| `SMTP_HOST`, `SMTP_PORT` | Mail server | `smtp.gmail.com`, `587` |

**3. Build, and create the first administrator**

```bash
cd kimwanyi_sacco
mvn package
ADMIN_USERNAME=admin ADMIN_PASSWORD='choose-a-long-password' \
  java -cp "target/kimwanyi_sacco/WEB-INF/classes:target/kimwanyi_sacco/WEB-INF/lib/*" \
  org.pahappa.kimwanyi.infrastructure.cli.CreateAdmin
```

**4. Deploy**

```bash
cp target/kimwanyi_sacco.war /path/to/tomcat9/webapps/
```

Start Tomcat with the same variables set and open <http://localhost:8080/kimwanyi_sacco/>.

## Pages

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

## Tests

```bash
cd kimwanyi_sacco && mvn verify
```

- **Domain tests** check each business rule without a database.
- **Use case tests** run the real services on an in-memory database, including simultaneous withdrawals.
- **Architecture tests** check the package dependencies.
- **Schema test** runs in CI, where it compares `schema.sql` with the entities on MySQL.

## Known Limitations

- Monthly interest is implemented and tested, but nothing runs it on a schedule yet.
- The one-loan-at-a-time rule is checked in code, not by a database constraint.
- Sign-in attempts are logged but not rate limited.

## License

See [LICENSE](LICENSE).
