package com.br.obraflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;

/**
 * Usa o mesmo PostgreSQL embarcado dos ITs. Sem o initializer, o contexto tentava
 * conectar em localhost:5432 e so passava em maquinas com um PostgreSQL instalado.
 */
@SpringBootTest
@ContextConfiguration(initializers = EmbeddedPostgresInitializer.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ObraflowApplicationTests {

    @Test
    void contextLoads() {
    }

}
