package edu.sustech.cs307.record;

import java.util.Objects;

public class RID {
    public int pageNum;
    public int slotNum;

    public RID(int page_no, int slot_no) {
        this.pageNum = page_no;
        this.slotNum = slot_no;
    }

    public RID(RID rid) {
        this.pageNum = rid.pageNum;
        this.slotNum = rid.slotNum;
    }

    // deleteEntry() 通过 existing.remove(rid) 从 RID 列表中删除条目，依赖 equals 按 (pageNum, slotNum) 匹配。
    // 若未重写，默认 Object.equals 按引用比较，相同位置的 RID 也不会被移除，导致索引条目泄漏。
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RID other)) return false;
        return this.pageNum == other.pageNum && this.slotNum == other.slotNum;
    }

    @Override
    public int hashCode() {
        return Objects.hash(pageNum, slotNum);
    }

    @Override
    public String toString() {
        return "RID(" + pageNum + "," + slotNum + ")";
    }
}
