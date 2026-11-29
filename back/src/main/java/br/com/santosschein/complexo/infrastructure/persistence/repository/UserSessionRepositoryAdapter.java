package br.com.santosschein.complexo.infrastructure.persistence.repository;

import br.com.santosschein.complexo.domain.model.PageResult;
import br.com.santosschein.complexo.domain.model.SessionCloseReason;
import br.com.santosschein.complexo.domain.model.SessionSearchCriteria;
import br.com.santosschein.complexo.domain.model.SessionStatusCounts;
import br.com.santosschein.complexo.domain.model.UserSession;
import br.com.santosschein.complexo.domain.repository.UserSessionRepository;
import br.com.santosschein.complexo.infrastructure.persistence.entity.UserSessionEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class UserSessionRepositoryAdapter implements UserSessionRepository {

    private final JpaUserSessionRepository jpaUserSessionRepository;
    private final EntityManager entityManager;

    @Override
    public UserSession create(UserSession session) {
        UserSessionEntity entity = toEntity(session);
        // persist + flush: o INSERT acontece aqui, antes de o token ser emitido.
        entityManager.persist(entity);
        entityManager.flush();
        return toDomain(entity);
    }

    @Override
    public Optional<UserSession> findById(String id) {
        return jpaUserSessionRepository.findById(id).map(this::toDomain);
    }

    @Override
    public boolean closeByLogout(String id, LocalDateTime nowUtc) {
        return jpaUserSessionRepository.closeByLogout(id, nowUtc, SessionCloseReason.LOGOUT) == 1;
    }

    @Override
    public int closeExpired(LocalDateTime nowUtc) {
        return jpaUserSessionRepository.closeExpired(nowUtc, SessionCloseReason.EXPIRACAO);
    }

    @Override
    public PageResult<UserSession> search(SessionSearchCriteria criteria, int page, int size) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<UserSessionEntity> query = cb.createQuery(UserSessionEntity.class);
        Root<UserSessionEntity> root = query.from(UserSessionEntity.class);
        query.select(root)
                .where(filters(cb, root, criteria))
                .orderBy(ordering(cb, root, criteria.newestFirst()));

        List<UserSessionEntity> content = entityManager.createQuery(query)
                .setFirstResult(page * size)
                .setMaxResults(size)
                .getResultList();
        long totalElements = count(cb, criteria);
        int totalPages = (int) ((totalElements + size - 1) / size);

        return new PageResult<>(
                content.stream().map(this::toDomain).toList(),
                page,
                size,
                totalElements,
                totalPages
        );
    }

    @Override
    public SessionStatusCounts countByStatus(SessionSearchCriteria criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        SessionSearchCriteria all = criteria.withoutStatus();

        CriteriaQuery<Long> usersQuery = cb.createQuery(Long.class);
        Root<UserSessionEntity> root = usersQuery.from(UserSessionEntity.class);
        usersQuery.select(cb.countDistinct(root.get("userId"))).where(filters(cb, root, all));

        return new SessionStatusCounts(
                count(cb, all),
                count(cb, withStatus(all, UserSession.SessionStatus.EM_ABERTO)),
                count(cb, withStatus(all, UserSession.SessionStatus.LOGOUT)),
                count(cb, withStatus(all, UserSession.SessionStatus.EXPIRADA)),
                entityManager.createQuery(usersQuery).getSingleResult()
        );
    }

    private long count(CriteriaBuilder cb, SessionSearchCriteria criteria) {
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<UserSessionEntity> root = query.from(UserSessionEntity.class);
        query.select(cb.count(root)).where(filters(cb, root, criteria));
        return entityManager.createQuery(query).getSingleResult();
    }

    private static SessionSearchCriteria withStatus(SessionSearchCriteria criteria, UserSession.SessionStatus status) {
        return new SessionSearchCriteria(
                criteria.userId(),
                criteria.fromUtc(),
                criteria.toUtcExclusive(),
                status,
                criteria.newestFirst(),
                criteria.nowUtc()
        );
    }

    private static Predicate[] filters(CriteriaBuilder cb, Root<UserSessionEntity> root, SessionSearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();
        Path<LocalDateTime> loginAt = root.get("loginAt");
        predicates.add(cb.greaterThanOrEqualTo(loginAt, criteria.fromUtc()));
        predicates.add(cb.lessThan(loginAt, criteria.toUtcExclusive()));
        if (criteria.userId() != null) {
            predicates.add(cb.equal(root.get("userId"), criteria.userId()));
        }
        if (criteria.status() != null) {
            predicates.add(statusFilter(cb, root, criteria.status(), criteria.nowUtc()));
        }
        return predicates.toArray(Predicate[]::new);
    }

    /**
     * Mesma regra de {@link UserSession#statusAt(LocalDateTime)}, em SQL.
     */
    private static Predicate statusFilter(
            CriteriaBuilder cb,
            Root<UserSessionEntity> root,
            UserSession.SessionStatus status,
            LocalDateTime nowUtc
    ) {
        Path<SessionCloseReason> closeReason = root.get("closeReason");
        Path<LocalDateTime> closedAt = root.get("closedAt");
        Path<LocalDateTime> expiresAt = root.get("expiresAt");
        return switch (status) {
            case LOGOUT -> cb.equal(closeReason, SessionCloseReason.LOGOUT);
            case EM_ABERTO -> cb.and(cb.isNull(closedAt), cb.greaterThan(expiresAt, nowUtc));
            case EXPIRADA -> cb.or(
                    cb.equal(closeReason, SessionCloseReason.EXPIRACAO),
                    cb.and(cb.isNull(closedAt), cb.lessThanOrEqualTo(expiresAt, nowUtc))
            );
        };
    }

    private static List<Order> ordering(CriteriaBuilder cb, Root<UserSessionEntity> root, boolean newestFirst) {
        if (newestFirst) {
            return List.of(cb.desc(root.get("loginAt")), cb.desc(root.get("id")));
        }
        return List.of(cb.asc(root.get("loginAt")), cb.asc(root.get("id")));
    }

    private UserSession toDomain(UserSessionEntity entity) {
        return new UserSession(
                entity.getId(),
                entity.getUserId(),
                entity.getUserName(),
                entity.getDevice(),
                entity.getLoginAt(),
                entity.getExpiresAt(),
                entity.getLogoutAt(),
                entity.getClosedAt(),
                entity.getCloseReason()
        );
    }

    private UserSessionEntity toEntity(UserSession session) {
        return new UserSessionEntity(
                session.id(),
                session.userId(),
                session.userName(),
                session.device(),
                session.loginAt(),
                session.expiresAt(),
                session.logoutAt(),
                session.closedAt(),
                session.closeReason()
        );
    }
}
