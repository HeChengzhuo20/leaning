package edu.sustech.cs307.value;

import edu.sustech.cs307.exception.DBException;
import java.util.Comparator;

/**
 * Value 的 Comparator 适配器，将 ValueComparer.compare() 的 DBException 包装为 RuntimeException，
 * 使 Value 可用于 TreeMap 等有序集合。
 */
public class ValueComparator implements Comparator<Value> {
    @Override
    public int compare(Value v1, Value v2) {
        try {
            return ValueComparer.compare(v1, v2);
        } catch (DBException e) {
            throw new RuntimeException(e);
        }
    }
}
