package hku.sf.service;

import hku.sf.domain.Account;
import hku.sf.domain.Repair;
import hku.sf.domain.Report;
import hku.sf.domain.SocketPoint;
import hku.sf.domain.SocketState;
import hku.sf.repo.AccountRepository;
import hku.sf.repo.ReportRepository;
import hku.sf.repo.RepairRepository;
import hku.sf.repo.SocketRepository;
import hku.sf.web.ApiException;
import hku.sf.web.Dtos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class SocketService {

    private final SocketRepository sockets;
    private final ReportRepository reports;
    private final RepairRepository repairs;
    private final AccountRepository accounts;

    @Value("${app.stale-days:30}") private int staleDays;
    @Value("${app.reports-needed:2}") private int reportsNeeded;
    @Value("${app.report-window-hours:24}") private int windowHours;
    @Value("${app.reports-per-day:10}") private int reportsPerDay;
    @Value("${app.evidence-window-hours:72}") private int evidenceWindowHours;

    public SocketService(SocketRepository sockets, ReportRepository reports, RepairRepository repairs,
                         AccountRepository accounts) {
        this.sockets = sockets;
        this.reports = reports;
        this.repairs = repairs;
        this.accounts = accounts;
    }

    public Dtos.SocketDto toDto(SocketPoint s, LocalDateTime now, long reportsToday, LocalDateTime lastReportAt) {
        Long days = Rules.daysSince(s.lastCheckedAt, now);
        return new Dtos.SocketDto(s.id, s.code, s.kind, s.state.name(), s.lastCheckedAt, days,
                Rules.isStale(s.lastCheckedAt, now, staleDays), reportsToday,
                Rules.reportsStillNeeded((int) reportsToday, reportsNeeded), lastReportAt);
    }

    Set<Long> recentlyReportedSocketIds(List<Long> socketIds, Long accountId, LocalDateTime now) {
        if (socketIds.isEmpty() || accountId == null) return Set.of();
        return new HashSet<>(reports.recentlyReportedSocketIds(socketIds, accountId, now.minusHours(windowHours)));
    }

    @Transactional
    public Dtos.ReportResult report(Long socketId, Account account, String stateText) {
        SocketPoint s = lockSocket(socketId);
        SocketState state;
        try {
            state = SocketState.valueOf(stateText == null ? "" : stateText.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ApiException("BAD_STATE", "Report working, loose or no power", 400);
        }
        if (state != SocketState.WORKING && state != SocketState.LOOSE && state != SocketState.NO_POWER) {
            throw new ApiException("BAD_STATE", "Report working, loose or no power", 400);
        }

        accounts.lockForReporting(account.id)
                .orElseThrow(() -> new ApiException("UNAUTHORISED", "Sign in to report", 401));
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        long mine = reports.countBySocketIdAndAccountIdAndCreatedAtAfter(socketId, account.id, now.minusHours(windowHours));
        if (mine > 0) {
            throw new ApiException("TOO_SOON", "You already reported this socket today", 429);
        }

        long today = reports.countByAccountIdAndCreatedAtGreaterThanEqual(account.id, now.toLocalDate().atStartOfDay());
        if (Rules.overDailyQuota(today, reportsPerDay)) {
            throw new ApiException("DAILY_CAP", "That is " + reportsPerDay + " reports today, come back tomorrow", 429);
        }

        s.lastCheckedAt = now;          // a report is a check, even when the state does not move
        Report r = new Report();
        r.socket = s;
        r.account = account;
        r.reportedState = state;
        r.createdAt = now;
        reports.save(r);

        Map<SocketState, List<Double>> evidence = evidence(socketId, now);
        SocketState winner = Rules.winningState(evidence);
        boolean flipped = winner != null && s.state != winner;
        if (flipped) {
            s.state = winner;
        }

        String message;
        if (flipped) {
            message = "State changed to " + winner.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        } else if (winner == s.state) {
            message = "Report saved. The evidence still supports the current state";
        } else {
            double support = Rules.evidenceWeight(evidence.getOrDefault(state, List.of()));
            message = support >= Rules.EVIDENCE_THRESHOLD
                    ? "Report saved. The evidence is still disputed"
                    : String.format(Locale.ROOT, "Report saved. %.1f of %.1f evidence needed to change the state",
                            support, Rules.EVIDENCE_THRESHOLD);
        }

        return new Dtos.ReportResult(toDto(s, now, 1, now), flipped, message);
    }

    @Transactional
    public Dtos.SocketDto repair(Long socketId, Account staff, String note) {
        SocketPoint s = lockSocket(socketId);
        // PostgreSQL stores this timestamp to microsecond precision.
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        LocalDateTime lastReportAt = reports.lastReportTimes(List.of(socketId)).stream()
                .map(row -> (LocalDateTime) row[1])
                .findFirst()
                .orElse(null);
        if (s.state == SocketState.REPAIRED) {
            return toDto(s, now, 0, lastReportAt);
        }
        if (note != null && note.codePointCount(0, note.length()) > 200) {
            throw new ApiException("BAD_NOTE", "The repair note can contain up to 200 characters", 400);
        }

        settle(s, now);
        Repair r = new Repair();
        r.socket = s;
        r.staff = staff;
        r.note = note;
        r.createdAt = now;
        repairs.save(r);
        s.state = SocketState.REPAIRED;
        s.lastCheckedAt = now;
        return toDto(s, now, 0, lastReportAt);
    }

    private SocketPoint lockSocket(Long socketId) {
        return sockets.findForUpdate(socketId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", "No such socket", 404));
    }

    private Map<SocketState, List<Double>> evidence(Long socketId, LocalDateTime now) {
        Map<SocketState, List<Double>> byState = new EnumMap<>(SocketState.class);
        for (ReportRepository.EvidenceRow row : reports.lastReportPerAccount(socketId, now.minusHours(evidenceWindowHours))) {
            SocketState reported = SocketState.valueOf(row.getState());
            byState.computeIfAbsent(reported, key -> new ArrayList<>())
                    .add(Rules.weight(row.getConfirmed(), row.getRefuted()));
        }
        return byState;
    }

    /**
     * Retire every unresolved report in the window and score only reports that named a fault.
     * The repository orders accounts by id so repairs of separate sockets acquire account
     * locks in the same order.
     */
    private void settle(SocketPoint s, LocalDateTime now) {
        if (s.state != SocketState.LOOSE && s.state != SocketState.NO_POWER && s.state != SocketState.BROKEN) {
            return;
        }
        for (Report r : reports.unsettled(s.id, now.minusHours(evidenceWindowHours))) {
            Rules.Settlement verdict = Rules.settlementFor(r.reportedState, s.state);
            r.settledAt = now;
            switch (verdict) {
                case CONFIRM -> accounts.addSettlements(r.account.id, 1, 0);
                case REFUTE -> accounts.addSettlements(r.account.id, 0, 1);
                case LEAVE -> { }
            }
        }
    }

    @Transactional(readOnly = true)
    public List<Dtos.QueueRow> queue() {
        LocalDateTime now = LocalDateTime.now();
        return sockets.queueByStates(List.of(SocketState.LOOSE, SocketState.NO_POWER, SocketState.BROKEN)).stream()
                .map(s -> new Dtos.QueueRow(
                        s.id,
                        s.code,
                        s.seat.room.floor.building.code,
                        s.seat.room.code,
                        s.seat.room.name,
                        s.seat.label,
                        Rules.daysSince(s.lastCheckedAt, now),
                        s.lastCheckedAt,
                        s.state.name(),
                        reports.countDistinctAccounts(s.id, s.state, now.minusDays(7))))
                .toList();
    }
}
