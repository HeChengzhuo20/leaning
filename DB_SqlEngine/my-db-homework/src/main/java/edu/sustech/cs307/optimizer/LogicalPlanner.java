package edu.sustech.cs307.optimizer;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserManager;
import net.sf.jsqlparser.parser.JSqlParser;
import net.sf.jsqlparser.statement.Commit;
import net.sf.jsqlparser.statement.ExplainStatement;
import net.sf.jsqlparser.statement.ShowStatement;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.*;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.create.table.CreateTable;
import net.sf.jsqlparser.expression.Function;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.select.AllColumns;
import net.sf.jsqlparser.statement.select.OrderByElement;
import net.sf.jsqlparser.statement.select.GroupByElement;

import edu.sustech.cs307.exception.ExceptionTypes;
import edu.sustech.cs307.logicalOperator.*;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.physicalOperator.PhysicalOperator;
import edu.sustech.cs307.optimizer.PhysicalPlanner;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.value.ValueType;
import edu.sustech.cs307.logicalOperator.ddl.CreateTableExecutor;
import edu.sustech.cs307.logicalOperator.ddl.ExplainExecutor;
import edu.sustech.cs307.logicalOperator.ddl.ShowDatabaseExecutor;
import edu.sustech.cs307.exception.DBException;
import org.pmw.tinylog.Logger;

public class LogicalPlanner {
    // JSqlParser 不识别的事务控制命令，正则截获
    private static final Pattern BEGIN_PATTERN = Pattern.compile("(?i)^BEGIN(?:\\s+(?:WORK|TRANSACTION))?$");
    private static final Pattern START_TRANSACTION_PATTERN = Pattern.compile("(?i)^START\\s+TRANSACTION$");
    private static final Pattern ROLLBACK_PATTERN = Pattern.compile("(?i)^ROLLBACK$");
    private static final Pattern SAVEPOINT_PATTERN =
            Pattern.compile("(?i)^SAVEPOINT\\s+([A-Za-z_][A-Za-z0-9_]*)$");
    private static final Pattern ROLLBACK_TO_SAVEPOINT_PATTERN =
            Pattern.compile("(?i)^ROLLBACK\\s+TO\\s+SAVEPOINT\\s+([A-Za-z_][A-Za-z0-9_]*)$");
    private static final Pattern RELEASE_SAVEPOINT_PATTERN =
            Pattern.compile("(?i)^RELEASE(?:\\s+SAVEPOINT)?\\s+([A-Za-z_][A-Za-z0-9_]*)$");
    private static final Pattern SHOW_TABLES_PATTERN =
            Pattern.compile("(?i)^SHOW\\s+TABLES(?:\\s*;?)?$");
    private static final Pattern DESCRIBE_PATTERN =
            Pattern.compile("(?i)^(?:DESCRIBE|DESC)\\s+([A-Za-z_][A-Za-z0-9_]*)$");
    private static final Pattern EXPLAIN_DML_PATTERN =
            Pattern.compile("(?i)^EXPLAIN\\s+(DELETE|UPDATE|INSERT)\\s+.+$");
    private static final Pattern DROP_TABLE_PATTERN =
            Pattern.compile("(?i)^DROP\\s+TABLE\\s+(?:IF\\s+EXISTS\\s+)?([A-Za-z_][A-Za-z0-9_]*)$");
    private static final Pattern ALTER_ADD_COLUMN_PATTERN =
            Pattern.compile("(?i)^ALTER\\s+TABLE\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+ADD\\s+(?:COLUMN\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s+(INT|CHAR|FLOAT|int|char|float)$");
    private static final Pattern ALTER_DROP_COLUMN_PATTERN =
            Pattern.compile("(?i)^ALTER\\s+TABLE\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+DROP\\s+(?:COLUMN\\s+)?([A-Za-z_][A-Za-z0-9_]*)$");
    // JSqlParser 不支持 CREATE/DROP INDEX，用正则匹配
    // group(1)=索引名, group(2)=表名, group(3)=列名
    private static final Pattern CREATE_INDEX_PATTERN =
            Pattern.compile("(?i)^CREATE\\s+INDEX\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+ON\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\(\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*\\)$");
    // group(1)=索引名, group(2)=表名
    private static final Pattern DROP_INDEX_PATTERN =
            Pattern.compile("(?i)^DROP\\s+INDEX\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+ON\\s+([A-Za-z_][A-Za-z0-9_]*)$");
    // 省略 ON tableName 的简化写法: "DROP INDEX indexName"
    // group(1)=索引名
    private static final Pattern DROP_INDEX_SIMPLE_PATTERN =
            Pattern.compile("(?i)^DROP\\s+INDEX\\s+([A-Za-z_][A-Za-z0-9_]*)$");

    public static LogicalOperator resolveAndPlan(DBManager dbManager, String sql) throws DBException {
        if (sql == null || sql.isBlank()) {
            return null;
        }
        if (handleManualTransactionCommand(dbManager, sql)) {
            return null;
        }
        JSqlParser parser = new CCJSqlParserManager();
        Statement stmt = null;
        try {
            stmt = parser.parse(new StringReader(sql));
        } catch (JSQLParserException e) {
            throw new DBException(ExceptionTypes.InvalidSQL(sql, e.getMessage()));
        }
        LogicalOperator operator = null;
        if (stmt instanceof Select selectStmt) {
            operator = handleSelect(dbManager, selectStmt);
        } else if (stmt instanceof Insert insertStmt) {
            operator = handleInsert(dbManager, insertStmt);
        } else if (stmt instanceof Update updateStmt) {
            operator = handleUpdate(dbManager, updateStmt);
        } else if (stmt instanceof Delete deleteStmt) {
            operator = handleDelete(dbManager, deleteStmt);
        // COMMIT 是标准 SQL 关键字，JSqlParser 可解析，不走上面正则
        } else if (stmt instanceof Commit) {
            dbManager.commitTransaction();
            return null;
        }
        else if (stmt instanceof CreateTable createTableStmt) {
            CreateTableExecutor createTable = new CreateTableExecutor(createTableStmt, dbManager, sql);
            createTable.execute();
            return null;
        } else if (stmt instanceof ExplainStatement explainStatement) {
            ExplainExecutor explainExecutor = new ExplainExecutor(explainStatement, dbManager);
            explainExecutor.execute();
            return null;
        } else if (stmt instanceof ShowStatement showStatement) {
            ShowDatabaseExecutor showDatabaseExecutor = new ShowDatabaseExecutor(showStatement, dbManager);
            showDatabaseExecutor.execute();
            return null;
        } else if (stmt instanceof Drop dropStmt) {
            if ("TABLE".equalsIgnoreCase(dropStmt.getType())) {
                String tableName = dropStmt.getName().getName();
                dbManager.dropTable(tableName, dropStmt.isIfExists());
            } else {
                throw new DBException(ExceptionTypes.UnsupportedCommand("DROP " + dropStmt.getType()));
            }
            return null;
        } else {
            throw new DBException(ExceptionTypes.UnsupportedCommand((stmt.toString())));
        }
        return operator;
    }


    public static LogicalOperator handleSelect(DBManager dbManager, Select selectStmt) throws DBException {
        PlainSelect plainSelect = selectStmt.getPlainSelect();
        if (plainSelect.getFromItem() == null) {
            throw new DBException(ExceptionTypes.UnsupportedCommand((plainSelect.toString())));
        }
        String tableName = plainSelect.getFromItem().toString();
        LogicalOperator root = new LogicalTableScanOperator(tableName, dbManager);

        int depth = 0;
        if (plainSelect.getJoins() != null) {
            for (Join join : plainSelect.getJoins()) {
                root = new LogicalJoinOperator(
                        root,
                        new LogicalTableScanOperator(join.getRightItem().toString(), dbManager),
                        join.getOnExpressions(),
                        depth);
                depth += 1;
            }
        }

        if (plainSelect.getWhere() != null) {
            root = new LogicalFilterOperator(root, plainSelect.getWhere());
        }

        // Check for GROUP BY
        GroupByElement groupBy = plainSelect.getGroupBy();
        if (groupBy != null && groupBy.getGroupByExpressions() != null
                && !groupBy.getGroupByExpressions().isEmpty()) {
            root = buildGroupBy(root, plainSelect, tableName);
        } else if (isAggregateQuery(plainSelect)) {
            // Simple aggregation without GROUP BY
            root = buildAggregate(root, plainSelect, tableName);
        } else {
            root = new LogicalProjectOperator(root, plainSelect.getSelectItems());
        }

        // ORDER BY wraps everything
        List<OrderByElement> orderBy = plainSelect.getOrderByElements();
        if (orderBy != null && !orderBy.isEmpty()) {
            root = buildOrderBy(root, orderBy, tableName);
        }

        return root;
    }

    private static boolean isAggregateQuery(PlainSelect plainSelect) {
        var items = plainSelect.getSelectItems();
        if (items == null || items.size() != 1) return false;
        var item = items.get(0);
        if (item.getExpression() instanceof Function f) {
            String name = f.getName().toUpperCase();
            return "COUNT".equals(name) || "MAX".equals(name) || "MIN".equals(name);
        }
        return false;
    }

    private static String getAggColumn(Function func) {
        var params = func.getParameters();
        if (params == null || params.getExpressions().isEmpty()) return "*";
        var expr = params.getExpressions().get(0);
        if (expr instanceof AllColumns) return "*";
        return expr.toString();
    }

    private static LogicalOperator buildAggregate(LogicalOperator root,
            PlainSelect plainSelect, String tableName) {
        var item = plainSelect.getSelectItems().get(0);
        Function func = (Function) item.getExpression();
        return new LogicalAggregateOperator(root, func.getName(),
                getAggColumn(func), tableName);
    }

    private static LogicalOperator buildGroupBy(LogicalOperator root,
            PlainSelect plainSelect, String tableName) throws DBException {
        GroupByElement groupBy = plainSelect.getGroupBy();
        List<String> groupByColumns = new ArrayList<>();
        for (var expr : groupBy.getGroupByExpressions()) {
            groupByColumns.add(expr.toString());
        }

        List<String> aggFuncs = new ArrayList<>();
        List<String> aggColumns = new ArrayList<>();
        var items = plainSelect.getSelectItems();
        if (items != null) {
            for (var item : items) {
                if (item.getExpression() instanceof Function f) {
                    String name = f.getName().toUpperCase();
                    if ("COUNT".equals(name) || "MAX".equals(name) || "MIN".equals(name)) {
                        aggFuncs.add(name);
                        aggColumns.add(getAggColumn(f));
                    }
                }
            }
        }
        // If no explicit aggregates, default to COUNT(*)
        if (aggFuncs.isEmpty()) {
            aggFuncs.add("COUNT");
            aggColumns.add("*");
        }

        return new LogicalGroupByOperator(root, groupByColumns, aggFuncs, aggColumns, tableName);
    }

    private static LogicalOperator buildOrderBy(LogicalOperator root,
            List<OrderByElement> orderBy, String tableName) {
        List<edu.sustech.cs307.meta.TabCol> sortColumns = new ArrayList<>();
        List<Boolean> ascending = new ArrayList<>();
        for (var elem : orderBy) {
            if (elem.getExpression() instanceof Column column) {
                sortColumns.add(new edu.sustech.cs307.meta.TabCol(column.getTableName(), column.getColumnName()));
            } else {
                sortColumns.add(new edu.sustech.cs307.meta.TabCol(null, elem.getExpression().toString()));
            }
            ascending.add(elem.isAsc());
        }
        return new LogicalSortOperator(root, sortColumns, ascending, tableName);
    }

    private static LogicalOperator handleInsert(DBManager dbManager, Insert insertStmt) {
        return new LogicalInsertOperator(insertStmt.getTable().getName(), insertStmt.getColumns(),
                insertStmt.getValues());
    }

    private static LogicalOperator handleUpdate(DBManager dbManager, Update updateStmt) throws DBException {
        LogicalOperator root = new LogicalTableScanOperator(updateStmt.getTable().getName(), dbManager);
        return new LogicalUpdateOperator(root, updateStmt.getTable().getName(), updateStmt.getUpdateSets(),
                updateStmt.getWhere());
    }

    private static LogicalOperator handleDelete(DBManager dbManager, Delete deleteStmt) throws DBException {
        LogicalOperator root = new LogicalTableScanOperator(deleteStmt.getTable().getName(), dbManager);
        return new LogicalDeleteOperator(root, deleteStmt.getTable().getName(), deleteStmt.getWhere());
    }
    private static ColumnMeta createColumnMeta(String tableName, String colName, String colType) {
        ValueType type;
        int len;
        switch (colType) {
            case "int":
                type = ValueType.INTEGER;
                len = 8;
                break;
            case "char":
                type = ValueType.CHAR;
                len = 64;
                break;
            case "float":
                type = ValueType.FLOAT;
                len = 8;
                break;
            default:
                type = ValueType.INTEGER;
                len = 8;
        }
        return new ColumnMeta(tableName, colName, type, len, 0);
    }

    /** 规范化 SQL：去首尾空白和末尾分号，统一正则匹配的输入格式 */
    private static String normalizeSql(String sql) {
        String normalizedSql = sql == null ? "" : sql.trim();
        while (normalizedSql.endsWith(";")) {
            normalizedSql = normalizedSql.substring(0, normalizedSql.length() - 1).trim();
        }
        return normalizedSql;
    }

    private static void showExplainPlan(DBManager dbManager, String innerSql) throws DBException {
        JSqlParser parser = new CCJSqlParserManager();
        Statement stmt;
        try {
            stmt = parser.parse(new StringReader(innerSql));
        } catch (JSQLParserException e) {
            throw new DBException(ExceptionTypes.InvalidSQL(innerSql, e.getMessage()));
        }
        LogicalOperator logicalPlan = resolveAndPlan(dbManager, innerSql);
        if (logicalPlan == null) {
            Logger.info("(no logical plan)");
            return;
        }
        Logger.info("=== Logical Plan ===");
        Logger.info(logicalPlan.toString());
        PhysicalOperator physicalPlan = PhysicalPlanner.generateOperator(dbManager, logicalPlan);
        Logger.info("=== Physical Plan ===");
        Logger.info(physicalPlan.toString());
    }

    /**
     * 处理事务控制命令（JSqlParser 不支持 BEGIN/SAVEPOINT 等，正则截获直接执行）。
     * COMMIT 例外 —— 是标准 SQL，由 JSqlParser 处理。
     * @return true 表示已处理，上层应返回 null（无物理执行计划）
     */
    private static boolean handleManualTransactionCommand(DBManager dbManager, String sql) throws DBException {
        String normalizedSql = normalizeSql(sql);

        if (BEGIN_PATTERN.matcher(normalizedSql).matches() || START_TRANSACTION_PATTERN.matcher(normalizedSql).matches()) {
            dbManager.beginTransaction();
            return true;
        }

        if (ROLLBACK_PATTERN.matcher(normalizedSql).matches()) {
            dbManager.getTransactionManager().rollback();
            return true;
        }

        Matcher savepointMatcher = SAVEPOINT_PATTERN.matcher(normalizedSql);
        if (savepointMatcher.matches()) {
            dbManager.getTransactionManager().savepoint(savepointMatcher.group(1));
            return true;
        }

        Matcher rollbackToMatcher = ROLLBACK_TO_SAVEPOINT_PATTERN.matcher(normalizedSql);
        if (rollbackToMatcher.matches()) {
            dbManager.getTransactionManager().rollbackToSavepoint(rollbackToMatcher.group(1));
            return true;
        }

        Matcher releaseMatcher = RELEASE_SAVEPOINT_PATTERN.matcher(normalizedSql);
        if (releaseMatcher.matches()) {
            dbManager.getTransactionManager().releaseSavepoint(releaseMatcher.group(1));
            return true;
        }

        if (SHOW_TABLES_PATTERN.matcher(normalizedSql).matches()) {
            dbManager.showTables();
            return true;
        }

        if (EXPLAIN_DML_PATTERN.matcher(normalizedSql).matches()) {
            String innerSql = normalizedSql.replaceFirst("(?i)^EXPLAIN\\s+", "");
            showExplainPlan(dbManager, innerSql);
            return true;
        }

        Matcher describeMatcher = DESCRIBE_PATTERN.matcher(normalizedSql);
        if (describeMatcher.matches()) {
            dbManager.descTable(describeMatcher.group(1));
            return true;
        }

        Matcher dropTableMatcher = DROP_TABLE_PATTERN.matcher(normalizedSql);
        if (dropTableMatcher.matches()) {
            boolean ifExists = normalizedSql.matches("(?i).*IF\\s+EXISTS.*");
            dbManager.dropTable(dropTableMatcher.group(1), ifExists);
            return true;
        }

        Matcher alterAddMatcher = ALTER_ADD_COLUMN_PATTERN.matcher(normalizedSql);
        if (alterAddMatcher.matches()) {
            String tableName = alterAddMatcher.group(1);
            String colName = alterAddMatcher.group(2);
            String colType = alterAddMatcher.group(3).toLowerCase();
            var columnMeta = createColumnMeta(tableName, colName, colType);
            dbManager.addColumn(tableName, columnMeta);
            return true;
        }

        Matcher alterDropMatcher = ALTER_DROP_COLUMN_PATTERN.matcher(normalizedSql);
        if (alterDropMatcher.matches()) {
            dbManager.dropColumn(alterDropMatcher.group(1), alterDropMatcher.group(2));
            return true;
        }

        // 匹配 CREATE INDEX indexName ON tableName (columnName)
        // 正则捕获组: group(1)=索引名, group(2)=表名, group(3)=列名
        Matcher createIndexMatcher = CREATE_INDEX_PATTERN.matcher(normalizedSql);
        if (createIndexMatcher.matches()) {
            dbManager.createIndex(createIndexMatcher.group(2), createIndexMatcher.group(1), createIndexMatcher.group(3));
            return true;
        }

        // 匹配 DROP INDEX indexName ON tableName（完整写法，优先匹配）
        // 正则捕获组: group(1)=索引名, group(2)=表名
        Matcher dropIndexMatcher = DROP_INDEX_PATTERN.matcher(normalizedSql);
        if (dropIndexMatcher.matches()) {
            dbManager.dropIndex(dropIndexMatcher.group(2), dropIndexMatcher.group(1));
            return true;
        }

        // 匹配 DROP INDEX indexName（简化写法，省略 ON tableName，作为回退方案）
        // 正则捕获组: group(1)=索引名
        Matcher dropIndexSimpleMatcher = DROP_INDEX_SIMPLE_PATTERN.matcher(normalizedSql);
        if (dropIndexSimpleMatcher.matches()) {
            dbManager.dropIndex(dropIndexSimpleMatcher.group(1));
            return true;
        }

        return false;
    }


}
