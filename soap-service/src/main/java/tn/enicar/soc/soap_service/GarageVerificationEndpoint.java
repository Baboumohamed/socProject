package tn.enicar.soc.soap_service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.springframework.ws.soap.SoapHeaderElement;
import org.springframework.ws.soap.server.endpoint.annotation.SoapHeader;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

@Endpoint
public class GarageVerificationEndpoint {
    private static final String NAMESPACE = "http://enicar.tn/soc/garage-verification";
    private final JdbcTemplate jdbc;
    private final String internalSecret;

    public GarageVerificationEndpoint(JdbcTemplate jdbc,
                                      @Value("${soap.internal-secret:}") String internalSecret) {
        this.jdbc = jdbc;
        this.internalSecret = internalSecret;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "registerGarageVerificationRequest")
    @ResponsePayload
    @Transactional
    public Element register(@RequestPayload Element request,
                            @SoapHeader("{http://enicar.tn/soc/garage-verification}ApiKey")
                            SoapHeaderElement secret) throws Exception {
        authorize(secret);
        String id = garageId(value(request, "garageId"));
        String name = required(value(request, "name"), "name", 120);
        String address = required(value(request, "address"), "address", 255);
        String status = status(value(request, "status"));
        String notes = optional(value(request, "auditNotes"), "auditNotes", 1000);
        jdbc.update("INSERT INTO garage_verification (garage_id, name, address, status, audit_notes) VALUES (?, ?, ?, ?, ?)",
                id, name, address, status, notes);
        jdbc.update("INSERT INTO garage_verification_audit (garage_id, status, audit_notes) VALUES (?, ?, ?)",
                id, status, notes);
        return record("registerGarageVerificationResponse", find(id));
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "updateGarageVerificationRequest")
    @ResponsePayload
    @Transactional
    public Element update(@RequestPayload Element request,
                          @SoapHeader("{http://enicar.tn/soc/garage-verification}ApiKey")
                          SoapHeaderElement secret) throws Exception {
        authorize(secret);
        String id = garageId(value(request, "garageId"));
        String status = status(value(request, "status"));
        String notes = optional(value(request, "auditNotes"), "auditNotes", 1000);
        if (jdbc.update("UPDATE garage_verification SET status = ?, audit_notes = ?, updated_at = CURRENT_TIMESTAMP WHERE garage_id = ?",
                status, notes, id) == 0) {
            throw new IllegalArgumentException("Garage verification record not found");
        }
        jdbc.update("INSERT INTO garage_verification_audit (garage_id, status, audit_notes) VALUES (?, ?, ?)",
                id, status, notes);
        return record("updateGarageVerificationResponse", find(id));
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "getGarageVerificationRequest")
    @ResponsePayload
    public Element get(@RequestPayload Element request,
                       @SoapHeader("{http://enicar.tn/soc/garage-verification}ApiKey")
                       SoapHeaderElement secret) throws Exception {
        authorize(secret);
        return record("getGarageVerificationResponse", find(garageId(value(request, "garageId"))));
    }

    private void authorize(SoapHeaderElement supplied) {
        if (internalSecret.isBlank() || supplied == null
                || !MessageDigest.isEqual(internalSecret.getBytes(StandardCharsets.UTF_8),
                supplied.getText().getBytes(StandardCharsets.UTF_8))) {
            throw new SecurityException("Internal shared secret required");
        }
    }

    private GarageRecord find(String id) {
        List<GarageRecord> records = jdbc.query(
                "SELECT garage_id, name, address, status, audit_notes, registered_at, updated_at FROM garage_verification WHERE garage_id = ?",
                (rs, row) -> new GarageRecord(rs.getString("garage_id"), rs.getString("name"),
                        rs.getString("address"), rs.getString("status"), rs.getString("audit_notes"),
                        rs.getTimestamp("registered_at"), rs.getTimestamp("updated_at")), id);
        if (records.isEmpty()) throw new IllegalArgumentException("Garage verification record not found");
        GarageRecord record = records.get(0);
        record.auditHistory = jdbc.query(
                "SELECT status, audit_notes, changed_at FROM garage_verification_audit WHERE garage_id = ? ORDER BY audit_id",
                (rs, row) -> new AuditEntry(rs.getString("status"), rs.getString("audit_notes"),
                        rs.getTimestamp("changed_at")), id);
        return record;
    }

    private static String value(Element parent, String name) {
        for (Element child = firstChild(parent); child != null; child = nextElement(child)) {
            if (NAMESPACE.equals(child.getNamespaceURI()) && name.equals(child.getLocalName())) {
                return child.getTextContent();
            }
        }
        return null;
    }

    private static Element firstChild(Element parent) {
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) return element;
        }
        return null;
    }

    private static Element nextElement(Element current) {
        for (var node = current.getNextSibling(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) return element;
        }
        return null;
    }

    private static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.trim().length() > maxLength) {
            throw new IllegalArgumentException("Invalid " + field);
        }
        return value.trim();
    }

    private static String optional(String value, String field, int maxLength) {
        if (value == null) return "";
        if (value.length() > maxLength) throw new IllegalArgumentException("Invalid " + field);
        return value.trim();
    }

    private static String garageId(String value) {
        if (value == null || !value.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,63}")) {
            throw new IllegalArgumentException("Invalid garageId");
        }
        return value;
    }

    private static String status(String value) {
        if (!"PENDING".equals(value) && !"APPROVED".equals(value) && !"REJECTED".equals(value)) {
            throw new IllegalArgumentException("Invalid status");
        }
        return value;
    }

    private static Element record(String rootName, GarageRecord record) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root = document.createElementNS(NAMESPACE, rootName);
        root.setAttribute("xmlns", NAMESPACE);
        document.appendChild(root);
        append(document, root, "garageId", record.id);
        append(document, root, "name", record.name);
        append(document, root, "address", record.address);
        append(document, root, "status", record.status);
        append(document, root, "auditNotes", record.auditNotes);
        append(document, root, "registeredAt", record.registeredAt.toLocalDateTime().toString());
        append(document, root, "updatedAt", record.updatedAt.toLocalDateTime().toString());
        for (AuditEntry entry : record.auditHistory) {
            Element audit = document.createElementNS(NAMESPACE, "auditHistory");
            append(document, audit, "status", entry.status);
            append(document, audit, "auditNotes", entry.notes);
            append(document, audit, "changedAt", entry.changedAt.toLocalDateTime().toString());
            root.appendChild(audit);
        }
        return root;
    }

    private static void append(Document document, Element parent, String name, String value) {
        Element element = document.createElementNS(NAMESPACE, name);
        element.setTextContent(value);
        parent.appendChild(element);
    }

    private static class GarageRecord {
        private final String id;
        private final String name;
        private final String address;
        private final String status;
        private final String auditNotes;
        private final Timestamp registeredAt;
        private final Timestamp updatedAt;
        private List<AuditEntry> auditHistory = List.of();

        private GarageRecord(String id, String name, String address, String status, String auditNotes,
                            Timestamp registeredAt, Timestamp updatedAt) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.status = status;
            this.auditNotes = auditNotes;
            this.registeredAt = registeredAt;
            this.updatedAt = updatedAt;
        }
    }

    private record AuditEntry(String status, String notes, Timestamp changedAt) {}
}
