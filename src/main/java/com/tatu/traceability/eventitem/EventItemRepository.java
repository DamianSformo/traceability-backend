package com.tatu.traceability.eventitem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventItemRepository extends JpaRepository<EventItem, Long> {

    List<EventItem> findByEventId(Long eventId);

    List<EventItem> findByItemId(Long itemId);
}
