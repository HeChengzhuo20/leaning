package edu.sustech.cs307.storage.replacer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ClockReplacer implements PageReplacer {
    private final int capacity;
    private final ArrayList<Integer> clockList;
    private final Map<Integer, Boolean> referenceBits;
    private final Set<Integer> pinnedFrames;
    private int clockHand;

    public ClockReplacer(int numPages) {
        this.capacity = numPages;
        this.clockList = new ArrayList<>();
        this.referenceBits = new HashMap<>();
        this.pinnedFrames = new HashSet<>();
        this.clockHand = 0;
    }

    @Override
    public int Victim() {
        if (clockList.isEmpty()) {
            return -1;
        }
        int maxIterations = clockList.size() * 2;
        for (int i = 0; i < maxIterations; i++) {
            int idx = clockHand % clockList.size();
            int frameId = clockList.get(idx);

            if (pinnedFrames.contains(frameId)) {
                clockHand = (clockHand + 1) % clockList.size();
                continue;
            }

            if (referenceBits.getOrDefault(frameId, false)) {
                referenceBits.put(frameId, false);
                clockHand = (clockHand + 1) % clockList.size();
                continue;
            }

            clockList.remove(idx);
            referenceBits.remove(frameId);
            if (!clockList.isEmpty()) {
                clockHand = clockHand % clockList.size();
            } else {
                clockHand = 0;
            }
            return frameId;
        }
        return -1;
    }

    @Override
    public void Pin(int frameId) {
        if (pinnedFrames.contains(frameId)) {
            return;
        }
        if (referenceBits.containsKey(frameId)) {
            referenceBits.put(frameId, true);
            pinnedFrames.add(frameId);
            return;
        }
        if (clockList.size() >= capacity) {
            throw new RuntimeException("REPLACER IS FULL");
        }
        clockList.add(frameId);
        referenceBits.put(frameId, true);
        pinnedFrames.add(frameId);
    }

    @Override
    public void Unpin(int frameId) {
        if (!pinnedFrames.contains(frameId)) {
            throw new RuntimeException("UNPIN PAGE NOT FOUND");
        }
        pinnedFrames.remove(frameId);
    }

    @Override
    public int size() {
        return clockList.size();
    }

    @Override
    public void Reset() {
        clockList.clear();
        referenceBits.clear();
        pinnedFrames.clear();
        clockHand = 0;
    }
}
