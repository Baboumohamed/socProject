package tn.enicar.soc.orchestrator_service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowExecutionRepository extends JpaRepository<WorkflowExecution, String> {
	Optional<WorkflowExecution> findByIdempotencyKey(String idempotencyKey);
	List<WorkflowExecution> findAllByUserIdOrderByCreatedAtDesc(Long userId);
}
