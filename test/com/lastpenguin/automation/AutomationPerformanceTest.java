package com.lastpenguin.automation;

import com.lastpenguin.integration.GameOverCallbackStub;
import com.lastpenguin.integration.GamePanelStub;
import com.lastpenguin.integration.SoundStub;
import com.lastpenguin.model.*;
import com.lastpenguin.presenter.GamePresenter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suite Automation & Performance Testing untuk aplikasi desktop Java Swing + JDBC
 * The Last Penguin: Yeti Siege.
 *
 * Menguji secara otomatis dua target subsistem riil:
 * 1. Performa Game Loop (GamePresenter.update) terhadap anggaran waktu 60 FPS (16,67 ms/frame)
 *    pada 4 skenario beban entitas (5, 25, 50, 100 Yeti + 50 proyektil aktif).
 * 2. Beban dan latensi operasi basis data SQLite JDBC (batch INSERT skor & kompleks query
 *    getLeaderboardData TOP-50) pada volume 50, 200, dan 500 record terisolasi di /tmp.
 *
 * Metrik aktual dicatat ke berkas CSV untuk bukti analisis di Laporan PPPL & PDHUPL.
 */
@DisplayName("Automation & Performance Testing: Game Loop 60 FPS & SQLite JDBC Load")
public class AutomationPerformanceTest {

    private static final String CSV_OUTPUT_PATH =
        System.getProperty("automation.csv.path", "../docs/artifacts/automation_perf_metrics.csv");

    private static double percentile(long[] sortedNanos, double p) {
        if (sortedNanos.length == 0) return 0.0;
        int idx = (int) Math.ceil((p / 100.0) * sortedNanos.length) - 1;
        idx = Math.max(0, Math.min(idx, sortedNanos.length - 1));
        return sortedNanos[idx] / 1_000_000.0; // ms
    }

    private synchronized void appendMetricCsv(String scenario, int loadParam, int iterations,
                                              double avgMs, double p50Ms, double p95Ms, double p99Ms,
                                              double maxMs, double throughputOpsSec, int errors, String status) {
        try {
            File f = new File(CSV_OUTPUT_PATH);
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            boolean writeHeader = !f.exists() || f.length() == 0;
            try (PrintWriter pw = new PrintWriter(new FileWriter(f, true))) {
                if (writeHeader) {
                    pw.println("scenario,load_param,iterations,avg_ms,p50_ms,p95_ms,p99_ms,max_ms,throughput_ops_sec,errors,status");
                }
                pw.printf(java.util.Locale.US,
                    "%s,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.2f,%d,%s%n",
                    scenario, loadParam, iterations, avgMs, p50Ms, p95Ms, p99Ms, maxMs, throughputOpsSec, errors, status);
            }
        } catch (Exception e) {
            System.err.println("[AUTO-PERF] Gagal menulis CSV metrik: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("AUTO-PERF-01: Benchmark Throughput & Latensi Game Loop (5, 25, 50, 100 Yeti + 50 Proyektil)")
    void testGameLoopLatencyUnderLoad() throws Exception {
        int[] yetiLoads = { 5, 25, 50, 100 };
        int warmupTicks = 50;
        int measuredTicks = 300;
        double frameBudgetMs = 16.67;

        for (int yetiCount : yetiLoads) {
            Player player = new Player("PerfTester", 100);
            player.setGhostDuration(10_000); // cegah game over selama benchmark agar beban konstan
            GameSettings settings = new GameSettings(0, 0, GameSettings.HARD, GameSettings.OFFLINE);
            GamePanelStub viewStub = new GamePanelStub();
            SoundStub soundStub = new SoundStub();
            GamePresenter presenter = new GamePresenter(player, viewStub, settings, new GameOverCallbackStub());

            Field soundField = GamePresenter.class.getDeclaredField("soundManager");
            soundField.setAccessible(true);
            soundField.set(presenter, soundStub);

            for (int i = 0; i < yetiCount; i++) {
                presenter.getYetis().add(new Yeti((i * 37) % 700, 480 + (i % 80), 3));
            }
            for (int i = 0; i < 50; i++) {
                presenter.getProjectiles().add(new Projectile(100 + (i * 10), 100, 1, 0, Projectile.YETI_TYPE, 2));
            }

            // Warmup JVM JIT
            for (int i = 0; i < warmupTicks; i++) {
                presenter.update();
            }

            long[] durations = new long[measuredTicks];
            int errors = 0;
            long totalStart = System.nanoTime();
            for (int i = 0; i < measuredTicks; i++) {
                // Pertahankan jumlah entitas agar stabil
                while (presenter.getYetis().size() < yetiCount) {
                    presenter.getYetis().add(new Yeti(50, 500, 3));
                }
                long t0 = System.nanoTime();
                try {
                    presenter.update();
                } catch (Exception ex) {
                    errors++;
                }
                durations[i] = System.nanoTime() - t0;
            }
            long totalElapsed = System.nanoTime() - totalStart;

            Arrays.sort(durations);
            double sumMs = 0;
            for (long d : durations) sumMs += d / 1_000_000.0;
            double avgMs = sumMs / measuredTicks;
            double p50Ms = percentile(durations, 50);
            double p95Ms = percentile(durations, 95);
            double p99Ms = percentile(durations, 99);
            double maxMs = durations[measuredTicks - 1] / 1_000_000.0;
            double throughput = measuredTicks / (totalElapsed / 1_000_000_000.0);

            String status = (errors == 0 && p95Ms < frameBudgetMs) ? "PASS" : "FAIL";
            appendMetricCsv("GameLoop_Update_Yetis", yetiCount, measuredTicks,
                avgMs, p50Ms, p95Ms, p99Ms, maxMs, throughput, errors, status);

            System.out.printf(java.util.Locale.US,
                "[AUTO-PERF] GameLoop (%3d Yetis): avg=%.3f ms, p50=%.3f ms, p95=%.3f ms, p99=%.3f ms, max=%.3f ms, %.1f ticks/s%n",
                yetiCount, avgMs, p50Ms, p95Ms, p99Ms, maxMs, throughput);

            assertEquals(0, errors, "Game loop tidak boleh melempar exception pada beban " + yetiCount + " Yeti");
            assertTrue(p95Ms < frameBudgetMs,
                String.format("p95 frame latency (%.3f ms) melebihi batas 60 FPS (16.67 ms) pada %d Yeti", p95Ms, yetiCount));
        }
    }

    @Test
    @DisplayName("AUTO-PERF-02: Load Test SQLite JDBC (Insert Batch & Query Leaderboard TOP-50 pada 50, 200, 500 Record)")
    void testSqlitePersistenceAndLeaderboardLoad() throws Exception {
        Class.forName("org.sqlite.JDBC");
        Path tempDir = Files.createTempDirectory("lastpenguin-perf-db-");
        File dbFile = tempDir.resolve("test_antarctica.db").toFile();
        String jdbcUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();

        int[] rowVolumes = { 50, 200, 500 };
        int queryIterations = 30;

        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS players (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE NOT NULL);");
            stmt.execute("CREATE TABLE IF NOT EXISTS scores (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, player_id INTEGER NOT NULL, " +
                "score INTEGER NOT NULL, yeti_killed INTEGER NOT NULL, " +
                "missed_shots INTEGER DEFAULT 0, remaining_bullets INTEGER DEFAULT 0, " +
                "difficulty TEXT NOT NULL, mode TEXT NOT NULL, " +
                "played_at DATETIME DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (player_id) REFERENCES players(id));");

            int insertedSoFar = 0;
            for (int targetRows : rowVolumes) {
                int toInsert = targetRows - insertedSoFar;
                long[] insertLatencies = new long[toInsert];
                int insertErrors = 0;
                long insStart = System.nanoTime();

                for (int i = 0; i < toInsert; i++) {
                    int idx = insertedSoFar + i;
                    String uname = "player_" + (idx % 60);
                    long t0 = System.nanoTime();
                    try {
                        try (PreparedStatement ps = conn.prepareStatement("INSERT OR IGNORE INTO players (username) VALUES (?)")) {
                            ps.setString(1, uname);
                            ps.executeUpdate();
                        }
                        int pid = -1;
                        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM players WHERE username = ?")) {
                            ps.setString(1, uname);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) pid = rs.getInt("id");
                            }
                        }
                        try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO scores (player_id, score, missed_shots, remaining_bullets, yeti_killed, difficulty, mode) " +
                            "VALUES (?, ?, ?, ?, ?, 'HARD', 'OFFLINE')")) {
                            ps.setInt(1, pid);
                            ps.setInt(2, (idx * 100) % 5000 + 100);
                            ps.setInt(3, idx % 15);
                            ps.setInt(4, idx % 30);
                            ps.setInt(5, (idx % 50) + 1);
                            ps.executeUpdate();
                        }
                    } catch (SQLException ex) {
                        insertErrors++;
                    }
                    insertLatencies[i] = System.nanoTime() - t0;
                }
                long insElapsed = System.nanoTime() - insStart;
                insertedSoFar = targetRows;

                Arrays.sort(insertLatencies);
                double insSum = 0;
                for (long d : insertLatencies) insSum += d / 1_000_000.0;
                double insAvg = insSum / toInsert;
                double insThroughput = toInsert / (insElapsed / 1_000_000_000.0);

                appendMetricCsv("SQLite_SaveScore_Batch", targetRows, toInsert,
                    insAvg, percentile(insertLatencies, 50), percentile(insertLatencies, 95),
                    percentile(insertLatencies, 99), insertLatencies[toInsert - 1] / 1_000_000.0,
                    insThroughput, insertErrors, insertErrors == 0 ? "PASS" : "FAIL");

                // Query persis dari SQLiteManager.getLeaderboardData()
                String leaderboardSql =
                    "SELECT p.username, s.score as high_score, s.missed_shots, " +
                    "       (SELECT remaining_bullets FROM scores WHERE player_id = p.id AND difficulty = ? ORDER BY played_at DESC LIMIT 1) as last_bullets " +
                    "FROM scores s " +
                    "JOIN players p ON s.player_id = p.id " +
                    "INNER JOIN (" +
                    "    SELECT player_id, MAX(score) as max_score " +
                    "    FROM scores WHERE difficulty = ? GROUP BY player_id" +
                    ") m ON s.player_id = m.player_id AND s.score = m.max_score " +
                    "WHERE s.difficulty = ? " +
                    "GROUP BY p.username " +
                    "ORDER BY high_score DESC LIMIT 50";

                long[] queryLatencies = new long[queryIterations];
                int queryErrors = 0;
                int lastRowCount = 0;
                long qStart = System.nanoTime();
                for (int q = 0; q < queryIterations; q++) {
                    long t0 = System.nanoTime();
                    try (PreparedStatement ps = conn.prepareStatement(leaderboardSql)) {
                        ps.setString(1, "HARD");
                        ps.setString(2, "HARD");
                        ps.setString(3, "HARD");
                        List<Object[]> rows = new ArrayList<>();
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                rows.add(new Object[] {
                                    rs.getString("username"), rs.getInt("high_score"),
                                    rs.getInt("missed_shots"), rs.getInt("last_bullets")
                                });
                            }
                        }
                        lastRowCount = rows.size();
                    } catch (SQLException ex) {
                        queryErrors++;
                    }
                    queryLatencies[q] = System.nanoTime() - t0;
                }
                long qElapsed = System.nanoTime() - qStart;

                Arrays.sort(queryLatencies);
                double qSum = 0;
                for (long d : queryLatencies) qSum += d / 1_000_000.0;
                double qAvg = qSum / queryIterations;
                double qThroughput = queryIterations / (qElapsed / 1_000_000_000.0);

                appendMetricCsv("SQLite_Leaderboard_Query", targetRows, queryIterations,
                    qAvg, percentile(queryLatencies, 50), percentile(queryLatencies, 95),
                    percentile(queryLatencies, 99), queryLatencies[queryIterations - 1] / 1_000_000.0,
                    qThroughput, queryErrors, (queryErrors == 0 && lastRowCount > 0 && lastRowCount <= 50) ? "PASS" : "FAIL");

                System.out.printf(java.util.Locale.US,
                    "[AUTO-PERF] SQLite (%3d rows): insert avg=%.3f ms (%.1f ops/s) | leaderboard avg=%.3f ms, p95=%.3f ms (rows=%d)%n",
                    targetRows, insAvg, insThroughput, qAvg, percentile(queryLatencies, 95), lastRowCount);

                assertEquals(0, insertErrors);
                assertEquals(0, queryErrors);
                assertTrue(lastRowCount > 0 && lastRowCount <= 50, "Leaderboard harus mengembalikan 1..50 baris");
            }
        } finally {
            dbFile.delete();
            tempDir.toFile().delete();
        }
    }
}
