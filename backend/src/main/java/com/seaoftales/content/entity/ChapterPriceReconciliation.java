package com.seaoftales.content.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

/** Durable cursor for bounded, retryable per-entitlement price reconciliation. */
@Entity
@Table(name="chapter_price_reconciliations",uniqueConstraints=@UniqueConstraint(name="uk_chapter_reconciliation_version",columnNames={"chapter_id","edition_version"}),
       indexes=@Index(name="ix_chapter_reconciliation_status_retry",columnList="status,next_attempt_at,id"))
public class ChapterPriceReconciliation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="chapter_id",nullable=false,updatable=false) private Long chapterId;
    @Column(name="edition_id",nullable=false,updatable=false) private Long editionId;
    @Column(name="edition_version",nullable=false,updatable=false) private long editionVersion;
    @Column(name="content_hash",nullable=false,length=64,updatable=false) private String contentHash;
    @Column(name="new_price",nullable=false,updatable=false) private long newPrice;
    @Column(name="last_entitlement_id",nullable=false) private Long lastEntitlementId=0L;
    @Column(nullable=false,length=16) private String status="PENDING";
    // Nullable mappings preserve compatibility with existing PENDING/COMPLETED rows until migration.
    // Lifetime durable total processing attempts: committed batches plus failed batches recorded after rollback.
    @Column(name="attempt_count") private Integer attemptCount;
    @Column(name="cycle_attempt_count") private Integer cycleAttemptCount;
    @Column(name="last_failure_at") private Instant lastFailureAt;
    @Column(name="last_error",length=500) private String lastError;
    @Column(name="next_attempt_at") private Instant nextAttemptAt;
    @CreationTimestamp @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected ChapterPriceReconciliation() { }
    public ChapterPriceReconciliation(Long chapterId,Long editionId,long editionVersion,String contentHash,long newPrice){this.chapterId=chapterId;this.editionId=editionId;this.editionVersion=editionVersion;this.contentHash=contentHash;this.newPrice=newPrice;}
    public Long getId(){return id;} public Long getChapterId(){return chapterId;} public Long getEditionId(){return editionId;}
    public long getEditionVersion(){return editionVersion;} public String getContentHash(){return contentHash;} public long getNewPrice(){return newPrice;} public Long getLastEntitlementId(){return lastEntitlementId;} public String getStatus(){return status;}
    public int getAttemptCount(){return attemptCount == null ? 0 : attemptCount;}
    public int getCycleAttemptCount(){return cycleAttemptCount == null ? 0 : cycleAttemptCount;}
    public Instant getLastFailureAt(){return lastFailureAt;} public String getLastError(){return lastError;}
    public Instant getNextAttemptAt(){return nextAttemptAt;}
    public void advance(Long id){lastEntitlementId=id;} public void complete(){status="COMPLETED";}
    /** Counts a processing attempt in the batch transaction; failed batches roll this increment back. */
    public void beginAttempt() {
        attemptCount = getAttemptCount() + 1;
        // A committed batch breaks the consecutive-failure streak used for terminal retry decisions.
        cycleAttemptCount = 0;
    }
    /** Records the rolled-back failed attempt and advances the independent consecutive-failure cycle. */
    public void recordFailure(Instant now, String description, int maxAttempts, long retryDelayMillis) {
        attemptCount = getAttemptCount() + 1;
        cycleAttemptCount = getCycleAttemptCount() + 1;
        lastFailureAt = now;
        lastError = description;
        if (cycleAttemptCount >= maxAttempts) {
            status = "FAILED";
            nextAttemptAt = null;
        } else {
            status = "PENDING";
            long multiplier = 1L << Math.min(cycleAttemptCount - 1, 20);
            long delay;
            try { delay = Math.multiplyExact(retryDelayMillis, multiplier); }
            catch (ArithmeticException tooLarge) { delay = Long.MAX_VALUE; }
            try { nextAttemptAt = now.plusMillis(delay); }
            catch (java.time.DateTimeException tooLarge) { nextAttemptAt = Instant.MAX; }
        }
    }
    /** Re-opens a failed job without changing its committed cursor or lifetime processing-attempt count. */
    public void requeue() {
        if (!"FAILED".equals(status)) throw new IllegalStateException("Only terminally failed jobs can be re-queued.");
        status = "PENDING";
        cycleAttemptCount = 0;
        nextAttemptAt = null;
    }
}
