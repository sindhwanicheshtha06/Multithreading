package AirbnbWallet;

import java.util.HashMap;
import java.util.Map;

enum AccountType {
	CASH, HOLD, ESCROW, FEE_REVENUE, TAX_LIABILITY
}

enum LedgerEntryType {
	Deposit, Hold, Release, Refund, Payout, Convert
}

class Account {
	private int user_id;
	private AccountType type;
	private String currency;

	public Account(int user_id, AccountType type, String currency) {
		this.user_id = user_id;
		this.type = type;
		this.currency = currency;
	}
}

class LedgerEntry {
	private int ledger_entry_id;
	private String currency;
	private int amount;
	private String debit_id;
	private String credit_id;
	private LedgerEntryType type;
	private String bookingId;
	private String holdId;
	private String idempotencyKey;

	public LedgerEntry(LedgerEntryBuilder builder) {
		this.ledger_entry_id = builder.ledger_entry_id;
		this.currency = builder.currency;
		this.amount = builder.amount;
		this.debit_id = builder.debit_id;
		this.credit_id = builder.credit_id;
		this.type = builder.type;
		this.bookingId = builder.bookingId;
		this.holdId = builder.holdId;
		this.idempotencyKey = builder.idempotencyKey;
	}

	public static class LedgerEntryBuilder {
		private int ledger_entry_id;
		private String currency;
		private int amount;
		private String debit_id;
		private String credit_id;
		private LedgerEntryType type;
		private String bookingId;
		private String holdId;
		private String idempotencyKey;

		public LedgerEntryBuilder() {
			
			
		}

		public LedgerEntryBuilder bookingId(String bookingId) {
			this.bookingId = bookingId;
			return this;
		}

		public LedgerEntryBuilder holdId(String holdId) {
			this.holdId = holdId;
			return this;
		}
	}
}

class CurrencyService {
	Map<String, Integer> currency_fractions;

	public CurrencyService() {
		this.currency_fractions = new HashMap<>();
		this.initializeCurrencyFractions();
	}

	private void initializeCurrencyFractions() {
		this.currency_fractions.put("USD", 2);
		this.currency_fractions.put("INR", 2);
		this.currency_fractions.put("JPY", 0);
	}
}

public class WalletSystem {

	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
