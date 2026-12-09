package io.gitee.dqcer.mcdull.framework.scheduler.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerTableGuardTest {

    private final SchedulerAutoConfiguration configuration = new SchedulerAutoConfiguration();

    private DataSource dataSource;
    private DatabaseMetaData metaData;
    private ResultSet resultSet;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        metaData = mock(DatabaseMetaData.class);
        resultSet = mock(ResultSet.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getTables(any(), any(), anyString(), any())).thenReturn(resultSet);
    }

    @Test
    void existingTableReturnsNormally() throws Exception {
        when(resultSet.next()).thenReturn(true);

        assertDoesNotThrow(() -> configuration.assertTableExists(dataSource, "scheduled_tasks"));
    }

    @Test
    void missingTableThrowsWithReleaseHint() throws Exception {
        when(resultSet.next()).thenReturn(false);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> configuration.assertTableExists(dataSource, "scheduled_tasks"));
        assertTrue(ex.getMessage().contains("scheduled_tasks"));
        assertTrue(ex.getMessage().contains("release"));
    }

    @Test
    void metaDataFailureThrows() throws Exception {
        doThrow(new SQLException("meta failed")).when(metaData).getTables(any(), any(), anyString(), any());

        assertThrows(IllegalStateException.class,
                () -> configuration.assertTableExists(dataSource, "scheduled_tasks"));
    }
}
