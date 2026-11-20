package com.seaoftales.content.repository;
import com.seaoftales.content.entity.ChapterPriceReconciliation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface ChapterPriceReconciliationRepository extends JpaRepository<ChapterPriceReconciliation,Long> {
 boolean existsByChapterIdAndStatus(Long chapterId,String status);
 boolean existsByChapterIdAndEditionVersion(Long chapterId,long editionVersion);
 boolean existsByChapterIdAndStatusIn(Long chapterId,java.util.Collection<String> statuses);
 default boolean existsUnresolvedByChapterId(Long chapterId) {
  return existsByChapterIdAndStatusIn(chapterId, java.util.List.of("PENDING", "FAILED"));
 }
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select r from ChapterPriceReconciliation r where r.status='PENDING' and (r.nextAttemptAt is null or r.nextAttemptAt <= :now) order by r.id")
 java.util.List<ChapterPriceReconciliation> lockNextPending(@Param("now") java.time.Instant now,org.springframework.data.domain.Pageable pageable);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select r from ChapterPriceReconciliation r where r.id=:id")
 java.util.Optional<ChapterPriceReconciliation> findByIdForUpdate(@Param("id") Long id);
}
