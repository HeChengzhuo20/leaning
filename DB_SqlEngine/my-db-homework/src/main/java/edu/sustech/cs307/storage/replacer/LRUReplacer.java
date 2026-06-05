package edu.sustech.cs307.storage.replacer;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Set;

public class LRUReplacer implements PageReplacer {

    private final int maxSize;
    private final Set<Integer> pinnedFrames = new HashSet<>();
    private final Set<Integer> LRUHash = new HashSet<>();
    private final LinkedList<Integer> LRUList = new LinkedList<>();

    public LRUReplacer(int numPages) {
        this.maxSize = numPages;
    }

    //移除最近使用最少的页面
    public int Victim() {
        if (LRUList.isEmpty()) {
            return -1;
        }
        int victim = LRUList.removeFirst();
        LRUHash.remove(victim);
        return victim;
    }

    //锁定页面
    public void Pin(int frameId) {
        if (pinnedFrames.contains(frameId)) {
            return;
        }
        if (LRUHash.contains(frameId)) {
            LRUList.remove((Integer) frameId);
            LRUHash.remove(frameId);
            pinnedFrames.add(frameId);
            return;
        }
        if (LRUList.size() + pinnedFrames.size() >= maxSize) {
            throw new RuntimeException("REPLACER IS FULL");
        }
        pinnedFrames.add(frameId);
    }

    public void Unpin(int frameId) {
        if (!pinnedFrames.contains(frameId)) {
            throw new RuntimeException("UNPIN PAGE NOT FOUND");
        }
        pinnedFrames.remove(frameId);
        if (!LRUHash.contains(frameId)) {
            LRUList.addLast(frameId);
            LRUHash.add(frameId);
        }
    }

    public int size() {
        return LRUList.size() + pinnedFrames.size();
    }

    @Override
    public void Reset() {
        pinnedFrames.clear();
        LRUHash.clear();
        LRUList.clear();
    }
}
