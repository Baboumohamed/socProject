package tn.enicar.soc.rest_service.booking;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Authoritative state machine for {@link InspectionTicket} lifecycle transitions.
 */
public final class TicketStateMachine {

	private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED = new EnumMap<>(TicketStatus.class);

	static {
		ALLOWED.put(TicketStatus.CREATED, EnumSet.of(
				TicketStatus.PENDING_SELLER_CONFIRMATION,
				TicketStatus.PENDING_ASSIGNMENT,
				TicketStatus.CANCELLED));
		ALLOWED.put(TicketStatus.PENDING_SELLER_CONFIRMATION, EnumSet.of(
				TicketStatus.PENDING_ASSIGNMENT,
				TicketStatus.REJECTED,
				TicketStatus.CANCELLED));
		ALLOWED.put(TicketStatus.PENDING_ASSIGNMENT, EnumSet.of(
				TicketStatus.ASSIGNED,
				TicketStatus.SCHEDULED,
				TicketStatus.REJECTED,
				TicketStatus.CANCELLED));
		ALLOWED.put(TicketStatus.ASSIGNED, EnumSet.of(
				TicketStatus.ACCEPTED,
				TicketStatus.SCHEDULED,
				TicketStatus.REJECTED,
				TicketStatus.CANCELLED));
		ALLOWED.put(TicketStatus.ACCEPTED, EnumSet.of(
				TicketStatus.SCHEDULED,
				TicketStatus.CANCELLED));
		ALLOWED.put(TicketStatus.SCHEDULED, EnumSet.of(
				TicketStatus.IN_PROGRESS,
				TicketStatus.CANCELLED));
		ALLOWED.put(TicketStatus.IN_PROGRESS, EnumSet.of(
				TicketStatus.COMPLETED));
		ALLOWED.put(TicketStatus.COMPLETED, EnumSet.noneOf(TicketStatus.class));
		ALLOWED.put(TicketStatus.CANCELLED, EnumSet.noneOf(TicketStatus.class));
		ALLOWED.put(TicketStatus.REJECTED, EnumSet.noneOf(TicketStatus.class));
	}

	private TicketStateMachine() {
	}

	public static boolean canTransition(TicketStatus from, TicketStatus to) {
		if (from == null || to == null) {
			return false;
		}
		return ALLOWED.getOrDefault(from, EnumSet.noneOf(TicketStatus.class)).contains(to);
	}

	public static void assertTransition(TicketStatus from, TicketStatus to) {
		if (!canTransition(from, to)) {
			throw new IllegalStateException("Invalid ticket status transition from " + from + " to " + to);
		}
	}

	public static boolean isSlotHolding(TicketStatus status) {
		return status == TicketStatus.CREATED
				|| status == TicketStatus.PENDING_SELLER_CONFIRMATION
				|| status == TicketStatus.PENDING_ASSIGNMENT
				|| status == TicketStatus.ASSIGNED
				|| status == TicketStatus.ACCEPTED
				|| status == TicketStatus.SCHEDULED
				|| status == TicketStatus.IN_PROGRESS;
	}

	public static boolean isBuyerCancellable(TicketStatus status) {
		return status == TicketStatus.CREATED
				|| status == TicketStatus.PENDING_SELLER_CONFIRMATION
				|| status == TicketStatus.PENDING_ASSIGNMENT
				|| status == TicketStatus.ASSIGNED
				|| status == TicketStatus.ACCEPTED;
	}
}

