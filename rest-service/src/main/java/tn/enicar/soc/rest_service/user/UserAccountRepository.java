package tn.enicar.soc.rest_service.user;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
	Optional<UserAccount> findByEmail(String email);

	boolean existsByEmail(String email);

	long countByRole(UserRole role);

	@Query("""
			select u from UserAccount u
			where (:role is null or u.role = :role)
			  and (:enabled is null or u.enabled = :enabled)
			  and (:q is null or lower(u.email) like lower(concat('%', :q, '%'))
			       or lower(coalesce(u.fullName, '')) like lower(concat('%', :q, '%')))
			order by u.id desc
			""")
	Page<UserAccount> search(
			@Param("role") UserRole role,
			@Param("enabled") Boolean enabled,
			@Param("q") String q,
			Pageable pageable);
}
