package tn.enicar.soc.document_service;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<DocumentMetadata, String> {
	List<DocumentMetadata> findAllByOwnerIdOrderByCreatedAtDesc(Long ownerId);
}

