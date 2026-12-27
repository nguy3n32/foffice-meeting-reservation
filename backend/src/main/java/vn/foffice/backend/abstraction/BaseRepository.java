package vn.foffice.backend.abstraction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.UUID;

@NoRepositoryBean
public interface BaseRepository<T extends  BaseEntity> extends JpaRepository<T, UUID> {
    /**
     * Finds a page of entities matching the given specification.
     */
    Page<T> findAll(Specification<T> spec, Pageable pageable);

    /**
     * Finds all entities matching the given specification.
     */
    List<T> findAll(Specification<T> specification);
}
