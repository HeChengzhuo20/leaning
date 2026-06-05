package edu.sustech.cs307.record;

import edu.sustech.cs307.exception.DBException;
import edu.sustech.cs307.exception.ExceptionTypes;
import edu.sustech.cs307.meta.ColumnMeta;
import edu.sustech.cs307.value.Value;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.util.List;

public final class RecordEncoder {
    private RecordEncoder() {
    }

    public static ByteBuf encode(List<ColumnMeta> schema, List<Value> values) throws DBException {
        if (schema.size() != values.size()) {
            throw new DBException(ExceptionTypes.InsertColumnSizeMismatch());
        }
        ByteBuf buffer = Unpooled.buffer(recordSize(schema));
        for (int i = 0; i < schema.size(); i++) {
            ColumnMeta column = schema.get(i);
            Value value = values.get(i);
            if (value.type != column.type) {
                throw new DBException(ExceptionTypes.InsertColumnTypeMismatch());
            }
            buffer.writeBytes(value.ToByte(column.len));
        }
        return buffer;
    }

    public static int recordSize(List<ColumnMeta> schema) {
        int size = 0;
        for (ColumnMeta column : schema) {
            size += column.len;
        }
        return size;
    }
}
