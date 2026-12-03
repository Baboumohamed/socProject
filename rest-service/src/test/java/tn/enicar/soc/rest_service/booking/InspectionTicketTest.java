package tn.enicar.soc.rest_service.booking;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;

import tn.enicar.soc.rest_service.catalog.InspectionPackage;
import tn.enicar.soc.rest_service.garage.Garage;
import tn.enicar.soc.rest_service.vehicle.Vehicle;

class InspectionTicketTest {

	@Test
	void onlyUnassignedTicketCanBeCancelledByBuyer() {
		Vehicle vehicle = new Vehicle(null, "Test", "Car", 2020, "TEST", null, 0,
				"Petrol", "Manual", "Tunis", 36.8, 10.1);
		InspectionPackage inspectionPackage = new InspectionPackage("TEST", "Test",
				"Test package", BigDecimal.ONE, 30);
		Garage garage = new Garage(null, "Test garage", "Tunis", "000", 36.8, 10.1);
		InspectionTicket ticket = new InspectionTicket(null, vehicle, null, garage, inspectionPackage,
				OffsetDateTime.now().plusDays(1), OffsetDateTime.now());

		ticket.cancel();
		assertEquals(TicketStatus.CANCELLED, ticket.getStatus());
		assertThrows(IllegalStateException.class, ticket::cancel);
	}
}
