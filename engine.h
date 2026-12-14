#pragma once
#include <random>
#include <vector>

// Symbols: 0=A 1=B 2=C 3=WILD 4=SCATTER. Grid index = col*3 + row.
constexpr int WILD = 3, SCATTER = 4;

// Returns: 15 cells, totalWin, then (lineIndex, matchCount) per win.
template <class Rng>
std::vector<long long> spinReels(Rng& rng, const int* lines, int nLines, long long bet) {
    static const long long PAY[4][3] = {{2,5,12},{3,8,20},{4,12,40},{10,50,200}};
    static const long long SCAT[3] = {2,10,50};   // x total bet; 5 or more uses the last
    std::discrete_distribution<int> pick{30,25,20,5,4};
    std::vector<long long> out(16, 0);
    int scatters = 0;
    for (int i = 0; i < 15; i++) {
        out[i] = pick(rng);
        if (out[i] == SCATTER) scatters++;
    }
    for (int l = 0; l < nLines; l++) {
        auto at = [&](int c) { return (int) out[c * 3 + lines[l * 5 + c]]; };
        int wilds = 0;
        while (wilds < 5 && at(wilds) == WILD) wilds++;
        int target = wilds < 5 ? at(wilds) : WILD;
        int count = wilds;
        while (count < 5 && target != SCATTER && (at(count) == target || at(count) == WILD)) count++;
        long long win = 0;
        int used = 0;
        if (target != SCATTER && count >= 3) { win = PAY[target][count - 3] * bet; used = count; }
        if (wilds >= 3 && PAY[WILD][wilds - 3] * bet > win) { win = PAY[WILD][wilds - 3] * bet; used = wilds; }
        if (win > 0) { out[15] += win; out.push_back(l); out.push_back(used); }
    }
    if (scatters >= 3) {
        out[15] += SCAT[(scatters > 5 ? 5 : scatters) - 3] * bet * nLines;
        out.push_back(-1);
        out.push_back(scatters);
    }
    return out;
}
