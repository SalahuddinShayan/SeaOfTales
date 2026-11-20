package com.seaoftales.content.repository;
import com.seaoftales.content.entity.ChapterPurchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
public interface ChapterPurchaseRepository extends JpaRepository<ChapterPurchase,Long> {
 Optional<ChapterPurchase> findByBuyerUserIdAndIdempotencyKey(Long buyerUserId,String idempotencyKey);
 Optional<ChapterPurchase> findByBuyerUserIdAndChapterId(Long buyerUserId,Long chapterId);
 Page<ChapterPurchase> findByBuyerUserIdOrderByCreatedAtDescIdDesc(Long buyerUserId, Pageable pageable);
}
