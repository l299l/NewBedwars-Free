package com.l299l.newbedwars.network;

import com.l299l.newbedwars.common.protocol.payload.ServerState;
import com.l299l.newbedwars.config.data.sql.Database;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class NetworkDatabaseTest {

    @Test
    void aMissingTableThatCannotBeCreatedWarnsOnceAndWritesNothing() throws Exception {
        Logger log = mock(Logger.class);
        Database db = mock(Database.class);
        Connection c = mock(Connection.class);
        Statement st = mock(Statement.class);
        when(c.createStatement()).thenReturn(st);
        when(st.executeUpdate(anyString())).thenThrow(new SQLException("denied"));
        when(c.prepareStatement(anyString())).thenThrow(new SQLException("no such table"));
        NetworkDatabase network = new NetworkDatabase(log, db);
        ArgumentCaptor<Database.Task> task = ArgumentCaptor.forClass(Database.Task.class);

        ServerState state = new ServerState("game1", "GAME", false, 0, List.of());
        network.publish(state);
        network.publish(state);
        verify(db, times(2)).submitLatest(eq("server-status"), anyString(), task.capture());
        for (Database.Task queued : task.getAllValues()) queued.run(c);

        verify(log, times(1)).warning(anyString());
    }
}
