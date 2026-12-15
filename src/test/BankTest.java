package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;
import static org.junit.Assert.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import main.InputReader;

import org.junit.Before;
import org.junit.Test;

import main.Bank;
import main.AccountReport;
import main.BankAccount;
import main.Customer;
import main.LoanApplication;
import main.TransactionDispute;
import java.util.List;

public class BankTest {

    private Bank manager;

    @Before
    public void setUp() {
        manager = new Bank();
    }

    @Test
    public void testDisputeStoresSelectedTransaction() {
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        account.deposit(100);
        account.withdraw(25);
        account.deposit(10);
        String secondTransaction = account.getTransactionHistory().get(1);
        TransactionDispute dispute = manager.getDisputes().submit(alex.getId(), account, 2,
                "I do not recognize the withdrawl.");
        assertEquals(2, dispute.getTransactionNumber());
        assertEquals(secondTransaction, dispute.getTransactionDescription());
        assertEquals(TransactionDispute.Status.PENDING, dispute.getStatus());
    }

    @Test
    public void testSameNameCustomerCannotDisputeAnotherCustomersTransaction() {
        Customer owner = manager.createCustomer("Alex");
        Customer otherAlex = manager.createCustomer("Alex");
        BankAccount ownersAccount = manager.createAccountForCustomer(owner.getId());
        manager.createAccountForCustomer(otherAlex.getId());
        ownersAccount.deposit(100);
        assertThrows(IllegalArgumentException.class,
                () -> manager.getDisputes().submit(otherAlex.getId(), ownersAccount, 1, "Unknown deposit."));
    }

    private TransactionDispute disputeNewDeposit(int id, BankAccount account, double amount) {
        account.deposit(amount);
        int number = account.getTransactionHistory().size();
        return manager.getDisputes().submit(id, account, number, "Unrecognized deposit");
    }

    @Test
    public void testEachAccountOnlyShowsItsOwnDisputes() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount first = manager.createAccountForCustomer(id);
        BankAccount second = manager.createAccountForCustomer(id);
        TransactionDispute firstDispute = disputeNewDeposit(id, first, 300);
        TransactionDispute secondDispute = disputeNewDeposit(id, second, 30);
        assertEquals(List.of(firstDispute), manager.getDisputes().getDisputesForAccount(id, first));
        assertEquals(List.of(secondDispute), manager.getDisputes().getDisputesForAccount(id, second));
    }

    @Test
    public void testApprovedDisputeRefundsOnlyOriginalAccount() {
        int ownerId = manager.createCustomer("Alex").getId();
        int otherId = manager.createCustomer("Alex").getId();
        BankAccount original = manager.createAccountForCustomer(ownerId);
        BankAccount other = manager.createAccountForCustomer(otherId);

        original.deposit(100.00);
        original.withdraw(25.00);
        other.deposit(50.00);

        TransactionDispute dispute = manager.getDisputes().submit(
                ownerId, original, 2, "I was overcharged by $5.");
        manager.getDisputes().review(dispute, TransactionDispute.Status.APPROVED, 5.00);

        assertEquals(80.00, original.getBalance(), 0.001);
        assertEquals(50.00, other.getBalance(), 0.001);
        assertEquals(TransactionDispute.Status.APPROVED, dispute.getStatus());
    }

    @Test
    public void testFrozenAccountRefundLeavesDisputePending() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        account.deposit(100.00);
        account.withdraw(25.00);
        TransactionDispute dispute = manager.getDisputes().submit(id, account, 2, "Overcharged by $5.");
        account.freeze();

        assertThrows(IllegalStateException.class,
                () -> manager.getDisputes().review(dispute, TransactionDispute.Status.APPROVED, 5.00));

        assertEquals(75.00, account.getBalance(), 0.001);
        assertEquals(TransactionDispute.Status.PENDING, dispute.getStatus());
        assertEquals(List.of(dispute), manager.getDisputes().getPendingDisputes());
    }

    @Test
    public void testAccountShowsApprovedDisputeAndKeepsOtherDisputePending() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        TransactionDispute approved = disputeNewDeposit(id, account, 25);
        TransactionDispute pending = disputeNewDeposit(id, account, 10);
        manager.getDisputes().review(approved, TransactionDispute.Status.APPROVED, 5.00);

        List<TransactionDispute> result = manager.getDisputes().getDisputesForAccount(id, account);
        assertEquals(List.of(approved, pending), result);
        assertEquals(TransactionDispute.Status.APPROVED, result.get(0).getStatus());
        assertEquals(TransactionDispute.Status.PENDING, result.get(1).getStatus());
    }

    @Test
    public void testRejectedDisputeRemainsVisible() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        TransactionDispute dispute = disputeNewDeposit(id, account, 50);
        manager.getDisputes().review(dispute, TransactionDispute.Status.REJECTED);

        List<TransactionDispute> result = manager.getDisputes().getDisputesForAccount(id, account);
        assertEquals(List.of(dispute), result);
        assertEquals(TransactionDispute.Status.REJECTED, result.get(0).getStatus());
    }

    @Test
    public void testDuplicatePendingDisputeIsRejected() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        TransactionDispute first = disputeNewDeposit(id, account, 25);

        assertThrows(IllegalArgumentException.class,
                () -> manager.getDisputes().submit(id, account, 1, "Different reason"));
        assertEquals(List.of(first), manager.getDisputes().getPendingDisputes());
    }

    @Test
    public void testBlankDisputeReasonIsRejected() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        account.deposit(25);

        assertThrows(IllegalArgumentException.class,
                () -> manager.getDisputes().submit(id, account, 1, "   "));
        assertTrue(manager.getDisputes().getPendingDisputes().isEmpty());
    }

    @Test
    public void testDisputeCannotBeReviewedTwice() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        TransactionDispute dispute = disputeNewDeposit(id, account, 25);
        manager.getDisputes().review(dispute, TransactionDispute.Status.APPROVED, 5.00);

        assertThrows(IllegalStateException.class,
                () -> manager.getDisputes().review(dispute, TransactionDispute.Status.REJECTED));
        assertEquals(TransactionDispute.Status.APPROVED, dispute.getStatus());
        assertEquals(1, manager.getAdminActivityLog().size());
    }

    @Test
    public void testPendingListOnlyContainsUnreviewedDisputes() {
        int id = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(id);
        TransactionDispute approved = disputeNewDeposit(id, account, 10);
        TransactionDispute rejected = disputeNewDeposit(id, account, 20);
        TransactionDispute pending = disputeNewDeposit(id, account, 30);

        manager.getDisputes().review(approved, TransactionDispute.Status.APPROVED, 5.00);
        manager.getDisputes().review(rejected, TransactionDispute.Status.REJECTED);
        assertEquals(List.of(pending), manager.getDisputes().getPendingDisputes());
    }

    @Test
    public void testLoanSubmissionAndLeavesBalanceUnchanged() {
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        account.deposit(50.00);
        assertTrue(manager.getLoans().getPendingApplications().isEmpty());

        manager.getLoans().submit(alex.getId(), account, 300.00);

        List<LoanApplication> pending = manager.getLoans().getPendingApplications();
        assertEquals(1, pending.size());
        LoanApplication application = pending.get(0);
        assertEquals(alex.getId(), application.getCustomerId());
        assertEquals(account.getAccountId(), application.getAccountId());
        assertEquals(300.00, application.getAmount(), 0.01);
        assertEquals(LoanApplication.Status.PENDING, application.getStatus());
        assertEquals(0.00, application.getRemainingPrincipal(), 0.001);
        assertEquals(50.00, account.getBalance(), 0.01);
    }

    @Test
    public void testLoanApprovalIsLoggedOnce() {
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        LoanApplication loan = manager.getLoans().submit(alex.getId(), account, 300.00);

        manager.getLoans().approve(loan);
        assertThrows(IllegalStateException.class, () -> manager.getLoans().approve(loan));

        assertEquals(List.of("Approved a $300.00 loan for Account 1 (Account ID: " + account.getAccountId() + ")."),
                manager.getAdminActivityLog());
    }

    @Test
    public void testLoanApprovalPaysOnce() {
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        account.deposit(50.00);
        LoanApplication loan = manager.getLoans().submit(alex.getId(), account, 300.00);

        manager.getLoans().approve(loan);

        assertEquals(LoanApplication.Status.APPROVED, loan.getStatus());
        assertEquals(300.00, loan.getRemainingPrincipal(), 0.001);
        assertEquals(350.00, account.getBalance(), 0.01);
        assertTrue(manager.getLoans().getPendingApplications().isEmpty());
        assertThrows(IllegalStateException.class, () -> {
            manager.getLoans().approve(loan);
        });
        assertEquals(350.00, account.getBalance(), 0.01);
    }

    @Test
    public void testRejectedLoanDoesNotDisburseFunds() {
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        LoanApplication loan = manager.getLoans().submit(alex.getId(), account, 300.00);

        manager.getLoans().reject(loan);

        assertEquals(LoanApplication.Status.REJECTED, loan.getStatus());
        assertTrue(manager.getLoans().getPendingApplications().isEmpty());
        assertEquals(0.00, loan.getRemainingPrincipal(), 0.001);
        assertEquals(0.00, account.getBalance(), 0.001);
        assertTrue(account.getTransactionHistory().isEmpty());
    }

    @Test
    public void testLoanRejectionIsLoggedOnce(){
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        LoanApplication loan = manager.getLoans().submit(alex.getId(), account, 300.00);
        String expected = "Rejected a $300.00 loan for " + account.getAccountName()
            + " (Account ID: " + account.getAccountId() + ").";

        manager.getLoans().reject(loan);
        assertEquals(List.of(expected), manager.getAdminActivityLog());

        assertThrows(IllegalStateException.class, () -> manager.getLoans().reject(loan));
        assertEquals(List.of(expected), manager.getAdminActivityLog());
    }

    @Test
    public void testCustomerRepaysLoanInTwoInstallments() {
        Customer alex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(alex.getId());
        account.deposit(50.00);
        LoanApplication loan = manager.getLoans().submit(alex.getId(), account, 300.00);
        manager.getLoans().approve(loan);

        manager.getLoans().repay(alex.getId(), loan, 100.00);
        assertEquals(250.00, account.getBalance(), 0.001);
        assertEquals(200.00, loan.getRemainingPrincipal(), 0.001);
        assertEquals(LoanApplication.Status.APPROVED, loan.getStatus());

        manager.getLoans().repay(alex.getId(), loan, 200.00);

        assertEquals(50.00, account.getBalance(), 0.001);
        assertEquals(0.00, loan.getRemainingPrincipal(), 0.001);
        assertEquals(LoanApplication.Status.REPAID, loan.getStatus());
    }

    @Test
    public void testCustomerCannotRepayAnotherAlexsLoan() {
        Customer borrower = manager.createCustomer("Alex");
        Customer otherAlex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccountForCustomer(borrower.getId());
        BankAccount otherAccount = manager.createAccountForCustomer(otherAlex.getId());
        account.deposit(50.00);
        otherAccount.deposit(150.00);
        LoanApplication loan = manager.getLoans().submit(borrower.getId(), account, 300.00);
        manager.getLoans().approve(loan);

        assertThrows(IllegalArgumentException.class, () -> manager.getLoans().repay(otherAlex.getId(), loan, 100.00));
        assertEquals(350.00, account.getBalance(), 0.001);
        assertEquals(150.00, otherAccount.getBalance(), 0.001);
        assertEquals(300.00, loan.getRemainingPrincipal(), 0.001);
        assertEquals(LoanApplication.Status.APPROVED, loan.getStatus());
    }

    @Test
    public void testRepayableLoansForSelectedCustomerAndAccount() {
        int alexId = manager.createCustomer("Alex").getId();
        int otherAlexId = manager.createCustomer("Alex").getId();
        BankAccount account = manager.createAccountForCustomer(alexId);
        BankAccount secondAccount = manager.createAccountForCustomer(alexId);
        int accountId = account.getAccountId();
        LoanApplication loan = manager.getLoans().submit(alexId, account, 300.00);

        assertTrue(manager.getLoans().getRepayableLoans(alexId, accountId).isEmpty());
        manager.getLoans().approve(loan);
        assertEquals(List.of(loan), manager.getLoans().getRepayableLoans(alexId, accountId));
        assertTrue(manager.getLoans().getRepayableLoans(alexId, secondAccount.getAccountId()).isEmpty());
        assertTrue(manager.getLoans().getRepayableLoans(otherAlexId, accountId).isEmpty());

        manager.getLoans().repay(alexId, loan, 300.00);
        assertTrue(manager.getLoans().getRepayableLoans(alexId, accountId).isEmpty());
    }

    @Test
    public void testPreviewTotalInterestDoesNotChangeBalances() {
        BankAccount account1 = manager.createAccount();
        BankAccount account2 = manager.createAccount();

        account1.deposit(100);
        account2.deposit(200);

        double totalInterest = manager.previewTotalInterest(0.05);

        assertEquals(15, totalInterest, 0.01);
        assertEquals(100, account1.getBalance(), 0.01);
        assertEquals(200, account2.getBalance(), 0.01);
    }

    @Test
    public void testBatchInterestUpdatesBothBalances() {
        BankAccount account1 = manager.createAccount();
        BankAccount account2 = manager.createAccount();

        account1.deposit(100);
        account2.deposit(200);

        manager.applyBatchInterest(0.05);

        assertEquals(105, account1.getBalance(), 0.01);
        assertEquals(210, account2.getBalance(), 0.01);
    }

    @Test
    public void testBatchInterestOnlyPaysOpenAccountsWithPositiveBalances() {
        BankAccount positive = manager.createAccount();
        positive.deposit(100);

        BankAccount closed = manager.createAccount();
        closed.close();

        BankAccount zero = manager.createAccount();

        BankAccount negative = manager.createAccount();
        negative.collectFee(10);

        assertEquals(5.0, manager.previewTotalInterest(0.05), 0.01);

        manager.applyBatchInterest(0.05);

        assertEquals(105, positive.getBalance(), 0.01);
        assertEquals(0.0, closed.getBalance(), 0.01);
        assertEquals(0.0, zero.getBalance(), 0.01);
        assertEquals(-10.0, negative.getBalance(), 0.01);
    }

    @Test
    public void testBatchInterestRejectNegativeRate() {
        BankAccount account = manager.createAccount();
        account.deposit(100);

        assertThrows(IllegalArgumentException.class, () -> {
            manager.previewTotalInterest(-0.05);
        });
        assertEquals(100, account.getBalance(), 0.01);
    }

    @Test
    public void testBatchInterestRoundsEachAccountToCents() {
        BankAccount account1 = manager.createAccount();
        BankAccount account2 = manager.createAccount();
        account1.deposit(10.08);
        account2.deposit(10.08);

        double rate = 0.05;
        assertEquals(1.00, manager.previewTotalInterest(rate), 0.0001);

        manager.applyBatchInterest(rate);
        assertEquals(10.58, account1.getBalance(), 0.0001);
        assertEquals(10.58, account2.getBalance(), 0.0001);
    }

    @Test
    public void testAdminLogOrder() {
        BankAccount account = manager.createAccount();
        account.deposit(105);

        manager.collectFee(account, 5);
        manager.applyInterest(account, 0.05);

        assertEquals(2, manager.getAdminActivityLog().size());
        String id = " (Account ID: " + account.getAccountId() + ").";
        assertEquals("Charged a $5.00 fee to Account 1" + id, manager.getAdminActivityLog().get(0));
        assertEquals("Paid $5.00 in interest to Account 1" + id, manager.getAdminActivityLog().get(1));
    }

    @Test
    public void testNewSessionStartsWithEmptyAdminLog() {
        BankAccount account = manager.createAccount();
        account.deposit(20);
        manager.collectFee(account, 5);
        assertEquals(1, manager.getAdminActivityLog().size());

        Bank newSession = new Bank();
        assertEquals(0, newSession.getAdminActivityLog().size());
    }

    @Test
    public void testInvalidFeeDoesNotCreateLogEntry() {
        BankAccount account = manager.createAccount();
        boolean feeRejected = false;
        try {
            manager.collectFee(account, -5);
        } catch (IllegalArgumentException expected) {
            feeRejected = true;
        }
        assertEquals(true, feeRejected);
        assertEquals(0, manager.getAdminActivityLog().size());
    }

    @Test
    public void testCreateAccount() {
        BankAccount account = manager.createAccount();
        assertEquals(1, manager.getAccountCount());
        assertEquals(0, account.getBalance(), 0.01);
    }

    @Test
    public void testCustomerWithSameNameHaveSeparateAccounts() {
        Customer firstAlex = manager.createCustomer("Alex");
        Customer secondAlex = manager.createCustomer("Alex");
        BankAccount account = manager.createAccount();

        manager.linkAccountToCustomer(secondAlex.getId(), account);
        assertTrue(manager.getAccountsForCustomer(firstAlex.getId()).isEmpty());
        assertEquals(List.of(account), manager.getAccountsForCustomer(secondAlex.getId()));
    }

    @Test
    public void testNewAccountsAreAutomaticallyLinkedToTheirCustomer() {
        Customer alex = manager.createCustomer("Alex");
        Customer sam = manager.createCustomer("Sam");

        BankAccount alexFirst = manager.createAccountForCustomer(alex.getId());
        BankAccount alexSecond = manager.createAccountForCustomer(alex.getId());
        BankAccount samFirst = manager.createAccountForCustomer(sam.getId());

        assertEquals(List.of(alexFirst, alexSecond), manager.getAccountsForCustomer(alex.getId()));
        assertEquals(List.of(samFirst), manager.getAccountsForCustomer(sam.getId()));
    }

    @Test
    public void testAccountHaveSeparateBalances() {

        BankAccount account1 = manager.createAccount();
        BankAccount account2 = manager.createAccount();

        account1.deposit(100);
        account2.deposit(200);

        assertEquals(2, manager.getAccountCount());
        assertEquals(100, account1.getBalance(), 0.01);
        assertEquals(200, account2.getBalance(), 0.01);
    }

    @Test
    public void testDepositIntoSelectedAccount() {
        manager.createAccount();
        manager.createAccount();

        BankAccount selected = manager.getAccount(0);
        selected.deposit(100);

        selected = manager.getAccount(1);
        selected.deposit(50);

        selected = manager.getAccount(0);
        selected.deposit(20);

        assertEquals(120, manager.getAccount(0).getBalance(), 0.01);
        assertEquals(50, manager.getAccount(1).getBalance(), 0.01);
    }

    // Testing typed input is converted to a number
    @Test
    public void testParseWholeNumber() {
        assertEquals(50, InputReader.parseAmount("50"), 0.01);
    }

    @Test
    public void testParseDouble() {
        assertEquals(12.50, InputReader.parseAmount("12.50"), 0.01);
    }

    @Test
    public void testParseNumberWithSpaces() {
        assertEquals(20, InputReader.parseAmount("  20  "), 0.01);
    }

    @Test
    public void testParseLettersAreRejected() {
        try {
            InputReader.parseAmount("abc");
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
    }

    @Test
    public void testParseEmptyInputIsRejected() {
        try {
            InputReader.parseAmount("");
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
    }

    @Test
    public void testNewAccountsGetNumberedNames() {
        manager.createAccount();
        manager.createAccount();
        assertEquals("Account 1", manager.getAccount(0).getAccountName());
        assertEquals("Account 2", manager.getAccount(1).getAccountName());
    }

    @Test
    public void testRenamedAccountKeepsNameAfterTransfer() {
        manager.createAccount();
        manager.createAccount();
        manager.getAccount(1).setAccountName("Savings");
        manager.getAccount(0).deposit(100);
        manager.getAccount(0).transferTo(manager.getAccount(1), 40);
        assertEquals("Savings", manager.getAccount(1).getAccountName());
        assertEquals("Account 1", manager.getAccount(0).getAccountName());
        assertEquals(40, manager.getAccount(1).getBalance(), 0.01);
    }

    @Test
    public void testListNoAccounts() {
        Bank bank = new Bank();
        assertEquals(0, new AccountReport(bank).getAccountSummaries().size());
    }

    @Test
    public void testListOneAccount() {
        Bank bank = new Bank();
        bank.createAccount();
        assertEquals(1, new AccountReport(bank).getAccountSummaries().size());
    }

    @Test
    public void testListMultipleAccounts() {
        Bank bank = new Bank();
        bank.createAccount();
        bank.createAccount();
        bank.createAccount();
        assertEquals(3, new AccountReport(bank).getAccountSummaries().size());
    }

    @Test
    public void testListAccountInformation() {
        Bank bank = new Bank();
        bank.createAccount();
        BankAccount account = bank.getAccount(0);
        account.setAccountName("Savings");
        account.deposit(500);
        assertEquals(
                "Account 1\nName: Savings\nBalance: $500.00",
                new AccountReport(bank).getAccountSummaries().get(0));
    }

    @Test
    public void testFreezeAccountThroughBank() {
        BankAccount account = manager.createAccount();
        manager.freezeAccount(account);
        assertEquals(true, account.isFrozen());
    }

    @Test
    public void testFreezeAndUnfreezeAreLoggedInOrder() {
        BankAccount account = manager.createAccount();
        manager.freezeAccount(account);
        manager.unfreezeAccount(account);

        assertEquals(2, manager.getAdminActivityLog().size());
        String id = " (Account ID: " + account.getAccountId() + ").";
        assertEquals("Froze Account 1" + id, manager.getAdminActivityLog().get(0));
        assertEquals("Unfroze Account 1" + id, manager.getAdminActivityLog().get(1));
        assertEquals(false, account.isFrozen());
    }

    @Test
    public void testInvalidFreezeDoesNotCreateLogEntry() {
        BankAccount account = manager.createAccount();
        manager.freezeAccount(account);
        try {
            manager.freezeAccount(account);
            fail();
        } catch (IllegalStateException e) {
            // do nothing
        }
        assertEquals(1, manager.getAdminActivityLog().size());
    }

    @Test
    public void testInvalidUnfreezeDoesNotCreateLogEntry() {
        BankAccount account = manager.createAccount();
        try {
            manager.unfreezeAccount(account);
            fail();
        } catch (IllegalStateException e) {
            // do nothing
        }
        assertEquals(0, manager.getAdminActivityLog().size());
    }

    @Test
    public void testFreezeLogUsesRenamedAccountName() {
        BankAccount account = manager.createAccount();
        account.setAccountName("Savings");
        manager.freezeAccount(account);
        assertEquals("Froze Savings (Account ID: " + account.getAccountId() + ").",
                manager.getAdminActivityLog().get(0));
    }

    // Testing total balance across all accounts
    @Test
    public void testTotalBalanceNoAccounts() {
        assertEquals(0, new AccountReport(manager).getTotalBalance(), 0.01);
    }

    @Test
    public void testTotalBalanceMultipleAccounts() {
        manager.createAccount().deposit(50);
        manager.createAccount().deposit(30);
        assertEquals(80, new AccountReport(manager).getTotalBalance(), 0.01);
    }

    @Test
    public void testTotalBalanceIncludesDecimals() {
        manager.createAccount().deposit(10.25);
        manager.createAccount().deposit(5.50);
        assertEquals(15.75, new AccountReport(manager).getTotalBalance(), 0.01);
    }

    @Test
    public void testTotalBalanceIncludesNegativeBalances() {
        manager.createAccount().deposit(100);
        BankAccount overdrawn = manager.createAccount();
        manager.collectFee(overdrawn, 20);
        assertEquals(80, new AccountReport(manager).getTotalBalance(), 0.01);
    }

    @Test
    public void testTotalBalanceUnchangedByTransfer() {
        BankAccount from = manager.createAccount();
        BankAccount to = manager.createAccount();
        from.deposit(100);
        from.transferTo(to, 40);
        assertEquals(100, new AccountReport(manager).getTotalBalance(), 0.01);
    }

    @Test
    public void testTotalBalanceWithClosedAccount() {
        manager.createAccount().deposit(50);
        manager.createAccount().close();
        assertEquals(50, new AccountReport(manager).getTotalBalance(), 0.01);
    }

    @Test
    public void testParseMonthsWholeNumber() {
        assertEquals(12, InputReader.parseMonths("12"));
    }

    @Test
    public void testParseMonthsWithSpaces() {
        assertEquals(6, InputReader.parseMonths("  6  "));
    }

    @Test
    public void testParseMonthsEdges() {
        assertEquals(1, InputReader.parseMonths("1"));
        assertEquals(InputReader.MAX_PROJECTION_MONTHS,
                InputReader.parseMonths(String.valueOf(InputReader.MAX_PROJECTION_MONTHS)));
    }

    @Test
    public void testParseMonthsZeroIsRejected() {
        try {
            InputReader.parseMonths("0");
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
    }

    @Test
    public void testParseMonthsTooManyIsRejected() {
        try {
            InputReader.parseMonths(String.valueOf(InputReader.MAX_PROJECTION_MONTHS + 1));
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
    }

    @Test
    public void testParseMonthsLettersAndDecimalsAreRejected() {
        try {
            InputReader.parseMonths("abc");
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
        try {
            InputReader.parseMonths("2.5");
            fail();
        } catch (IllegalArgumentException e) {
            // do nothing, test passes
        }
    }

    @Test
    public void testSummaryShowsClosedAccount() {
        Bank bank = new Bank();
        bank.createAccount().close();
        bank.createAccount();
        assertTrue(new AccountReport(bank).getAccountSummaries().get(0).contains("(closed)"));
        assertFalse(new AccountReport(bank).getAccountSummaries().get(1).contains("(closed)"));
    }

    @Test
    public void testFeeWithDecimalsIsExact() {
        BankAccount account = new BankAccount();
        account.deposit(0.30);
        account.collectFee(0.10);
        assertEquals(0.20, account.getBalance(), 0.0);
    }

    // Testing the list of open accounts below a minimum balance
    @Test
    public void testBelowMinimumNoAccounts() {
        assertEquals(0, new AccountReport(manager).getOpenAccountsBelow(100).size());
    }

    @Test
    public void testBelowMinimumFindsLowAccounts() {
        manager.createAccount().deposit(20);
        manager.createAccount().deposit(150);
        manager.createAccount().deposit(50);
        List<BankAccount> low = new AccountReport(manager).getOpenAccountsBelow(100);
        assertEquals(2, low.size());
        assertEquals("Account 1", low.get(0).getAccountName());
        assertEquals("Account 3", low.get(1).getAccountName());
    }

    @Test
    public void testBelowMinimumExcludesExactAmount() {
        manager.createAccount().deposit(100);
        assertEquals(0, new AccountReport(manager).getOpenAccountsBelow(100).size());
    }

    @Test
    public void testBelowMinimumIncludesDecimals() {
        manager.createAccount().deposit(99.99);
        assertEquals(1, new AccountReport(manager).getOpenAccountsBelow(100).size());
    }

    @Test
    public void testBelowMinimumExcludesClosedAccounts() {
        manager.createAccount().deposit(20);
        manager.createAccount().close();
        List<BankAccount> low = new AccountReport(manager).getOpenAccountsBelow(100);
        assertEquals(1, low.size());
        assertEquals("Account 1", low.get(0).getAccountName());
    }

    @Test
    public void testBelowMinimumIncludesFrozenAccounts() {
        BankAccount account = manager.createAccount();
        account.deposit(20);
        manager.freezeAccount(account);
        assertEquals(1, new AccountReport(manager).getOpenAccountsBelow(100).size());
    }

    @Test
    public void testBelowMinimumIncludesNegativeBalances() {
        BankAccount account = manager.createAccount();
        manager.collectFee(account, 20);
        manager.createAccount().deposit(10);
        List<BankAccount> low = new AccountReport(manager).getOpenAccountsBelow(0);
        assertEquals(1, low.size());
        assertEquals("Account 1", low.get(0).getAccountName());
    }

    // Testing admins reopening closed accounts
    @Test
    public void testReopenIsLogged() {
        BankAccount account = manager.createAccount();
        account.close();
        manager.reopenAccount(account);
        assertEquals(false, account.isClosed());
        assertEquals(1, manager.getAdminActivityLog().size());
        assertEquals("Reopened Account 1 (Account ID: " + account.getAccountId() + ").",
                manager.getAdminActivityLog().get(0));
    }

    @Test
    public void testInvalidReopenDoesNotCreateLogEntry() {
        BankAccount account = manager.createAccount();
        try {
            manager.reopenAccount(account);
            fail();
        } catch (IllegalStateException e) {
            // do nothing, test passes
        }
        assertEquals(0, manager.getAdminActivityLog().size());
    }

    @Test
    public void testReopenedAccountCountsAsOpen() {
        BankAccount account = manager.createAccount();
        account.close();
        assertEquals(0, new AccountReport(manager).getOpenAccountsBelow(100).size());
        manager.reopenAccount(account);
        assertEquals(1, new AccountReport(manager).getOpenAccountsBelow(100).size());
    }
}
