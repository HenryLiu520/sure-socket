package hku.sf.repo;

import hku.sf.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmailIgnoreCase(String email);

    // The daily quota is shared across sockets. Lock the account without locking its foreign keys.
    @Query(value = "select id from account where id = :id for no key update", nativeQuery = true)
    Optional<Long> lockForReporting(@Param("id") Long id);

    @Modifying
    @Query("""
           update Account a
              set a.confirmed = a.confirmed + :confirmed, a.refuted = a.refuted + :refuted
            where a.id = :id
           """)
    void addSettlements(@Param("id") Long id,
                        @Param("confirmed") int confirmed,
                        @Param("refuted") int refuted);
}
