package dev.boutique.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, Long> {

    @Query("select o from OutboxMessage o where o.sentAt is null order by o.id desc")
    List<OutboxMessage> findTop100BySentAtIsNullOrderById();
}
