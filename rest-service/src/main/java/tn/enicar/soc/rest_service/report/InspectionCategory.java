package tn.enicar.soc.rest_service.report;

import java.util.Arrays;

public enum InspectionCategory {
	ENGINE("Engine & Drivetrain"),
	TRANSMISSION("Transmission & Clutch"),
	BRAKES("Braking System"),
	SUSPENSION("Suspension & Steering"),
	TIRES_WHEELS("Tires & Wheels"),
	ELECTRICAL("Electrical & Battery"),
	LIGHTING("Lights & Signals"),
	BODY_CHASSIS("Body, Frame & Rust"),
	INTERIOR("Interior & Controls"),
	EXHAUST_EMISSIONS("Exhaust & Emissions"),
	COOLING_HVAC("Cooling & HVAC"),
	FLUIDS_LEAKS("Fluids & Leaks"),
	ROAD_TEST("Road Test & Safety");

	private final String label;

	InspectionCategory(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	public static InspectionCategory fromCode(String code) {
		return Arrays.stream(values())
				.filter(c -> c.name().equalsIgnoreCase(code))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown inspection category: " + code));
	}
}

