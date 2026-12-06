package com.spirosoft.ozebackend.chargers.adapters.outbound.persistence;

import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerCatalog;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class JpaChargerCatalog implements ChargerCatalog {
    private final EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    public List<ChargerSummary> findAll() {
        return entityManager.createQuery("""
                select new com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary(c.id, c.name, c.timeZone)
                from Charger c order by c.name, c.id
                """, ChargerSummary.class).getResultList();
    }
}
