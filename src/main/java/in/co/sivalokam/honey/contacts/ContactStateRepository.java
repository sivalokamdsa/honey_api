package in.co.sivalokam.honey.contacts;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactStateRepository extends JpaRepository<ContactState, String> {

    @EntityGraph(attributePaths = "offices")
    List<ContactState> findAllByOrderBySortOrderAsc();
}
