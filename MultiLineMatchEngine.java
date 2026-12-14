package com.pilot.slot;

import java.util.ArrayList;
import java.util.List;

public class MultiLineMatchEngine {
    static { System.loadLibrary("slot"); }

    public enum Symbol { SYM_A, SYM_B, SYM_C, WILD, SCATTER }

    // Row per column, 0 = top
    public static final int[][] PAYLINES_20 = {
        {1,1,1,1,1},{0,0,0,0,0},{2,2,2,2,2},{0,1,2,1,0},{2,1,0,1,2},
        {0,0,1,2,2},{2,2,1,0,0},{1,0,0,0,1},{1,2,2,2,1},{0,1,1,1,0},
        {2,1,1,1,2},{1,0,1,2,1},{1,2,1,0,1},{0,1,0,1,0},{2,1,2,1,2},
        {1,1,0,1,1},{1,1,2,1,1},{0,0,2,0,0},{2,2,0,2,2},{0,2,2,2,0}
    };

    public static class LineWin {
        public final int lineIndex, matchCount;
        LineWin(int line, int count) { lineIndex = line; matchCount = count; }
    }

    public static class SpinResult {
        public final Symbol[][] grid = new Symbol[5][3];
        public final List<LineWin> lineWins = new ArrayList<>();
        public long totalWin;
    }

    public SpinResult spin(long betPerLine, int activeLines) {
        int[] flat = new int[activeLines * 5];
        for (int l = 0; l < activeLines; l++) System.arraycopy(PAYLINES_20[l], 0, flat, l * 5, 5);
        long[] r = nativeSpin(flat, betPerLine);
        SpinResult s = new SpinResult();
        for (int i = 0; i < 15; i++) s.grid[i / 3][i % 3] = Symbol.values()[(int) r[i]];
        s.totalWin = r[15];
        for (int i = 16; i < r.length; i += 2) s.lineWins.add(new LineWin((int) r[i], (int) r[i + 1]));
        return s;
    }

    private static native long[] nativeSpin(int[] lines, long betPerLine);
}
