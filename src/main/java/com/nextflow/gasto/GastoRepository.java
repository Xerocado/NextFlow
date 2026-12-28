package com.nextflow.gasto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface GastoRepository extends JpaRepository<Gasto, UUID> {
    java.util.Optional<Gasto> findByIdAndEstabelecimentoId(UUID id, UUID empresa);
    Page<Gasto> findByEstabelecimentoIdAndDataOrderByCriadoEmDescIdDesc(UUID estabelecimentoId, LocalDate data, Pageable pagina);

    @Query("select coalesce(sum(g.valor), 0) from Gasto g where g.estabelecimentoId = :empresa and g.data = :data "
            + "and g.estorno.em is null")
    BigDecimal totalDoDia(@Param("empresa") UUID empresa, @Param("data") LocalDate data);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Gasto g where g.id = :id and g.estabelecimentoId = :empresa")
    java.util.Optional<Gasto> bloquear(@Param("id") UUID id, @Param("empresa") UUID empresa);
    interface TotalCategoria {
        String getCategoria();
        BigDecimal getValor();
    }

    @Query("select g.categoria as categoria, sum(g.valor) as valor from Gasto g "
            + "where g.estabelecimentoId = :empresa and g.data between :inicio and :fim and g.estorno.em is null "
            + "group by g.categoria order by sum(g.valor) desc, g.categoria")
    java.util.List<TotalCategoria> totaisPorCategoria(@Param("empresa") UUID empresa,
            @Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);
}
