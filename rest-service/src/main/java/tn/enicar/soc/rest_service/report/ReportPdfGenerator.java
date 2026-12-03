package tn.enicar.soc.rest_service.report;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

public final class ReportPdfGenerator {

	private ReportPdfGenerator() {
	}

	public static byte[] generate(InspectionReport report, List<InspectionFinding> findings,
			List<ReportAmendment> amendments) {
		try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
			PdfWriter.getInstance(doc, out);
			doc.open();

			Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(15, 23, 42));
			Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(30, 58, 138));
			Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
			Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

			Paragraph title = new Paragraph("AutoInspect Certified Vehicle Inspection Report", titleFont);
			title.setSpacingAfter(8f);
			doc.add(title);

			var ticket = report.getTicket();
			var vehicle = report.getVehicle();
			var garage = report.getGarage();

			doc.add(new Paragraph("Report ID: #" + report.getId()
					+ "   |   Ticket ID: #" + ticket.getId()
					+ "   |   Status: " + report.getStatus(), bodyFont));
			doc.add(new Paragraph("Overall Verdict: " + report.getOverallVerdict()
					+ (report.getSubmittedAt() != null ? "   |   Submitted: " + report.getSubmittedAt() : ""), bodyFont));
			doc.add(new Paragraph("Garage: " + garage.getName() + " (" + garage.getAddress() + ")", bodyFont));
			doc.add(new Paragraph("Inspector: " + safe(report.getInspectorName()), bodyFont));
			doc.add(new Paragraph("Vehicle: " + vehicle.getManufacturingYear() + " "
					+ vehicle.getMake() + " " + vehicle.getModel()
					+ " | Mileage: " + vehicle.getMileage() + " km"
					+ " | Reg: " + safe(vehicle.getRegistrationNumber())
					+ " | VIN: " + safe(vehicle.getVin()), bodyFont));

			Paragraph summaryTitle = new Paragraph("Executive Summary", sectionFont);
			summaryTitle.setSpacingBefore(12f);
			summaryTitle.setSpacingAfter(4f);
			doc.add(summaryTitle);
			doc.add(new Paragraph("Summary: " + safe(report.getSummary()), bodyFont));
			doc.add(new Paragraph("Defects: " + safe(report.getDefectsSummary()), bodyFont));
			doc.add(new Paragraph("Safety Concerns: " + safe(report.getSafetyConcerns()), bodyFont));
			doc.add(new Paragraph("Estimated Repair Cost: "
					+ (report.getEstimatedRepairCost() != null ? report.getEstimatedRepairCost() : "N/A"), bodyFont));
			doc.add(new Paragraph("Recommendations: " + safe(report.getRecommendations()), bodyFont));

			Paragraph findingsTitle = new Paragraph("Inspection Checklist Findings (13 Categories)", sectionFont);
			findingsTitle.setSpacingBefore(12f);
			findingsTitle.setSpacingAfter(6f);
			doc.add(findingsTitle);

			PdfPTable table = new PdfPTable(new float[] { 2.5f, 1.3f, 3.2f, 3.0f });
			table.setWidthPercentage(100);
			addHeaderCell(table, "Category", headerFont);
			addHeaderCell(table, "Rating", headerFont);
			addHeaderCell(table, "Observations", headerFont);
			addHeaderCell(table, "Recommendations", headerFont);

			for (InspectionFinding f : findings) {
				table.addCell(new Phrase(f.getCategoryLabel(), bodyFont));
				table.addCell(new Phrase(f.getConditionRating().name(), bodyFont));
				table.addCell(new Phrase(safe(f.getObservations() != null ? f.getObservations() : f.getDescription()), bodyFont));
				table.addCell(new Phrase(safe(f.getRecommendations()), bodyFont));
			}
			doc.add(table);

			if (!amendments.isEmpty()) {
				Paragraph amendTitle = new Paragraph("Report Amendments", sectionFont);
				amendTitle.setSpacingBefore(12f);
				amendTitle.setSpacingAfter(4f);
				doc.add(amendTitle);
				for (ReportAmendment a : amendments) {
					doc.add(new Paragraph("[" + a.getCreatedAt() + "] Verdict "
							+ safe(a.getPreviousVerdict()) + " -> " + safe(a.getNewVerdict())
							+ " | Reason: " + a.getReason()
							+ " | Changes: " + a.getChangesSummary(), bodyFont));
				}
			}

			doc.close();
			return out.toByteArray();
		} catch (Exception ex) {
			throw new IllegalStateException("Failed to generate PDF report", ex);
		}
	}

	private static void addHeaderCell(PdfPTable table, String text, Font font) {
		PdfPCell cell = new PdfPCell(new Phrase(text, font));
		cell.setBackgroundColor(new Color(30, 58, 138));
		cell.setHorizontalAlignment(Element.ALIGN_LEFT);
		cell.setPadding(5f);
		table.addCell(cell);
	}

	private static String safe(String v) {
		return (v == null || v.isBlank()) ? "N/A" : v;
	}
}

