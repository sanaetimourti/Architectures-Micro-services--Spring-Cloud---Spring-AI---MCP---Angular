package org.sid.timourtisana.credit.repository;
import org.sid.timourtisana.credit.domain.TelegramAccountLink;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface TelegramAccountLinkRepository extends JpaRepository<TelegramAccountLink,Long> {
    Optional<TelegramAccountLink> findByLinkCode(String linkCode);
    Optional<TelegramAccountLink> findByTelegramChatId(String telegramChatId);
}