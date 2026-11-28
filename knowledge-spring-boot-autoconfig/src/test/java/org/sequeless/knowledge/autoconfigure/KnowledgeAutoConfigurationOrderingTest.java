package org.sequeless.knowledge.autoconfigure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.sequeless.knowledge.api.AnswerQuestion;
import org.sequeless.knowledge.spi.InferencePort;
import org.sequeless.knowledge.testkit.FakeInferencePort;
import org.sequeless.ontology.schema.api.OntologyVersion;
import org.sequeless.ontology.schema.api.Schema;
import org.sequeless.ontology.schema.spi.SchemaSource;
import org.sequeless.query.api.QueryService;
import org.sequeless.query.autoconfig.QueryAutoConfiguration;
import org.sequeless.query.autoconfig.QueryServiceAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Proves the ordering between {@link KnowledgeAutoConfiguration} and query-core's real
 * {@link QueryServiceAutoConfiguration}. The sibling context tests stub the {@link QueryService}, so they cannot
 * show this.
 *
 * <p>The context loads the released query autoconfigurations unchanged: {@link QueryAutoConfiguration} and
 * {@link QueryServiceAutoConfiguration}, then knowledge's {@link KnowledgeAutoConfiguration}. The host supplies only
 * the {@link SchemaSource}, the {@link InferencePort} and a {@link DataSource}. The DataSource points at a PostgreSQL
 * started by Testcontainers ({@code postgres:18}), because the query side's Postgres ports take one.
 *
 * <p>{@code KnowledgeAutoConfiguration} needs a {@code QueryService} bean. Its {@code afterName} asks for
 * {@code QueryServiceAutoConfiguration} to be evaluated first. The assertions check that the query service is
 * registered before {@code answerQuestion}, and that {@code AnswerQuestion} resolves.
 */
@Testcontainers
class KnowledgeAutoConfigurationOrderingTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18");

    private static final Schema SCHEMA = new Schema(
            new OntologyVersion(1), "urn:sequeless:test:knowledge-ordering", Optional.empty(), Map.of(), List.of());

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    QueryAutoConfiguration.class,
                    QueryServiceAutoConfiguration.class,
                    KnowledgeAutoConfiguration.class))
            .withBean(
                    DataSource.class,
                    () -> new DriverManagerDataSource(
                            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()))
            .withBean(SchemaSource.class, () -> tenant -> SCHEMA)
            .withBean(InferencePort.class, () -> FakeInferencePort.replying("reply"));

    @Test
    void theQueryServiceIsRegisteredBeforeAnswerQuestionAndAnswerQuestionResolves() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();

            String queryServiceBean = singleBeanName(context.getBeanNamesForType(QueryService.class), "QueryService");
            String answerQuestionBean =
                    singleBeanName(context.getBeanNamesForType(AnswerQuestion.class), "AnswerQuestion");

            List<String> registrationOrder =
                    Arrays.asList(context.getBeanFactory().getBeanDefinitionNames());
            assertThat(registrationOrder.indexOf(queryServiceBean))
                    .as("query-core's QueryServiceAutoConfiguration registers its bean first")
                    .isGreaterThanOrEqualTo(0)
                    .isLessThan(registrationOrder.indexOf(answerQuestionBean));

            assertThat(context.getBean(AnswerQuestion.class)).isNotNull();
            assertThat(context.getBean(QueryService.class)).isNotNull();
        });
    }

    private static String singleBeanName(String[] names, String type) {
        assertThat(names).as("exactly one %s bean", type).hasSize(1);
        return names[0];
    }
}
