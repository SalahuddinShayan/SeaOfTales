package com.seaoftales.contact.repository;

import com.seaoftales.contact.entity.ContactMessage;
import com.seaoftales.contact.enums.ContactMessageStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {
    Page<ContactMessage> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
    Page<ContactMessage> findByStatusOrderByCreatedAtDescIdDesc(ContactMessageStatus status, Pageable pageable);
}
