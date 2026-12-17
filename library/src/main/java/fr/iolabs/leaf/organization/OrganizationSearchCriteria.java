package fr.iolabs.leaf.organization;

public class OrganizationSearchCriteria {
	private String name;
	private OrganizationSearchOrder orderBy = OrganizationSearchOrder.NAME;
	private Integer limit;
	private Integer offset;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public OrganizationSearchOrder getOrderBy() {
		return orderBy;
	}

	public void setOrderBy(OrganizationSearchOrder orderBy) {
		this.orderBy = orderBy != null ? orderBy : OrganizationSearchOrder.NAME;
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
