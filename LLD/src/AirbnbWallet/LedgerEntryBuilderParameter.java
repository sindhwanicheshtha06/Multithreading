package AirbnbWallet;

public class LedgerEntryBuilderParameter {
	public int ledger_entry_id;
	public String currency;
	public int amount;
	public String debit_id;
	public String credit_id;
	public LedgerEntryType type;
	public String idempotencyKey;

	public LedgerEntryBuilderParameter(int ledger_entry_id, String currency, int amount, String debit_id,
			String credit_id, LedgerEntryType type, String idempotencyKey) {
		this.ledger_entry_id = ledger_entry_id;
		this.currency = currency;
		this.amount = amount;
		this.debit_id = debit_id;
		this.credit_id = credit_id;
		this.type = type;
		this.idempotencyKey = idempotencyKey;
	}
}