package tn.enicar.soc.rest_service.review;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {
	Optional<Review> findByTicket_Id(Long ticketId);
	boolean existsByTicket_Id(Long ticketId);
	List<Review> findAllByGarage_IdOrderByCreatedAtDesc(Long garageId);

	@Query("select avg(r.rating), count(r) from Review r where r.garage.id = :garageId")
	List<Object[]> summaryForGarage(@Param("garageId") Long garageId);

	@Query("select r.garage.id, avg(r.rating), count(r) from Review r where r.garage.id in :garageIds group by r.garage.id")
	List<Object[]> summaryForGarages(@Param("garageIds") Collection<Long> garageIds);

	@Query("select avg(r.rating) from Review r")
	Double averageRatingAll();
}

