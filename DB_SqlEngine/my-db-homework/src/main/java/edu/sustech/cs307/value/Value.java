package edu.sustech.cs307.value;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;

public class Value {
    public Object value;
    public ValueType type;
    public static final int INT_SIZE = 8;
    public static final int FLOAT_SIZE = 8;
    public static final int CHAR_SIZE = 64;

    public Value(Object value, ValueType type) {
        this.value = value;
        this.type = type;
    }

    public Value(Long value) {
        this.value = value;
        type = ValueType.INTEGER;
    }

    public Value(Double value) {
        this.value = value;
        type = ValueType.FLOAT;
    }

    public Value(String value) {
        this.value = value;
        type = ValueType.CHAR;
    }

    /** 将当前值转换为字节数组（按类型区分编码方式）。 */
    public byte[] ToByte() {
        return switch (type) {
            case INTEGER -> {
                ByteBuffer buffer1 = ByteBuffer.allocate(8);
                buffer1.putLong((long) value);
                yield buffer1.array();
            }
            case FLOAT -> {
                ByteBuffer buffer2 = ByteBuffer.allocate(8);
                buffer2.putDouble((double) value);
                yield buffer2.array();
            }
            case CHAR -> {
                yield ((String) value).getBytes(StandardCharsets.UTF_8);
            }
            default -> throw new RuntimeException("Unsupported value type: " + type);
        };
    }

    public byte[] ToByte(int targetLength) {
        byte[] raw = ToByte();
        if (raw.length == targetLength) {
            return raw;
        }
        if (raw.length > targetLength) {
            return Arrays.copyOf(raw, targetLength);
        }
        byte[] padded = new byte[targetLength];
        System.arraycopy(raw, 0, padded, 0, raw.length);
        return padded;
    }

    /** 从字节数组和值类型创建 Value 对象。 */
    public static Value FromByte(byte[] bytes, ValueType type) {
        return switch (type) {
            case INTEGER -> {
                ByteBuffer buffer1 = ByteBuffer.wrap(bytes);
                yield new Value(buffer1.getLong());
            }
            case FLOAT -> {
                ByteBuffer buffer2 = ByteBuffer.wrap(bytes);
                yield new Value(buffer2.getDouble());
            }
            case CHAR -> {
                String s;
                if (bytes.length >= Integer.BYTES) {
                    int length = ByteBuffer.wrap(bytes).getInt();
                    if (length >= 0 && length <= bytes.length - Integer.BYTES) {
                        s = new String(bytes, Integer.BYTES, length, StandardCharsets.UTF_8);
                        yield new Value(s);
                    }
                }
                int end = bytes.length;
                while (end > 0 && bytes[end - 1] == 0) {
                    end--;
                }
                s = new String(bytes, 0, end, StandardCharsets.UTF_8);
                yield new Value(s);
            }
            default -> throw new RuntimeException("Unsupported value type: " + type);
        };

    }

    @Override
    public String toString() {
        switch (type) {
            case INTEGER, FLOAT ->{
                return this.value.toString();
            }
            case CHAR -> {
                return (String) this.value;
            }
            default -> throw new RuntimeException("Unsupported value type: " + type);
        }
    }

    // BPlusTree 使用 Value 作为键，需要 equals 进行查找匹配，hashCode 保证 HashMap 兼容。
    // 若未重写，值相同但对象不同的 Value 会被视为不同键，导致索引查找/更新失败。
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Value other)) return false;
        if (this.type != other.type) return false;
        return Objects.equals(this.value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, value);
    }
}
