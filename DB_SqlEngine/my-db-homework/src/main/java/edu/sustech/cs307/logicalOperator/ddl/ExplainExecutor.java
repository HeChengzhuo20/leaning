package edu.sustech.cs307.logicalOperator.ddl;

import edu.sustech.cs307.logicalOperator.*;
import edu.sustech.cs307.optimizer.LogicalPlanner;
import edu.sustech.cs307.optimizer.PhysicalPlanner;
import edu.sustech.cs307.physicalOperator.PhysicalOperator;
import edu.sustech.cs307.system.DBManager;
import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;

import net.sf.jsqlparser.statement.ExplainStatement;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.update.Update;
import org.pmw.tinylog.Logger;

public class ExplainExecutor implements DMLExecutor {

    private final ExplainStatement explainStatement;
    private final DBManager dbManager;

    public ExplainExecutor(ExplainStatement explainStatement, DBManager dbManager) {
        this.explainStatement = explainStatement;
        this.dbManager = dbManager;
    }

    @Override
    public void execute() throws DBException {
        Statement innerStatement = explainStatement.getStatement();
        if (innerStatement == null) {
            Logger.info("No statement to explain.");
            return;
        }

        LogicalOperator logicalPlan = buildLogicalPlan(innerStatement);
        if (logicalPlan == null) {
            Logger.info("(no logical plan — DDL or transaction command)");
            return;
        }

        Logger.info("=== Logical Plan ===");
        Logger.info(logicalPlan.toString());

        PhysicalOperator physicalPlan = PhysicalPlanner.generateOperator(dbManager, logicalPlan);
        Logger.info("=== Physical Plan ===");
        Logger.info(physicalPlan.toString());
    }

    private LogicalOperator buildLogicalPlan(Statement stmt) throws DBException {
        if (stmt instanceof Select selectStmt) {
            return LogicalPlanner.handleSelect(dbManager, selectStmt);
        } else if (stmt instanceof Insert insertStmt) {
            return new LogicalInsertOperator(insertStmt.getTable().getName(),
                    insertStmt.getColumns(), insertStmt.getValues());
        } else if (stmt instanceof Update updateStmt) {
            LogicalOperator root = new LogicalTableScanOperator(
                    updateStmt.getTable().getName(), dbManager);
            return new LogicalUpdateOperator(root, updateStmt.getTable().getName(),
                    updateStmt.getUpdateSets(), updateStmt.getWhere());
        } else if (stmt instanceof Delete deleteStmt) {
            LogicalOperator root = new LogicalTableScanOperator(
                    deleteStmt.getTable().getName(), dbManager);
            return new LogicalDeleteOperator(root, deleteStmt.getTable().getName(),
                    deleteStmt.getWhere());
        } else {
            throw new DBException(ExceptionTypes.UnsupportedCommand(
                    "EXPLAIN " + stmt.getClass().getSimpleName()));
        }
    }
}
