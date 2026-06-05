package edu.sustech.cs307.index;

import java.util.Iterator;
import java.util.Map.Entry;

import edu.sustech.cs307.record.RID;
import edu.sustech.cs307.value.Value;

/**
 * 索引接口，定义四种基于列值的查询方法，为索引感知查询优化预留。
 */
public interface Index {
    /** 等值查询：返回 key 等于 value 的第一个 RID。 */
    RID EqualTo(Value value);

    /** 小于查询：返回 key 小于 value 的条目（isEqual 控制是否包含等值）。 */
    Iterator<Entry<Value, RID>> LessThan(Value value, boolean isEqual);

    /** 大于查询：返回 key 大于 value 的条目（isEqual 控制是否包含等值）。 */
    Iterator<Entry<Value, RID>> MoreThan(Value value, boolean isEqual);

    /** 范围查询：返回 key 在 [low, high] 区间内的条目，leftEqual/rightEqual 控制边界包含。 */
    Iterator<Entry<Value, RID>> Range(Value low, Value high, boolean leftEqual, boolean rightEqual);
}
