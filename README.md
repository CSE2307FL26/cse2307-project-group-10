# 237 Bank App
## CSE 2307: Programming Tools and Techniques

## Team Members

* Nasir Sims
* Luke Treiman
* Evan Xia
* Lydia Zhang

## 1. Project Overview

The 237 Bank App is a Java command-line banking application with two roles:

- **Customers** register a profile, open several accounts, protect each account with a PIN, and deposit, withdraw, transfer, borrow and track their money.
- **Administrators** manage the bank: they collect fees, pay interest, freeze or reopen accounts, set withdrawal limits, review loans and disputes, and view an activity log.

The core classes are:

- `Bank.java`: stores customers and accounts, links each account to its owner, and records the admin activity log.
- `BankAccount.java`: one account's balance, transaction history, freeze/close state and withdrawal limit.
- `MainMenu.java`: role selection and the customer menu.
- `AdminMenu.java`: the administrator menu.

## 2. Completed User Stories

### Iteration 1

1. A bank customer should be able to deposit into an existing account.
2. A bank customer should be able to withdraw from an account.
3. A bank customer should be able to check their account balance for any account that they currently have.
4. A bank customer should be able to view their transaction history for an account.
5. A bank customer should be able to create an additional account with the bank.
6. A bank customer should be able to close an existing account.
7. A bank customer should be able to transfer money from one account to another.
8. A bank administrator should be able to collect fees from existing accounts when necessary.
9. A bank administrator should be able to add an interest payment to an existing account when necessary.

### Iteration 2

1. A bank customer should be able to rename their accounts.
2. A bank customer should be able to see their total balance across all accounts.
3. A bank customer should be able to project their future balance with interest.
4. A bank administrator should be able to freeze and unfreeze accounts.
5. A bank administrator should be able to make batch interest payments.
6. A bank administrator should be able to view an activity log of admin actions.

### Iteration 3

**Customer**

1. A bank customer should be able to set a four-digit PIN for each account and must enter it before using that account.
2. A bank customer should be able to deposit money in a foreign currency (EUR, GBP, JPY, CNY, AUD) and have it converted to dollars.
3. A bank customer should be able to set a savings goal for an account and see how much more they need.
4. A bank customer should be able to split a deposit by percentage across their accounts.
5. A bank customer should be able to apply for a loan on an account and repay it in installments.
6. A bank customer should be able to dispute a transaction on their account and track its status.

**Administrator**

1. A bank administrator should be able to set a maximum withdrawal limit for a specific account.
2. A bank administrator should be able to view all open accounts with a balance below a minimum.
3. A bank administrator should be able to reopen a closed account.
4. A bank administrator should be able to approve or reject pending loan applications.
5. A bank administrator should be able to approve or reject transaction disputes, with a refund for approved disputes.
6. A bank administrator should be able to collect a fee from all open customer accounts at once.

### Other Improvements in Iteration 3 (not user stories)

These changes support the user stories above and make the app behave more like a real bank:

**Customers and accounts**
- Each customer registers with a name and gets a unique customer ID. Each account has a unique Account ID and belongs to one customer. Customers only see and use their own accounts.
- Customers choose which account to use when they log in or switch accounts, and every action uses the selected account. The account list shows which accounts are closed or frozen.
- Transfers can go to the customer's own accounts or to another customer's account by Account ID.
- Administrators can create a customer profile, link an unassigned account to a customer, and view all accounts for a customer.

## 3. Known Issues and Limitations

All features work and all 250 automated tests pass. Known limitations:

- **Starting account:** The app creates one account (Account ID 101) at startup that does not belong to any customer. It appears in some admin account lists, but it is not charged by batch fees.
- **Withdrawal limit:** The limit applies to each withdrawal, not to a daily total, and does not apply to transfers.
- **Dispute refunds:** The refund amount is entered by the administrator and is not capped at the disputed amount.
- **PIN attempts:** After 3 wrong PIN attempts, access is denied for that attempt only; the account is not locked.
- **Exchange rates:** Foreign currency rates are fixed example values, not live rates.
- **No persistence:** All data is kept in memory and is lost when the app closes.

## 5. Testing and Validation

We used JUnit 5 automated tests and manual testing of the full menu flows.

**Automated Testing**

| Test file | What it covers | Tests |
|---|---|---|
| `BankAccountTest.java` | One account: deposits, withdrawals, transfers, history, freeze, close, projection, savings goal, foreign currency | 97 |
| `BankTest.java` | The bank: customers and ownership, transfers between customers, loans, disputes, reports, input parsing, admin log | 72 |
| `CustomerTest.java` | Customer features across accounts: PINs and split deposits | 37 |
| `AdminTest.java` | Administrator features: batch fee collection and withdrawal limits | 44 |
| **Total** | | **250** |

All 250 tests pass.

**Manual Testing**

Before submitting, we ran the app and tested every menu option, with extra focus on features that work between accounts and between customers:

- transfers between a customer's own accounts and to another customer, including wrong Account IDs, frozen and closed accounts;
- PIN setup, wrong and correct PINs, the 3-attempt limit, and hidden balances for locked accounts;
- withdrawal limits, freezing, closing and reopening accounts;
- the full loan cycle (apply, approve or reject, repay) and disputes with refunds;
- batch fees and batch interest across several customers;
- invalid input such as letters, negative amounts and amounts smaller than a cent.

Issues found during testing (for example, sub-cent amounts, the projection not matching the interest paid, and loans that could not be rejected) were fixed and covered by tests.


## 6. Compilation and Execution

We created a ./runApp.sh script to compile our code
