package fr.iolabs.leaf.authentication.read;

public class AccountSearchCriteria {
	private String email;
	private AccountSearchOrder orderBy = AccountSearchOrder.FIRST_REGISTERED;
	private Integer limit;
	private Integer offset;

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public AccountSearchOrder getOrderBy() {
		return orderBy;
	}

	public void setOrderBy(AccountSearchOrder orderBy) {
		this.orderBy = orderBy != null ? orderBy : AccountSearchOrder.FIRST_REGISTERED;
	}

	public Integer getLimit() {
		return limit;
	}

	public void setLimit(Integer limit) {
		this.limit = limit;
	}

	public Integer getOffset() {
		return offset;
	}

	public void setOffset(Integer offset) {
		this.offset = offset;
	}
}
