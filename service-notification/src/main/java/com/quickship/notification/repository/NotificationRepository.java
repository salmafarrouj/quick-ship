package com.quickship.notification.repository;

import com.quickship.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByOrderByDateCreationDesc();

    List<Notification> findByCustomerIdOrderByDateCreationDesc(Long customerId);
}