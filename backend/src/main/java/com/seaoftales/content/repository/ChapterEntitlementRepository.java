package com.seaoftales.content.repository;
import com.seaoftales.content.entity.ChapterEntitlement;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
public interface ChapterEntitlementRepository extends JpaRepository<ChapterEntitlement,Long> {
 Optional<ChapterEntitlement> findByBuyerUserIdAndChapterId(Long buyerUserId,Long chapterId);
 List<ChapterEntitlement> findByPurchaseIdIn(java.util.Collection<Long> purchaseIds);
 boolean existsByBuyerUserIdAndChapterId(Long buyerUserId,Long chapterId);
 boolean existsByChapterId(Long chapterId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from ChapterEntitlement e where e.buyerUserId=:user and e.chapterId=:chapter") Optional<ChapterEntitlement> findForUpdate(@Param("user")Long userId,@Param("chapter")Long chapterId);
 List<ChapterEntitlement> findByChapterIdOrderByIdAsc(Long chapterId);
 List<ChapterEntitlement> findByChapterIdAndIdGreaterThanOrderByIdAsc(Long chapterId,Long afterId,Pageable pageable);
}
