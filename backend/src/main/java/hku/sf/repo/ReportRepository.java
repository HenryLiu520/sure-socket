package hku.sf.repo;

import hku.sf.domain.Report;
import hku.sf.domain.SocketState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    interface EvidenceRow {
        String getState();
        int getConfirmed();
        int getRefuted();
    }

    long countBySocketIdAndAccountIdAndCreatedAtAfter(Long socketId, Long accountId, LocalDateTime since);

    long countByAccountIdAndCreatedAtGreaterThanEqual(Long accountId, LocalDateTime since);

    /**
     * The latest unresolved report per account, with the current reputation counters.
     */
    @Query(value = """
           select distinct on (r.account_id) r.reported_state as state, a.confirmed, a.refuted
             from report r
             join account a on a.id = r.account_id
            where r.socket_id = :socketId and r.created_at > :since
              and r.settled_at is null
            order by r.account_id, r.created_at desc, r.id desc
           """, nativeQuery = true)
    List<EvidenceRow> lastReportPerAccount(@Param("socketId") Long socketId,
                                           @Param("since") LocalDateTime since);

    @Query("""
           select r.socket.id, max(r.createdAt) from Report r
           where r.socket.id in :socketIds
           group by r.socket.id
           """)
    List<Object[]> lastReportTimes(@Param("socketIds") List<Long> socketIds);

    @Query("""
           select distinct r.socket.id from Report r
           where r.socket.id in :socketIds and r.account.id = :accountId and r.createdAt > :since
           """)
    List<Long> recentlyReportedSocketIds(@Param("socketIds") List<Long> socketIds,
                                         @Param("accountId") Long accountId,
                                         @Param("since") LocalDateTime since);

    /** Rows a repair may still judge: inside the window and never settled before. */
    @Query("""
           select r from Report r
           where r.socket.id = :socketId and r.createdAt > :since and r.settledAt is null
           order by r.account.id, r.createdAt desc, r.id desc
           """)
    List<Report> unsettled(@Param("socketId") Long socketId,
                           @Param("since") LocalDateTime since);

    @Query("""
           select count(distinct r.account.id) from Report r
           where r.socket.id = :socketId and r.reportedState = :state and r.createdAt > :since
             and r.settledAt is null
           """)
    long countDistinctAccounts(@Param("socketId") Long socketId,
                               @Param("state") SocketState state,
                               @Param("since") LocalDateTime since);
}
