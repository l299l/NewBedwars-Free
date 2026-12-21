package com.l299l.newbedwars.network;

import com.l299l.newbedwars.common.protocol.payload.ServerState;
import com.l299l.newbedwars.common.sql.ServerStatusRepo;
import com.l299l.newbedwars.config.data.sql.Database;

import java.sql.SQLException;
import java.util.logging.Logger;

public final class NetworkDatabase {
    private final Logger log;
    private final Database db;
    private boolean tableReady;
    private boolean tableWarned;

    public NetworkDatabase(Logger log) {
        this(log, Database.get(log));
    }

    NetworkDatabase(Logger log, Database db) {
        this.log = log;
        this.db = db;
    }

    public void publish(ServerState state) {
        db.submitLatest("server-status", "Writing the server status", c -> {
            if (!tableReady) {
                try {
                    ServerStatusRepo.createTable(c);
                } catch (SQLException e) {
                    if (!tableWarned) {
                        tableWarned = true;
                        log.warning("[Network] The table " + ServerStatusRepo.TABLE + " does not exist and could not be created; the server status is not written to MySQL: " + e.getMessage());
                    }
                    return;
                }
                tableReady = true;
                log.info("[Network] Connected to MySQL, writing the server status to " + ServerStatusRepo.TABLE);
            }
            ServerStatusRepo.upsert(c, state, System.currentTimeMillis());
        });
    }

    public void close(ServerState last) {
        if (last != null) publish(last);
    }
}
