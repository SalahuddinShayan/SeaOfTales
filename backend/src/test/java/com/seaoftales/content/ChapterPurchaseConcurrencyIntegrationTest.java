package com.seaoftales.content;

import com.seaoftales.content.entity.*;
import com.seaoftales.content.enums.*;
import com.seaoftales.content.repository.*;
import com.seaoftales.content.service.ChapterPurchaseService;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.wallet.dto.WalletDtos;
import com.seaoftales.wallet.enums.WalletCreditReason;
import com.seaoftales.wallet.repository.WalletLedgerRepository;
import com.seaoftales.wallet.service.AdminWalletCreditService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:chapter_purchase_concurrency;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE","spring.jpa.hibernate.ddl-auto=create-drop"})
class ChapterPurchaseConcurrencyIntegrationTest {
 @Autowired UserRepository users; @Autowired NovelRepository novels; @Autowired ChapterRepository chapters;
 @Autowired ChapterEditionRepository editions; @Autowired ChapterPurchaseRepository purchases;
 @Autowired ChapterEntitlementRepository entitlements; @Autowired ChapterPurchaseService service;
 @Autowired AdminWalletCreditService credits; @Autowired WalletLedgerRepository ledger; @Autowired JdbcTemplate jdbc;
 private Long buyerId; private Long adminId; private Long chapterId; private Long novelId;

 @Test void concurrentRetryForSameChapterCreatesOnePurchaseAndOneCharge() throws Exception {
  User admin=createUser(UserRole.ADMIN,"race-admin"); User buyer=createUser(UserRole.READER,"race-reader"); buyerId=buyer.getId();adminId=admin.getId();
  credits.credit(buyer.getId(),admin.getUsername(),new WalletDtos.AdministrativeCreditRequest(10,"seed-"+UUID.randomUUID(),WalletCreditReason.INTERNAL_TESTING,"Concurrency fixture"));
  Novel novel=new Novel();novel.setAuthorUsername("author");novel.setTitle("Race");novel.setSourceLanguage(Language.ENGLISH);novel.setStatus(NovelStatus.ONGOING);novelId=novels.saveAndFlush(novel).getId();
  Chapter chapter=new Chapter();chapter.setNovelId(novelId);chapter.setChapterNumber("1");chapter.setState(ChapterState.EDITED);chapter.setAccessState(ChapterAccessState.EARLY_ACCESS_PAYWALL);chapterId=chapters.saveAndFlush(chapter).getId();
  ChapterEdition edition=new ChapterEdition();edition.setChapterId(chapterId);edition.setTitle("Race chapter");edition.setContent("<p>"+"x".repeat(1000)+"</p>");editions.saveAndFlush(edition);
  String key="race-"+UUID.randomUUID(); CountDownLatch ready=new CountDownLatch(2);CountDownLatch go=new CountDownLatch(1);
  ExecutorService pool=Executors.newFixedThreadPool(2);
  try {
   Callable<ChapterPurchaseService.PurchaseResult> call=()->{ready.countDown();if(!go.await(5,TimeUnit.SECONDS))throw new IllegalStateException("start timeout");return service.purchase(buyer.getUsername(),chapterId,key);};
   Future<ChapterPurchaseService.PurchaseResult> one=pool.submit(call),two=pool.submit(call);
   assertTrue(ready.await(5,TimeUnit.SECONDS));go.countDown();
   assertEquals(one.get(10,TimeUnit.SECONDS).purchaseId(),two.get(10,TimeUnit.SECONDS).purchaseId());
  } finally {pool.shutdownNow();}
  assertEquals(1,purchases.count());assertEquals(1,entitlements.count());
  Long walletId=jdbc.queryForObject("SELECT id FROM wallet_accounts WHERE user_id=?",Long.class,buyerId);
  assertEquals(2,ledger.countByWalletId(walletId));
 }

 @AfterEach void clean(){
  if(chapterId!=null){jdbc.update("DELETE FROM chapter_price_adjustments WHERE chapter_id=?",chapterId);jdbc.update("DELETE FROM chapter_price_reconciliations WHERE chapter_id=?",chapterId);jdbc.update("DELETE FROM chapter_entitlements WHERE chapter_id=?",chapterId);jdbc.update("DELETE FROM chapter_purchases WHERE chapter_id=?",chapterId);jdbc.update("DELETE FROM chapter_editions WHERE chapter_id=?",chapterId);jdbc.update("DELETE FROM chapters WHERE id=?",chapterId);}
  if(novelId!=null)jdbc.update("DELETE FROM novels WHERE id=?",novelId);
  if(buyerId!=null){jdbc.update("DELETE FROM wallet_ledger_entries WHERE user_id=? OR actor_user_id=?",buyerId,adminId);jdbc.update("DELETE FROM wallet_accounts WHERE user_id=?",buyerId);jdbc.update("DELETE FROM users WHERE id=?",buyerId);}
  if(adminId!=null)jdbc.update("DELETE FROM users WHERE id=?",adminId);
 }
 private User createUser(UserRole role,String prefix){User u=new User();u.setUsername(prefix+UUID.randomUUID().toString().substring(0,8));u.setEmail(u.getUsername()+"@example.test");u.setPasswordHash("hash");u.setRole(role);return users.saveAndFlush(u);}
}
