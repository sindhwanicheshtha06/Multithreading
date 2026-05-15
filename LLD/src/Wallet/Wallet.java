package Wallet;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

enum UserType {
	Guest, Host
}

enum AccountType {
	User, Escrow
}

enum TransactionType {
	Deposit, Booking, Payout, Refund,
}

class User {
	private int user_id;
	private UserType type;

	public User(int user_id, UserType type) {
		this.user_id = user_id;
		this.type = type;
	}
}

class Account {
	private UUID account_id;
	private AccountType type;
	private int user_id;
	private int balance;

	public Account(UUID account_id, AccountType type, int user_id) {
		this.account_id = account_id;
		this.type = type;
		this.user_id = user_id;
		this.balance = 0;
	}

	public void addMoney(int amount) throws Exception {
		if (this.balance + amount < 0) {
			throw new Exception("Insufficient funds to complete this transaction");
		}
		this.balance += amount;
	}

	public int getBalance() {
		return this.balance;
	}
}

class Transaction {
	private UUID transaction_id;
	private int amount;
	private int debit_account_id;
	private int credit_account_id;
	private TransactionType type;
	private int idempotency_key;

	public Transaction(UUID transaction_id, int amount, int debit_account_id, int credit_account_id,
			TransactionType type, int idempotency_key) {
		this.transaction_id = transaction_id;
		this.amount = amount;
		this.debit_account_id = debit_account_id;
		this.credit_account_id = credit_account_id;
		this.type = type;
		this.idempotency_key = idempotency_key;
	}

	public UUID getId() {
		return this.transaction_id;
	}
}

class Booking {
	private int booking_id;
	private int transaction_id;
	private int user_id;
	private int paid_amount;
	private int paid_out_amount;
	private int refunded_amount;

	public Booking(int booking_id, int transaction_id, int user_id) {
		this.booking_id = booking_id;
		this.transaction_id = transaction_id;
		this.user_id = user_id;
		this.paid_amount = 0;
		this.paid_out_amount = 0;
		this.refunded_amount = 0;
	}

	public void incPaidAmount(int amount) {
		this.paid_amount += amount;
	}

	public void incPaidoutAmount(int amount) {
		this.paid_out_amount += amount;
	}

	public boolean canWithdraw(int amount) {
		return this.paid_amount - paid_out_amount - refunded_amount >= amount;
	}

	public void incRefundedAmount(int amount) {
		this.refunded_amount += amount;
	}
}

class WalletService {
	private Map<Integer, User> users;
	private Map<Integer, Account> accounts;
	private Map<UUID, Transaction> transactions;
	private Map<Integer, Booking> bookings;
	private Map<Integer, Transaction> idempotencyMap;
	private Account platform_account;
	private final int escrow_account_id = 0;

	public WalletService() {
		this.users = new HashMap<>();
		this.accounts = new HashMap<>();
		this.transactions = new HashMap<>();
		this.bookings = new HashMap<>();
		this.platform_account = new Account(UUID.randomUUID(), AccountType.Escrow, this.escrow_account_id);
		this.idempotencyMap = new HashMap<>();
	}

	public void deposit(int account_id, int amount, int user_id, int external_account_id, int idempotency_key)
			throws Exception {
		if (this.idempotencyMap.containsKey(idempotency_key))
			return;
		if (amount < 0) {
			throw new Exception("Amount must be positive");
		}
		Account account = this.accounts.computeIfAbsent(account_id,
				k -> new Account(UUID.randomUUID(), AccountType.User, user_id));
		account.addMoney(amount);
		Transaction transaction = new Transaction(UUID.randomUUID(), amount, external_account_id, account_id,
				TransactionType.Deposit, idempotency_key);
		this.idempotencyMap.put(idempotency_key, transaction);
	}

	public void payForBooking(int booking_id, int transaction_id, int user_id, int amount, int account_id,
			int idempotency_key) throws Exception {
		if (this.idempotencyMap.containsKey(idempotency_key))
			return;
		Booking booking = this.bookings.computeIfAbsent(booking_id,
				k -> new Booking(booking_id, transaction_id, user_id));
		Account account = this.accounts.computeIfAbsent(account_id,
				k -> new Account(UUID.randomUUID(), AccountType.User, user_id));
		account.addMoney(-amount);
		this.platform_account.addMoney(amount);
		booking.incPaidAmount(amount);
		Transaction transaction = new Transaction(UUID.randomUUID(), amount, account_id, this.escrow_account_id,
				TransactionType.Booking, idempotency_key);
		this.transactions.put(transaction.getId(), transaction);
		this.idempotencyMap.put(idempotency_key, transaction);
	}

	public void refund(int booking_id, int amount, int idempotency_key, int user_acc_id) throws Exception {
		if (this.idempotencyMap.containsKey(idempotency_key))
			return;
		if (!this.bookings.containsKey(booking_id))
			throw new Exception("Invalid booking key");
		int escrowAccBalance = this.platform_account.getBalance();
		if (escrowAccBalance < amount)
			throw new Exception("Insufficient funds for refund");
		Booking booking = this.bookings.get(booking_id);
		if (!booking.canWithdraw(amount))
			throw new Exception("Invalid refund request");
		this.platform_account.addMoney(-amount);
		Account userAcc = this.accounts.computeIfAbsent(user_acc_id,
				k -> new Account(UUID.randomUUID(), AccountType.User, user_acc_id));
		userAcc.addMoney(amount);
		booking.incRefundedAmount(amount);
		Transaction transaction = new Transaction(UUID.randomUUID(), amount, this.escrow_account_id, user_acc_id,
				TransactionType.Refund, idempotency_key);
		this.idempotencyMap.put(idempotency_key, transaction);
	}

	public void payout(int idempotency_key, int payout_amount, int host_acc_id, int booking_id) throws Exception {
		if (this.idempotencyMap.containsKey(idempotency_key))
			return;
		Booking booking = this.bookings.get(booking_id);
		if (booking == null) {
			throw new Exception("Incorrect booking id");
		}
		if (!booking.canWithdraw(payout_amount))
			throw new Exception("Invalid funds for payout");
		Account hostAcc = this.accounts.computeIfAbsent(host_acc_id,
				k -> new Account(UUID.randomUUID(), AccountType.User, host_acc_id));
		this.platform_account.addMoney(-payout_amount);
		hostAcc.addMoney(payout_amount);
		booking.incPaidoutAmount(payout_amount);
		Transaction transaction = new Transaction(UUID.randomUUID(), payout_amount, this.escrow_account_id, host_acc_id,
				TransactionType.Payout, idempotency_key);
		this.idempotencyMap.put(idempotency_key, transaction);
	}

	public int getBalance(int account_id) {
		return this.accounts.get(account_id).getBalance();
	}

	public int getEscrowBalance() {
		return this.platform_account.getBalance();
	}
}

public class Wallet {

	public static void main(String[] args) {
		WalletService service = new WalletService();

		int guestAccId = 1, hostAccId = 2, bookingId = 1;

		// 1. Deposit $100 to guest
		try {
			service.deposit(guestAccId, 10000, 1, -1, 1001);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		assert service.getBalance(guestAccId) == 10000;

		// 2. Pay $60 for booking
		try {
			service.payForBooking(bookingId, 1, 1, 6000, guestAccId, 1002);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		assert service.getBalance(guestAccId) == 4000;
		assert service.getEscrowBalance() == 6000;

		// 3. Refund $10
		try {
			service.refund(bookingId, 1000, 1003, guestAccId);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		assert service.getBalance(guestAccId) == 5000;
		assert service.getEscrowBalance() == 5000;

		// 4. Payout $50 to host
		try {
			service.payout(1004, 5000, hostAccId, bookingId);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		assert service.getBalance(hostAccId) == 5000;
		assert service.getEscrowBalance() == 0;

		// 5. Idempotency test - duplicate deposit ignored
		try {
			service.deposit(guestAccId, 10000, 1, -1, 1001);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		assert service.getBalance(guestAccId) == 5000;

		// 6. Over-refund error
		try {
			service.refund(bookingId, 1000, 1005, guestAccId);
			assert false : "Should throw";
		} catch (Exception e) {
			System.out.println("Over-refund rejected: " + e.getMessage());
		}

		// Final balances
		System.out.println("Guest: $" + service.getBalance(guestAccId) / 100);
		System.out.println("Host: $" + service.getBalance(hostAccId) / 100);
		System.out.println("Escrow: $" + service.getEscrowBalance() / 100);
		System.out.println("All tests passed!");
	}

}
