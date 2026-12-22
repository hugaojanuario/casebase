package dev.casebase.knowledge.domain.search.repository;

import org.springframework.jdbc.core.simple.JdbcClient;

final class VectorScan {

    private VectorScan() {
    }

    /** Without iterative scan, HNSW applies the filters after picking the neighbors and may return too few rows. */
    static void prepare(JdbcClient jdbc) {
        jdbc.sql("""
            select set_config('hnsw.iterative_scan', 'relaxed_order', true), set_config('hnsw.ef_search', '150', true)
            """).query().singleRow();
    }
}
