package tn.enicar.soc.rest_service.booking;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "garage_slot_locks")
public class GarageSlotLock {

	@EmbeddedId
	private GarageSlotLockId id;

	@Column(name = "ticket_id", nullable = false)
	private Long ticketId;

	protected GarageSlotLock() {
	}

	public GarageSlotLock(Long garageId, OffsetDateTime slotBucket, Long ticketId) {
		this.id = new GarageSlotLockId(garageId, slotBucket);
		this.ticketId = ticketId;
	}

	public GarageSlotLockId getId() { return id; }
	public Long getTicketId() { return ticketId; }

	@Embeddable
	public static class GarageSlotLockId implements Serializable {
		@Column(name = "garage_id", nullable = false)
		private Long garageId;

		@Column(name = "slot_bucket", nullable = false)
		private OffsetDateTime slotBucket;

		protected GarageSlotLockId() {
		}

		public GarageSlotLockId(Long garageId, OffsetDateTime slotBucket) {
			this.garageId = garageId;
			this.slotBucket = slotBucket;
		}

		public Long getGarageId() { return garageId; }
		public OffsetDateTime getSlotBucket() { return slotBucket; }

		@Override
		public boolean equals(Object o) {
			if (this == o) return true;
			if (!(o instanceof GarageSlotLockId other)) return false;
			return Objects.equals(garageId, other.garageId) && Objects.equals(slotBucket, other.slotBucket);
		}

		@Override
		public int hashCode() {
			return Objects.hash(garageId, slotBucket);
		}
	}
}

