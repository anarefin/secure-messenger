package com.securemessenger.repository;

import com.securemessenger.model.Message;
import com.securemessenger.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {
    Page<Message> findByRecipient(User recipient, Pageable pageable);

    Page<Message> findBySender(User sender, Pageable pageable);
}
