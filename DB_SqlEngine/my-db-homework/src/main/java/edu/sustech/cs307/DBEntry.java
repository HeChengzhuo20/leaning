package edu.sustech.cs307;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.logicalOperator.LogicalOperator;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.meta.MetaManager;
import edu.sustech.cs307.optimizer.LogicalPlanner;
import edu.sustech.cs307.optimizer.PhysicalPlanner;
import edu.sustech.cs307.physicalOperator.PhysicalOperator;
import edu.sustech.cs307.storage.BufferPool;
import edu.sustech.cs307.storage.DiskManager;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.system.RecordManager;
import edu.sustech.cs307.system.TransactionManager;
import edu.sustech.cs307.tuple.Tuple;

import org.apache.commons.lang3.StringUtils;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.Reference;
import org.jline.terminal.TerminalBuilder;
import org.pmw.tinylog.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class DBEntry {
    public static final String DB_NAME = "CS307-DB";
    // for now, we use 256 * 512 * 4096 bytes = 512MB as the pool size
    public static final int POOL_SIZE = 256 * 512;
    private static boolean ignoreNextEmptyLine = false;

    public static void printHelp() {
        Logger.info("Type 'exit' to exit the program.");
        Logger.info("Type 'help' to see this message again.");
    }

    public static void main(String[] args) throws DBException {
        Logger.getConfiguration().formatPattern("{date: HH:mm:ss.SSS} {level}: {message}").activate();

        Logger.info("Hello, This is CS307-DB!");
        Logger.info("Initializing...");
        DBManager dbManager = null;
        try {
            Map<String, Integer> disk_manager_meta = new HashMap<>(DiskManager.read_disk_manager_meta());
            DiskManager diskManager = new DiskManager(DB_NAME, disk_manager_meta);
            BufferPool bufferPool = new BufferPool(POOL_SIZE, diskManager);
            RecordManager recordManager = new RecordManager(diskManager, bufferPool);
            MetaManager metaManager = new MetaManager(DB_NAME + "/meta");
            dbManager = new DBManager(diskManager, bufferPool, recordManager, metaManager);
            Tuple.setDBManager(dbManager);
        } catch (DBException e) {
            Logger.error(e.getMessage());
            Logger.error("An error occurred during initializing. Exiting....");
            return;
        }

        boolean running = true;
        LineReader scanner = null;
        try {
            scanner = buildLineReader();
        } catch (IOException e) {
            Logger.error("Failed to initialize terminal: " + e.getMessage());
            return;
        }
        try {
            while (running) {
                String input = "";
                try {
                    input = scanner.readLine("CS307-DB> ");
                } catch (Exception e) {
                    Logger.error(e.getMessage());
                    Logger.error("An error occurred. Exiting....");
                }
                try {
                    for (String sql : splitSqlStatements(input)) {
                        if (sql.equalsIgnoreCase("exit")) {
                            running = false;
                            break;
                        } else if (sql.equalsIgnoreCase("help")) {
                            printHelp();
                            continue;
                        }
                        executeOneSql(dbManager, sql);
                    }
                } catch (DBException e) {
                    Logger.error(e.getMessage());
                    Logger.error("An error occurred. Please try again.");
                }
            }
        } catch (Exception e) {
            Logger.error(e.getMessage());
            if (dbManager != null) {
                dbManager.getBufferPool().FlushAllPages("");
            }
            Logger.error("Some error occurred. Exiting after persisting data...");
        }
    }

    private static LineReader buildLineReader() throws IOException {
        LineReader reader = LineReaderBuilder.builder()
                .terminal(
                        TerminalBuilder
                                .builder()
                                .dumb(true)
                                .build()
                )
                .build();
        bindSemicolonAccept(reader);
        bindEnterAccept(reader);
        return reader;
    }

    private static void bindSemicolonAccept(LineReader reader) {
        reader.getWidgets().put("accept-semicolon", () -> {
            reader.callWidget(LineReader.SELF_INSERT);
            String candidate = reader.getBuffer().toString();
            int semicolonIndex = reader.getBuffer().cursor() - 1;
            if (isStatementTerminator(candidate, semicolonIndex)) {
                ignoreNextEmptyLine = true;
                reader.callWidget(LineReader.ACCEPT_LINE);
                reader.getTerminal().writer().println();
                reader.getTerminal().flush();
            }
            return true;
        });
        var mainKeyMap = reader.getKeyMaps().get(LineReader.MAIN);
        if (mainKeyMap != null) {
            mainKeyMap.bind(new Reference("accept-semicolon"), ";");
        }
    }

    private static void bindEnterAccept(LineReader reader) {
        reader.getWidgets().put("accept-line-or-ignore-empty", () -> {
            if (reader.getBuffer().length() == 0 && ignoreNextEmptyLine) {
                ignoreNextEmptyLine = false;
                return true;
            }
            ignoreNextEmptyLine = false;
            reader.callWidget(LineReader.ACCEPT_LINE);
            return true;
        });
        var mainKeyMap = reader.getKeyMaps().get(LineReader.MAIN);
        if (mainKeyMap != null) {
            mainKeyMap.bind(new Reference("accept-line-or-ignore-empty"), "\r", "\n");
        }
    }

    static List<String> splitSqlStatements(String input) {
        ArrayList<String> statements = new ArrayList<>();
        if (input == null || input.isBlank()) {
            return statements;
        }

        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            current.append(c);

            if (c == '\'' && !inDoubleQuote) {
                if (inSingleQuote && i + 1 < input.length() && input.charAt(i + 1) == '\'') {
                    current.append(input.charAt(++i));
                    continue;
                }
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                if (inDoubleQuote && i + 1 < input.length() && input.charAt(i + 1) == '"') {
                    current.append(input.charAt(++i));
                    continue;
                }
                inDoubleQuote = !inDoubleQuote;
            } else if (c == ';' && !inSingleQuote && !inDoubleQuote) {
                addStatement(statements, current);
                current.setLength(0);
            }
        }
        addStatement(statements, current);
        return statements;
    }

    static boolean isStatementTerminator(String input, int index) {
        if (input == null || index < 0 || index >= input.length() || input.charAt(index) != ';') {
            return false;
        }

        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int i = 0; i <= index; i++) {
            char c = input.charAt(i);
            if (c == '\'' && !inDoubleQuote) {
                if (inSingleQuote && i + 1 <= index && input.charAt(i + 1) == '\'') {
                    i++;
                    continue;
                }
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                if (inDoubleQuote && i + 1 <= index && input.charAt(i + 1) == '"') {
                    i++;
                    continue;
                }
                inDoubleQuote = !inDoubleQuote;
            }
        }
        return !inSingleQuote && !inDoubleQuote;
    }

    private static void addStatement(List<String> statements, StringBuilder builder) {
        String statement = builder.toString().trim();
        while (statement.endsWith(";")) {
            statement = statement.substring(0, statement.length() - 1).trim();
        }
        if (!statement.isEmpty()) {
            statements.add(statement);
        }
    }

    private static void executeOneSql(DBManager dbManager, String sql) throws DBException {
        LogicalOperator operator = LogicalPlanner.resolveAndPlan(dbManager, sql);
        if (operator == null) {
            return;
        }
        PhysicalOperator physicalOperator = PhysicalPlanner.generateOperator(dbManager, operator);
        if (physicalOperator == null) {
            Logger.info(operator);
            return;
        }

        Logger.info(getStartEndLine(physicalOperator.outputSchema().size(), true));
        Logger.info(getHeaderString(physicalOperator.outputSchema()));
        Logger.info(getSperator(physicalOperator.outputSchema().size()));
        boolean opened = false;
        try {
            physicalOperator.Begin();
            opened = true;
            while (physicalOperator.hasNext()) {
                physicalOperator.Next();
                Tuple tuple = physicalOperator.Current();
                Logger.info(getRecordString(tuple));
                Logger.info(getSperator(physicalOperator.outputSchema().size()));
            }
        } finally {
            if (opened) {
                physicalOperator.Close();
            }
            dbManager.getBufferPool().FlushAllPages("");
        }
    }

    private static String getHeaderString(ArrayList<ColumnMeta> columnMetas) {
        StringBuilder header = new StringBuilder("|");
        for (var entry : columnMetas) {
            String tabcol = String.format("%s.%s", entry.tableName, entry.name);
            String centeredText = StringUtils.center(tabcol, 15, ' ');
            header.append(centeredText).append("|");
        }
        return header.toString();
    }

    private static String getRecordString(Tuple tuple) throws DBException {
        StringBuilder tuple_string = new StringBuilder("|");
        for (var entry : tuple.getValues()) {
            String tabCol = String.format("%s", entry);
            String centeredText = StringUtils.center(tabCol, 15, ' ');
            tuple_string.append(centeredText).append("|");
        }
        return tuple_string.toString();
    }

    private static String getSperator(int width) {
        // ───────────────
        StringBuilder line = new StringBuilder("+");
        for (int i = 0; i < width; i++) {
            line.append("───────────────");
            line.append("+");
        }
        return line.toString();
    }

    private static String getStartEndLine(int width, boolean header) {
        StringBuilder end_line;
        if (header) {
            end_line = new StringBuilder("┌");
        } else {
            end_line = new StringBuilder("└");
        }
        for (int i = 0; i < width; i++) {
            end_line.append("───────────────");
            if (header) {
                end_line.append("┐");
            } else {
                end_line.append("┘");
            }
        }
        return end_line.toString();
    }
}
