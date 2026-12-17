package fr.iolabs.leaf.statistics;

import java.time.ZonedDateTime;

import org.springframework.context.ApplicationEvent;

public class LeafStatisticGatheringEvent extends ApplicationEvent {
	private static final long serialVersionUID = 3339748867382226670L;

	private StatisticsGatherer gatherer;
	private ZonedDateTime lastGathering;

	public LeafStatisticGatheringEvent(Object source, StatisticsGatherer gatherer, ZonedDateTime lastGathering) {
		super(source);
		this.gatherer = gatherer;
		this.lastGathering = lastGathering;
	}

	public StatisticsGatherer gatherer() {
		return gatherer;
	}

	public ZonedDateTime getLastGathering() {
		return lastGathering;
	}
}
